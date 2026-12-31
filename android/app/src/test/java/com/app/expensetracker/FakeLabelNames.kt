package com.app.expensetracker

import com.app.expensetracker.data.grocery.LabelNames
import com.app.expensetracker.model.ShelfLabel

class FakeLabelNames : LabelNames {
    val names = mutableMapOf<ShelfLabel, String>()

    override fun nameFor(label: ShelfLabel) = names[label]

    override fun remember(label: ShelfLabel, name: String) {
        names[label] = name
    }
}
