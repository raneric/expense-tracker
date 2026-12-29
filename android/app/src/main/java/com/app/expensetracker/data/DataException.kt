package com.app.expensetracker.data

/** The Firestore problems the app explains to the user in plain language. */
enum class DataFailure { PermissionDenied, SessionExpired, Network, Timeout, NotFound, Unknown }

class DataException(val failure: DataFailure, cause: Throwable? = null) :
    Exception(failure.name, cause)
