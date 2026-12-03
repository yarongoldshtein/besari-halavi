package com.yarongoldshtein.parve

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Timer behaviour, notifications and alarms on a simulated Android device. */
@RunWith(RobolectricTestRunner::class)
class TimerTest {
    private lateinit var context: Application
    private lateinit var nm: NotificationManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        nm = context.getSystemService(NotificationManager::class.java)
    }

    private fun timerNotifications() =
        shadowOf(nm).allNotifications.filter { it.channelId.startsWith("timer_ongoing") }

    private fun timerNotification() = timerNotifications().singleOrNull()

    private fun parveNotification() =
        shadowOf(nm).allNotifications.singleOrNull { it.channelId.startsWith("parve_") }

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    private fun nextAlarm() =
        shadowOf(context.getSystemService(AlarmManager::class.java)).nextScheduledAlarm

    private fun receive(action: String, mode: String? = null) {
        val intent = Intent(context, TimerReceiver::class.java).setAction(action)
        if (mode != null) intent.putExtra(TimerReceiver.EXTRA_MODE, mode)
        TimerReceiver().onReceive(context, intent)
    }

    @Test
    fun startsParveWithDefaultWaits() {
        assertNull(TimerPrefs.activeMode(context))
        assertFalse(TimerPrefs.isRunning(context))
        assertEquals(180, TimerPrefs.durationMinutes(context, Mode.CHICKEN))
        assertEquals(360, TimerPrefs.durationMinutes(context, Mode.BEEF))
        assertEquals(30, TimerPrefs.durationMinutes(context, Mode.DAIRY))
    }

    @Test
    fun durationsAreSavedPerTimerAndAtLeastOneMinute() {
        TimerPrefs.setDurationMinutes(context, Mode.DAIRY, 45)
        TimerPrefs.setDurationMinutes(context, Mode.CHICKEN, 0)
        assertEquals(45, TimerPrefs.durationMinutes(context, Mode.DAIRY))
        assertEquals(1, TimerPrefs.durationMinutes(context, Mode.CHICKEN))
        assertEquals(360, TimerPrefs.durationMinutes(context, Mode.BEEF))
    }

    @Test
    fun startBeef_showsCowIconCountdownAndSetsAlarm() {
        val before = System.currentTimeMillis()
        TimerController.start(context, Mode.BEEF)

        assertEquals(Mode.BEEF, TimerPrefs.activeMode(context))
        val end = TimerPrefs.endTimeMillis(context)
        val sixHours = 6 * 3_600_000L
        assertTrue(end in (before + sixHours)..(System.currentTimeMillis() + sixHours))

        val n = timerNotification()
        assertNotNull(n)
        assertEquals("בשרי · בקר", n!!.title())
        assertTrue(n.text()!!.startsWith("עד "))
        assertEquals(R.drawable.ic_stat_cow, n.smallIcon.resId)
        assertEquals("timer_ongoing", n.channelId)
        assertTrue(n.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertNotNull(nextAlarm())
    }

    @Test
    fun startChicken_usesChickenIconAndCustomWait() {
        TimerPrefs.setDurationMinutes(context, Mode.CHICKEN, 90)
        val before = System.currentTimeMillis()
        TimerController.start(context, Mode.CHICKEN)

        val end = TimerPrefs.endTimeMillis(context)
        assertTrue(end - before in (90 * 60_000L)..(90 * 60_000L + 5_000))
        assertEquals("בשרי · עוף", timerNotification()!!.title())
        assertEquals(R.drawable.ic_stat_chicken, timerNotification()!!.smallIcon.resId)
    }

    @Test
    fun newTimerReplacesRunningOne() {
        TimerController.start(context, Mode.BEEF)
        TimerController.start(context, Mode.DAIRY)

        assertEquals(Mode.DAIRY, TimerPrefs.activeMode(context))
        assertEquals(1, timerNotifications().size)
        assertEquals("חלבי", timerNotification()!!.title())
        assertEquals(R.drawable.ic_stat_halavi, timerNotification()!!.smallIcon.resId)
        assertNull("replacing a timer is not the end of a timer", parveNotification())
    }

    @Test
    fun stopAfterMeat_backToParveAndDairyIsOk() {
        TimerController.start(context, Mode.CHICKEN)
        TimerController.finish(context, stoppedEarly = true)

        assertNull(TimerPrefs.activeMode(context))
        assertFalse(TimerPrefs.isRunning(context))
        assertNull(timerNotification())
        assertNull(nextAlarm())
        val n = parveNotification()
        assertEquals("פרווה", n!!.title())
        assertEquals("הטיימר נעצר. אפשר לאכול חלבי.", n.text())
        assertEquals(R.drawable.ic_stat_parve, n.smallIcon.resId)
    }

    @Test
    fun timeUpAfterDairy_backToParveAndMeatIsOk() {
        TimerController.start(context, Mode.DAIRY)
        TimerController.finish(context, stoppedEarly = false)

        assertNull(TimerPrefs.activeMode(context))
        assertEquals("הזמן עבר. אפשר לאכול בשרי!", parveNotification()!!.text())
    }

    @Test
    fun finishWhileParve_doesNothing() {
        TimerController.finish(context, stoppedEarly = false)
        assertNull(parveNotification())
    }

    @Test
    fun restore_finishesTimerThatEndedWhileAppWasClosed() {
        TimerPrefs.setActive(context, Mode.BEEF, System.currentTimeMillis() - 1_000)
        TimerController.restore(context)

        assertNull(TimerPrefs.activeMode(context))
        assertEquals("הזמן עבר. אפשר לאכול חלבי!", parveNotification()!!.text())
    }

    @Test
    fun restore_repostsRunningTimerAfterReboot() {
        TimerPrefs.setActive(context, Mode.CHICKEN, System.currentTimeMillis() + 60_000)
        TimerController.restore(context)

        assertEquals("בשרי · עוף", timerNotification()!!.title())
        assertNotNull(nextAlarm())
    }

    @Test
    fun hiddenBesariIcon_usesNoIconChannelForMeatOnly() {
        TimerPrefs.setShowBesariIcon(context, false)

        TimerController.start(context, Mode.BEEF)
        assertEquals("timer_ongoing_hidden", timerNotification()!!.channelId)
        assertEquals(
            NotificationManager.IMPORTANCE_MIN,
            nm.getNotificationChannel("timer_ongoing_hidden").importance,
        )

        TimerController.start(context, Mode.DAIRY)
        assertEquals("timer_ongoing", timerNotification()!!.channelId)
    }

    @Test
    fun hiddenHalaviIcon_usesNoIconChannelForDairyOnly() {
        TimerPrefs.setShowHalaviIcon(context, false)

        TimerController.start(context, Mode.DAIRY)
        assertEquals("timer_ongoing_hidden", timerNotification()!!.channelId)

        TimerController.start(context, Mode.CHICKEN)
        assertEquals("timer_ongoing", timerNotification()!!.channelId)
    }

    @Test
    fun allTimersShownByDefault() {
        assertEquals(Mode.entries.toList(), TimerPrefs.shownModes(context))
    }

    @Test
    fun timersCanBeHiddenButNotTheLastOne() {
        assertTrue(TimerPrefs.setTimerShown(context, Mode.CHICKEN, false))
        assertTrue(TimerPrefs.setTimerShown(context, Mode.BEEF, false))
        assertEquals(listOf(Mode.DAIRY), TimerPrefs.shownModes(context))

        assertFalse(TimerPrefs.setTimerShown(context, Mode.DAIRY, false))
        assertTrue(TimerPrefs.isTimerShown(context, Mode.DAIRY))

        assertTrue(TimerPrefs.setTimerShown(context, Mode.CHICKEN, true))
        assertEquals(listOf(Mode.CHICKEN, Mode.DAIRY), TimerPrefs.shownModes(context))
    }

    @Test
    fun notificationShowsEndTimeIn24Hours() {
        TimerController.start(context, Mode.BEEF)
        val expected = formatClock(TimerPrefs.endTimeMillis(context))
        assertEquals("עד $expected", timerNotification()!!.text())
        assertFalse(timerNotification()!!.text()!!.contains("AM") || timerNotification()!!.text()!!.contains("PM"))
    }

    @Test
    fun timerFromOlderVersionWithoutModeCountsAsBeef() {
        context.getSharedPreferences("parve_timer", Context.MODE_PRIVATE).edit()
            .putLong("end_time_millis", System.currentTimeMillis() + 60_000)
            .commit()
        assertEquals(Mode.BEEF, TimerPrefs.activeMode(context))
    }

    @Test
    fun receiver_startAndStopFromWidgetOrNotification() {
        receive(TimerReceiver.ACTION_START, "dairy")
        assertEquals(Mode.DAIRY, TimerPrefs.activeMode(context))

        receive(TimerReceiver.ACTION_STOP)
        assertNull(TimerPrefs.activeMode(context))
        assertEquals("הטיימר נעצר. אפשר לאכול בשרי.", parveNotification()!!.text())
    }

    @Test
    fun receiver_ignoresUnknownMode() {
        receive(TimerReceiver.ACTION_START, "pork")
        receive(TimerReceiver.ACTION_START)
        assertNull(TimerPrefs.activeMode(context))
    }

    @Test
    fun welcomeScreen_shownOnlyUntilContinue() {
        assertFalse(TimerPrefs.welcomeSeen(context))
        TimerPrefs.setWelcomeSeen(context)
        assertTrue(TimerPrefs.welcomeSeen(context))
    }

    @Test
    fun parveNotificationOff_sendsNothing() {
        TimerPrefs.setParveNotify(context, false)
        TimerController.start(context, Mode.BEEF)
        TimerController.finish(context, stoppedEarly = false)

        assertNull(TimerPrefs.activeMode(context))
        assertNull(timerNotification())
        assertNull(parveNotification())
    }

    @Test
    fun parveNotification_usesChannelForSoundAndVibrationChoice() {
        fun channelAfterTimer(sound: Boolean, vibrate: Boolean): android.app.NotificationChannel {
            TimerPrefs.setParveSound(context, sound)
            TimerPrefs.setVibrate(context, vibrate)
            TimerController.start(context, Mode.DAIRY)
            TimerController.finish(context, stoppedEarly = false)
            return nm.getNotificationChannel(parveNotification()!!.channelId)
        }

        channelAfterTimer(sound = true, vibrate = true).let {
            assertEquals("parve_sound_vibrate", it.id)
            assertNotNull(it.sound)
            assertTrue(it.shouldVibrate())
        }
        channelAfterTimer(sound = false, vibrate = true).let {
            assertEquals("parve_vibrate", it.id)
            assertNull(it.sound)
            assertTrue(it.shouldVibrate())
        }
        channelAfterTimer(sound = true, vibrate = false).let {
            assertEquals("parve_sound", it.id)
            assertNotNull(it.sound)
            assertFalse(it.shouldVibrate())
        }
        channelAfterTimer(sound = false, vibrate = false).let {
            assertEquals("parve_quiet", it.id)
            assertNull(it.sound)
            assertFalse(it.shouldVibrate())
        }
        assertNull("the old single channel is removed", nm.getNotificationChannel("parve_alert"))
    }

    @Test
    fun receiver_earlyAlarmReschedulesInsteadOfFinishing() {
        TimerController.start(context, Mode.BEEF)
        receive(TimerReceiver.ACTION_FINISH)

        assertEquals(Mode.BEEF, TimerPrefs.activeMode(context))
        assertNull(parveNotification())
        assertNotNull(nextAlarm())
    }
}
