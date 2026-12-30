package com.app.expensetracker.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.di.BackgroundDependencies
import com.app.expensetracker.model.Period
import com.app.expensetracker.model.dashboardMetrics
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.unlock.VISIBLE_FOR
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Shows the balance on the widget for as long as the app would, then hides it.
 * A worker, because Android may freeze the app once no screen of it is open.
 */
class BalanceRevealWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        try {
            // A second attempt means that Android stopped the first one, maybe long ago.
            if (runAttemptCount == 0) {
                withTimeoutOrNull(VISIBLE_FOR) {
                    balance(BackgroundDependencies.of(applicationContext)).collect { balance ->
                        val views = if (balance == null) {
                            hiddenBalance(applicationContext)
                        } else {
                            shownBalance(applicationContext, formatAriary(balance))
                        }
                        showOnWidgets(applicationContext, views)
                    }
                }
            }
        } catch (_: DataException) {
            // The balance is hidden again, and the app itself says what is wrong.
        } finally {
            showOnWidgets(applicationContext, hiddenBalance(applicationContext))
        }
        return Result.success()
    }

    companion object {
        const val WORK = "balance_reveal"

        fun start(context: Context) {
            showOnWidgets(context, shownBalance(context, "…"))
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<BalanceRevealWorker>().build(),
            )
        }
    }
}

/** This month's balance, as on the dashboard. Null when nobody is signed in. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun balance(app: BackgroundDependencies): Flow<Double?> =
    app.authRepository().currentUser.flatMapLatest { user -> if (user == null) flowOf(null) else balance(app, user) }

private fun balance(app: BackgroundDependencies, user: User): Flow<Double> {
    val clock = app.clock()
    return combine(
        app.withdrawalRepository().withdrawals(user.id, Period.Preset.CurrentMonth.range(clock)),
        app.savingRepository().savings(user.id),
        app.profileRepository().profile(user.id),
    ) { withdrawals, savings, profile ->
        dashboardMetrics(withdrawals, savings, profile?.salary, clock.zone).balance
    }
}
