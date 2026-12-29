package com.app.expensetracker.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.withdrawals.WithdrawalRepository
import com.app.expensetracker.model.Withdrawal
import com.app.expensetracker.model.WithdrawalDetail
import com.app.expensetracker.ui.common.amountToInput
import com.app.expensetracker.ui.common.parseAmount
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailInput(val key: Int, val reason: String = "", val price: String = "") {
    val isBlank get() = reason.isBlank() && price.isBlank()
    val hasInvalidPrice get() = price.isNotBlank() && parseAmount(price) == null
}

/** What the user has typed. */
data class EditorForm(
    val reasons: List<String> = emptyList(),
    /** A reason being typed, not added yet. */
    val typedReason: String = "",
    val amount: String = "",
    val date: LocalDate,
    val location: String = "",
    val comments: String = "",
    val details: List<DetailInput> = emptyList(),
    val isForecast: Boolean = false,
)

data class EditorUiState(
    val isNew: Boolean,
    val form: EditorForm,
    val isLoading: Boolean = false,
    val loadFailure: DataFailure? = null,
    /** Errors only show once the user has tried to save. */
    val showErrors: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val hasChanges: Boolean = false,
    val isSaved: Boolean = false,
) {
    val reasonsMissing get() = form.reasons.isEmpty() && form.typedReason.isBlank()
    val amountInvalid get() = parseAmount(form.amount) == null
    val isValid get() = !reasonsMissing && !amountInvalid && form.details.none { it.hasInvalidPrice }
}

@HiltViewModel(assistedFactory = EditorViewModel.Factory::class)
class EditorViewModel @AssistedInject constructor(
    /** The withdrawal to edit, or null to add one. */
    @Assisted private val withdrawalId: String?,
    private val authRepository: AuthRepository,
    private val repository: WithdrawalRepository,
    private val clock: Clock,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(withdrawalId: String?): EditorViewModel
    }

    private val _state = MutableStateFlow(
        EditorUiState(
            isNew = withdrawalId == null,
            form = EditorForm(date = LocalDate.now(clock)),
            isLoading = withdrawalId != null,
        ),
    )
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private var original: Withdrawal? = null
    private var allReasons: List<String> = emptyList()
    private var nextDetailKey = 0

    init {
        if (withdrawalId != null) viewModelScope.launch { load(withdrawalId) }
        viewModelScope.launch { loadReasons() }
    }

    private suspend fun load(id: String) {
        try {
            val withdrawal = repository.withdrawal(id)
            original = withdrawal
            _state.update { it.copy(isLoading = false, form = withdrawal.toForm()).withSuggestions() }
        } catch (e: DataException) {
            _state.update { it.copy(isLoading = false, loadFailure = e.failure) }
        }
    }

    /** Failing only leaves the suggestions empty, so the form still works. */
    private suspend fun loadReasons() {
        val user = authRepository.currentUser.first() ?: return
        allReasons = try {
            repository.reasons(user.id)
        } catch (_: DataException) {
            return
        }
        _state.update { it.withSuggestions() }
    }

    fun onReasonTyped(text: String) {
        // A comma ends a reason, so several can be typed in one go.
        if (text.endsWith(",")) addReason(text.dropLast(1)) else edit { it.copy(typedReason = text) }
    }

    fun addReason(reason: String) = edit { it.addingReason(reason) }

    fun removeReason(reason: String) = edit { it.copy(reasons = it.reasons - reason) }

    fun onAmountChange(amount: String) = edit { it.copy(amount = amount) }

    /** A future date makes it a forecast, and today or earlier makes it a real expense. */
    fun onDateChange(date: LocalDate) =
        edit { it.copy(date = date, isForecast = date > LocalDate.now(clock)) }

    fun onLocationChange(location: String) = edit { it.copy(location = location) }

    fun onCommentsChange(comments: String) = edit { it.copy(comments = comments) }

    /** The first tap adds a line for each reason, like the website. After that, one empty line. */
    fun addDetail() = edit { form ->
        val reasons = form.addingReason(form.typedReason).reasons
        val added = if (form.details.isEmpty() && reasons.isNotEmpty()) {
            reasons.map { DetailInput(nextDetailKey++, reason = it) }
        } else {
            listOf(DetailInput(nextDetailKey++))
        }
        form.copy(details = form.details + added)
    }

    fun onDetailChange(detail: DetailInput) = edit { form ->
        form.copy(details = form.details.map { if (it.key == detail.key) detail else it })
    }

    fun removeDetail(key: Int) = edit { form ->
        form.copy(details = form.details.filterNot { it.key == key })
    }

    fun save() {
        val current = _state.value
        if (current.isLoading || current.isSaved || current.loadFailure != null) return
        if (!current.isValid) {
            _state.update { it.copy(showErrors = true) }
            return
        }
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            if (_state.value.isSaved) return@launch
            _state.update { it.copy(isSaved = true) }
            repository.save(user, current.form.toWithdrawal())
        }
    }

    private fun edit(change: (EditorForm) -> EditorForm) {
        val changed = change(_state.value.form)
        _state.update { it.copy(form = changed, hasChanges = true).withSuggestions() }
    }

    private fun EditorForm.addingReason(reason: String): EditorForm {
        val trimmed = reason.trim()
        return if (trimmed.isEmpty() || trimmed in reasons) {
            copy(typedReason = "")
        } else {
            copy(reasons = reasons + trimmed, typedReason = "")
        }
    }

    private fun EditorUiState.withSuggestions() = copy(
        suggestions = allReasons
            .filter { it !in form.reasons && it.contains(form.typedReason.trim(), ignoreCase = true) }
            .take(MAX_SUGGESTIONS),
    )

    private fun Withdrawal.toForm() = EditorForm(
        reasons = reasons,
        amount = amountToInput(amount),
        date = date.atZone(clock.zone).toLocalDate(),
        location = location,
        comments = comments,
        details = details.map { DetailInput(nextDetailKey++, it.reason, amountToInput(it.price)) },
        isForecast = isForecast,
    )

    private fun EditorForm.toWithdrawal() = Withdrawal(
        id = original?.id,
        reasons = addingReason(typedReason).reasons,
        date = instantFor(date),
        amount = checkNotNull(parseAmount(amount)),
        location = location.trim(),
        isForecast = isForecast,
        comments = comments.trim(),
        details = details.filterNot { it.isBlank }.map {
            WithdrawalDetail(it.reason.trim(), parseAmount(it.price) ?: 0.0)
        },
    )

    /**
     * Keeps the saved time when the day hasn't changed, and uses the current
     * time for a new expense today, so expenses of one day stay in order.
     * Any other day is stored as its midnight, like on the website.
     */
    private fun instantFor(day: LocalDate): Instant {
        val saved = original?.date
        return when {
            saved != null && saved.atZone(clock.zone).toLocalDate() == day -> saved
            saved == null && day == LocalDate.now(clock) -> clock.instant()
            else -> day.atStartOfDay(clock.zone).toInstant()
        }
    }

    private companion object {
        const val MAX_SUGGESTIONS = 8
    }
}
