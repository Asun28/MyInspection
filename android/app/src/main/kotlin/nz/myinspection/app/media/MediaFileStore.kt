package nz.myinspection.app.media

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.attribute.BasicFileAttributes
import nz.myinspection.app.platform.SafeLog
import nz.myinspection.app.platform.SafeLogEvent
import nz.myinspection.app.platform.SafeLogOperation
import nz.myinspection.app.platform.SafeLogReason
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.NewAssetDiscard
import nz.myinspection.core.media.NoFollowLeafDeletion
import nz.myinspection.core.media.StagedFile
import nz.myinspection.core.media.StreamCompare

/**
 * 文件 IO 薄壳：:core 只产出/消费相对路径，根路径由 :app 运行时注入。本层只做「相对路径 + 根 → 绝对
 * File」与字节落盘，不判定该落哪、该不该复用（那是 `PhotoIngest` 的决定）。
 */
object MediaFileStore {
    /**
     * @throws IllegalArgumentException 若 [relPath] 解析后逃出了 [root]（路径穿越/绝对路径注入）。
     * 与 `MediaPaths` 的命名空间形状闸是两道独立闸：那道防"在根内但不该被碰"，这道防"逃出根"。
     * @throws IllegalArgumentException also, before any write, when [NoFollowLeafDeletion.isSafe] rejects [relPath]:
     * a parent below [root] is an alias, or the leaf is a link or not a regular file. An absent leaf passes.
     */
    internal fun resolve(root: File, relPath: String): File {
        require(NoFollowLeafDeletion.isSafe(root, relPath)) { "relPath reaches an alias or a non-regular file: $relPath" }
        val canonicalRoot = root.canonicalFile
        val candidate = File(canonicalRoot, relPath).canonicalFile
        require(candidate == canonicalRoot || candidate.path.startsWith(canonicalRoot.path + File.separator)) {
            "relPath escapes the media root: $relPath"
        }
        return candidate
    }

    /** Publishes a previously closed and verified staged file through the unchanged no-overwrite move policy. */
    internal fun publishStaged(staged: StagedFile, root: File, relPath: String): File =
        publish(staged.file, resolve(root, relPath))

    /** 导入=复制，不移动用户原始文件（硬边界）。调用方负责关闭 [source]。 */
    internal fun copyInto(source: InputStream, root: File, relPath: String): File =
        copyInto(source, root, relPath, ::deleteIfPresent, SafeLog.android())

    internal fun copyInto(
        source: InputStream,
        root: File,
        relPath: String,
        tempDelete: (File) -> Boolean,
        log: SafeLog,
    ): File {
        val target = resolve(root, relPath)
        target.parentFile?.mkdirs()
        val temp = createTempSibling(target)
        var copyPrimary: Throwable? = null
        try {
            temp.outputStream().use { out -> source.copyTo(out) }
            return publish(temp, target)
        } catch (failure: Throwable) {
            copyPrimary = failure
            throw failure
        } finally {
            try {
                deleteTemp(temp, tempDelete, log)
            } catch (cleanupFailure: Throwable) {
                val failure = copyPrimary
                if (failure == null) throw cleanupFailure
                failure.addSuppressed(cleanupFailure)
            }
        }
    }

    /**
     * 删除一个文件；**目标在调用后不存在即算成功**。先删、再看在不在——`exists()` 再 `delete()` 的两步写法
     * 会把"另一条清理链路抢先删掉了"这种并发情形误报成失败。
     */
    internal fun deleteIfPresent(file: File): Boolean = file.delete() || !file.exists()

    /**
     * The compensation of `PhotoAssociationRecorder`: removes the asset bytes this ingest wrote under [root].
     * It deletes only a regular file at a photo-shaped path, through parents that are real directories
     * ([NoFollowLeafDeletion]); for any other path it deletes nothing and returns false. An absent file counts as discarded.
     */
    internal fun discardIn(root: File): NewAssetDiscard = NewAssetDiscard { relPath ->
        MediaPaths.isPhotoRelPathShape(relPath) && NoFollowLeafDeletion.delete(root, relPath)
    }

    /**
     * The reuse probe of `planPhotoAsset`: true only for a regular file at a photo-shaped path under [root], reached
     * through parents that are real directories ([NoFollowLeafDeletion.isSafe]). The leaf itself is read without
     * following a link. Any other path, a path the file system rejects, or a read error in either check gives false.
     */
    internal fun photoAssetExists(root: File, relPath: String): Boolean =
        MediaPaths.isPhotoRelPathShape(relPath) && try {
            NoFollowLeafDeletion.isSafe(root, relPath) &&
                Files.readAttributes(File(root, relPath).toPath(), BasicFileAttributes::class.java, NOFOLLOW_LINKS).isRegularFile
        } catch (_: IOException) {
            false
        } catch (_: InvalidPathException) {
            false
        }

    /** 临时文件名靠 [File.createTempFile] 取真随机唯一性并原子性建档，不用可能撞值的 `System.nanoTime()`。 */
    private fun createTempSibling(target: File): File = File.createTempFile("${target.name}-", ".tmp", target.parentFile)

    /**
     * 发布：用**不带任何 CopyOption** 的 `Files.move`。刻意不用 `ATOMIC_MOVE`——JDK 17 + Windows/NTFS
     * （本项目唯一开发/CI 平台）实测它在目标已存在时**静默替换**（javadoc 标为 implementation specific），
     * 正是本函数要杜绝的事；不带选项的 `Files.move` 实测可靠抛 [FileAlreadyExistsException]，且检查与移动
     * 之间没有独立窗口。目标已存在时比对内容：相同 = 幂等重试，采用既有文件；不同 = 拒绝覆盖并报错
     * （关键不变量：证据不可被静默替换）。
     */
    private fun publish(temp: File, target: File): File {
        try {
            Files.move(temp.toPath(), target.toPath())
            return target
        } catch (e: FileAlreadyExistsException) {
            check(sameContent(target, temp)) {
                "refusing to overwrite existing file with different content: ${target.path}"
            }
            return target
        }
    }

    /** 长度先挡一道（廉价），再逐块流式比对——两份文件都不整体读进内存，判定逻辑在 :core 有向量测试钉住。 */
    private fun sameContent(a: File, b: File): Boolean {
        if (a.length() != b.length()) return false
        return a.inputStream().use { left -> b.inputStream().use { right -> StreamCompare.contentEquals(left, right) } }
    }

    /** 临时文件清理失败不是证据丢失，但也不能悄悄看不见。 */
    private fun deleteTemp(file: File, delete: (File) -> Boolean, log: SafeLog) {
        if (!delete(file)) {
            log.record(SafeLogEvent(SafeLogOperation.MEDIA_TEMP_DELETE, SafeLogReason.DELETE_FAILED))
        }
    }
}
