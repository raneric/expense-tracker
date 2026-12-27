package com.app.expensetracker.di

import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.FirebaseAuthRepository
import com.google.firebase.auth.FirebaseAuth
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun authRepository(impl: FirebaseAuthRepository): AuthRepository

    companion object {
        @Provides
        fun firebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()
    }
}
