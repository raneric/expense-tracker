package com.app.expensetracker.ui.main

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.app.expensetracker.MainActivity
import com.app.expensetracker.R

/** A screen that a shortcut or a notification opens directly. */
enum class Destination {
    AddWithdrawal,
    Gas;

    private val action = "com.app.expensetracker.OPEN_$name"

    companion object {
        fun of(intent: Intent): Destination? {
            // Opened again from the recent apps: the shortcut has been followed already.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            return entries.find { it.action == intent.action }
        }
    }

    internal fun intent(context: Context) = context.openAppIntent().setAction(action)
}

/** Opens the app where it was left. */
fun Context.openAppIntent(): Intent = Intent(this, MainActivity::class.java)
    .setAction(Intent.ACTION_MAIN)
    .addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
    )

fun Context.openAppIntent(destination: Destination): Intent = destination.intent(this)

/** Shown by a long press on the app's icon. Set here because the test build has another app ID. */
fun Context.setAppShortcuts() {
    val label = getString(R.string.withdrawal_add)
    ShortcutManagerCompat.setDynamicShortcuts(
        this,
        listOf(
            ShortcutInfoCompat.Builder(this, "add_withdrawal")
                .setShortLabel(label)
                .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_add))
                .setIntent(openAppIntent(Destination.AddWithdrawal))
                .build(),
        ),
    )
}
