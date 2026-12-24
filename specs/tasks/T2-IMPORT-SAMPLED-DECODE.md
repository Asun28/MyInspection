---
id: T2-IMPORT-SAMPLED-DECODE
title: A photo import decodes a large source at a power of two that still covers its quality profile, and the memory check counts that picture
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/ImportBounds.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/ImportPhotoEncoding.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImportPipeline.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/ImportBoundsTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoStreamingWiringTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/ImportPhotoEncodingTest.kt
  - specs/tasks/T2-IMPORT-SAMPLED-DECODE.md
diagnosis:
  root_cause: "Both import encoders decode the source at full size, although the profile then scales it down. ImportBounds counts that full-size decode and its turned copy, so the check refuses sources whose stored picture is small."
  same_class: "The PDF export already samples (PdfImageSampling). The camera path gets a decoded bitmap from CameraX and cannot sample here."
requirements:
  - R1. The sample size of a new import asset shall be the largest power of two that keeps the long edge of the source at or above the cap of the profile, and 1 when no such power exists.
  - R2. WHEN an import checks its memory need, it shall count the largest sum of the decoded picture, the turned copy and the scaled copy that an odd edge rounded up or down can give at that sample size.
  - R3. PhotoImportPipeline and ImportPhotoJpegEncoder shall each decode at the sample size that their check counted.
  - R4. IF the check refuses a source, THEN the refusal shall name the dimensions of the source.
  - R5. The camera check, the budget rule, the retryable value, the DOCX pixel limit and the content hash shall stay as they are.
forbid:
  - A change to PhotoMemoryBudget, PhotoIngestOutcome, CameraPhotoIngestPipeline, DocxImageQualifier, PhotoQualityProfile or PdfImageSampling
  - A new dependency, or a committed debug scenario for the device check
non_goals:
  - "The basis of the memory budget, and whether a refusal is retryable. Each needs its own decision"
  - "A message to the user after a refusal: the import screens"
  - "A new encode of stored assets"
acceptance:
  - "A1 [R1] ImportBoundsTest `a new asset decodes at the largest power of two that still covers its profile` - long edges 4000 and 8000 in all four profiles, the edges 3839, 3840 and 3841 around twice the MEDIUM cap, and an unreadable size (dod)."
  - "A2 [R2][R4] ImportBoundsTest `a sampled check counts the largest need of odd edges and rejects with the source dimensions` - at 1/2, 4001 x 3001 turned needs 35,087,208 bytes and 4001 x 3000 upright needs 23,059,200 bytes. Each exact budget passes, and one byte less is refused with the source dimensions. 8000 x 1 at 1/4 passes (dod)."
  - "A3 [R1][R2][R3][R4] ImportPhotoEncodingTest `turned photos of 12 and 48 megapixels are checked and decoded at the same sample and a rejection names the source` - with a budget of 35,059,200 bytes, 4000 x 3000 decodes at 1/2 and 8000 x 6000 at 1/4. With one byte less, each is refused before the decode with its source dimensions (dod)."
  - "A4 [R3] PhotoStreamingWiringTest - PhotoImportPipeline passes one sample to its check and to AndroidBitmapOps.decode, and holds no other pixel decode (dod)."
  - "A5 [R5] Every other test of the three classes passes in the same Gradle run. The camera wiring test and the full-size cases of ImportBoundsTest are unchanged (dod)."
  - "A6 [R5] The diff does not touch PhotoMemoryBudget, PhotoIngestOutcome, CameraPhotoIngestPipeline or DocxImageQualifier. PhotoImportPipeline still hashes the source bytes before the decode. PhotoImportPipeline and ImportPhotoJpegEncoder still take their default budget from PhotoMemoryBudget.transientBytes() and pass it to the check (reviewer-verified against the diff)."
  - "A7 [R1][R2][R3] Attempt evidence holds one emulator run of section Device check on the candidate: exit 0, the rows decode and video Met. Five real images go through ImportPhotoJpegEncoder, two of them turned and two with odd dimensions. A wrapper reports the sample and the size of the decode inside the encoder (reviewer-verified against the diff)."
  - "A8 RED first - with sampleSize fixed to 1, which is the old behaviour, the DoD exits 1 on assertions of the tests of A1 and A3. Attempt evidence holds the exit code and the test names."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.ImportBoundsTest" --tests "nz.myinspection.core.media.PhotoStreamingWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.ImportPhotoEncodingTest"
