package com.app.expensetracker.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.view.View
import android.widget.TextView
import com.app.expensetracker.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BalanceWidgetTest {
    private val context = RuntimeEnvironment.getApplication()
    private val widgets = shadowOf(AppWidgetManager.getInstance(context))
    private val widget = widgets.createWidget(BalanceWidget::class.java, R.layout.widget_balance)

    private fun <T : View> view(id: Int): T = widgets.getViewFor(widget).findViewById(id)
    private val balance get() = view<TextView>(R.id.balance).text.toString()
    private val toggle get() = view<View>(R.id.toggle)

    @Test
    fun `starts hidden, and the eye asks who you are`() {
        assertEquals("•••••• Ar", balance)
        assertEquals("Show the balance", toggle.contentDescription)

        toggle.performClick()
        assertEquals(
            BalanceUnlockActivity::class.java.name,
            shadowOf(context).nextStartedActivity.component?.className,
        )
    }

    @Test
    fun `a shown balance can be hidden before its time is up`() {
        showOnWidgets(context, shownBalance(context, "130 000 Ar"))
        assertEquals("130 000 Ar", balance)
        assertEquals("Hide the balance", toggle.contentDescription)

        BalanceWidget().onUpdate(context, AppWidgetManager.getInstance(context), intArrayOf(widget))
        assertEquals("•••••• Ar", balance)
    }
}
