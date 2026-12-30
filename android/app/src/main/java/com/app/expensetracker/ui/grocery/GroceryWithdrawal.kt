package com.app.expensetracker.ui.grocery

import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Purchase
import com.app.expensetracker.model.Withdrawal
import com.app.expensetracker.model.WithdrawalDetail
import com.app.expensetracker.model.total
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.formatQuantity
import java.time.Instant

/** How a line total was reached: "3 × 1 500 Ar". */
fun formatPurchase(purchase: Purchase): String =
    "${formatQuantity(purchase.quantity)} × ${formatAriary(purchase.unitPrice)}"

/**
 * The withdrawal for a finished shopping trip, the same as the website's
 * (`buildGroceryWithdrawal`). Each item becomes a reason, and a detail with its
 * line total, which is what the dashboard adds up. Quantities other than 1 are
 * kept in the comments.
 */
fun groceryWithdrawal(bought: List<GroceryItem>, location: String, date: Instant) = Withdrawal(
    id = null,
    reasons = bought.map { it.name }.distinct(),
    date = date,
    amount = bought.total(),
    location = location.trim().ifEmpty { DEFAULT_LOCATION },
    isForecast = false,
    comments = bought
        .filter { it.purchase.quantity != 1.0 }
        .joinToString(" · ") { "${it.name}: ${formatPurchase(it.purchase)}" },
    details = bought.map { WithdrawalDetail(it.name, it.purchase.total) },
)

// Stored with the withdrawal, so it's the same in both apps and not translated.
private const val DEFAULT_LOCATION = "Groceries"
