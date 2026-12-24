package nz.myinspection.app.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import nz.myinspection.app.platform.SafeLog
import nz.myinspection.app.platform.SafeLogEvent
import nz.myinspection.app.platform.SafeLogOpaqueId
import nz.myinspection.app.platform.SafeLogOperation
import nz.myinspection.app.platform.SafeLogReason
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.media.ImportBounds
import nz.myinspection.core.media.PhotoAssetLock
import nz.myinspection.core.media.PhotoAssociationRecorder
import nz.myinspection.core.media.PhotoIngestPlan
import nz.myinspection.core.media.PhotoQualityProfileSource
import nz.myinspection.core.media.PhotoSource
import nz.myinspection.core.media.PhotoTarget
import nz.myinspection.core.media.VerifiedAssetWorkflow

/**
 * 导入路径（卡片上下文包「导入」）：复制原字节到临时私有文件（硬边界：导入=复制，不移动用户原始文件）、
 * **边拷边对原始字节求 SHA-256**（单次读流完成拷贝+摘要，不把整份文件读进内存）→ 去重命中且物理文件仍在
 * 则丢弃临时副本、只建新关联 → 否则先只读边界过预算闸（`inJustDecodeBounds` 不分配像素内存），过闸才
 * 以将要执行的降采样、EXIF 转正和冻结档位算出真实峰值后按该降采样解码、转正烘焙、编码落到派生路径 → 入库 photo 关联
 * （source=IMPORTED，exif_time_ms 与巡检时间分开存，需求 §5）。临时副本用后即删，中间位图恒在 finally 回收。
 *
 * 新照片只在转正后按本次冻结的档位缩小，绝不放大；DB `content_hash` 仍是上面求得的原始 source bytes，
 * staged digest 只校验这份最终 JPEG，不借档位切换改变导入去重身份。
 *
 * SAF 选文件（把用户挑的 Uri 打开成 [sourceStream]）属采集 UI 层；本函数只接一个已打开的流，并负责关闭
 * 它——**从函数入口就建立所有权**（最外层 `finally` 显式 `close()`，覆盖 [resolvePathContext] 与临时路径
 * 解析这些发生在任何真正读流之前、也可能失败的步骤），不是等到真正开始拷贝时才用 `use{}` 包一层——
 * 那样如果更早的步骤先失败，函数会在流从未进入任何 `use{}`/`try` 的情况下直接抛出，流永远不会被关闭。
 */
