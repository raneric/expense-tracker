package com.app.expensetracker.reminder

import android.app.Application
import android.app.NotificationManager
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.app.expensetracker.MADAGASCAR
import com.app.expensetracker.MainActivity
import com.app.expensetracker.at
import com.app.expensetracker.clockAt
import com.app.expensetracker.model.SentReminder
import com.app.expensetracker.ui.main.Destination
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class GasRemindersTest {
    private val context = RuntimeEnvironment.getApplication()
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))

    @Test
    fun `checks at nine every morning`() {
        fun next(now: String) = nextCheck(at(now).atZone(MADAGASCAR))
        assertEquals(at("2026-12-15T09:00"), next("2026-12-15T07:55"))
        assertEquals(at("2026-12-16T09:00"), next("2026-12-15T09:00"))
        assertEquals(at("2027-01-01T09:00"), next("2026-12-31T23:59"))
    }

    @Test
    fun `turning it on plans the daily check, and turning it off cancels it`() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        fun check() = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(DailyGasReminders.WORK).get().single()
        val reminders = DailyGasReminders(context, clockAt("2026-12-15T10:00"))
        assertFalse(reminders.isOn.value)

        reminders.setOn(true)
        assertEquals(WorkInfo.State.ENQUEUED, check().state)
        assertEquals(at("2026-12-16T09:00").toEpochMilli(), check().nextScheduleTimeMillis)

        reminders.setOn(false)
        assertEquals(WorkInfo.State.CANCELLED, check().state)
    }

    @Test
    fun `remembers the choice and the last reminder`() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val clock = clockAt("2026-12-15T10:00")
        DailyGasReminders(context, clock).apply {
            assertNull(lastSent)
            setOn(true)
            lastSent = SentReminder("b1", 14)
        }
        val reopened = DailyGasReminders(context, clock)
        assertTrue(reopened.isOn.value)
        assertEquals(SentReminder("b1", 14), reopened.lastSent)
    }

    @Test
    fun `the notification opens the gas tab, and the second one replaces the first`() {
        val runsOutOn = LocalDate.of(2027, 1, 13)
        assertTrue(showGasReminder(context, runsOutOn, today = LocalDate.of(2026, 12, 30)))
        assertTrue(showGasReminder(context, runsOutOn, today = LocalDate.of(2027, 1, 6)))

        val notification = shadowOf(notifications.allNotifications.single())
        assertEquals("About 7 days of gas left", notification.contentTitle)
        assertEquals("Forecast to run out on Wed 13 Jan 2027", notification.contentText)

        val intent = shadowOf(notifications.allNotifications.single().contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(Destination.Gas, Destination.of(intent))
    }

    @Test
    fun `nothing is shown while notifications are blocked`() {
        notifications.setNotificationsEnabled(false)
        val today = LocalDate.of(2026, 12, 30)
        assertFalse(showGasReminder(context, today.plusDays(14), today))
        assertTrue(notifications.allNotifications.isEmpty())
    }
}
