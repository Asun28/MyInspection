package nz.myinspection.app.feature.property

/** What Cancel and system Back do on the Add property page (context/DESIGN.md, Toolbar commands, rule 2). */
enum class PropertyExit { STAY, ASK, CLOSE }

/** A running save and a stored property keep the page. Otherwise a form with an answer asks before it is discarded. */
fun PropertySave.exitOf(form: PropertyForm): PropertyExit = when {
    isLocked -> PropertyExit.STAY
    form.copy(areErrorsShown = false) != PropertyForm() -> PropertyExit.ASK
    else -> PropertyExit.CLOSE
}
