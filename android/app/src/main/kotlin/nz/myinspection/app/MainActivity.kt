package nz.myinspection.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nz.myinspection.app.media.PhotoOrphanCleanupScheduler
import nz.myinspection.app.platform.composition.AppComposition
import nz.myinspection.app.platform.composition.CompositionResult
import nz.myinspection.app.skeleton.SkeletonScreen
import nz.myinspection.app.ui.theme.FieldLedgerTheme

/** The one launcher activity: it composes the app once for the process and shows the host, or the maintenance state. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Edge-to-edge on every API level, as API 35 enforces it; the root below pads by the insets (T0-MAIN-SCREEN-INSETS).
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PhotoOrphanCleanupScheduler.schedule(this)
        setContent {
            InspectionAppRoot { AppComposition.forProcess(applicationContext) }
        }
    }
}

@Composable
private fun InspectionAppRoot(compose: () -> CompositionResult) {
    FieldLedgerTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            // The surface fills the window behind the system bars; the content stays clear of the status bar,
            // the navigation bar, a display cutout and the keyboard. A new root screen keeps this padding.
            Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                // The skeleton is the one screen of the host until the navigation shell replaces it (issue #706).
                AppRoot(compose) { SkeletonScreen() }
            }
        }
    }
}
