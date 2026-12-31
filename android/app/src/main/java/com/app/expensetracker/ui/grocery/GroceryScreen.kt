package com.app.expensetracker.ui.grocery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.R
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.total
import com.app.expensetracker.ui.common.Centered
import com.app.expensetracker.ui.common.LoadFailed
import com.app.expensetracker.ui.common.SecondaryText
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.text

class GroceryActions(
    /** Returns true when the item was added, so the field can be cleared. */
    val onAdd: (String) -> Boolean = { true },
    val onAddToCart: () -> Unit = {},
    /** Asks for the quantity and price of an item to buy, or in the cart. */
    val onPrice: (GroceryItem) -> Unit = {},
    val onPutBack: (GroceryItem) -> Unit = {},
    val onRemove: (GroceryItem) -> Unit = {},
    val onFinish: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
fun GroceryRoute(viewModel: GroceryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reasons by viewModel.reasons.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var pricedId by rememberSaveable { mutableStateOf<String?>(null) }
    var isAddingToCart by rememberSaveable { mutableStateOf(false) }
    var isFinishing by rememberSaveable { mutableStateOf(false) }

    GroceryScreen(
        state = state,
        reasons = reasons,
        message = message,
        actions = GroceryActions(
            onAdd = viewModel::addItem,
            onAddToCart = { isAddingToCart = true },
            onPrice = { pricedId = it.id },
            onPutBack = viewModel::putBack,
            onRemove = viewModel::remove,
            onFinish = { isFinishing = true },
            onRetry = viewModel::retry,
            onMessageShown = viewModel::onMessageShown,
        ),
    )

    val priced = state.items?.find { it.id == pricedId }
    if (priced != null) {
        key(priced.id) {
            PurchaseDialog(
                item = priced,
                reasons = emptyList(),
                nameFor = viewModel::nameFor,
                onSave = { _, purchase, label ->
                    pricedId = null
                    viewModel.buy(priced, purchase, label)
                },
                onDismiss = { pricedId = null },
            )
        }
    }
    if (isAddingToCart) {
        PurchaseDialog(
            item = null,
            reasons = reasons,
            nameFor = viewModel::nameFor,
            onSave = { name, purchase, label ->
                isAddingToCart = false
                viewModel.addToCart(name, purchase, label)
            },
            onDismiss = { isAddingToCart = false },
        )
    }
    if (isFinishing && state.inCart.isNotEmpty()) {
        FinishDialog(
            inCart = state.inCart,
            onFinish = {
                isFinishing = false
                viewModel.finish(it)
            },
            onDismiss = { isFinishing = false },
        )
    }
}

/** The cart, then what's left to buy, with the total always in view. */
@Composable
fun GroceryScreen(
    state: GroceryUiState,
    reasons: List<String>,
    message: GroceryMessage?,
    actions: GroceryActions,
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f)) {
            when {
                state.failure != null -> LoadFailed(state.failure, actions.onRetry)
                state.items == null -> Centered { CircularProgressIndicator() }
                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Cart(state.inCart, actions)
                    ToBuy(state.toBuy, reasons, actions)
                }
            }
            MessageSnackbar(message, actions.onMessageShown, Modifier.align(Alignment.BottomCenter))
        }
        if (state.inCart.isNotEmpty()) TotalBar(state.inCart.total(), actions.onFinish)
    }
}

@Composable
private fun Cart(items: List<GroceryItem>, actions: GroceryActions) = ItemsCard(
    title = stringResource(R.string.grocery_in_cart, items.size),
    items = items,
    emptyText = stringResource(R.string.grocery_cart_empty),
    action = {
        OutlinedButton(onClick = actions.onAddToCart) { Text(stringResource(R.string.grocery_add_to_cart)) }
    },
) { item ->
    ItemRow(item, onToggle = { actions.onPutBack(item) }) {
        Text(
            text = formatAriary(item.purchase.total),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
        )
        IconButton(onClick = { actions.onPrice(item) }) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.grocery_edit, item.name))
        }
    }
}

