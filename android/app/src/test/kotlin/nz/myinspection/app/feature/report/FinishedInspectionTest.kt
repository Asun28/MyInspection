package nz.myinspection.app.feature.report

import java.lang.reflect.Proxy
import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.history.PastInspection

class FinishedInspectionTest {
    /** A port of core that answers one call by its name. */
    private inline fun <reified T> port(name: String, crossinline answer: (List<Any?>) -> Any?): T =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(T::class.java)) { _, method, args -> check(method.name == name); answer(args.orEmpty().toList()) } as T

    @Test
    fun `the page finds its inspection in the property that has it, and a failed read finds none`() {
        val properties = port<Properties>("all") { listOf("p" to "1 Rimu Road", "q" to "2 Kauri Street").map { (id, address) -> PropertySummary(id, address, PropertyKind.RENTAL, false) } }
        val history = port<History>("pastInspections") { (property) -> listOf(PastInspection("$property-old", "ANNUAL", 1, 2), PastInspection("$property-new", "ROUTINE", 3, 4)) }
        assertEquals(FinishedInspection("Routine inspection", "2 Kauri Street", 3), readFinished(properties, history, "q-new"))
        for (id in listOf("r-new", null)) assertNull(readFinished(properties, history, id))
        assertNull(readFinished(properties, port("pastInspections") { error("disk") }, "q-new"))
    }
}