dod_exit: 0
dod_assert: The three test classes pass. The sample size is the largest power of two that still covers the profile, the check counts the largest need of the sampled picture, both import encoders decode at the counted sample, and a refusal names the source dimensions. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - the sample size is always 1 (A1, A3); a source of exactly twice the cap is not sampled (A1); the check ignores the sample (A2, A3); the check only rounds an odd edge up, or only down (A2); an edge below one pixel (A2); a refusal names the decoded size (A2, A3); the encoder decodes at 1 (A3); the encoder checks at twice the sample (A3); the pipeline decodes at 1 (A4); the pipeline checks without the sample (A4)
sweep: "git grep on 043542c2 for ImportBounds.check, BitmapFactory.decodeFile and inSampleSize under android/*/src/main. ImportBounds.check has three callers: the camera, the import pipeline and the import encoder. No open card names these files. T2-MEDIA-ACCESS-BOUNDARY lists the two folders and is superseded by T2-MEDIA-SYMLINK-PROOF, which does not."
doc_sync: None after merge. The KDoc of PhotoImportPipeline names the sampled decode in the same diff.
---

# T2-IMPORT-SAMPLED-DECODE

## Deliverable
A large photo is decoded near the size that the profile stores, and the memory check counts that size.
- New: `ImportBounds.sampleSize`, and the parameter `sampleSize` of `ImportBounds.check` with the default 1.
- Changed: `ImportBitmapOps.decode` takes the sample size. `ImportPhotoJpegEncoder` and `PhotoImportPipeline` compute it once and pass it to the check and to the decode.
- Removed: the full-size `BitmapFactory.decodeFile` of `PhotoImportPipeline`. It calls `AndroidBitmapOps.decode`, so both import paths share one Android decode.

## Why
At MEDIUM, a turned 4000 x 3000 photo needs 102.1 MiB today and 33.4 MiB with a sampled decode. A turned 8000 x 6000 photo needs 376.8 MiB today and 33.4 MiB sampled.
The budget is half of the free Java heap. With an assumed heap limit of 256 MiB it is at most 128 MiB.
These are calculated needs. How often a phone refuses an import was not measured.

## Design notes
- The scale step still makes the final size, so the stored dimensions stay those of the profile. The pixels of a sampled source differ slightly from those of a full-size decode.
- A decoder can round an odd edge up or down. `sampleSize` divides with rounding down, so the decoded long edge never falls below the cap.
- The larger decode does not always need more memory, because the size of the scaled copy follows the ratio of the edges. At MEDIUM and 1/2, 4001 x 3000 needs 23,057,520 bytes as 2001 x 1500 and 23,059,200 bytes as 2000 x 1500. So the check takes the largest need of each combination.
- The camera calls `check` without `sampleSize`. The default 1 gives the same result as before.
- `PdfImageSampling` solves another task: it covers a target width and height. A shared helper would need both rules, so this card adds none.

## Device check (A7)
The check is a temporary scenario of the debug host. It is not committed.
1. In a scratch worktree at the candidate commit, outside the card worktree, add the file below as `android/app/src/debug/kotlin/nz/myinspection/app/media/ImportDecodeCheck.kt`.
2. In `UiVerificationActivity.kt` of that worktree, put `nz.myinspection.app.media.importDecodeCheck` directly after `hostCheck` in `scenarios`: `listOf(hostCheck, nz.myinspection.app.media.importDecodeCheck) + ...`.
3. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
4. Build there: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`.
5. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow file outside every worktree>`.
6. Record in Attempt evidence the serial, the API level, the APK sha256, the five lines, each output row and the exit code. Remove the scratch worktree.

