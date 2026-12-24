package nz.myinspection.app.verification

import androidx.compose.runtime.*
import java.time.Duration
import nz.myinspection.app.feature.schedule.*
import nz.myinspection.core.schedule.InspectionScheduleType
import nz.myinspection.core.schedule.ScheduleAdvice

/**
 * Runs a real [SchedulePresenter] at API 35 on made-up rows. Each fake port only reports: none registers work, posts a
 * notification, opens settings or writes a file. Each action calls the presenter and then publishes its state.
 */
internal class ScheduleFixture(
    private val rows: List<ScheduleOccurrence>,
    private val report: (String) -> Unit,
    private val publish: (ScheduleUiState) -> Unit,
    private val permitted: Boolean = true,
    private val failures: Int = 0,
    private val failure: ReminderRegistrationCause = ReminderRegistrationCause.ENQUEUE_SUBMIT_TRANSIENT,
    private val reminder: PendingReminder? = null,
) {
    private var attempts = 0
    private val presenter = SchedulePresenter(
        sdkInt = 35,
        permissions = object : ReminderPermissionPort { override fun isPostNotificationsGranted() = permitted },
        registrations = object : ScheduleRegistrationPort {
            override fun register(reminder: PendingReminder, waiter: (ReminderRegistrationCause) -> Unit) {
                val failed = ++attempts <= failures
                report("Registration $attempts ${if (failed) "failed" else "admitted"}")
                waiter(if (failed) failure else ReminderRegistrationCause.CALLBACK_CONFIRMED_ADMISSION)
            }
        },
        routes = object : ScheduleRoutePort { override fun navigate(route: ScheduleRoute) = report("Route ${route.propertyId} ${route.inspectionType}") },
        settings = object : ScheduleSettingsPort { override fun openNotificationSettings() = report("Notification settings") },
    )

    fun start() = act {
        presenter.dispatch(ScheduleEvent.OccurrencesLoaded(rows))
        presenter.onResume()
        reminder?.let(presenter::onReminderAction)
    }

    /** The fixture has no destination, so it settles each route at once and the next tap routes again. */
    fun event(event: ScheduleEvent) = act {
        presenter.dispatch(event)
        if (presenter.state.navigating) presenter.dispatch(ScheduleEvent.RouteSettled)
    }

    fun retry() = act { presenter.onRetry() }

    fun openSettings() = act { presenter.onOpenSettings() }

    private fun act(call: () -> Unit) {
        call()
        publish(presenter.state)
    }
}

private val dueAt = FixtureClock.now.plus(Duration.ofDays(5))

private val sampleRows = listOf(
    ScheduleOccurrence("sample-a", "1 Sample Lane", InspectionScheduleType.ROUTINE, ScheduleAdvice.Due(dueAt, FixtureClock.now.minus(Duration.ofDays(86)))),
    ScheduleOccurrence("sample-b", "2 Example Road", InspectionScheduleType.ANNUAL, ScheduleAdvice.FirstInspection),
    ScheduleOccurrence("sample-c", "3 Test Street", InspectionScheduleType.INGOING, ScheduleAdvice.NoRecurrence),
)

/** Each Schedule scenario by name, in index order, as a fixture factory over its report and publish callbacks. */
internal val scheduleFixtures: Map<String, ((String) -> Unit, (ScheduleUiState) -> Unit) -> ScheduleFixture> = linkedMapOf(
    "Schedule list" to { report, publish -> ScheduleFixture(sampleRows, report, publish) },
    "Schedule empty" to { report, publish -> ScheduleFixture(emptyList(), report, publish) },
    "Schedule permission" to { report, publish -> ScheduleFixture(sampleRows, report, publish, permitted = false) },
    "Schedule retry" to { report, publish ->
        ScheduleFixture(sampleRows, report, publish, failures = 2, reminder = PendingReminder(ScheduleRoute("sample-a", InspectionScheduleType.ROUTINE), dueAt))
    },
    "Schedule no retry" to { report, publish ->
        ScheduleFixture(sampleRows, report, publish, failures = 1, failure = ReminderRegistrationCause.ENQUEUE_SUBMIT_FATAL, reminder = PendingReminder(ScheduleRoute("sample-a", InspectionScheduleType.ROUTINE), dueAt))
    },
)

internal val scheduleScenarios = scheduleFixtures.map { (name, make) ->
    UiVerificationScenario(name) { report -> ScheduleScenario(report) { publish -> make(report, publish) } }
}

/** Keeps the published state as Compose state and starts the fixture after the first composition. */
@Composable
private fun ScheduleScenario(report: (String) -> Unit, make: ((ScheduleUiState) -> Unit) -> ScheduleFixture) {
    var state by remember { mutableStateOf(ScheduleReducer.initial()) }
    val fixture = remember { make { state = it } }
    LaunchedEffect(fixture) { fixture.start() }
    ScheduleScreen(state, FixtureClock.now, FixtureClock.zone, fixture::event, fixture::retry, fixture::openSettings) { report("Add a property") }
}
