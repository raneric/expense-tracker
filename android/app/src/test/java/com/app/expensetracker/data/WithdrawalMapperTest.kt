package com.app.expensetracker.data

import com.app.expensetracker.at
import com.app.expensetracker.data.withdrawals.toMap
import com.app.expensetracker.data.withdrawals.toTimestamp
import com.app.expensetracker.data.withdrawals.withdrawalFromMap
import com.app.expensetracker.model.WithdrawalDetail
import com.app.expensetracker.withdrawal
import org.junit.Assert.assertEquals
import org.junit.Test

class WithdrawalMapperTest {
    @Test
    fun `what is written reads back the same`() {
        val original = withdrawal(comments = "Weekly", details = listOf(WithdrawalDetail("Rice", 12_000.0)))
        assertEquals(original, withdrawalFromMap("w1", original.toMap(), isPending = false))
    }

    @Test
    fun `an update never touches the owner`() {
        assertEquals(
            setOf("reasons", "date", "amount", "location", "isForecast", "comments", "details"),
            withdrawal().toMap().keys,
        )
    }

    @Test
    fun `reads the website's whole numbers and older documents without details`() {
        val read = withdrawalFromMap(
            id = "w1",
            data = mapOf(
                "ownerId" to "uid",
                "email" to "me@example.com",
                "reasons" to listOf("Food"),
                "date" to at("2026-12-10T08:30").toTimestamp(),
                "amount" to 25_000L,
                "location" to "Market",
                "isForecast" to false,
            ),
            isPending = false,
        )
        assertEquals(withdrawal(), read)
    }
}
