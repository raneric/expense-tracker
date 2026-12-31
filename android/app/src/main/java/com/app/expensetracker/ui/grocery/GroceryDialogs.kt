package com.app.expensetracker.ui.grocery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.app.expensetracker.R
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Purchase
import com.app.expensetracker.model.ShelfLabel
import com.app.expensetracker.model.total
import com.app.expensetracker.ui.common.AmountField
import com.app.expensetracker.ui.common.SecondaryText
import com.app.expensetracker.ui.common.amountToInput
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.parseAmount
import com.app.expensetracker.ui.scan.LabelScanner
import com.app.expensetracker.ui.scan.ScanButton
import kotlinx.coroutines.flow.first

/**
 * Asks how many of an item were bought and at what unit price.
 * @param item the item being bought, or null to ask for a name too.
 * @param nameFor what to call a scanned product.
 * @param onSave also gets the label when one was scanned.
 */
@Composable
fun PurchaseDialog(
    item: GroceryItem?,
    reasons: List<String>,
    nameFor: (ShelfLabel) -> String?,
    onSave: (name: String, purchase: Purchase, label: ShelfLabel?) -> Unit,
    onDismiss: () -> Unit,
    scanner: @Composable (onRead: (ShelfLabel) -> Unit, onClose: () -> Unit) -> Unit = { onRead, onClose ->
        LabelScanner(onRead, onClose)
    },
) {
    var name by rememberSaveable { mutableStateOf(item?.name.orEmpty()) }
    var quantity by rememberSaveable { mutableStateOf(amountToInput(item?.purchase?.quantity ?: 1.0)) }
    var unitPrice by rememberSaveable {
        mutableStateOf(item?.purchase?.unitPrice?.takeIf { it > 0 }?.let(::amountToInput).orEmpty())
    }
    var isScanning by rememberSaveable { mutableStateOf(false) }
    var label by remember { mutableStateOf<ShelfLabel?>(null) }
    val purchase = Purchase(parseAmount(quantity) ?: 0.0, parseAmount(unitPrice) ?: 0.0)
    val hasPrice = purchase.quantity > 0 && purchase.unitPrice > 0
    val canSave = hasPrice && name.isNotBlank()

    fun save() {
        if (canSave) onSave(name, purchase, label)
    }

    // Start where typing is needed: the price of a listed item, or the name of a new one.
    val firstField = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstField.requestFocus() }

    // After a scan, only the quantity is left to type.
    val quantityField = remember { FocusRequester() }
    val window = LocalWindowInfo.current
    LaunchedEffect(label) {
        if (label != null) {
            // The keyboard only opens once the camera has left the screen.
            snapshotFlow { window.isWindowFocused }.first { it }
            quantityField.requestFocus()
        }
    }

    if (isScanning) {
        scanner(
            { scanned ->
                isScanning = false
                label = scanned
                unitPrice = amountToInput(scanned.prices.first())
                if (item == null) name = nameFor(scanned).orEmpty()
            },
            { isScanning = false },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item?.name ?: stringResource(R.string.grocery_add_to_cart)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ScanButton(hasScanned = label != null, onScan = { isScanning = true })
                if (item == null) {
                    ItemNameField(
                        name = name,
                        onNameChange = { name = it },
                        label = stringResource(R.string.grocery_item),
                        suggestions = (listOfNotNull(label?.name).filter { it != name } + suggestionsFor(name, reasons)).distinct(),
                        onPick = { name = it },
                        imeAction = ImeAction.Next,
                        modifier = Modifier.focusRequester(firstField),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmountField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = stringResource(R.string.grocery_quantity),
                        isError = quantity.isNotEmpty() && purchase.quantity <= 0,
                        errorText = stringResource(R.string.grocery_above_zero),
                        suffix = null,
                        selectOnFocus = true,
                        modifier = Modifier.weight(2f).focusRequester(quantityField),
                    )
                    AmountField(
                        value = unitPrice,
                        onValueChange = { unitPrice = it },
                        label = stringResource(R.string.grocery_unit_price),
                        isError = unitPrice.isNotEmpty() && purchase.unitPrice <= 0,
                        errorText = stringResource(R.string.grocery_above_zero),
                        onDone = ::save,
                        modifier = Modifier
                            .weight(3f)
                            .then(if (item != null) Modifier.focusRequester(firstField) else Modifier),
                    )
                }
                OtherPrices(label, unitPrice, onPick = { unitPrice = it })
                Text(
                    text = stringResource(
                        R.string.grocery_total_of,
                        formatAriary(if (hasPrice) purchase.total else 0.0),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = ::save, enabled = canSave) { Text(stringResource(R.string.editor_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** What else the label says about the price, in case the first choice was wrong. */
@Composable
private fun OtherPrices(label: ShelfLabel?, unitPrice: String, onPick: (String) -> Unit) {
    if (label == null) return
    val others = label.prices.map(::amountToInput).filter { it != unitPrice }.take(3)
    if (others.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            others.forEach { price ->
                SuggestionChip(
                    onClick = { onPick(price) },
                    label = { Text(formatAriary(price.toDouble())) },
                )
            }
        }
    }
    if (label.isPriceByMeasure) SecondaryText(stringResource(R.string.scan_by_measure))
}

/** Sums up the cart before it becomes a withdrawal. */
@Composable
fun FinishDialog(inCart: List<GroceryItem>, onFinish: (location: String) -> Unit, onDismiss: () -> Unit) {
    var location by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.grocery_finish_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(stringResource(R.string.grocery_store)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                inCart.forEach { item ->
                    SummaryRow(item.name, item.purchase.total, detail = formatPurchase(item.purchase))
                }
                HorizontalDivider()
                SummaryRow(stringResource(R.string.grocery_total), inCart.total(), isTotal = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onFinish(location) }) { Text(stringResource(R.string.grocery_create_withdrawal)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun SummaryRow(label: String, amount: Double, detail: String? = null, isTotal: Boolean = false) {
    val weight = if (isTotal) FontWeight.Bold else null
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = weight)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
        }
        Text(formatAriary(amount), style = MaterialTheme.typography.bodyLarge, fontWeight = weight)
    }
}
