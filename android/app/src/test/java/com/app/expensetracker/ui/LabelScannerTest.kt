package com.app.expensetracker.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import com.app.expensetracker.data.grocery.SavedLabelNames
import com.app.expensetracker.model.ShelfLabel
import com.app.expensetracker.ui.scan.ScanStep
import com.app.expensetracker.ui.scan.ScannerScreen
import com.app.expensetracker.ui.scan.frameOnPhoto
import com.app.expensetracker.ui.scan.labelFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class LabelScannerTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shutter = hasClickAction() and !hasContentDescription("Close")

    @Test
    fun `the frame is at the same place on the photo as on the screen`() {
        // A 3:4 photo on a taller screen: enlarged twice, with 300 hidden on the left and on the right.
        val view = IntSize(900, 2000)
        val photo = IntSize(750, 1000)
        assertEquals(IntRect(150, 0, 600, 1000), frameOnPhoto(Rect(0f, 0f, 900f, 2000f), view, photo))
        assertEquals(IntRect(200, 400, 550, 600), frameOnPhoto(Rect(100f, 800f, 800f, 1200f), view, photo))
    }

    @Test
    fun `the frame fits on a phone held either way`() {
        listOf(IntSize(1080, 2400), IntSize(2400, 1080)).forEach { view ->
            val frame = labelFrame(view)
            assertTrue(frame.left >= 0 && frame.right <= view.width && frame.top >= 0 && frame.bottom <= view.height)
        }
    }

    @Test
    fun `without a price, the user can try again`() {
        var captures = 0
        compose.setContent { ScannerScreen(ScanStep.NoPrice, isReady = true, { _, _ -> captures++ }, {}) {} }
        compose.onNodeWithText("No price found. Move closer and try again.").assertIsDisplayed()
        compose.onNode(shutter).performClick()
        assertEquals(1, captures)
    }

    @Test
    fun `nothing can be captured without a camera`() {
        compose.setContent { ScannerScreen(ScanStep.NoCamera, isReady = false, { _, _ -> }, {}) {} }
        compose.onNode(shutter).assertIsNotEnabled()
    }

    @Test
    fun `corrected names are found again by barcode or by product line`() {
        fun label(line: String?, barcode: String?) = ShelfLabel(listOf(1.0), null, line, barcode, false)
        SavedLabelNames(compose.activity).remember(label("LAIT ENTIER 1L", "3222477793316"), "Milk")

        val reopened = SavedLabelNames(compose.activity)
        assertEquals("Milk", reopened.nameFor(label("LAIT ENT", "3222477793316")))
        assertEquals("Milk", reopened.nameFor(label("Lait entier 1L", null)))
        assertNull(reopened.nameFor(label("RIZ 1KG", null)))
    }
}
