package com.app.expensetracker.ui.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.app.expensetracker.R
import kotlinx.serialization.Serializable

/** The screens behind the bottom navigation bar, in display order. */
@Serializable
enum class Tab(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int = label,
) : NavKey {
    Dashboard(R.string.tab_dashboard, R.drawable.ic_dashboard),
    Withdrawals(R.string.tab_withdrawals, R.drawable.ic_withdrawals),
    Grocery(R.string.tab_grocery, R.drawable.ic_cart, title = R.string.grocery_title),
    Gas(R.string.tab_gas, R.drawable.ic_gas),
    Profile(R.string.tab_profile, R.drawable.ic_profile),
}
