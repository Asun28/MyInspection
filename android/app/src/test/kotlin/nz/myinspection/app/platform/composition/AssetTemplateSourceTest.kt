package nz.myinspection.app.platform.composition

import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import kotlin.test.*

class AssetTemplateSourceTest {
    // TestNG shares one instance between tests, so each test records into its own list.
    private fun recording(opened: MutableList<String>) =
        AssetTemplateSource { path -> opened.add(path); ByteArrayInputStream(byteArrayOf(7)) }

    @Test
    fun `a plain name opens the same name under templates`() {
        val opened = mutableListOf<String>()
        assertEquals(7, recording(opened).open("routine-v2.json")?.read())
        assertEquals(listOf("templates/routine-v2.json"), opened)
    }

    @Test
    fun `an absent asset is null`() {
        assertNull(AssetTemplateSource { path -> throw FileNotFoundException(path) }.open("routine-v2.json"))
    }

    @Test
    fun `a name with a slash, a backslash or two dots is refused before the opener runs`() {
        val opened = mutableListOf<String>()
        for (name in listOf("x/routine-v2.json", "x\\routine-v2.json", "..routine-v2.json")) {
            assertFailsWith<IllegalArgumentException>(name) { recording(opened).open(name) }
        }
        assertEquals(emptyList(), opened)
    }
}