```kotlin
package nz.myinspection.app.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nz.myinspection.app.verification.UiVerificationScenario
import nz.myinspection.core.media.ImportBounds
import nz.myinspection.core.media.ImportBoundsResult
import nz.myinspection.core.media.PhotoQualityProfile.MEDIUM

/** Device check of T2-IMPORT-SAMPLED-DECODE, not committed. The source has a red, a green, a blue and a white quarter. */
private class DecodeCase(val format: Bitmap.CompressFormat, val width: Int, val height: Int, val exif: Int) {
    fun run(dir: File): String = try {
        val file = File(dir, "decode-check-$format-$width-$exif")
        val source = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        val canvas = Canvas(source)
        listOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE).forEachIndexed { i, c ->
            val (x, y) = i % 2 * width / 2f to i / 2 * height / 2f
            canvas.drawRect(x, y, x + width / 2f + 1, y + height / 2f + 1, Paint().apply { color = c })
        }
        file.outputStream().use { check(source.compress(format, 90, it)) }
        source.recycle()
        if (exif != 1) ExifInterface(file).apply { setAttribute(ExifInterface.TAG_ORIENTATION, "$exif"); saveAttributes() }
        val (w, h) = AndroidBitmapOps.bounds(file)
        var seen = "no decode"
        var size = ""
        val ops = object : ImportBitmapOps<Bitmap> by AndroidBitmapOps { // sees the decode that the encoder makes
            override fun decode(source: File, sampleSize: Int): Bitmap? = AndroidBitmapOps.decode(source, sampleSize)?.also {
                val inRange = it.width in w / sampleSize..(w - 1) / sampleSize + 1 && it.height in h / sampleSize..(h - 1) / sampleSize + 1
                val needs = ImportBounds.requiredBytes(it.width, it.height, MEDIUM, exif)
                val counted = (ImportBounds.check(w, h, 0, MEDIUM, exif, sampleSize) as ImportBoundsResult.Rejected).requiredBytes
                seen = "sample $sampleSize, in range $inRange, counted ${needs <= counted}"
                size = "decoded ${it.width}x${it.height}, needs $needs of $counted"
            }
        }
        val jpeg = ByteArrayOutputStream().also { ImportPhotoJpegEncoder(MEDIUM, { 64L * 1024 * 1024 }, ops).encode(file, it) }.toByteArray()
        val out = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
        val corners = listOf(1 to 1, 3 to 1, 1 to 3, 3 to 3).joinToString("") { (x, y) -> letter(out.getPixel(out.width * x / 4, out.height * y / 4)) }
        file.delete()
        "$format ${w}x$h exif $exif: corners $corners, $seen, written ${out.width}x${out.height}, $size"
    } catch (failure: Throwable) {
        "$format ${width}x$height exif $exif: ${failure.javaClass.simpleName} ${failure.message}"
    }

    private fun letter(c: Int) = when (listOf(Color.red(c), Color.green(c), Color.blue(c)).map { it > 128 }) {
        listOf(true, false, false) -> "R"
        listOf(false, true, false) -> "G"
        listOf(false, false, true) -> "B"
        listOf(true, true, true) -> "W"
        else -> "?"
    }
}

internal val importDecodeCheck = UiVerificationScenario("Import decode") { report ->
    val dir = LocalContext.current.cacheDir
    var lines by remember { mutableStateOf(listOf("running")) }
    LaunchedEffect(Unit) {
        val (jpeg, png) = Bitmap.CompressFormat.JPEG to Bitmap.CompressFormat.PNG
        val cases = listOf(DecodeCase(jpeg, 4000, 3000, 6), DecodeCase(jpeg, 8000, 6000, 6), DecodeCase(jpeg, 4001, 3001, 1), DecodeCase(png, 4001, 3000, 1), DecodeCase(jpeg, 1600, 1200, 1))
        lines = withContext(Dispatchers.Default) { cases.map { it.run(dir) } }
        report("Import decode done")
    }
    LazyColumn { items(lines) { Text(it) } }
}
```

