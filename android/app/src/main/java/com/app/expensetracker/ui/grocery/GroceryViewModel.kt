package com.app.expensetracker.ui.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.grocery.GroceryRepository
import com.app.expensetracker.data.grocery.LabelNames
import com.app.expensetracker.data.withdrawals.WithdrawalRepository
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Purchase
import com.app.expensetracker.model.ShelfLabel
import com.app.expensetracker.model.knownName
import com.app.expensetracker.model.normalizeItemName
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroceryUiState(
    /** Null while loading. */
    val items: List<GroceryItem>? = null,
    val failure: DataFailure? = null,
) {
    val toBuy = items.orEmpty().filterNot { it.isInCart }
    val inCart = items.orEmpty().filter { it.isInCart }
}

/** Something to tell the user once. */
sealed interface GroceryMessage {
    data class AlreadyListed(val name: String) : GroceryMessage
    data object WithdrawalCreated : GroceryMessage

    /** The server refused a change that had already been shown. */
    data class Refused(val failure: DataFailure) : GroceryMessage
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GroceryViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val groceryRepository: GroceryRepository,
    private val withdrawalRepository: WithdrawalRepository,
    private val labelNames: LabelNames,
    private val clock: Clock,
) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<GroceryUiState> =
        combine(authRepository.currentUser, attempt) { user, _ -> user }
            .flatMapLatest { user -> if (user == null) flowOf(GroceryUiState()) else load(user) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GroceryUiState())

    private val _reasons = MutableStateFlow(emptyList<String>())

    /** Every reason the user has used, suggested as item names. */
    val reasons: StateFlow<List<String>> = _reasons.asStateFlow()

    private val _message = MutableStateFlow<GroceryMessage?>(null)
    val message: StateFlow<GroceryMessage?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            groceryRepository.writeFailures.collect { _message.value = GroceryMessage.Refused(it) }
        }
        withUser { user ->
            try {
                val known = withdrawalRepository.reasons(user.id)
                _reasons.update { (it + known).distinct().sorted() }
            } catch (_: DataException) {
                // Only leaves the suggestions empty, so the list still works.
            }
        }
    }

    private fun load(user: User): Flow<GroceryUiState> = groceryRepository.items(user.id)
        .map { GroceryUiState(it) }
        .catch { error ->
            if (error !is DataException) throw error
            emit(GroceryUiState(failure = error.failure))
        }

    fun retry() = attempt.update { it + 1 }

    /** Adds an item to buy. Returns false when there was nothing to add. */
    fun addItem(typedName: String): Boolean {
        val name = normalizeItemName(typedName, reasons.value)
        if (name.isEmpty()) return false
        if (findToBuy(name) != null) {
            _message.value = GroceryMessage.AlreadyListed(name)
            return false
        }
        save(newItem(name))
        return true
    }

    /**
     * Adds something unplanned straight to the cart. If it was on the list
     * after all, that item is checked, so it isn't left to buy.
     */
    fun addToCart(typedName: String, purchase: Purchase, label: ShelfLabel? = null) {
        val name = normalizeItemName(typedName, reasons.value)
        if (name.isNotEmpty()) buy(findToBuy(name) ?: newItem(name), purchase, label)
    }

    /** Puts an item in the cart, or corrects one that is there already. [label] is the one scanned for it. */
    fun buy(item: GroceryItem, purchase: Purchase, label: ShelfLabel? = null) {
        if (label != null && nameFor(label) != item.name) labelNames.remember(label, item.name)
        save(item.copy(isInCart = true, purchase = purchase))
    }

    /**
     * What to call a scanned product: the name the user gave it last time, or
     * else one from their list or withdrawals, so that the dashboard counts
     * them together. The name on the label is the last choice.
     */
    fun nameFor(label: ShelfLabel): String? = labelNames.nameFor(label)
        ?: label.knownName(state.value.toBuy.map { it.name })
        ?: label.knownName(reasons.value)
        ?: label.name

    fun putBack(item: GroceryItem) = save(item.copy(isInCart = false))

    fun remove(item: GroceryItem) {
        item.id?.let(groceryRepository::remove)
    }

    /** Turns the cart into one withdrawal dated now. */
    fun finish(location: String) {
        val bought = state.value.inCart
        if (bought.isEmpty()) return
        val withdrawal = groceryWithdrawal(bought, location, clock.instant())
        withUser { user ->
            groceryRepository.checkOut(user, withdrawal, bought)
            _reasons.update { (it + withdrawal.reasons).distinct().sorted() }
            _message.value = GroceryMessage.WithdrawalCreated
        }
    }

    fun onMessageShown() {
        _message.value = null
    }

    private fun findToBuy(name: String) = state.value.toBuy.find { it.name.equals(name, ignoreCase = true) }

    private fun newItem(name: String) = GroceryItem(
        id = null,
        name = name,
        isInCart = false,
        purchase = Purchase(),
        createdAt = clock.instant(),
    )

    private fun save(item: GroceryItem) = withUser { groceryRepository.save(it.id, item) }

    private fun withUser(block: suspend (User) -> Unit) {
        viewModelScope.launch { authRepository.currentUser.first()?.let { block(it) } }
    }
}
