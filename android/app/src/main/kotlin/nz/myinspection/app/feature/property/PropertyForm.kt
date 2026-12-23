package nz.myinspection.app.feature.property

import java.io.Serializable
import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertyCreation
import nz.myinspection.core.application.PropertyKind

/** The answers of the Add property form. Serializable, so a recreated screen keeps them. */
data class PropertyForm(
    val address: String = "",
    val kind: PropertyKind? = null,
    val isBoardingHouse: Boolean? = null,
    /** True after the first save attempt. */
    val areErrorsShown: Boolean = false,
) : Serializable {
    val isComplete: Boolean get() = firstMissing == null
    /** The first missing answer in the order of the form: 0 an address with a letter or a digit, 1 the kind, 2 the boarding house status. */
    val firstMissing: Int? get() = listOf(address.codePoints().noneMatch(Character::isLetterOrDigit), kind == null, isBoardingHouse == null).indexOf(true).takeIf { it >= 0 }
    val addressError: String? get() = error("Enter the address of the property.", firstMissing == 0)
    val kindError: String? get() = error("Choose who lives in the property.", kind == null)
    val boardingHouseError: String? get() = error("Choose whether the property is a boarding house.", isBoardingHouse == null)

    private fun error(text: String, isMissing: Boolean): String? = text.takeIf { areErrorsShown && isMissing }

    /** True only when [properties] stored this form. Blocking: call it off the main thread. */
    fun saveTo(properties: Properties): Boolean {
        if (kind == null || isBoardingHouse == null) return false
        return try {
            properties.create(address, kind, isBoardingHouse) is PropertyCreation.Created
        } catch (e: Exception) {
            false
        }
    }
}
