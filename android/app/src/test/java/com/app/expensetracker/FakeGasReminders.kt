package com.app.expensetracker

import com.app.expensetracker.reminder.GasReminders
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGasReminders : GasReminders {
    override val isOn = MutableStateFlow(false)

    override fun setOn(on: Boolean) {
        isOn.value = on
    }
}
