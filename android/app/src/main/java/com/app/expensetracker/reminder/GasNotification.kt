package com.app.expensetracker.reminder

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.formatDay
import com.app.expensetracker.ui.main.Destination
import com.app.expensetracker.ui.main.openAppIntent
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val CHANNEL = "gas"
private const val NOTIFICATION_ID = 1

/** Returns false when the user has blocked the app's notifications. */
@SuppressLint("MissingPermission") // areNotificationsEnabled covers it.
fun showGasReminder(context: Context, runsOutOn: LocalDate, today: LocalDate): Boolean {
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return false

    manager.createNotificationChannel(
        NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.gas_reminder_channel))
            .build(),
    )
    val daysLeft = ChronoUnit.DAYS.between(today, runsOutOn).toInt()
    val title = if (daysLeft > 0) {
        context.resources.getQuantityString(R.plurals.gas_reminder_days_left, daysLeft, daysLeft)
    } else {
        context.getString(R.string.gas_reminder_any_day)
    }
    val notification = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_gas)
        .setContentTitle(title)
        .setContentText(context.getString(R.string.gas_reminder_text, formatDay(runsOutOn)))
        .setContentIntent(
            PendingIntent.getActivity(
                context,
                0,
                context.openAppIntent(Destination.Gas),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        .setAutoCancel(true)
        .build()
    // The same id: the second reminder replaces the first one.
    manager.notify(NOTIFICATION_ID, notification)
    return true
}
