package com.app.expensetracker.ui

import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.FakeWithdrawalRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.at
import com.app.expensetracker.clockAt
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.model.WithdrawalDetail
import com.app.expensetracker.ui.editor.EditorViewModel
import com.app.expensetracker.withdrawal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditorViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val user = User("uid", "me@example.com")
    private val auth = FakeAuthRepository().apply { currentUser.tryEmit(user) }
    private val existing = withdrawal(
        reasons = listOf("Food", "Travel"),
        comments = "Weekly",
        details = listOf(WithdrawalDetail("Food", 20_000.0)),
    )
    private val repository = FakeWithdrawalRepository(existing)

    private fun editor(id: String? = null) =
        EditorViewModel(id, auth, repository, clockAt("2026-12-15T10:00"))

    private val saved get() = repository.saved.single()

    @Test
    fun `adds an expense dated now`() {
        val editor = editor()
        editor.addReason(" Rent ")
        editor.onAmountChange("12 500,5")
        editor.onLocationChange("Bank ")
        editor.save()

        val expected = withdrawal(
            id = null,
            reasons = listOf("Rent"),
            amount = 12_500.5,
            location = "Bank",
            date = at("2026-12-15T10:00"),
        )
        assertEquals(user to expected, saved)
        assertTrue(editor.state.value.isSaved)
    }

    @Test
    fun `saving without changes keeps everything, including the time`() {
        val editor = editor("w1")
        assertFalse(editor.state.value.hasChanges)
        editor.save()
        assertEquals(user to existing, saved)
    }

    @Test
    fun `a missing reason or a bad amount blocks saving`() {
        val editor = editor()
        editor.onAmountChange("-5")
        editor.save()

        val state = editor.state.value
        assertTrue(repository.saved.isEmpty())
        assertTrue(state.showErrors && state.reasonsMissing && state.amountInvalid)
    }

    @Test
    fun `a reason still being typed is saved too`() {
        val editor = editor()
        editor.onReasonTyped("Rent,")
        editor.onReasonTyped("Water")
        editor.onAmountChange("100")
        editor.save()
        assertEquals(listOf("Rent", "Water"), saved.second.reasons)
    }

    @Test
    fun `only a future date makes a forecast`() {
        val editor = editor()
        editor.onDateChange(LocalDate.of(2026, 12, 16))
        assertTrue(editor.state.value.form.isForecast)

        editor.onDateChange(LocalDate.of(2026, 12, 15))
        assertFalse(editor.state.value.form.isForecast)
    }

    @Test
    fun `another day is stored as its midnight`() {
        val editor = editor("w1")
        editor.onDateChange(LocalDate.of(2026, 12, 20))
        editor.save()
        assertEquals(at("2026-12-20T00:00"), saved.second.date)
        assertTrue(saved.second.isForecast)
    }

    @Test
    fun `the first detail line is filled from the reasons`() {
        val editor = editor()
        editor.addReason("Rent")
        editor.addReason("Water")
        editor.addDetail()
        assertEquals(listOf("Rent", "Water"), editor.state.value.form.details.map { it.reason })

        editor.addDetail()
        assertEquals("", editor.state.value.form.details.last().reason)

        // The empty line is dropped, and a line without a price costs 0.
        editor.onAmountChange("100")
        editor.save()
        assertEquals(
            listOf(WithdrawalDetail("Rent", 0.0), WithdrawalDetail("Water", 0.0)),
            saved.second.details,
        )
    }

    @Test
    fun `suggests reasons used before that aren't chosen yet`() {
        val editor = editor()
        assertEquals(listOf("Food", "Travel"), editor.state.value.suggestions)
        editor.onReasonTyped("tr")
        assertEquals(listOf("Travel"), editor.state.value.suggestions)
        editor.addReason("Travel")
        assertEquals(listOf("Food"), editor.state.value.suggestions)
    }

    @Test
    fun `a withdrawal deleted elsewhere can't be edited`() {
        val editor = editor("gone")
        assertEquals(DataFailure.NotFound, editor.state.value.loadFailure)
        editor.save()
        assertTrue(repository.saved.isEmpty())
    }
}
