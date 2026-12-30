package com.app.expensetracker.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.app.expensetracker.data.DataException
import com.app.expensetracker.di.BackgroundDependencies
import com.app.expensetracker.model.gasStatus
import com.app.expensetracker.model.reminderDue
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** The daily check. It uses the server's data, or the offline copy without a connection. */
class GasReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = BackgroundDependencies.of(applicationContext)
        val reminders = app.gasReminders()
        val clock = app.clock()
        try {
            val user = app.authRepository().currentUser.first()
            if (user != null) {
                val bottles = app.gasRepository().latestBottles(user.id)
                val status = gasStatus(bottles, clock.instant(), clock.zone)
                val today = LocalDate.now(clock)
                val due = status.reminderDue(today, reminders.lastSent)
                if (due != null && showGasReminder(applicationContext, checkNotNull(status.runsOutOn), today)) {
                    reminders.lastSent = due
                }
            }
        } catch (_: DataException) {
            // Tomorrow's check tries again, and a reminder isn't a matter of hours.
        }
        if (reminders.isOn.value) reminders.scheduleNext()
        return Result.success()
    }
}