@Composable
private fun ToBuy(items: List<GroceryItem>, reasons: List<String>, actions: GroceryActions) = ItemsCard(
    title = stringResource(R.string.grocery_to_buy, items.size),
    items = items,
    emptyText = stringResource(R.string.grocery_to_buy_empty),
    header = { AddItem(items, reasons, actions.onAdd) },
) { item ->
    ItemRow(item, onToggle = { actions.onPrice(item) }) {
        IconButton(onClick = { actions.onRemove(item) }) {
            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.grocery_remove, item.name))
        }
    }
}

@Composable
private fun AddItem(listed: List<GroceryItem>, reasons: List<String>, onAdd: (String) -> Boolean) {
    var name by rememberSaveable { mutableStateOf("") }
    fun add(newName: String) {
        if (onAdd(newName)) name = ""
    }

    Row(
        modifier = Modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.weight(1f)) {
            ItemNameField(
                name = name,
                onNameChange = { name = it },
                label = stringResource(R.string.grocery_add_item),
                suggestions = suggestionsFor(name, reasons - listed.map { it.name }.toSet()),
                onPick = ::add,
                imeAction = ImeAction.Done,
                onDone = { add(name) },
            )
        }
        // Lines the button up with the field, which leaves room for its label.
        Button(onClick = { add(name) }, enabled = name.isNotBlank(), modifier = Modifier.padding(top = 12.dp)) {
            Text(stringResource(R.string.grocery_add))
        }
    }
}

@Composable
private fun ItemsCard(
    title: String,
    items: List<GroceryItem>,
    emptyText: String,
    action: @Composable () -> Unit = {},
    header: @Composable () -> Unit = {},
    row: @Composable (GroceryItem) -> Unit,
) = OutlinedCard(
    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier.fillMaxWidth(),
) {
    Column(Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.heightIn(min = 40.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            action()
        }
        header()
        items.forEach { key(it.id) { row(it) } }
        Note(
            when {
                items.isEmpty() -> emptyText
                items.any { it.isPending } -> stringResource(R.string.withdrawal_pending)
                else -> null
            },
        )
    }
}

@Composable
private fun ColumnScope.Note(text: String?) {
    if (text != null) Box(Modifier.padding(8.dp).align(Alignment.Start)) { SecondaryText(text) }
}

/** Ticking happens anywhere on the row but the buttons at its end. */
@Composable
private fun ItemRow(item: GroceryItem, onToggle: () -> Unit, end: @Composable RowScope.() -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .toggleable(value = item.isInCart, role = Role.Checkbox, onValueChange = { onToggle() }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = item.isInCart, onCheckedChange = null, modifier = Modifier.padding(12.dp))
            Column(Modifier.padding(vertical = 4.dp)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge)
                if (item.isInCart) {
                    Text(
                        text = formatPurchase(item.purchase),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        end()
    }

@Composable
private fun TotalBar(total: Double, onFinish: () -> Unit) = Surface(shadowElevation = 8.dp) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.grocery_total), style = MaterialTheme.typography.bodySmall)
            Text(
                text = formatAriary(total),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Button(onClick = onFinish) { Text(stringResource(R.string.grocery_finish)) }
    }
}

@Composable
private fun MessageSnackbar(message: GroceryMessage?, onShown: () -> Unit, modifier: Modifier) {
    val hostState = remember { SnackbarHostState() }
    val text = when (message) {
        is GroceryMessage.AlreadyListed -> stringResource(R.string.grocery_already_listed, message.name)
        GroceryMessage.WithdrawalCreated -> stringResource(R.string.grocery_withdrawal_created)
        is GroceryMessage.Refused -> stringResource(message.failure.text)
        null -> null
    }
    LaunchedEffect(text) {
        if (text != null) {
            hostState.showSnackbar(text)
            onShown()
        }
    }
    SnackbarHost(hostState, modifier)
}
