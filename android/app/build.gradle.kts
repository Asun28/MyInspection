// :app — Android 薄壳：Compose UI · CameraX · SAF · 听写 · PdfDocument 渲染 · WorkManager（见 CLAUDE.md 架构大图）。
import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuiltArtifactsLoader
import jdk.jfr.consumer.RecordingFile
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.security.MessageDigest
import java.util.zip.ZipFile
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "nz.myinspection.app"
    // compileSdk 钉 35（=targetSdk，见下 defaultConfig）：地板约束与核验方法见 libs.versions.toml 头注，
    // 升级 Compose/activity/CameraX 前必须先按同一方法核验新版本仍满足 minCompileSdk<=35。
    compileSdk = 35

    defaultConfig {
        applicationId = "nz.myinspection.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        jvmToolchain(17)
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)

    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)

    implementation(libs.androidx.exifinterface)
    implementation(libs.work.runtime.ktx)

    // Android 侧 SQLDelight 驱动（schema 由后续卡挂上，本卡只 pin 依赖）
    implementation(libs.sqldelight.driver.android)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.test.testng)
}

// Repository files that :app JVM tests read at run time (T0-APP-TEST-SOURCE-INPUTS): declared so an edit reruns them.
val repositoryRoot = layout.projectDirectory.dir("../..")
val testReadScratch = listOf("android/app/build", "android/core/build", "android/build", "android/.gradle", "_local")
    .map { repositoryRoot.dir(it).asFile }

tasks.withType<Test>().configureEach {
    useTestNG()
    inputs.files(
        layout.projectDirectory.file("src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfImagePort.kt"),
        layout.projectDirectory.file("src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetrics.kt"),
        layout.projectDirectory.file("src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfExecutionPort.kt"),
        layout.projectDirectory.file("src/main/kotlin/nz/myinspection/app/privacy/policy/SensitiveSurfacePolicy.kt"),
        layout.projectDirectory.file("src/main/res/xml/report_copies.xml"),
        repositoryRoot.file("data/templates/routine-v2.json"),
        fileTree("src") { include("*/assets/fonts/**") },
    ).withPathSensitivity(PathSensitivity.RELATIVE)
    // T0-APP-TEST-INPUT-GATE: JFR records the jdk.FileRead events of the test JVM; after the tests, a repository file
    // read that way outside the scratch paths must be one of the declared inputs of this task. maxsize=0 keeps every chunk.
    val reads = "build/test-reads/$name.jfr"
    jvmArgs("-XX:StartFlightRecording:filename=$reads,maxsize=0,settings=none,+jdk.FileRead#enabled=true,+jdk.FileRead#threshold=0ms")
    doFirst { workingDir.resolve(reads).run { delete(); parentFile.mkdirs() } }
    doLast {
        val recording = workingDir.resolve(reads)
        check(recording.isFile) { "[APP-TEST-READS-MISSING] no file-read recording at $recording" }
        val root = repositoryRoot.asFile.canonicalFile
        val declared = inputs.files.files.map { it.canonicalFile }
        val scratch = testReadScratch.map { it.canonicalFile }
        val paths = HashSet<String>()
        RecordingFile(recording.toPath()).use { events ->
            while (events.hasMoreEvents()) events.readEvent().takeIf { it.eventType.name == "jdk.FileRead" }?.getString("path")?.let(paths::add)
        }
        val undeclared = paths.map { workingDir.resolve(it).canonicalFile }
            .filter { f -> f.startsWith(root) && scratch.none { f.startsWith(it) } && declared.none { f.startsWith(it) } }
            .map { it.relativeTo(root).invariantSeparatorsPath }.toSortedSet()
        check(undeclared.isEmpty()) { "[APP-TEST-INPUT-UNDECLARED] $name read repository files that are not its inputs: $undeclared" }
    }
}

