package com.app.expensetracker.model

data class Profile(
    /** Monthly salary. Null when it was never filled in. */
    val salary: Double?,
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val pictureUrl: String? = null,
    /** Changed on this phone but not confirmed by the server yet. */
    val isPending: Boolean = false,
)
