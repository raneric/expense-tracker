package com.app.expensetracker.ui.common

import androidx.annotation.StringRes
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure

@get:StringRes
val DataFailure.text: Int
    get() = when (this) {
        DataFailure.PermissionDenied -> R.string.error_permission_denied
        DataFailure.SessionExpired -> R.string.error_session_expired
        DataFailure.Network -> R.string.error_network
        DataFailure.Timeout -> R.string.error_timeout
        DataFailure.NotFound -> R.string.error_not_found
        DataFailure.Unknown -> R.string.error_unknown
    }