```powershell
# Device check of T2-IMPORT-SAMPLED-DECODE: five made-up images go through the real import encoder with a budget of 64 MiB.
Mark 'decode'; Tap 'Import decode'
foreach ($n in 1..12) { Dump; if (Find 'Last event: Import decode done') { break }; Start-Sleep 5 }
Row 'decode' 'has:Last event: Import decode done', 'has:JPEG 4000x3000 exif 6: corners BRWG, sample 2, in range true, counted true, written 1440x1920', 'has:JPEG 8000x6000 exif 6: corners BRWG, sample 4, in range true, counted true, written 1440x1920', 'has:JPEG 4001x3001 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x14', 'has:PNG 4001x3000 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x14', 'has:JPEG 1600x1200 exif 1: corners RGBW, sample 1, in range true, counted true, written 1600x1200'
@(FindAll 'JPEG ') + @(FindAll 'PNG ') | ForEach-Object { $_.text }
```

- Each source has a red, a green, a blue and a white quarter. Orientation 6 turns the picture clockwise by 90 degrees, so the corners read blue, red, white, green.
- The budget of the check is 64 MiB. A full decode of the first two images needs more, so the base refuses them.
- `in range` compares the decoded edges with the source edges divided by the sample, rounded down and up. `counted` compares the real need with the need that the check counted.
- `PhotoImportPipeline` uses the same `AndroidBitmapOps.decode`. A4 proves its wiring. The scenario does not run it, because it needs the database.
- The drafter compiled the scenario on the prototype and ran no emulator. The lane may correct a wait or a coordinate. It does not change or drop a check.
- IF a value that the row expects is wrong on the emulator, THEN the lane stops and reports.

## Order
- The card waits for no card, and no open card waits for it.
- The device check uses the emulator, one check at a time. It needs no other card: the debug host is on master. It writes nothing into `UiVerificationActivity.kt` of the candidate.

