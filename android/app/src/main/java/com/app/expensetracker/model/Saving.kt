package com.app.expensetracker.model

import java.time.Instant

data class Saving(
    /** Null until it has been saved. */
    val id: String?,
    val amount: Double,
    /** Any moment in the month the money was saved. */
    val month: Instant,
    /** Saved on this phone but not confirmed by the server yet. */
    val isPending: Boolean = false,
)