// T1-APP-TEMPLATE-ASSETS: the one whitelist of data/templates files that the APK packages under assets/templates/.
// The sync task copies exactly these files; the verify task requires exactly these entries with the source SHA-256.
// T1-APP-PACKAGED-ASSET-READ names the same files in :core; T6-TEMPLATES-REST adds Ingoing, Exit and Annual here.
val packagedTemplateNames = listOf("routine-v1.json", "routine-v2.json", "phrases-v1.json")
val templateSourceFiles = packagedTemplateNames.map { repositoryRoot.file("data/templates/$it") }

// Copies the whitelisted files into <outputDir>/templates/; AGP adds outputDir as a generated assets directory.
abstract class SyncTemplateAssets : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.NAME_ONLY) abstract val templates: ConfigurableFileCollection
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction fun sync() {
        val target = outputDir.get().asFile.also { it.deleteRecursively() }.resolve("templates")
        target.mkdirs()
        templates.files.forEach { it.copyTo(target.resolve(it.name)) }
    }
}

// Opens the built APK and fails, naming each asset, on a missing, unlisted or changed entry under assets/templates/.
abstract class VerifyPackagedTemplateAssets : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.NAME_ONLY) abstract val sources: ConfigurableFileCollection
    @get:InputFiles abstract val apkDirectory: DirectoryProperty
    @get:Internal abstract val apkLoader: Property<BuiltArtifactsLoader>

    @TaskAction fun verify() {
        fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val prefix = "assets/templates/"
        val expected = sources.files.associate { it.name to sha256(it.readBytes()) }
        val apk = apkLoader.get().load(apkDirectory.get())!!.elements.single().outputFile
        val actual = ZipFile(apk).use { zip ->
            zip.entries().asSequence().filter { !it.isDirectory && it.name.startsWith(prefix) }
                .associate { it.name.removePrefix(prefix) to sha256(zip.getInputStream(it).readBytes()) }
        }
        val problems = (expected.keys - actual.keys).map { "missing $prefix$it" } +
            (actual.keys - expected.keys).map { "unlisted $prefix$it" } +
            expected.filter { (name, hash) -> actual[name] != null && actual[name] != hash }
                .map { "SHA-256 differs from data/templates: $prefix${it.key}" }
        check(problems.isEmpty()) { "Packaged template assets in $apk do not match the whitelist: $problems" }
    }
}

// 合并清单 + 备份/D2D 排除规则回归检查（隐私硬边界，见 res/xml/{data_extraction_rules,backup_rules}.xml 注释）。
// 两处均**解析**而非子串匹配（T0-TOOLCHAIN R3 finding #6a/#6b）：
//   #6a：合并清单不再只查三个属性名是否在场（注释里出现同名字符串也会满足）——改解析 <application> 元素，
//        断言四个属性的**精确值**（allowBackup=false、fullBackupContent=@xml/backup_rules、
//        dataExtractionRules=@xml/data_extraction_rules，及 T1-PRIVACY-MANIFEST-MEDIA 加的 usesCleartextTraffic=false），而不只是「存在」。
//   #6b：排除规则不再只查 domain 是否出现——改断言 domain **与** path 的精确配对（要求 path="."，即整个
//        该域），把 27 个 path="." 收窄成任何更窄路径都会被判缺失。
// non_goals 禁 Robolectric/仪器测试，改读文件断言，挂进 :app:check。
data class BackupExclude(val domain: String, val path: String)

