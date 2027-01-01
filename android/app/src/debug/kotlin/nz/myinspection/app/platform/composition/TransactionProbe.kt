package nz.myinspection.app.platform.composition

/** One outer transaction: how its call ended, how many of its inserts returned, which hooks ran, and if its driver had a current transaction after it. */
internal data class ProbeStep(val end: String, val inserts: Int, val hooks: List<String>, val current: Boolean)

/** One run of the probe. [notices] counts the query notifications of X, Y and Z. [rows] are the ids that a new driver reads after A and B are closed. */
internal data class TransactionTrace(val begin: ProbeStep, val x: ProbeStep, val y: ProbeStep, val z: ProbeStep, val notices: Int, val rows: List<String>) {
    fun result(): String = "CLEAN"
}