object PhotoImportPipeline {
    fun ingest(
        sourceStream: InputStream,
        tempDir: File,
        photoId: String,
        mediaRoot: File,
        target: PhotoTarget,
        recorder: PhotoAssociationRecorder,
        activeAssetLookup: (propertyId: String, contentHash: String) -> List<String>,
        qualityProfileSource: PhotoQualityProfileSource,
        budgetBytes: Long = PhotoMemoryBudget.transientBytes(),
    ): PhotoIngestOutcome {
        var primary: Throwable? = null
        try {
            val qualityProfile = qualityProfileSource.snapshotForNewPhoto()
            // 存储路径的物业/巡检上下文从 [target] 反查 DB，不由调用方另传——见 resolvePathContext。
            val (propertyId, inspectionId) = recorder.resolvePathContext(target.roomInstanceId)
            // 每次调用一个独立命名的临时文件（同 MediaFileStore 内部临时文件的唯一性来源
            // File.createTempFile）——同一 photoId 并发重试若共用一个确定性文件名，一次调用的 finally
            // 删除会把另一次仍在读的文件从磁盘上抽走。
            val scratchRelPath = uniqueScratchRelPath(tempDir, photoId)
            val tempFile = MediaFileStore.resolve(tempDir, scratchRelPath)
            var scratchPrimary: Throwable? = null
            try {
                val contentHash = copySourceAndHash(sourceStream, tempDir, scratchRelPath)
                val exifTimeMs = PhotoExifReader.readExifTimeMs(tempFile)
                val plan = PhotoAssetLock.withLock {
                    val planned = planPhotoAsset(mediaRoot, propertyId, inspectionId, photoId, contentHash, activeAssetLookup(propertyId, contentHash))
                    if (planned is PhotoIngestPlan.ReuseExistingAsset) {
                        return recorder.recordLanded(planned, photoId, target, PhotoSource.IMPORTED, exifTimeMs, mediaRoot)
                    }
                    planned
                }

                if (plan is PhotoIngestPlan.WriteNewAsset) {
                    val newAssetPlan = plan
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(tempFile.path, bounds)
                    val orientation = PhotoExifReader.readOrientation(tempFile)
                    val sample = ImportBounds.sampleSize(bounds.outWidth, bounds.outHeight, qualityProfile)
                    ImportBounds.check(
                        width = bounds.outWidth,
                        height = bounds.outHeight,
                        budgetBytes = budgetBytes,
                        profile = qualityProfile,
                        exifOrientation = orientation,
                        sampleSize = sample,
                    )
                        .rejectionOrNull()
                        ?.let { return it }

                    var decoded: Bitmap? = null
                    var baked: Bitmap? = null
                    var scaled: Bitmap? = null
                    try {
                        // 边界读得出、真解码却回 null：文件在两次读之间被改坏，或格式只有边界可读——具名拒绝，不崩。
                        val decodedBitmap = AndroidBitmapOps.decode(tempFile, sample)
                            ?: return PhotoIngestOutcome.RejectedUndecodable(bounds.outWidth, bounds.outHeight)
                        decoded = decodedBitmap
                        val bakedBitmap = PhotoOrientationBaker.bake(decodedBitmap, orientation)
                        baked = bakedBitmap
                        val scaledBitmap = PhotoBitmapScaler.scaleDown(bakedBitmap, qualityProfile)
                        scaled = scaledBitmap
                        val targetFile = MediaFileStore.resolve(mediaRoot, newAssetPlan.relPath)
                        return VerifiedAssetWorkflow.encodeStagePublishRecord(
                            target = targetFile,
                            input = scaledBitmap,
                            encoder = PhotoJpegEncoder(qualityProfile),
                            // Import dedupe/DB semantics intentionally keep the source-byte hash computed above.
                            plan = { newAssetPlan },
                            shouldPublish = { true },
                            publicationLease = {
                                PhotoIngestPendingLease.acquire(targetFile, photoId, mediaRoot)
                            },
                            publish = { staged, planned ->
                                MediaFileStore.publishStaged(staged, mediaRoot, planned.relPath)
                            },
                            syncPublishedParent = PhotoDirectoryDurability::sync,
                            record = { planned ->
                                recorder.recordLanded(
                                    planned,
                                    photoId,
                                    target,
                                    PhotoSource.IMPORTED,
                                    exifTimeMs,
                                    mediaRoot,
                                )
                            },
                        )
                    } finally {
                        if (scaled != null && scaled !== baked) scaled.recycle()
                        if (baked != null && baked !== decoded) baked.recycle()
                        decoded?.recycle()
                    }
                }
                error("a reuse plan returns inside the photo asset lock")
            } catch (failure: Throwable) {
                scratchPrimary = failure
                throw failure
            } finally {
                cleanupImportTemp(tempFile, photoId, scratchPrimary, MediaFileStore::deleteIfPresent, SafeLog.android())
            }
        } catch (failure: Throwable) {
            primary = failure
            throw failure
        } finally {
            try {
                sourceStream.close()
            } catch (closeFailure: Throwable) {
                val failure = primary
                if (failure == null) throw closeFailure
                failure.addSuppressed(closeFailure)
            }
        }
    }

    /**
     * The import identity: copies [sourceStream] to [scratchRelPath] under [tempDir] and returns the SHA-256 of the
     * original source bytes. It takes no quality profile, so the identity cannot depend on one. The caller closes
     * [sourceStream].
     */
    internal fun copySourceAndHash(sourceStream: InputStream, tempDir: File, scratchRelPath: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        MediaFileStore.copyInto(DigestInputStream(sourceStream, digest), tempDir, scratchRelPath)
        val contentHash = ContentHash.hex(digest.digest())
        return contentHash
    }

    internal fun cleanupImportTemp(
        tempFile: File,
        photoId: String,
        primary: Throwable?,
        delete: (File) -> Boolean,
        log: SafeLog,
    ) {
        val event = SafeLogEvent(
            SafeLogOperation.IMPORT_TEMP_DELETE,
            SafeLogReason.CLEANUP_FAILED,
            SafeLogOpaqueId.parse(photoId),
        )
        try {
            if (!delete(tempFile)) {
                log.record(event.copy(reason = SafeLogReason.DELETE_FAILED))
            }
        } catch (cleanupFailure: Throwable) {
            log.record(event)
            if (primary == null) throw cleanupFailure
            primary.addSuppressed(cleanupFailure)
        }
    }

    /**
     * 借 [File.createTempFile] 的真随机唯一性铸一个**名字**（不是长期持有的文件）：立即建档又立即删除，
     * 只借它的唯一性保证，真正的写入交给 [MediaFileStore.copyInto] 自己的临时文件+发布流程。
     */
    private fun uniqueScratchRelPath(tempDir: File, photoId: String): String {
        tempDir.mkdirs()
        val reserved = File.createTempFile("$photoId-", ".import.tmp", tempDir)
        reserved.delete()
        return reserved.name
    }
}
