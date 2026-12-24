package nz.myinspection.app.feature.property

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertyCreation
import nz.myinspection.core.application.PropertyKind

/** The answers, the inline errors and the save of the Add property form. */
class PropertyFormTest {
    private val complete = PropertyForm("1 Rimu Road", PropertyKind.RENTAL, isBoardingHouse = false)

    private fun PropertyForm.errors() = listOf(addressError, kindError, boardingHouseError)

    private class Store(val answer: () -> PropertyCreation) : Properties {
        val calls = mutableListOf<List<Any>>()
        override fun create(address: String, kind: PropertyKind, boardingHouse: Boolean): PropertyCreation {
            calls += listOf(address, kind, boardingHouse)
            return answer()
        }
        override fun all() = error("the form reads no list")
    }

    @Test
    fun `a missing answer shows its own error only after a save attempt`() {
        assertEquals(listOf(null, null, null), PropertyForm().errors())
        val shown = complete.copy(areErrorsShown = true)
        assertEquals(listOf(null, null, null), shown.errors())
        assertEquals(listOf("Enter the address of the property.", null, null), shown.copy(address = " ").errors())
        assertEquals(listOf(null, "Choose who lives in the property.", null), shown.copy(kind = null).errors())
        assertEquals(listOf(null, null, "Choose whether the property is a boarding house."), shown.copy(isBoardingHouse = null).errors())
    }

    @Test
    fun `a form is complete with an address and both choices`() {
        assertTrue(complete.isComplete)
        assertFalse(complete.copy(address = "\n").isComplete)
        assertFalse(complete.copy(kind = null).isComplete)
        assertFalse(complete.copy(isBoardingHouse = null).isComplete)
    }

    @Test
    fun `the first missing answer follows the order of the form`() {
        val forms = listOf(PropertyForm("\u200B -"), PropertyForm("\uD840\uDC0B"), PropertyForm("1", PropertyKind.RENTAL), complete)
        assertEquals(listOf(0, 1, 2, null), forms.map { it.firstMissing })
        val invisible = complete.copy(address = "\u200B -", areErrorsShown = true)
        assertEquals(false to "Enter the address of the property.", invisible.isComplete to invisible.addressError)
    }

    @Test
    fun `a save passes its own three answers once and reports whether the property was stored`() {
        val store = Store { PropertyCreation.Created("0190-a") }
        assertTrue(complete.saveTo(store))
        assertTrue(PropertyForm("2 Kauri Street", PropertyKind.OWNER_OCCUPIED, isBoardingHouse = true).saveTo(store))
        assertFalse(PropertyForm("3 Totara Lane").saveTo(store))
        assertEquals(listOf(listOf<Any>("1 Rimu Road", PropertyKind.RENTAL, false),
            listOf<Any>("2 Kauri Street", PropertyKind.OWNER_OCCUPIED, true)), store.calls)
        assertFalse(complete.saveTo(Store { PropertyCreation.Unavailable }))
        assertFalse(complete.saveTo(Store { PropertyCreation.BlankAddress }))
        assertFalse(complete.saveTo(Store { throw IllegalStateException("disk full") }))
    }

    @Test
    fun `a recreated screen gets the same answers back`() {
        val form = complete.copy(areErrorsShown = true)
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(form) }.toByteArray()
        assertEquals<Any?>(form, ObjectInputStream(ByteArrayInputStream(bytes)).readObject())
    }
}
