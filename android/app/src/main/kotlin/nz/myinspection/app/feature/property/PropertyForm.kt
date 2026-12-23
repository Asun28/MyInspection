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
    val isComplete: Boolean get() = address.isNotBlank() && kind != null && isBoardingHouse != null
    val addressError: String? get() = error("Enter the address of the property.", address.isBlank())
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
