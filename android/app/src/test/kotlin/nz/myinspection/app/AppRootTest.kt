package nz.myinspection.app

import app.cash.sqldelight.db.SqlDriver
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.fail
import nz.myinspection.app.platform.composition.AppComposition
import nz.myinspection.app.platform.composition.CompositionResult
import nz.myinspection.core.db.MyInspectionDatabase

/** The state that the root shows for each result of the composition. */
class AppRootTest {
    @Test
    fun `a pending recovery shows the maintenance state`() {
        assertEquals(RootState.Maintenance, rootStateOf(CompositionResult.Maintenance("restore-journal")))
    }

    @Test
    fun `a ready composition shows the host with the services of that composition`() {
        val driver = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SqlDriver::class.java)) { _, m, _ -> fail("ran ${m.name}") }
        val ready = assertIs<CompositionResult.Ready>(AppComposition.compose(emptyList(),
            { MyInspectionDatabase(driver as SqlDriver) }, { null }, readable = { fail("a photo was read") }))
        assertSame(ready.services, assertIs<RootState.Host>(rootStateOf(ready)).services)
    }
}
