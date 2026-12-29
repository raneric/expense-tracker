package com.app.expensetracker.data.firestore

import com.app.expensetracker.BuildConfig

/**
 * Firestore collection names, shared with the website (`src/config/firebase.ts`).
 * Test builds use the `_dev` copies and never touch live data.
 */
class Collections(suffix: String = BuildConfig.COLLECTION_SUFFIX) {
    val withdrawals = "withdrawals$suffix"
    val saving = "saving$suffix"
    val gasEvents = "gas_events$suffix"
    val users = "users$suffix"
    val groceryItems = "grocery_items$suffix"
}
