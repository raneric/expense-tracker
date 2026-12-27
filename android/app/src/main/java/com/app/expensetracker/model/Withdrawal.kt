package com.app.expensetracker.model

import java.time.Instant

data class Withdrawal(
    /** Null until it has been saved. */
    val id: String?,
    val reasons: List<String>,
    val date: Instant,
    val amount: Double,
    val location: String,
    val isForecast: Boolean,
    val comments: String,
    val details: List<WithdrawalDetail>,
    /** Saved on this phone but not confirmed by the server yet. */
    val isPending: Boolean = false,
)

data class WithdrawalDetail(val reason: String, val price: Double)
