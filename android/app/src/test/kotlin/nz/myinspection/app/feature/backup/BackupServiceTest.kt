package nz.myinspection.app.feature.backup

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class BackupServiceTest {
    @Test fun `the work runs once between all steps, also if Android refuses each step or the work fails`(): Unit {
        for (refusal in listOf(null, IllegalStateException("not allowed"), SecurityException("no permission"))) for (failure in listOf(null, IOException("full"))) {
            val calls = mutableListOf<String>()
            fun steps(name: String) = List(2) { n -> { calls += "$name $n"; if (refusal != null) throw refusal } }
            val result = runCatching { BackupService.between(steps("before"), steps("after")) { calls += "work"; failure?.let { throw it } } }
            assertEquals(listOf("before 0", "before 1", "work", "after 0", "after 1"), calls)
            assertSame(failure, result.exceptionOrNull())
        }
    }
}
