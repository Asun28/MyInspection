package nz.myinspection.core.report.exporting

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import nz.myinspection.core.report.ReportText
import nz.myinspection.core.template.TemplateDomains
import nz.myinspection.core.template.TemplateLoader

class ReportWordingTest {
    @Test
    fun `every room of the packaged Routine templates has an English name of its own`() {
        val keys = listOf("/routine-v1.json", "/routine-v2.json").flatMap { file ->
            checkNotNull(javaClass.getResourceAsStream(file)).use(TemplateLoader::load).template.items.map { it.room }
        }.toSet()
        val names = keys.associateWith { ReportWording.room(it, null) }
        assertTrue(keys.size >= 8, "rooms: $keys")
        names.forEach { (key, name) -> assertTrue(name.en != key, "$key prints as itself") }
        assertEquals(keys.size, names.values.map { it.en }.toSet().size)
        assertEquals(ReportText("Kitchen and dining"), names["KITCHEN-DINING"])
    }

    @Test
    fun `a numbered room carries its number, and an unknown key prints as itself`() {
        assertEquals(ReportText("Bedroom 2"), ReportWording.room("BEDROOM", 2))
        assertEquals(ReportText("GARAGE"), ReportWording.room("GARAGE", null))
    }

    @Test
    fun `the glossary defines exactly the statuses of each inspection type, in their order`() {
        for (type in listOf("ROUTINE", "INGOING", "EXIT", "ANNUAL")) {
            val glossary = ReportWording.glossary(type)
            assertEquals(TemplateDomains.allowedStatusesFor(type)!!.toList(), glossary.map { it.status })
            assertEquals(glossary.size, glossary.map { it.label }.toSet().size, "$type repeats a label")
            assertTrue(glossary.none { it.label.en == it.status }, "$type prints a stored status value")
        }
        assertEquals("Attention is needed", ReportWording.glossary("ROUTINE")[2].description.en)
        assertFailsWith<IllegalArgumentException> { ReportWording.glossary("OTHER") }
    }
}
