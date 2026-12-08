package nz.myinspection.core.application

import java.io.ByteArrayInputStream
import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** readPackagedAssets on the real data/templates bytes, served through a fake TemplateAssetSource. */
class PackagedAssetReaderTest {
    /** Serves fixed bytes by name and records every name the reader requests and every stream it closes. */
    private class FakeSource(private val bytes: Map<String, ByteArray>) : TemplateAssetSource {
        val requested = mutableListOf<String>()
        val closed = mutableListOf<String>()
        override fun open(name: String): InputStream? {
            requested += name
            val data = bytes[name] ?: return null
            return object : ByteArrayInputStream(data) {
                override fun close() { closed += name }
            }
        }
    }

    private val real: Map<String, ByteArray> = listOf("routine-v1.json", "routine-v2.json", "phrases-v1.json")
        .associateWith { name -> javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() } }

    private fun read(bytes: Map<String, ByteArray>) = readPackagedAssets(FakeSource(bytes))
    private fun edited(name: String, from: String, to: String) =
        real + (name to real.getValue(name).toString(Charsets.UTF_8).replaceFirst(from, to).toByteArray())

    @Test
    fun `the real packaged bytes load as routine v1, routine v2 and the phrase library`() {
        val loaded = assertIs<PackagedAssetRead.Loaded>(read(real))
        val templates = loaded.templates.map { Triple(it.template.type, it.template.version, it.template.items.size) }
        assertEquals(listOf(Triple("ROUTINE", 1, 83), Triple("ROUTINE", 2, 92)), templates)
        assertEquals(66, loaded.phrases.library.phrases.size)
    }

    @Test
    fun `a missing, invalid or wrong-version asset is named with its problem`() {
        fun failed(name: String, problem: AssetProblem) = PackagedAssetRead.Failed(name, problem)
        val v1 = real.getValue("routine-v1.json")
        assertEquals(failed("routine-v2.json", AssetProblem.MISSING), read(real - "routine-v2.json"))
        assertEquals(failed("routine-v2.json", AssetProblem.WRONG_VERSION), read(real + ("routine-v2.json" to v1)))
        assertEquals(failed("routine-v1.json", AssetProblem.INVALID), read(real + ("routine-v1.json" to v1.copyOf(v1.size / 2))))
        assertEquals(failed("routine-v1.json", AssetProblem.INVALID), read(real + ("routine-v1.json" to byteArrayOf(-1))))
        assertEquals(
            failed("phrases-v1.json", AssetProblem.WRONG_VERSION),
            read(edited("phrases-v1.json", "\"version\": 1", "\"version\": 2")),
        )
        assertEquals(
            failed("routine-v2.json", AssetProblem.WRONG_VERSION),
            read(edited("routine-v2.json", "\"type\": \"ROUTINE\"", "\"type\": \"INGOING\"")),
        )
    }

    @Test
    fun `a successful read requests exactly the three whitelisted names`() {
        val source = FakeSource(real)
        assertIs<PackagedAssetRead.Loaded>(readPackagedAssets(source))
        assertEquals(listOf("routine-v1.json", "routine-v2.json", "phrases-v1.json"), source.requested)
        assertEquals(source.requested, PACKAGED_ASSETS.map { it.name })
        assertEquals(source.requested, source.closed)
    }
}
