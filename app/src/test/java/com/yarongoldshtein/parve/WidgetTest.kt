package com.yarongoldshtein.parve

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
        val id = add(ParveWidgetLarge::class.java, R.layout.widget_large)
        assertEquals("פרווה", stateText(id))
        assertEquals(View.GONE, visibility(id, R.id.widget_stop))
        assertEquals(View.GONE, visibility(id, R.id.widget_timer))

        TimerController.start(context, Mode.BEEF)
        assertEquals("בשרי · בקר", stateText(id))
        assertEquals(View.VISIBLE, visibility(id, R.id.widget_stop))
        assertEquals(View.VISIBLE, visibility(id, R.id.widget_timer))

        TimerController.finish(context, stoppedEarly = true)
        assertEquals("פרווה", stateText(id))
        assertEquals(View.GONE, visibility(id, R.id.widget_stop))
    }

    @Test
    fun hiddenTimersLoseTheirWidgetButtons() {
        val large = add(ParveWidgetLarge::class.java, R.layout.widget_large)
        val strip = add(ParveWidgetStrip::class.java, R.layout.widget_strip)
        val square = add(ParveWidgetSquare::class.java, R.layout.widget_square)

        TimerPrefs.setTimerShown(context, Mode.CHICKEN, false)
        BaseWidget.updateAll(context)

        listOf(large, strip, square).forEach {
            assertEquals(View.GONE, visibility(it, R.id.widget_chicken))
            assertEquals(View.VISIBLE, visibility(it, R.id.widget_beef))
            assertEquals(View.VISIBLE, visibility(it, R.id.widget_dairy))
        }

        TimerPrefs.setTimerShown(context, Mode.CHICKEN, true)
        BaseWidget.updateAll(context)
        assertEquals(View.VISIBLE, visibility(strip, R.id.widget_chicken))
    }

    @Test
    fun compactWidgets_showShortState() {
        val strip = add(ParveWidgetStrip::class.java, R.layout.widget_strip)
        val square = add(ParveWidgetSquare::class.java, R.layout.widget_square)
        val mini = add(ParveWidgetMini::class.java, R.layout.widget_mini)

        TimerController.start(context, Mode.CHICKEN)
        listOf(strip, square, mini).forEach { assertEquals("בשרי", stateText(it)) }
        assertEquals(View.VISIBLE, visibility(strip, R.id.widget_stop))
        assertEquals(View.VISIBLE, visibility(square, R.id.widget_stop))

        TimerController.start(context, Mode.DAIRY)
        listOf(strip, square, mini).forEach { assertEquals("חלבי", stateText(it)) }
    }
}
