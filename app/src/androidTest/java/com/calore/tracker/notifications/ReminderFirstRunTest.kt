package com.calore.tracker.notifications

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.calore.tracker.domain.Freshness
import com.calore.tracker.domain.ReminderSchedule
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/**
 * The first run of each repeating job is at its own time (M1.7, M4.9, M10.4): the next Monday 07:00,
 * the next 07:30, the next 19:00, and the research report on the next Monday 06:00. A flex window on
 * a periodic job made WorkManager add (period − flex) to the first run, so the first reminder came a
 * day (or a week) late.
 */
@RunWith(AndroidJUnit4::class)
class ReminderFirstRunTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val workManager = WorkManager.getInstance(context)
    private val clock = Clock.systemDefaultZone()
    private val reminders = WorkManagerReminders(context, clock)

    @After
    fun tearDown() {
        cancel(WorkManagerReminders.FRESHNESS_WORK)
        cancel(WorkManagerReminders.THAW_WORK)
        cancel(ResearchWork.WEEKLY)
    }

    @Test
    fun morningAndEveningRemindersFirstRunAtTheirTime() {
        cancel(WorkManagerReminders.FRESHNESS_WORK)
        cancel(WorkManagerReminders.THAW_WORK)
        val now = ZonedDateTime.now(clock)

        reminders.setFreshnessJobs(morning = true, evening = true)

        assertFirstRun(WorkManagerReminders.FRESHNESS_WORK, now, Freshness.until(Freshness.MORNING_REMINDER_TIME, now))
        assertFirstRun(WorkManagerReminders.THAW_WORK, now, Freshness.until(Freshness.THAW_REMINDER_TIME, now))
    }

    @Test
    fun weeklyCheckinFirstRunsOnTheNextMonday() {
        cancel(WorkManagerReminders.CHECKIN_WORK)
        val now = ZonedDateTime.now(clock)

        reminders.scheduleWeeklyCheckin()

        assertFirstRun(WorkManagerReminders.CHECKIN_WORK, now, ReminderSchedule.untilNextCheckin(now))
    }

    @Test
    fun weeklyResearchReportFirstRunsOnTheNextMonday() {
        cancel(ResearchWork.WEEKLY)
        val now = ZonedDateTime.now(clock)
        var monday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).with(LocalTime.of(6, 0))
        if (!monday.isAfter(now)) monday = monday.plusWeeks(1)

        ResearchWork.scheduleWeekly(context, clock)

        assertFirstRun(ResearchWork.WEEKLY, now, Duration.between(now, monday))
    }

    private fun cancel(name: String) {
        workManager.cancelUniqueWork(name).result.get()
    }

    private fun assertFirstRun(name: String, now: ZonedDateTime, until: Duration) {
        val info = workManager.getWorkInfosForUniqueWork(name).get().single { it.state == WorkInfo.State.ENQUEUED }
        val expected = now.toInstant().plus(until).toEpochMilli()
        val late = Duration.ofMillis(info.nextScheduleTimeMillis - expected)
        assertTrue("$name: the first run is ${late.toMinutes()} minutes after its time", late.abs() <= Duration.ofMinutes(1))
    }
}
