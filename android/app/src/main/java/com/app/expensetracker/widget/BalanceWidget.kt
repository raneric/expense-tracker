package com.app.expensetracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.WorkManager
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.HIDDEN_AMOUNT
import com.app.expensetracker.ui.main.openAppIntent

/**
 * The balance on the home screen. It's hidden, and never even loaded, until the
 * user unlocks it with [BalanceUnlockActivity]. [BalanceRevealWorker] then shows
 * it for 30 seconds.
 */
class BalanceWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        manager.updateAppWidget(ids, hiddenBalance(context))

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_HIDE) {
            WorkManager.getInstance(context).cancelUniqueWork(BalanceRevealWorker.WORK)
            showOnWidgets(context, hiddenBalance(context))
        } else {
            super.onReceive(context, intent)
        }
    }

    internal companion object {
        const val ACTION_HIDE = "com.app.expensetracker.HIDE_BALANCE"
    }
}

internal fun showOnWidgets(context: Context, views: RemoteViews) {
    val manager = AppWidgetManager.getInstance(context)
    val ids = manager.getAppWidgetIds(ComponentName(context, BalanceWidget::class.java))
    manager.updateAppWidget(ids, views)
}

internal fun hiddenBalance(context: Context): RemoteViews = balanceViews(
    context,
    text = HIDDEN_AMOUNT,
    icon = R.drawable.ic_visibility,
    iconLabel = R.string.unlock_show,
    onIconClick = PendingIntent.getActivity(
        context,
        0,
        Intent(context, BalanceUnlockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE,
    ),
)

internal fun shownBalance(context: Context, text: String): RemoteViews = balanceViews(
    context,
    text = text,
    icon = R.drawable.ic_visibility_off,
    iconLabel = R.string.unlock_hide,
    onIconClick = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, BalanceWidget::class.java).setAction(BalanceWidget.ACTION_HIDE),
        PendingIntent.FLAG_IMMUTABLE,
    ),
)

private fun balanceViews(
    context: Context,
    text: String,
    icon: Int,
    iconLabel: Int,
    onIconClick: PendingIntent,
) = RemoteViews(context.packageName, R.layout.widget_balance).apply {
    setTextViewText(R.id.balance, text)
    setImageViewResource(R.id.toggle, icon)
    setContentDescription(R.id.toggle, context.getString(iconLabel))
    setOnClickPendingIntent(R.id.toggle, onIconClick)
    setOnClickPendingIntent(
        android.R.id.background,
        PendingIntent.getActivity(context, 0, context.openAppIntent(), PendingIntent.FLAG_IMMUTABLE),
    )
}
