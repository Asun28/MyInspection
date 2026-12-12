package nz.myinspection.app.ui.theme

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class FieldLedgerElevationContractTest {
    @Test
    fun `light theme levels are flat 0dp, raised 4dp and floating 12dp`() {
        assertEquals(
            FieldLedgerElevation(flat = 0.dp, raised = 4.dp, floating = 12.dp),
            fieldLedgerLightElevation,
        )
    }

    @Test
    fun `dark theme draws no shadow at any level`() {
        assertEquals(
            FieldLedgerElevation(flat = 0.dp, raised = 0.dp, floating = 0.dp),
            fieldLedgerDarkElevation,
        )
    }

    @Test
    fun `pressed controls scale to 0_97`() {
        assertEquals(0.97f, FIELD_LEDGER_PRESS_SCALE)
    }
}