val requiredBackupDomains = listOf(
    "root", "file", "database", "sharedpref", "external",
    "device_root", "device_file", "device_database", "device_sharedpref",
)
val requiredBackupExcludes = requiredBackupDomains.map { BackupExclude(it, ".") }.toSet()
val requiredApplicationAttrs = mapOf(
    "android:allowBackup" to "false",
    "android:fullBackupContent" to "@xml/backup_rules",
    "android:dataExtractionRules" to "@xml/data_extraction_rules",
    "android:usesCleartextTraffic" to "false",
)
// T1-APK-OFFLINE-VERIFY: what a merged manifest may hold by docs/SECURITY.md 2.1. The app has no INTERNET permission, and photos come in only
// through the Photo Picker or SAF, so no permission reads the gallery. Another permission or open component needs a decision and a line here.
val allowedPermissions = setOf(
    "android.permission.POST_NOTIFICATIONS", "android.permission.FOREGROUND_SERVICE", "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
    "android.permission.WAKE_LOCK", "android.permission.CAMERA",
    "android.permission.ACCESS_NETWORK_STATE", "android.permission.RECEIVE_BOOT_COMPLETED", // of androidx.work: neither one opens a connection
    "nz.myinspection.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION", // of androidx.core: it has the protection level signature
)
val openComponents = setOf("nz.myinspection.app.MainActivity")
val openDebugComponents = openComponents + setOf("nz.myinspection.app.spike.PlatformSpikeActivity", "androidx.compose.ui.tooling.PreviewActivity")
val systemCallers = setOf("android.permission.DUMP", "android.permission.BIND_JOB_SERVICE") // Android and the shell hold them, an app from a store does not

/** Each entry of [manifest] that the lists above do not allow. Providers have a check of their own, which compares their whole list. */
fun offlineProblems(manifest: Element, open: Set<String>): List<String> {
    fun entries(of: Element) = (0 until of.childNodes.length).mapNotNull { of.childNodes.item(it) as? Element }
    val namespace = "http://schemas.android.com/apk/res/android" // a manifest can use another prefix than android:
    fun Element.android(name: String) = getAttributeNS(namespace, name)
    val application = childElement(manifest, "application")
    val permissions = entries(manifest).filter { it.tagName.startsWith("uses-permission") && it.android("name") !in allowedPermissions }
    val network = application.getAttributeNodeNS(namespace, "networkSecurityConfig") // it takes the place of usesCleartextTraffic and can name other trust anchors
    val exported = entries(application).filter { it.tagName in setOf("activity", "activity-alias", "service", "receiver") }
        .filter { it.android("exported") != "false" && it.android("permission") !in systemCallers && it.android("name") !in open }
    return (permissions + exported).map { "${it.tagName} ${it.android("name")}" } + listOfNotNull(network?.let { "networkSecurityConfig ${it.value}" })
}

fun excludedDomains(scope: Element): Set<BackupExclude> =
    (0 until scope.childNodes.length)
        .mapNotNull { scope.childNodes.item(it) as? Element }
        .filter { it.tagName == "exclude" }
        .map { BackupExclude(it.getAttribute("domain"), it.getAttribute("path")) }
        .toSet()

fun childElement(root: Element, tag: String): Element =
    (0 until root.childNodes.length)
        .mapNotNull { root.childNodes.item(it) as? Element }
        .first { it.tagName == tag }

