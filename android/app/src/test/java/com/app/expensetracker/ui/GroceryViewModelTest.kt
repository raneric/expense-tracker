package com.app.expensetracker.ui

import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.FakeGroceryRepository
import com.app.expensetracker.FakeLabelNames
import com.app.expensetracker.FakeWithdrawalRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.at
import com.app.expensetracker.clockAt
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.groceryItem
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Purchase
import com.app.expensetracker.model.TextLine
import com.app.expensetracker.model.readShelfLabel
import com.app.expensetracker.ui.grocery.GroceryMessage
import com.app.expensetracker.ui.grocery.GroceryViewModel
import com.app.expensetracker.withdrawal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GroceryViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val user = User("uid", "me@example.com")
    private val auth = FakeAuthRepository().apply { currentUser.tryEmit(user) }
    private val withdrawals = FakeWithdrawalRepository(withdrawal(reasons = listOf("Milk", "Food")))

    private val labelNames = FakeLabelNames()

    private fun TestScope.viewModel(groceries: FakeGroceryRepository): GroceryViewModel {
        val viewModel = GroceryViewModel(auth, groceries, withdrawals, labelNames, clockAt("2026-12-29T18:00"))
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    private val FakeGroceryRepository.names get() = stored.value.map { it.name }

    @Test
    fun `an added item takes the spelling of a known reason`() = runTest {
        val groceries = FakeGroceryRepository()
        val viewModel = viewModel(groceries)

        assertTrue(viewModel.addItem(" milk "))
        assertFalse(viewModel.addItem("  "))
        runCurrent()

        assertEquals(
            listOf(GroceryItem("new0", "Milk", false, Purchase(1.0, 0.0), at("2026-12-29T18:00"))),
            groceries.stored.value,
        )
    }

    @Test
    fun `an item is listed once, but can be listed again when it's in the cart`() = runTest {
        val groceries = FakeGroceryRepository(
            groceryItem("Bread"),
            groceryItem("Rice", isInCart = true, unitPrice = 3_000.0),
        )
        val viewModel = viewModel(groceries)

        assertFalse(viewModel.addItem("BREAD"))
        assertEquals(GroceryMessage.AlreadyListed("BREAD"), viewModel.message.value)
        assertTrue(viewModel.addItem("Rice"))
        runCurrent()

        assertEquals(listOf("Bread", "Rice", "Rice"), groceries.names)
    }

    @Test
    fun `an item put back keeps its quantity and price`() = runTest {
        val groceries = FakeGroceryRepository(groceryItem("Bread"))
        val viewModel = viewModel(groceries)

        viewModel.buy(groceries.stored.value.single(), Purchase(2.0, 800.0))
        runCurrent()
        assertEquals(listOf("Bread"), viewModel.state.value.inCart.map { it.name })

        viewModel.putBack(groceries.stored.value.single())
        runCurrent()
        assertEquals(listOf(groceryItem("Bread", quantity = 2.0, unitPrice = 800.0)), viewModel.state.value.toBuy)
    }

    @Test
    fun `adding to the cart checks the item when it was on the list`() = runTest {
        val groceries = FakeGroceryRepository(groceryItem("Bread"))
        val viewModel = viewModel(groceries)

        viewModel.addToCart("bread", Purchase(1.0, 800.0))
        viewModel.addToCart("Soap", Purchase(2.0, 1_000.0))
        runCurrent()

        assertEquals(listOf("Bread", "Soap"), viewModel.state.value.inCart.map { it.name })
        assertTrue(viewModel.state.value.toBuy.isEmpty())
    }

    @Test
    fun `finishing makes one withdrawal and leaves what wasn't bought`() = runTest {
        val groceries = FakeGroceryRepository(
            groceryItem("Bread"),
            groceryItem("Rice", isInCart = true, quantity = 2.0, unitPrice = 3_000.0),
            groceryItem("Soap", isInCart = true, unitPrice = 1_000.0),
        )
        val viewModel = viewModel(groceries)

        viewModel.finish("Market")
        runCurrent()
        // The cart is empty now, so a second tap does nothing.
        viewModel.finish("Market")
        runCurrent()

        val (owner, withdrawal) = groceries.checkedOut.single()
        assertEquals(user, owner)
        assertEquals(7_000.0, withdrawal.amount, 0.0)
        assertEquals(at("2026-12-29T18:00"), withdrawal.date)
        assertEquals(listOf("Bread"), groceries.names)
        assertEquals(GroceryMessage.WithdrawalCreated, viewModel.message.value)
        assertEquals(listOf("Food", "Milk", "Rice", "Soap"), viewModel.reasons.value)
    }

    @Test
    fun `the list works without suggestions, and says when a change is refused`() = runTest {
        withdrawals.readFailure = DataFailure.Network
        val groceries = FakeGroceryRepository(groceryItem("Bread"))
        val viewModel = viewModel(groceries)
        assertEquals(1, viewModel.state.value.toBuy.size)

        groceries.writeFailures.emit(DataFailure.PermissionDenied)
        runCurrent()
        assertEquals(GroceryMessage.Refused(DataFailure.PermissionDenied), viewModel.message.value)
    }

    private fun label(product: String) = readShelfLabel(listOf(TextLine(product, 20f), TextLine("6 900 Ar", 60f)))

    @Test
    fun `a scanned product takes a name from the list, then from the withdrawals`() = runTest {
        val viewModel = viewModel(FakeGroceryRepository(groceryItem("Condensed milk")))

        assertEquals("Condensed milk", viewModel.nameFor(label("MILK CONDENSED 397G")))
        assertEquals("Milk", viewModel.nameFor(label("WHOLE MILK 1L")))
        assertEquals("Savon doux", viewModel.nameFor(label("SAVON DOUX 200G")))
    }

    @Test
    fun `a corrected name is used for the next scan`() = runTest {
        val groceries = FakeGroceryRepository(groceryItem("Bread"))
        val viewModel = viewModel(groceries)
        val soap = label("SAVON DOUX 200G")
        val loaf = label("PAIN COMPLET 500G")

        viewModel.addToCart("soap", Purchase(2.0, 6_900.0), soap)
        // Also when the scan was only for the price of an item on the list.
        viewModel.buy(groceries.stored.value.first(), Purchase(1.0, 6_900.0), loaf)
        // Nothing to learn from a name that was right.
        viewModel.addToCart("Milk", Purchase(1.0, 6_900.0), label("WHOLE MILK 1L"))
        runCurrent()

        assertEquals("soap", viewModel.nameFor(soap))
        assertEquals("Bread", viewModel.nameFor(loaf))
        assertEquals(2, labelNames.names.size)
        assertEquals(listOf("Bread", "soap", "Milk"), viewModel.state.value.inCart.map { it.name })
    }
}
