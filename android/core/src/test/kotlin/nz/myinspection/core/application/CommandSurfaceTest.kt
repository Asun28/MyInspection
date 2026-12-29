package nz.myinspection.core.application

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.SqlDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.CompletenessResult
import nz.myinspection.core.finalize.FinalizeOutcome
import nz.myinspection.core.history.EarlierPane
import nz.myinspection.core.history.PhotoReadable
import nz.myinspection.core.report.exporting.VerifiedReportArtifact
import java.io.File
import java.lang.reflect.GenericArrayType
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The public JVM surface of the assembly and its commands names no database, driver, transacter, query, file or path. */
class CommandSurfaceTest {
    class PlantedPublic { val database: MyInspectionDatabase? = null }
    class PlantedInternal { internal val database: MyInspectionDatabase? = null }

    private val banned = listOf(MyInspectionDatabase::class.java, SqlDriver::class.java, Transacter::class.java,
        Query::class.java, File::class.java, Path::class.java)

    /** The one exemption: parameter openDatabase (index 1) of this method; a changed signature fails the lookup. */
    private val assemble = ApplicationAssembly.Companion::class.java.getMethod("assemble", List::class.java,
        Function0::class.java, ClockMs::class.java, Uuid7Generator::class.java)

    /** The JVM facades of the top-level extensions roomSaver(), finalizer(), drafts(), history(), photoRun(), properties(), discardedDraftPhotos(), captureReads() and backupStatus(); a moved facade fails the lookup. */
    private val roomSaveKt = Class.forName("nz.myinspection.core.application.RoomSaveKt")
        .also { it.getMethod("roomSaver", ApplicationAssembly::class.java) }
    private val inspectionFinalizeKt = Class.forName("nz.myinspection.core.application.InspectionFinalizeKt")
        .also { it.getMethod("finalizer", ApplicationAssembly::class.java) }
    private val draftsKt = Class.forName("nz.myinspection.core.application.DraftsKt")
        .also { it.getMethod("drafts", ApplicationAssembly::class.java) }
    private val historyKt = Class.forName("nz.myinspection.core.application.HistoryKt")
        .also { it.getMethod("history", ApplicationAssembly::class.java, PhotoReadable::class.java) }
    private val photoRunKt = Class.forName("nz.myinspection.core.application.PhotoRunKt")
        .also { it.getMethod("photoRun", ApplicationAssembly::class.java) }
    private val propertiesKt = Class.forName("nz.myinspection.core.application.PropertiesKt")
        .also { it.getMethod("properties", ApplicationAssembly::class.java) }
    private val discardedDraftPhotosKt = Class.forName("nz.myinspection.core.application.DiscardedDraftPhotosKt")
        .also { it.getMethod("discardedDraftPhotos", ApplicationAssembly::class.java) }
    private val captureReadsKt = Class.forName("nz.myinspection.core.application.CaptureReadsKt")
        .also { it.getMethod("captureReads", ApplicationAssembly::class.java) }
    private val backupStatusKt = Class.forName("nz.myinspection.core.application.BackupStatusKt")
        .also { it.getMethod("backupStatus", ApplicationAssembly::class.java) }

    private val roots = listOf(ApplicationAssembly::class.java, AssemblyResult::class.java, RoomSaver::class.java,
        RoomSave::class.java, ItemAnswer::class.java, SaveOutcome::class.java, SaveRejection::class.java,
        InspectionFinalizer::class.java, FinalizeCommandOutcome::class.java, FinalizeOutcome::class.java,
        roomSaveKt, inspectionFinalizeKt, draftsKt, historyKt, photoRunKt, propertiesKt, discardedDraftPhotosKt, captureReadsKt, backupStatusKt,
        ReportExports::class.java, BackupStatus::class.java)

    /** Every class that [type] names: raw types, generic arguments, wildcard bounds and array components. */
    private fun classesOf(type: Type): List<Class<*>> = when (type) {
        is Class<*> -> if (type.isArray) classesOf(type.componentType) else listOf(type)
        is ParameterizedType -> classesOf(type.rawType) + type.actualTypeArguments.flatMap(::classesOf)
        is WildcardType -> (type.upperBounds + type.lowerBounds).flatMap(::classesOf)
        is GenericArrayType -> classesOf(type.genericComponentType)
        else -> emptyList() // A TypeVariable adds nothing, so the bound of Enum<E> does not loop.
    }

    /** Walks [start], public nested classes and each nz.myinspection class a checked type names. */
    private fun walk(start: List<Class<*>>): Pair<Set<Class<*>>, List<String>> {
        val walked = mutableSetOf<Class<*>>()
        val queue = ArrayDeque(start)
        val findings = mutableListOf<String>()
        fun check(owner: Class<*>, member: String, type: Type) = classesOf(type).forEach { named ->
            if (banned.any { it.isAssignableFrom(named) }) findings += "${owner.name}.$member: ${type.typeName}"
            else if (named.name.startsWith("nz.myinspection.")) queue += named
        }
        while (queue.isNotEmpty()) {
            val cls = queue.removeFirst()
            if (!walked.add(cls)) continue
            queue += cls.classes
            // Constructors keep the class name, which holds a $ for a nested class, so only the synthetic skip applies.
            cls.constructors.filter { !it.isSynthetic }.forEach { c -> c.genericParameterTypes.forEach { check(cls, "<init>", it) } }
            // A $ in a method or field name marks a Kotlin internal member, which :app cannot call.
            cls.methods.filter { !it.isSynthetic && '$' !in it.name }.forEach { m ->
                m.genericParameterTypes.forEachIndexed { i, t -> if (m != assemble || i != 1) check(cls, m.name, t) }
                check(cls, m.name, m.genericReturnType)
            }
            cls.fields.filter { !it.isSynthetic && '$' !in it.name }.forEach { check(cls, it.name, it.genericType) }
        }
        return walked to findings
    }

    @Test
    fun `the assembly and command surface names no database, driver, transacter, query, file or path`() {
        val (walked, findings) = walk(roots)
        assertEquals(emptyList(), findings)
        val reached = listOf(ApplicationAssembly.Companion::class.java, SaveRejection.Draft::class.java,
            SaveRejection.InvalidAnswer::class.java, DraftRejection::class.java,
            FinalizeOutcome.RejectedIncomplete::class.java, CompletenessResult::class.java, roomSaveKt, inspectionFinalizeKt,
            Drafts::class.java, DraftStart.Started::class.java, History::class.java, EarlierPane::class.java,
            PhotoRun::class.java, PhotoWrite.Done::class.java, Properties::class.java, PropertyCreation.Created::class.java,
            PropertySummary::class.java, DiscardedDraftPhotos::class.java, CaptureReads::class.java, CaptureItem::class.java,
            VerifiedReportArtifact::class.java)
        assertTrue(walked.containsAll(reached), "walk stopped early: missing ${reached - walked}")
    }

    @Test
    fun `the walk reports a public database property and skips an internal one`() {
        assertEquals(listOf("${PlantedPublic::class.java.name}.getDatabase: ${MyInspectionDatabase::class.java.name}"),
            walk(listOf(PlantedPublic::class.java)).second)
        assertEquals(emptyList(), walk(listOf(PlantedInternal::class.java)).second)
    }
}
