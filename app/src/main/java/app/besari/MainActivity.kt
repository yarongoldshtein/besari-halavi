package app.besari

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
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

private val MeatRed = Color(0xFFC8553D)
private val MilkBlue = Color(0xFF3D7DC8)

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
                var screen by rememberSaveable { mutableStateOf("timer") }
                when (screen) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimerScreen(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    var endTime by remember { mutableLongStateOf(TimerPrefs.endTimeMillis(context)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var durationMin by remember { mutableIntStateOf(TimerPrefs.durationMinutes(context)) }

    LifecycleResumeEffect(Unit) {
        TimerController.restore(context)
        endTime = TimerPrefs.endTimeMillis(context)
        durationMin = TimerPrefs.durationMinutes(context)
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            if (endTime in 1..now) TimerController.finish(context, stoppedEarly = false)
            endTime = TimerPrefs.endTimeMillis(context)
            delay(1_000)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        TimerController.start(context)
        endTime = TimerPrefs.endTimeMillis(context)
    }

    val running = endTime > now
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(if (running) R.drawable.art_meat else R.drawable.art_milk),
                contentDescription = null,
                modifier = Modifier.size(160.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(if (running) R.string.besari else R.string.halavi),
                fontSize = 48.sp,
                fontWeight = FontWeight.Black,
                color = if (running) MeatRed else MilkBlue,
            )
            Spacer(Modifier.height(8.dp))
            if (running) {
                Text(formatRemaining(endTime - now), fontSize = 40.sp, fontWeight = FontWeight.Medium)
                val endText = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(endTime))
                Text(stringResource(R.string.halavi_at, endText), style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(
                    stringResource(R.string.can_eat_dairy),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Spacer(Modifier.height(32.dp))
            if (running) {
                OutlinedButton(
                    onClick = {
                        TimerController.finish(context, stoppedEarly = true)
                        endTime = 0L
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) { Text(stringResource(R.string.stop), fontSize = 18.sp) }
            } else {
                Button(
                    onClick = {
                        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        if (needsPermission) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            TimerController.start(context)
                            endTime = TimerPrefs.endTimeMillis(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MeatRed),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text(stringResource(R.string.start, formatDuration(durationMin)), fontSize = 18.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val saved = TimerPrefs.durationMinutes(context)
    val presetMinutes = TimerPrefs.PRESET_HOURS.map { it * 60 }
    var custom by rememberSaveable { mutableStateOf(saved !in presetMinutes) }
    var selected by rememberSaveable { mutableIntStateOf(saved) }
    var hoursText by rememberSaveable { mutableStateOf((saved / 60).toString()) }
    var minutesText by rememberSaveable { mutableStateOf((saved % 60).toString()) }
    var exactAllowed by remember { mutableStateOf(TimerController.canScheduleExact(context)) }
    var showBesari by remember { mutableStateOf(TimerPrefs.showBesariIcon(context)) }
    var showHalavi by remember { mutableStateOf(TimerPrefs.showHalaviIcon(context)) }

    LifecycleResumeEffect(Unit) {
        exactAllowed = TimerController.canScheduleExact(context)
        onPauseOrDispose { }
    }

    fun saveCustom() {
        val h = hoursText.toIntOrNull()?.coerceIn(0, 48) ?: 0
        val m = minutesText.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val total = (h * 60 + m).coerceAtLeast(1)
        TimerPrefs.setDurationMinutes(context, total)
        selected = total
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
                stringResource(R.string.wait_duration),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            TimerPrefs.PRESET_HOURS.forEach { h ->
                val minutes = h * 60
                OptionRow(
                    label = formatDuration(minutes),
                    selected = !custom && selected == minutes,
                    onClick = {
                        custom = false
                        selected = minutes
                        TimerPrefs.setDurationMinutes(context, minutes)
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
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.applies_next),
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.status_bar),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            SwitchRow(
                title = stringResource(R.string.show_besari_icon),
                description = stringResource(R.string.show_besari_icon_desc),
                checked = showBesari,
                onChange = {
                    showBesari = it
                    TimerPrefs.setShowBesariIcon(context, it)
                    // Re-post a running timer's notification on the matching channel.
                    Notifications.cancelBesari(context)
                    TimerController.restore(context)
                },
            )
            SwitchRow(
                title = stringResource(R.string.show_halavi_icon),
                description = stringResource(R.string.show_halavi_icon_desc),
                checked = showHalavi,
                onChange = {
                    showHalavi = it
                    TimerPrefs.setShowHalaviIcon(context, it)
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
private fun SwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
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
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun formatRemaining(millis: Long): String {
    val total = (millis.coerceAtLeast(0) + 999) / 1000
    return "%d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
}
