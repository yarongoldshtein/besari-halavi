package com.yarongoldshtein.parve

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MeatRed = Color(Mode.MEAT_RED)
private val MilkBlue = Color(Mode.MILK_BLUE)
private val ParveGreen = Color(Mode.PARVE_GREEN)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notifications.createChannels(this)
        // Catch up if the alarm was missed while the app was killed.
        TimerController.restore(this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(primary = MeatRed, secondary = MilkBlue)
            ) {
                // The app is in Hebrew, so lay it out right-to-left on any phone language.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    var screen by rememberSaveable {
                        mutableStateOf(if (TimerPrefs.welcomeSeen(this@MainActivity)) "timer" else "welcome")
                    }
                    when (screen) {
                        "welcome" -> WelcomeScreen(onDone = { screen = "timer" })
                        "settings" -> {
                            BackHandler { screen = "timer" }
                            SettingsScreen(onBack = { screen = "timer" })
                        }
                        else -> TimerScreen(onOpenSettings = { screen = "settings" })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimerScreen(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(TimerPrefs.activeMode(context)) }
    var endTime by remember { mutableLongStateOf(TimerPrefs.endTimeMillis(context)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var durations by remember {
        mutableStateOf(Mode.entries.associateWith { TimerPrefs.durationMinutes(context, it) })
    }
    var shown by remember { mutableStateOf(TimerPrefs.shownModes(context)) }
    var pendingMode by remember { mutableStateOf<Mode?>(null) }

    fun refresh() {
        mode = TimerPrefs.activeMode(context)
        endTime = TimerPrefs.endTimeMillis(context)
        durations = Mode.entries.associateWith { TimerPrefs.durationMinutes(context, it) }
        shown = TimerPrefs.shownModes(context)
    }

    LifecycleResumeEffect(Unit) {
        TimerController.restore(context)
        refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            if (endTime in 1..now) TimerController.finish(context, stoppedEarly = false)
            // Picks up timers started or stopped from the widget or notification.
            refresh()
            delay(1_000)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        pendingMode?.let { TimerController.start(context, it) }
        pendingMode = null
        refresh()
    }

    fun startTimer(m: Mode) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingMode = m
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            TimerController.start(context, m)
            refresh()
        }
    }

    val active = mode?.takeIf { endTime > now }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.settings))
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            InteractiveArt(active)
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(active?.stateRes ?: R.string.parve),
                fontSize = 48.sp,
                fontWeight = FontWeight.Black,
                color = active?.let { Color(it.argb) } ?: ParveGreen,
            )
            if (active != null) {
                if (active.isBesari) {
                    Text(stringResource(active.foodRes), style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(8.dp))
                Text(formatRemaining(endTime - now), fontSize = 40.sp, fontWeight = FontWeight.Medium)
                Text(stringResource(R.string.parve_at, formatClock(endTime)), style = MaterialTheme.typography.bodyLarge)
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.parve_desc),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(32.dp))
            shown.forEach { m ->
                Button(
                    onClick = { startTimer(m) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(m.argb)),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text(
                        stringResource(m.startRes, formatDuration(durations.getValue(m))),
                        fontSize = 18.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            if (active != null) {
                OutlinedButton(
                    onClick = {
                        TimerController.finish(context, stoppedEarly = true)
                        refresh()
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) { Text(stringResource(R.string.stop), fontSize = 18.sp) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var exactAllowed by remember { mutableStateOf(TimerController.canScheduleExact(context)) }
    var showBesari by remember { mutableStateOf(TimerPrefs.showBesariIcon(context)) }
    var showHalavi by remember { mutableStateOf(TimerPrefs.showHalaviIcon(context)) }
    var shown by remember { mutableStateOf(TimerPrefs.shownModes(context)) }
    var parveNotify by remember { mutableStateOf(TimerPrefs.parveNotify(context)) }
    var parveSound by remember { mutableStateOf(TimerPrefs.parveSound(context)) }
    var vibrate by remember { mutableStateOf(TimerPrefs.vibrate(context)) }

    LifecycleResumeEffect(Unit) {
        exactAllowed = TimerController.canScheduleExact(context)
        onPauseOrDispose { }
    }

    fun refreshRunningTimer() {
        // Re-post a running timer's notification on the matching channel.
        Notifications.cancelTimer(context)
        TimerController.restore(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                stringResource(R.string.timers_shown),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            Mode.entries.forEach { m ->
                val isLast = shown == listOf(m)
                SwitchRow(
                    title = stringResource(m.showTimerRes),
                    description = stringResource(
                        if (isLast) R.string.show_timer_last else R.string.show_timer_desc
                    ),
                    checked = m in shown,
                    enabled = !isLast,
                    onChange = {
                        TimerPrefs.setTimerShown(context, m, it)
                        shown = TimerPrefs.shownModes(context)
                        BaseWidget.updateAll(context)
                    },
                )
            }
            shown.forEach { m ->
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                key(m) { DurationSection(m, m.waitTitleRes) }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.applies_next),
                style = MaterialTheme.typography.bodySmall,
            )
            HorizontalDivider(Modifier.padding(vertical = 16.dp))
            Text(
                stringResource(R.string.status_bar),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            SwitchRow(
                title = stringResource(R.string.show_besari_icon),
                description = stringResource(R.string.show_besari_icon_desc),
                checked = showBesari,
                onChange = {
                    showBesari = it
                    TimerPrefs.setShowBesariIcon(context, it)
                    refreshRunningTimer()
                },
            )
            SwitchRow(
                title = stringResource(R.string.show_halavi_icon),
                description = stringResource(R.string.show_halavi_icon_desc),
                checked = showHalavi,
                onChange = {
                    showHalavi = it
                    TimerPrefs.setShowHalaviIcon(context, it)
                    refreshRunningTimer()
                },
            )
            HorizontalDivider(Modifier.padding(vertical = 16.dp))
            Text(
                stringResource(R.string.alerts),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            SwitchRow(
                title = stringResource(R.string.parve_notify),
                description = stringResource(R.string.parve_notify_desc),
                checked = parveNotify,
                onChange = {
                    parveNotify = it
                    TimerPrefs.setParveNotify(context, it)
                },
            )
            SwitchRow(
                title = stringResource(R.string.sound),
                description = stringResource(R.string.sound_desc),
                checked = parveSound,
                enabled = parveNotify,
                onChange = {
                    parveSound = it
                    TimerPrefs.setParveSound(context, it)
                },
            )
            SwitchRow(
                title = stringResource(R.string.vibration),
                description = stringResource(R.string.vibration_desc),
                checked = vibrate,
                onChange = {
                    vibrate = it
                    TimerPrefs.setVibrate(context, it)
                },
            )
            if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Spacer(Modifier.height(24.dp))
                Text(
                    stringResource(R.string.exact_alarm_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}"),
                        )
                    )
                }) { Text(stringResource(R.string.allow_exact)) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Preset choices plus "Custom" (hours + minutes) for one timer. */
@Composable
private fun DurationSection(mode: Mode, titleRes: Int) {
    val context = LocalContext.current
    val saved = remember { TimerPrefs.durationMinutes(context, mode) }
    var custom by rememberSaveable { mutableStateOf(saved !in mode.presetMinutes) }
    var selected by rememberSaveable { mutableIntStateOf(saved) }
    var hoursText by rememberSaveable { mutableStateOf((saved / 60).toString()) }
    var minutesText by rememberSaveable { mutableStateOf((saved % 60).toString()) }

    fun saveCustom() {
        val h = hoursText.toIntOrNull()?.coerceIn(0, 48) ?: 0
        val m = minutesText.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val total = (h * 60 + m).coerceAtLeast(1)
        TimerPrefs.setDurationMinutes(context, mode, total)
        selected = total
    }

    Text(
        stringResource(titleRes),
        style = MaterialTheme.typography.titleMedium,
        color = Color(mode.argb),
        modifier = Modifier.padding(vertical = 12.dp),
    )
    mode.presetMinutes.forEach { minutes ->
        OptionRow(
            label = formatDuration(minutes),
            selected = !custom && selected == minutes,
            onClick = {
                custom = false
                selected = minutes
                TimerPrefs.setDurationMinutes(context, mode, minutes)
            },
        )
    }
    OptionRow(
        label = stringResource(R.string.custom),
        selected = custom,
        onClick = {
            custom = true
            saveCustom()
        },
    )
    if (custom) {
        Row(
            modifier = Modifier.padding(start = 48.dp, top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = hoursText,
                onValueChange = {
                    hoursText = it.filter(Char::isDigit).take(2)
                    saveCustom()
                },
                label = { Text(stringResource(R.string.hours)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(110.dp),
            )
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                value = minutesText,
                onValueChange = {
                    minutesText = it.filter(Char::isDigit).take(2)
                    saveCustom()
                },
                label = { Text(stringResource(R.string.minutes)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(110.dp),
            )
        }
        Text(
            stringResource(R.string.custom_summary, formatDuration(selected)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 48.dp),
        )
    }
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = onChange, enabled = enabled, role = Role.Switch)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * The big picture on the main screen. Tap it: the chicken lays an egg, the cow moos,
 * the milk bottle pours, and the PARVE leaf sways.
 */
@Composable
private fun InteractiveArt(mode: Mode?) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val rotation = remember(mode) { Animatable(0f) }
    val squash = remember(mode) { Animatable(1f) }
    val effect = remember(mode) { Animatable(0f) }
    var showEffect by remember(mode) { mutableStateOf(false) }
    val origin = when (mode) {
        Mode.CHICKEN -> TransformOrigin(0.5f, 1f)
        Mode.DAIRY -> TransformOrigin(0.5f, 0.9f)
        Mode.BEEF -> TransformOrigin.Center
        null -> TransformOrigin(0.25f, 0.95f)
    }

    fun play() {
        if (TimerPrefs.vibrate(context)) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            when (mode) {
                Mode.CHICKEN -> {
                    squash.animateTo(0.82f, tween(140))
                    squash.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 500f))
                }
                Mode.BEEF -> listOf(-8f, 8f, -6f, 6f, -3f, 0f).forEach {
                    rotation.animateTo(it, tween(70))
                }
                Mode.DAIRY -> {
                    rotation.animateTo(-40f, tween(300))
                    delay(1_400)
                    rotation.animateTo(0f, tween(350))
                }
                null -> listOf(12f, -10f, 6f, -4f, 0f).forEach {
                    rotation.animateTo(it, tween(150))
                }
            }
        }
        if (mode != null) {
            scope.launch {
                effect.snapTo(0f)
                showEffect = true
                if (mode == Mode.DAIRY) delay(250) // pour once the bottle has tipped
                effect.animateTo(1f, tween(1_500, easing = LinearEasing))
                showEffect = false
            }
        }
    }

    Box(Modifier.size(width = 240.dp, height = 200.dp), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(mode?.artRes ?: R.drawable.art_leaf),
            contentDescription = stringResource(R.string.art_hint),
            modifier = Modifier
                .size(140.dp)
                .graphicsLayer {
                    rotationZ = rotation.value
                    scaleY = squash.value
                    scaleX = 2f - squash.value
                    transformOrigin = origin
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = stringResource(R.string.art_hint),
                    onClick = { play() },
                ),
        )
        if (showEffect) {
            when (mode) {
                Mode.CHICKEN -> Egg(effect.value)
                Mode.BEEF -> Moo(effect.value)
                Mode.DAIRY -> MilkPour(effect.value)
                null -> Unit
            }
        }
    }
}

/** Fade out during the last quarter of an effect. */
private fun fadeOut(progress: Float, from: Float = 0.75f) =
    if (progress > from) 1f - (progress - from) / (1f - from) else 1f

@Composable
private fun BoxScope.Egg(progress: Float) {
    val drop = (progress / 0.25f).coerceAtMost(1f)
    Image(
        painter = painterResource(R.drawable.art_egg),
        contentDescription = null,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .offset(y = (-40 + 36 * drop).dp)
            .size(width = 30.dp, height = 38.dp)
            .graphicsLayer { alpha = fadeOut(progress) },
    )
}

@Composable
private fun BoxScope.Moo(progress: Float) {
    val pop = (progress / 0.15f).coerceAtMost(1f)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(2.dp, Color(0xFF3B2A26)),
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(y = (-8 * progress).dp)
            .graphicsLayer {
                scaleX = pop
                scaleY = pop
                alpha = fadeOut(progress)
            },
    ) {
        Text(
            stringResource(R.string.moo),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2A26),
        )
    }
}

@Composable
private fun BoxScope.MilkPour(progress: Float) {
    val milk = Color(0xFFF7FBFF)
    val edge = Color(0xFF8DB7E3)
    Canvas(Modifier.matchParentSize()) {
        val alpha = fadeOut(progress, from = 0.85f)
        // Where the tipped bottle's mouth ends up, and the floor under it.
        val mouth = Offset(44.dp.toPx(), 70.dp.toPx())
        val floor = size.height - 8.dp.toPx()
        val r = 5.dp.toPx()
        val outline = Stroke(1.5.dp.toPx())
        for (i in 0 until 6) {
            val t = progress * 1.6f - i * 0.13f
            if (t in 0f..1f) {
                val c = Offset(mouth.x + t * 4.dp.toPx(), mouth.y + t * (floor - mouth.y))
                drawCircle(color = milk, radius = r, center = c, alpha = alpha)
                drawCircle(color = edge, radius = r, center = c, alpha = alpha, style = outline)
            }
        }
        val width = (progress * 1.4f).coerceAtMost(1f) * 56.dp.toPx()
        if (width > 0f) {
            val topLeft = Offset(mouth.x - width / 2, floor - 4.dp.toPx())
            val puddle = Size(width, 9.dp.toPx())
            drawOval(color = milk, topLeft = topLeft, size = puddle, alpha = alpha)
            drawOval(color = edge, topLeft = topLeft, size = puddle, alpha = alpha, style = outline)
        }
    }
}

/** First launch only: explains and requests the two permissions; "המשך" always works. */
@Composable
private fun WelcomeScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    fun notificationsGranted() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    var notificationsOk by remember { mutableStateOf(notificationsGranted()) }
    var exactOk by remember { mutableStateOf(TimerController.canScheduleExact(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notificationsOk = it }
    // Picks up the precise-alarm switch when the user returns from system settings.
    LifecycleResumeEffect(Unit) {
        notificationsOk = notificationsGranted()
        exactOk = TimerController.canScheduleExact(context)
        onPauseOrDispose { }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.art_leaf), null, Modifier.size(120.dp))
            Text(
                stringResource(R.string.welcome_title),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = ParveGreen,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.welcome_text),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionCard(
                    title = stringResource(R.string.perm_notifications_title),
                    description = stringResource(R.string.perm_notifications_desc),
                    button = stringResource(R.string.perm_notifications_button),
                    granted = notificationsOk,
                    onRequest = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PermissionCard(
                    title = stringResource(R.string.perm_exact_title),
                    description = stringResource(R.string.perm_exact_desc),
                    button = stringResource(R.string.perm_exact_button),
                    granted = exactOk,
                    onRequest = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}"),
                            )
                        )
                    },
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.welcome_later),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    TimerPrefs.setWelcomeSeen(context)
                    onDone()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(R.string.welcome_continue), fontSize = 18.sp) }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    button: String,
    granted: Boolean,
    onRequest: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            if (granted) {
                Text(
                    stringResource(R.string.permission_granted),
                    color = ParveGreen,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                OutlinedButton(onClick = onRequest) { Text(button) }
            }
        }
    }
}