androidComponents {
    onVariants { variant ->
        val manifestCheck = tasks.register(
            "verify${variant.name.replaceFirstChar { it.uppercase() }}BackupManifest"
        ) {
            val mergedManifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
            val dataExtractionRules = layout.projectDirectory.file("src/main/res/xml/data_extraction_rules.xml")
            val backupRules = layout.projectDirectory.file("src/main/res/xml/backup_rules.xml")
            inputs.file(mergedManifest)
            inputs.file(dataExtractionRules)
            inputs.file(backupRules)
            doLast {
                // XXE 加固（T0-TOOLCHAIN R3 finding）：默认 DocumentBuilderFactory 在 JDK 17 上会解析外部
                // DTD/实体——三份待解析 XML 虽出自本仓受控目录，但供应链投毒/误改仍可能在其中植入恶意 DOCTYPE，
                // 届时离线 gradlew build 期间即可被诱发任意文件读取/出站网络请求，直接破本仓「测试/CI 走确定性/
                // 离线路径，禁出站网络」硬边界（CLAUDE.md）。按 OWASP XXE 防御清单：全面拒绝 DOCTYPE 声明
                // （最强项，覆盖内部/外部实体两类）+ 显式关闭外部 DTD/schema/XInclude/实体展开，多层兜底。
                val dbf = DocumentBuilderFactory.newInstance().apply {
                    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                    setFeature("http://xml.org/sax/features/external-general-entities", false)
                    setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                    setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                    setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "")
                    setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
                    isNamespaceAware = true // offlineProblems needs it
                    isXIncludeAware = false
                    isExpandEntityReferences = false
                }

                // XXE 回归探针：确认上面的加固真生效、不是摆设注释（同 L165 精神——断言须配一枚能让它翻红的
                // 变异）。探针实体指向的路径本就不存在，测试只断言「解析器在碰到 <!DOCTYPE 那一刻就拒绝」，
                // 不依赖该路径真实存在/可达（disallow-doctype-decl=true 会抢在任何实体解析尝试之前抛出），
                // 离线可跑、跨平台一致。三份真实 XML 均无 DOCTYPE 声明，加固不影响它们的正常解析。
                val maliciousXml = """
                    <?xml version="1.0"?>
                    <!DOCTYPE probe [<!ENTITY xxe SYSTEM "file:///xxe-hardening-probe-should-never-resolve">]>
                    <probe>&xxe;</probe>
                """.trimIndent()
                val rejectedMaliciousDoctype = try {
                    dbf.newDocumentBuilder().parse(InputSource(StringReader(maliciousXml)))
                    false
                } catch (e: Exception) {
                    true
                }
                check(rejectedMaliciousDoctype) {
                    "XML 解析器未拒绝 DOCTYPE/外部实体——XXE 加固失效（见本 doLast 开头 dbf 的 setFeature/setAttribute）"
                }

                val manifestRoot = dbf.newDocumentBuilder().parse(mergedManifest.get().asFile).documentElement
                val applicationEl = childElement(manifestRoot, "application")
                val badAttrs = requiredApplicationAttrs.filterNot { (name, expected) ->
                    applicationEl.getAttribute(name) == expected
                }
                check(badAttrs.isEmpty()) {
                    "合并清单 <application> 属性值不符（期望 $requiredApplicationAttrs，未命中：$badAttrs）"
                }

                // T5-INSTALL-INTERNAL-ONLY: keeps the app off a volume where a power cut in a restore can lose data (plans/backup-restore.md, Risks).
                val installLocation = manifestRoot.getAttribute("android:installLocation")
                check(installLocation == "internalOnly") {
                    "The merged manifest must keep the app on the internal storage: android:installLocation is '$installLocation', not 'internalOnly'"
                }

                // T1-REPORT-COPY-PROVIDER: no other app reaches a provider of this app without a grant. Another provider needs a decision and a line here.
                fun elements(parent: Element, tag: String) = parent.getElementsByTagName(tag).let { all -> (0 until all.length).map { all.item(it) as Element } }
                val providers = elements(applicationEl, "provider").map { p ->
                    listOf("name", "exported", "grantUriPermissions").map { p.getAttribute("android:$it") } + elements(p, "meta-data").map { it.getAttribute("android:resource") }.filter { it != "" }
                }.toSet()
                val expectedProviders = setOf(listOf("androidx.startup.InitializationProvider", "false", ""), listOf("androidx.core.content.FileProvider", "false", "true", "@xml/report_copies"))
                check(providers == expectedProviders) { "The merged manifest must declare these providers (name, exported, grantUriPermissions, paths) $expectedProviders, and it declares $providers" }

                // T1-APK-OFFLINE-VERIFY: first the real manifest, then copies of it with one refused entry each, which the check must name.
                val open = if (variant.name == "debug") openDebugComponents else openComponents
                val problems = offlineProblems(manifestRoot, open)
                check(problems.isEmpty()) { "The merged manifest holds entries that docs/SECURITY.md 2.1 does not allow: $problems" }
                val merged = mergedManifest.get().asFile.readText()
                fun permission(tag: String, name: String) = Triple("<application", """<$tag android:name="$name" /><application""", "$tag $name")
                fun component(tag: String, attributes: String, name: String = "Other") = Triple("</application>", """<$tag android:name="$name" $attributes /></application>""", "$tag $name")
                val refused = listOf(
                    permission("uses-permission", "android.permission.INTERNET"), permission("uses-permission-sdk-23", "android.permission.READ_MEDIA_IMAGES"),
                    component("activity", """android:exported="true""""), component("activity-alias", """android:exported="@bool/other""""),
                    component("service", ""), component("receiver", """android:exported="true" android:permission="other""""),
                    Triple("<application", """<application android:networkSecurityConfig="@xml/other"""", "networkSecurityConfig @xml/other"),
                    Triple("<application", """<application xmlns:a="http://schemas.android.com/apk/res/android" a:networkSecurityConfig="@xml/prefix"""", "networkSecurityConfig @xml/prefix"),
                ) + (if (variant.name == "debug") emptySet() else openDebugComponents - openComponents).map { component("activity", """android:exported="true"""", it) }
                val missed = refused.filter { (old, new, problem) ->
                    offlineProblems(dbf.newDocumentBuilder().parse(InputSource(StringReader(merged.replaceFirst(old, new)))).documentElement, open) != listOf(problem)
                }.map { it.third }
                check(missed.isEmpty()) { "The offline check does not refuse $missed" }

                // T2-CAP2-APP-CAMERA-PERMISSION: the app can ask for the camera, and a device without one can install the app.
                val cameraLines = setOf(Triple("uses-permission", "android.permission.CAMERA", ""), Triple("uses-feature", "android.hardware.camera", "false"))
                val declared = (0 until manifestRoot.childNodes.length).mapNotNull { manifestRoot.childNodes.item(it) as? Element }
                    .map { Triple(it.tagName, it.getAttribute("android:name"), it.getAttribute("android:required")) }
                val missingCameraLines = cameraLines - declared.toSet()
                check(missingCameraLines.isEmpty()) { "The merged manifest lacks (tag, name, android:required) $missingCameraLines" }

                val extractionRoot = dbf.newDocumentBuilder().parse(dataExtractionRules.asFile).documentElement
                for (channel in listOf("cloud-backup", "device-transfer")) {
                    val found = excludedDomains(childElement(extractionRoot, channel))
                    val missing = requiredBackupExcludes - found
                    check(missing.isEmpty()) { "data_extraction_rules.xml 的 <$channel> 缺排除域/路径配对：$missing" }
                }

                val backupRoot = dbf.newDocumentBuilder().parse(backupRules.asFile).documentElement
                val foundBackup = excludedDomains(backupRoot)
                val missingBackup = requiredBackupExcludes - foundBackup
                check(missingBackup.isEmpty()) { "backup_rules.xml 缺排除域/路径配对：$missingBackup" }
            }
        }
        tasks.named("check") { dependsOn(manifestCheck) }

        val variantName = variant.name.replaceFirstChar { it.uppercase() }
        val syncTemplates = tasks.register<SyncTemplateAssets>("sync${variantName}TemplateAssets") {
            templates.from(templateSourceFiles)
        }
        variant.sources.assets?.addGeneratedSourceDirectory(syncTemplates, SyncTemplateAssets::outputDir)
        if (variant.name == "debug") {
            tasks.register<VerifyPackagedTemplateAssets>("verifyPackagedTemplateAssets") {
                sources.from(templateSourceFiles)
                apkDirectory.set(variant.artifacts.get(SingleArtifact.APK))
                apkLoader.set(variant.artifacts.getBuiltArtifactsLoader())
            }
        }
    }
}