## Size estimate
The prototype changes 82 lines by `git diff --numstat`: 16 in `ImportBounds.kt`, 10 in `ImportPhotoEncoding.kt`, 6 in `PhotoImportPipeline.kt` and 50 in the three test files.
The budget of 120 is the owner's limit. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
- Green: the tests of the DoD passed on the prototype (17 tests), in one Gradle run with those of T4-SCHEDULE-RETRYABLE-RETRY.
- RED: with `sampleSize` fixed to 1, 4 tests failed on assertions, among them those of A1 and A3.
- Ten mutants of `hygiene` failed at least one named test. One build held eight of them behind a system property, and each ran in its own JVM without Gradle. The two mutants of `PhotoImportPipeline` changed the source text that PhotoStreamingWiringTest reads. Without a mutant, all 17 tests passed there.
- The eleventh mutant, the encoder that checks at twice the sample, failed the test of A3 in its own Gradle run. That build also held the temporary scenario of the device check, so the scenario compiles.
- No device and no emulator ran.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ImportBoundsTest`: `a new asset decodes at the largest power of two that still covers its profile` | Pass. Mutants S1, S2, S2b and S2c fail it. |
| A2 | `ImportBoundsTest`: `a sampled check counts the largest need of odd edges and rejects with the source dimensions` | Pass. Mutants S3 to S7 and S7b fail it. |
| A3 | `ImportPhotoEncodingTest`: `turned photos of 12 and 48 megapixels are checked and decoded at the same sample and a rejection names the source` | Pass. Mutants E1 to E5 fail it. |
| A4 | `PhotoStreamingWiringTest`: `camera and import freeze the persistent profile once then bake scale and encode in that order` | Pass. Mutants P1 to P4 fail it. |
| A5 | The `dod_command` on e3a69605 | Exit 0, 17 tests, 0 failed, 0 skipped. The diff adds three assertions to the wiring test and changes no camera line of it. It changes no older test of `ImportBoundsTest`. In `ImportPhotoEncodingTest`, two older expectations now name the sample, `decode 1/2`. |
| A6 | `git diff --name-only` against the base | The diff holds the six code and test files of `allow_paths` and this card, so none of the four named classes. The hash, the default budget and its use in both checks are unchanged. |
| A7 | One emulator run on e3a69605 | Exit 0, rows decode and video Met. The lines are below. |
| A8 | The `dod_command` on the test commit 9ca66e12, where `sampleSize` returns 1 | Exit 1, 17 tests, 5 failed, each on an assertion. The names and messages are below. |

### RED run (A8)
The stub also ignores the sample in `check`, so the test of A2 fails too. The wiring of both encoders is already in the test commit, so mutants P1 to P4 prove the test of A4.
- A1: `expected [[2, 2, 1, 1]] but found [[1, 1, 1, 1]]`
- A2: `expected [Accepted] but found [Rejected(width=4001, height=3001, requiredBytes=107115208, budgetBytes=35087208)]`
- A3: `the exact need of the sampled decode must pass expected [null] but found [ImportPhotoRejected: import photo rejected: Rejected(width=4000, height=3000, requiredBytes=107059200, budgetBytes=35059200)]`
- `an accepted source is checked before decode, oriented, scaled, compressed and each bitmap is recycled`: found `decode 1/1` in place of `decode 1/2`
- `an over-budget source is rejected before decode and an undecodable one after it, both with no output`: found `decode 1/1` in place of `decode 1/2`

### Emulator run (A7)
Serial emulator-5580, API 35, APK sha256 `364d7ea725a00bea190d63c51f648c198ea70ae81852d08807b3c86222694986`. The APK came from a scratch worktree at e3a69605 with the scenario of section Device check, which is not committed.

The five lines on the screen:
- JPEG 4000x3000 exif 6: corners BRWG, sample 2, in range true, counted true, written 1440x1920, decoded 2000x1500, needs 35059200 of 35059200
- JPEG 8000x6000 exif 6: corners BRWG, sample 4, in range true, counted true, written 1440x1920, decoded 2000x1500, needs 35059200 of 35059200
- JPEG 4001x3001 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x1440, decoded 2001x1501, needs 23073204 of 23074880
- PNG 4001x3000 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x1440, decoded 2000x1500, needs 23059200 of 23059200
- JPEG 1600x1200 exif 1: corners RGBW, sample 1, in range true, counted true, written 1600x1200, decoded 1600x1200, needs 7680000 of 7680000

The output rows of the driver, which exited 0:

| Row | Expected | Observed | Artifact | Result |
|---|---|---|---|---|
| decode | has:Last event: Import decode done, has:JPEG 4000x3000 exif 6: corners BRWG, sample 2, in range true, counted true, written 1440x1920, has:JPEG 8000x6000 exif 6: corners BRWG, sample 4, in range true, counted true, written 1440x1920, has:JPEG 4001x3001 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x14, has:PNG 4001x3000 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x14, has:JPEG 1600x1200 exif 1: corners RGBW, sample 1, in range true, counted true, written 1600x1200 | has:Last event: Import decode done=True, has:JPEG 4000x3000 exif 6: corners BRWG, sample 2, in range true, counted true, written 1440x1920=True, has:JPEG 8000x6000 exif 6: corners BRWG, sample 4, in range true, counted true, written 1440x1920=True, has:JPEG 4001x3001 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x14=True, has:PNG 4001x3000 exif 1: corners RGBW, sample 2, in range true, counted true, written 1920x14=True, has:JPEG 1600x1200 exif 1: corners RGBW, sample 1, in range true, counted true, written 1600x1200=True | decode.png sha256 `e8b1a05b146e1abb1465e5d5e6e877d9f8546baaa791bb343e2978d03fbbdd79` | Met |
| video | finished file that lasts to the decode tap (1.1 s) | 11.2 s, recorder at decode alive, at the end gone, error:  | video.mp4 sha256 `d528012878108d466ee3a24519e589189a482a94345476080e486079f7037942` | Met |

### Mutants
S and E mutants ran in one Gradle run beside unchanged copies that passed. P mutants ran the compiled wiring test on a changed copy of the source text, beside an unchanged copy that passed.
- `ImportBounds`: S1 the size is always 1; S2 a source of exactly twice the cap is not sampled; S2b one step too far; S2c the short edge decides; S3 the check ignores the sample; S4 it only rounds up; S5 it only rounds down; S6 no floor of one pixel; S7 a refusal names the decoded size; S7b the smallest need counts.
- `ImportPhotoJpegEncoder`: E1 the sample is always 1; E2 the check gets no sample; E3 the check gets the decoded size; E4 the decode is at 1; E5 the check is at twice the sample.
- `PhotoImportPipeline`: P1 the decode is at 1; P2 the check gets no sample; P3 the sample is a fixed 1; P4 the old full decode.

Changed lines without the card file: 85 by `git diff --numstat`. The budget is 120.
