package com.app.expensetracker.di

import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.FirebaseAuthRepository
import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.gas.FirestoreGasRepository
import com.app.expensetracker.data.gas.GasRepository
import com.app.expensetracker.data.grocery.FirestoreGroceryRepository
import com.app.expensetracker.data.grocery.GroceryRepository
import com.app.expensetracker.data.grocery.LabelNames
import com.app.expensetracker.data.grocery.SavedLabelNames
import com.app.expensetracker.data.profile.FirestoreProfileRepository
import com.app.expensetracker.data.profile.ProfileRepository
import com.app.expensetracker.data.savings.FirestoreSavingRepository
import com.app.expensetracker.data.savings.SavingRepository
import com.app.expensetracker.data.withdrawals.FirestoreWithdrawalRepository
import com.app.expensetracker.data.withdrawals.WithdrawalRepository
import com.app.expensetracker.reminder.DailyGasReminders
import com.app.expensetracker.reminder.GasReminders
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun authRepository(impl: FirebaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun withdrawalRepository(impl: FirestoreWithdrawalRepository): WithdrawalRepository

    @Binds
    @Singleton
    abstract fun savingRepository(impl: FirestoreSavingRepository): SavingRepository

    @Binds
    @Singleton
    abstract fun profileRepository(impl: FirestoreProfileRepository): ProfileRepository

    @Binds
    @Singleton
    abstract fun gasRepository(impl: FirestoreGasRepository): GasRepository

    @Binds
    @Singleton
    abstract fun groceryRepository(impl: FirestoreGroceryRepository): GroceryRepository

    @Binds
    abstract fun labelNames(impl: SavedLabelNames): LabelNames

    @Binds
    abstract fun gasReminders(impl: DailyGasReminders): GasReminders

    companion object {
        @Provides
        fun firebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

        // Firestore keeps an offline copy on Android by default.
        @Provides
        fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

        @Provides
        fun collections(): Collections = Collections()

        @Provides
        fun clock(): Clock = Clock.systemDefaultZone()
    }
}
