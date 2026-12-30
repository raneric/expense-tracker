package com.app.expensetracker.reminder

import android.content.Context
import androidx.core.content.edit
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.app.expensetracker.model.SentReminder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether this phone reminds the user before the gas runs out. */
interface GasReminders {
    val isOn: StateFlow<Boolean>

    fun setOn(on: Boolean)
}

/** Checks the forecast every morning with WorkManager, which goes on after a restart of the phone. */
@Singleton
class DailyGasReminders @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) : GasReminders {
    private val saved = context.getSharedPreferences("gas_reminders", Context.MODE_PRIVATE)

    private val _isOn = MutableStateFlow(saved.getBoolean(IS_ON, false))
    override val isOn: StateFlow<Boolean> = _isOn.asStateFlow()

    /** So that each reminder is shown once per bottle. */
    var lastSent: SentReminder?
        get() = saved.getString(BOTTLE, null)?.let { SentReminder(it, saved.getInt(DAYS_BEFORE, 0)) }
        set(value) = saved.edit {
            putString(BOTTLE, value?.bottleId)
            putInt(DAYS_BEFORE, value?.daysBefore ?: 0)
        }

    override fun setOn(on: Boolean) {
        saved.edit { putBoolean(IS_ON, on) }
        _isOn.value = on
        if (on) scheduleNext() else WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    /**
     * Also called after each check: a plain 24-hour repeat would slip a little
     * later every day, and end up at night.
     */
    fun scheduleNext() {
        val next = nextCheck(ZonedDateTime.now(clock))
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<GasReminderWorker>(Duration.ofDays(1))
                .setNextScheduleTimeOverride(next.toEpochMilli())
                .build(),
        )
    }

    companion object {
        const val WORK = "gas_reminder"
        private const val IS_ON = "is_on"
        private const val BOTTLE = "sent_bottle"
        private const val DAYS_BEFORE = "sent_days_before"
    }
}

private val CHECK_AT = LocalTime.of(9, 0)

internal fun nextCheck(now: ZonedDateTime): Instant {
    val today = now.with(CHECK_AT)
    return (if (today > now) today else today.plusDays(1)).toInstant()
}
