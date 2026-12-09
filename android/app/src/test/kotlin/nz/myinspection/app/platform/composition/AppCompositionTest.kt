package nz.myinspection.app.platform.composition

import android.content.Context
import android.content.res.AssetManager
import app.cash.sqldelight.db.SqlDriver
import java.io.File
import java.nio.file.Path
import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.db.MyInspectionDatabase

class AppCompositionTest {
    @Test
    fun `a pending recovery task yields Maintenance without opening the database`() {
        val pending = object : StartupRecoveryTask {
            override val name = "restore-journal"
            override fun run() = RecoveryStatus.PENDING
        }
        val result = AppComposition.compose(listOf(pending), { fail("the database opened during maintenance") },
            TemplateAssetSource { fail("an asset opened during maintenance") })
        assertEquals(CompositionResult.Maintenance("restore-journal"), result)
    }

    @Test
    fun `AppServices and the composition result expose no database, driver, context, asset manager, file or path`() {
        val banned = listOf(MyInspectionDatabase::class.java, SqlDriver::class.java, Context::class.java,
            AssetManager::class.java, File::class.java, Path::class.java)
        val seen = mutableSetOf<Class<*>>()
        for (cls in listOf(AppServices::class.java, CompositionResult::class.java,
            CompositionResult.Ready::class.java, CompositionResult.Maintenance::class.java)) {
            cls.methods.forEach { seen += it.returnType; seen += it.parameterTypes }
            cls.constructors.forEach { seen += it.parameterTypes }
            cls.fields.forEach { seen += it.type }
        }
        val services = listOf(RoomSaver::class.java, InspectionFinalizer::class.java, TemplateCatalog::class.java)
        assertTrue(seen.containsAll(services + AppServices::class.java), "the walk missed the services: $seen")
        assertEquals(emptyList(), seen.filter { type -> banned.any { it.isAssignableFrom(type) } })
    }
}
