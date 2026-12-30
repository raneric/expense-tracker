package com.app.expensetracker.di

import android.content.Context
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.gas.GasRepository
import com.app.expensetracker.data.profile.ProfileRepository
import com.app.expensetracker.data.savings.SavingRepository
import com.app.expensetracker.data.withdrawals.WithdrawalRepository
import com.app.expensetracker.reminder.DailyGasReminders
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Clock

/** For the workers, which WorkManager creates and Hilt can't inject by itself. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackgroundDependencies {
    fun authRepository(): AuthRepository
    fun gasRepository(): GasRepository
    fun withdrawalRepository(): WithdrawalRepository
    fun savingRepository(): SavingRepository
    fun profileRepository(): ProfileRepository
    fun gasReminders(): DailyGasReminders
    fun clock(): Clock

    companion object {
        fun of(context: Context): BackgroundDependencies =
            EntryPointAccessors.fromApplication(context, BackgroundDependencies::class.java)
    }
}
