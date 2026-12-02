package app.besari

import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAppWidgetManager

/** All four widget sizes follow the timer state. */
@RunWith(RobolectricTestRunner::class)
class WidgetTest {
    private lateinit var context: Application
    private lateinit var widgets: ShadowAppWidgetManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        widgets = shadowOf(AppWidgetManager.getInstance(context))
    }

    private fun add(provider: Class<out AppWidgetProvider>, layout: Int): Int =
        widgets.createWidget(provider, layout)

    private fun stateText(id: Int) =
        widgets.getViewFor(id).findViewById<TextView>(R.id.widget_state).text.toString()

    private fun visibility(id: Int, viewId: Int) =
        widgets.getViewFor(id).findViewById<View>(viewId).visibility

    @Test
    fun largeWidget_showsFullStateAndStopOnlyWhileRunning() {
        val id = add(BesariWidget::class.java, R.layout.widget_besari)
        assertEquals("PARVE", stateText(id))
        assertEquals(View.GONE, visibility(id, R.id.widget_stop))
        assertEquals(View.GONE, visibility(id, R.id.widget_timer))

        TimerController.start(context, Mode.BEEF)
        assertEquals("BESARI · Beef", stateText(id))
        assertEquals(View.VISIBLE, visibility(id, R.id.widget_stop))
        assertEquals(View.VISIBLE, visibility(id, R.id.widget_timer))

        TimerController.finish(context, stoppedEarly = true)
        assertEquals("PARVE", stateText(id))
        assertEquals(View.GONE, visibility(id, R.id.widget_stop))
    }

    @Test
    fun compactWidgets_showShortState() {
        val strip = add(BesariWidgetStrip::class.java, R.layout.widget_strip)
        val square = add(BesariWidgetSquare::class.java, R.layout.widget_square)
        val mini = add(BesariWidgetMini::class.java, R.layout.widget_mini)

        TimerController.start(context, Mode.CHICKEN)
        listOf(strip, square, mini).forEach { assertEquals("BESARI", stateText(it)) }
        assertEquals(View.VISIBLE, visibility(strip, R.id.widget_stop))
        assertEquals(View.VISIBLE, visibility(square, R.id.widget_stop))

        TimerController.start(context, Mode.DAIRY)
        listOf(strip, square, mini).forEach { assertEquals("HALAVI", stateText(it)) }
    }
}
