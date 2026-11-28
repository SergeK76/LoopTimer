package com.example.looptimer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class SoundOption(
    val title: String,
    val uriString: String?
)

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        TimerService.setUiVisible(true)
    }

    override fun onStop() {
        TimerService.setUiVisible(false)
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsManager(this)

        setContent {
            var themeMode by remember { mutableStateOf(settings.themeMode) }
            var keepScreenOn by remember { mutableStateOf(settings.keepScreenOn) }
            var wakeOnAlert by remember { mutableStateOf(settings.wakeOnAlert) }
            var languageOverride by remember { mutableStateOf(settings.languageOverride) }
            val currentLanguage = languageOverride
                ?: AppLanguage.fromCode(LocalConfiguration.current.locales[0].language)

            LaunchedEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val colorScheme = if (isDarkTheme) darkColorScheme() else lightColorScheme()

            ProvideAppStrings(language = currentLanguage) {
                MaterialTheme(colorScheme = colorScheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        LoopTimerScreen(
                            settings = settings,
                            currentLanguage = currentLanguage,
                            languageOverride = languageOverride,
                            onLanguageChange = { lang ->
                                languageOverride = lang
                                settings.languageOverride = lang
                            },
                            themeMode = themeMode,
                            onThemeChange = {
                                themeMode = it
                                settings.themeMode = it
                            },
                            keepScreenOn = keepScreenOn,
                            onKeepScreenOnToggle = {
                                keepScreenOn = it
                                settings.keepScreenOn = it
                            },
                            wakeOnAlert = wakeOnAlert,
                            onWakeOnAlertToggle = {
                                wakeOnAlert = it
                                settings.wakeOnAlert = it
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoopTimerScreen(
    settings: SettingsManager,
    currentLanguage: AppLanguage,
    languageOverride: AppLanguage?,
    onLanguageChange: (AppLanguage?) -> Unit,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnToggle: (Boolean) -> Unit,
    wakeOnAlert: Boolean,
    onWakeOnAlertToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val timerState by TimerService.state.collectAsState()
    val isWaitingForConfirmation = timerState.isRunning && timerState.isWaitingOk

    fun confirmLap() {
        val okIntent = Intent(context, TimerService::class.java).apply {
            action = TimerService.ACTION_OK
        }
        context.startService(okIntent)
    }

    var hours by remember { mutableIntStateOf(settings.hours) }
    var minutes by remember { mutableIntStateOf(settings.minutes) }
    var seconds by remember { mutableIntStateOf(settings.seconds) }

    var vibrateEnabled by remember { mutableStateOf(settings.vibrateEnabled) }
    var soundEnabled by remember { mutableStateOf(settings.soundEnabled) }
    var flashEnabled by remember { mutableStateOf(settings.flashEnabled) }
    var displayMode by remember { mutableStateOf(settings.displayMode) }
    var ringtoneTitle by remember { mutableStateOf(settings.getRingtoneTitle(context, strings)) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var presetSeconds by remember { mutableStateOf(DEFAULT_PRESETS.indices.map(settings::getPresetSeconds)) }
    var editingPreset by rememberSaveable { mutableStateOf<Int?>(null) }
    var recentSeconds by remember { mutableStateOf(settings.getRecentSeconds()) }

    LaunchedEffect(currentLanguage, settings.ringtoneUri, settings.customRingtoneTitle) {
        ringtoneTitle = settings.getRingtoneTitle(context, strings)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
        }
    }

    fun triggerTestBlink() {
        scope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                    val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                        cameraManager.getCameraCharacteristics(id)
                            .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                    } ?: return@withContext
                    cameraManager.setTorchMode(cameraId, true)
                    delay(140L)
                    cameraManager.setTorchMode(cameraId, false)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun applyTime(h: Int, m: Int, s: Int) {
        hours = h
        minutes = m
        seconds = s
        settings.hours = h
        settings.minutes = m
        settings.seconds = s
    }

    val presets: @Composable () -> Unit = {
        if (!timerState.isRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetSeconds.forEachIndexed { index, duration ->
                    PresetChip(
                        label = formatDuration(duration * 1000L),
                        editLabel = strings.editPreset,
                        modifier = Modifier.weight(1f),
                        onClick = { applyTime(duration / 3600, duration / 60 % 60, duration % 60) },
                        onEdit = { editingPreset = index }
                    )
                }
            }
            // История: 4 последних запуска, самый старый справа
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (slot in 0 until 4) {
                    val duration = recentSeconds.getOrNull(slot)
                    RecentChip(
                        label = duration?.let { formatDuration(it * 1000L) },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (duration != null) applyTime(duration / 3600, duration / 60 % 60, duration % 60)
                        }
                    )
                }
            }
        }
    }

    val timerCard: @Composable (Dp, Boolean, TextUnit, Dp) -> Unit = { orbitDiameter, wide, digitSize, pickerHeight ->
        val cardPadding = if (wide) 12.dp else 20.dp
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (timerState.isRunning && displayMode == DisplayMode.ORBIT_3D) {
                            starFieldModifier(
                                animated = !timerState.isPaused && !timerState.isWaitingOk,
                                lap = timerState.lapCount
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(cardPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (timerState.isRunning) {
                    val progress = if (timerState.totalIntervalMillis > 0L) {
                        (timerState.remainingMillis.toFloat() / timerState.totalIntervalMillis.toFloat())
                            .coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val lapLabel = when {
                        timerState.isWaitingOk -> "${strings.waitingOkPrefix}${timerState.lapCount}"
                        timerState.isPaused -> "${strings.lapPrefix}${timerState.lapCount} • ${strings.pausedStatus}"
                        else -> "${strings.lapPrefix}${timerState.lapCount}"
                    }

                    val remainingText = formatDuration(((timerState.remainingMillis + 999L) / 1000L) * 1000L)

                    val countdown: @Composable () -> Unit = {
                        if (displayMode == DisplayMode.ORBIT_3D) {
                            Orbit3DCountdown(
                                remainingText = remainingText,
                                lapText = lapLabel,
                                progress = progress,
                                isWaitingOk = timerState.isWaitingOk,
                                canSpark = !timerState.isPaused && !timerState.isWaitingOk,
                                diameter = orbitDiameter,
                                digitSize = if (remainingText.length > 5) digitSize * 0.75f else digitSize
                            )
                        } else {
                            Text(
                                text = lapLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (timerState.isWaitingOk)
                                    MaterialTheme.colorScheme.error
                                else
                                    MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = remainingText,
                                fontSize = if (wide) digitSize else 56.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    val elapsed = formatDuration(timerState.totalElapsedMillis)
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.width(orbitDiameter),
                                contentAlignment = Alignment.Center
                            ) { countdown() }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.totalElapsed,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = elapsed,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        countdown()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${strings.totalElapsed}: $elapsed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WheelPickerColumn(
                            label = strings.hours,
                            value = hours,
                            range = 0..23,
                            textColor = MaterialTheme.colorScheme.onSurface.toArgb(),
                            pickerHeight = pickerHeight,
                            onValueChange = { newVal ->
                                hours = newVal
                                settings.hours = newVal
                            }
                        )
                        WheelColon(pickerHeight)
                        WheelPickerColumn(
                            label = strings.minutes,
                            value = minutes,
                            range = 0..59,
                            textColor = MaterialTheme.colorScheme.onSurface.toArgb(),
                            pickerHeight = pickerHeight,
                            onValueChange = { newVal ->
                                minutes = newVal
                                settings.minutes = newVal
                            }
                        )
                        WheelColon(pickerHeight)
                        WheelPickerColumn(
                            label = strings.seconds,
                            value = seconds,
                            range = 0..59,
                            textColor = MaterialTheme.colorScheme.onSurface.toArgb(),
                            pickerHeight = pickerHeight,
                            onValueChange = { newVal ->
                                seconds = newVal
                                settings.seconds = newVal
                            }
                        )
                    }
                }
            }
        }
    }

    val timerControls: @Composable () -> Unit = {
        val totalMillis = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L

        if (timerState.isRunning) {
            val (icon, label) = when {
                isWaitingForConfirmation -> Icons.Default.Check to strings.okButton
                timerState.isPaused -> Icons.Default.PlayArrow to strings.resumeButton
                else -> Icons.Default.Pause to strings.pauseButton
            }
            Button(
                onClick = {
                    if (isWaitingForConfirmation) {
                        confirmLap()
                    } else {
                        val intent = Intent(context, TimerService::class.java).setAction(
                            if (timerState.isPaused) TimerService.ACTION_RESUME else TimerService.ACTION_PAUSE
                        )
                        context.startService(intent)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { showStopDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.stopButton, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Button(
                onClick = {
                    val startIntent = Intent(context, TimerService::class.java).apply {
                        action = TimerService.ACTION_START
                        putExtra(TimerService.EXTRA_INTERVAL_MS, totalMillis)
                    }
                    ContextCompat.startForegroundService(context, startIntent)
                    recentSeconds = settings.addRecentSeconds((totalMillis / 1000L).toInt())
                },
                enabled = totalMillis > 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.startButton, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    BackHandler(enabled = showSettings) {
        showSoundSheet = false
        showSettings = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (showSettings) strings.settingsTitle else "LoopTimer",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    if (showSettings) {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                        }
                    }
                },
                actions = {
                    if (!showSettings) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, contentDescription = strings.settingsTitle)
                        }
                    } else if (isWaitingForConfirmation) {
                        Button(onClick = ::confirmLap, modifier = Modifier.padding(end = 8.dp)) {
                            Text(strings.okButton)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (showSettings) {
            val appearanceSettings: @Composable () -> Unit = {
                SettingsSectionLabel(strings.appearanceSection)
                SettingsChoice(
                    label = strings.themeLabel,
                    icon = Icons.Default.Palette,
                    options = listOf(strings.systemDefault, strings.lightTheme, strings.darkTheme),
                    selected = themeMode.ordinal,
                    enabled = !isWaitingForConfirmation,
                    onSelect = { onThemeChange(ThemeMode.entries[it]) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                ListItem(
                    headlineContent = { Text(strings.animationTitle) },
                    supportingContent = {
                        Text(
                            if (displayMode == DisplayMode.ORBIT_3D)
                                strings.animationOrbit3d
                            else
                                strings.animationClassic
                        )
                    },
                    leadingContent = {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                    },
                    trailingContent = {
                        Switch(
                            checked = displayMode == DisplayMode.ORBIT_3D,
                            onCheckedChange = { is3d ->
                                val mode = if (is3d) DisplayMode.ORBIT_3D else DisplayMode.CLASSIC
                                displayMode = mode
                                settings.displayMode = mode
                            }
                        )
                    }
                )
            }

            val signalSettings: @Composable () -> Unit = {
                SettingsSectionLabel(strings.signalSection)

                ListItem(
                    headlineContent = { Text(strings.soundTitle) },
                    supportingContent = { Text(ringtoneTitle) },
                    leadingContent = {
                        Icon(Icons.Default.Notifications, contentDescription = null)
                    },
                    // Нажатие на строку — выбор мелодии, переключатель — звук вкл/выкл
                    // Стрелка показывает, что строка открывает выбор; черта отделяет выключатель
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            VerticalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp).height(28.dp)
                            )
                            Switch(
                                checked = soundEnabled,
                                onCheckedChange = { enabled ->
                                    soundEnabled = enabled
                                    settings.soundEnabled = enabled
                                }
                            )
                        }
                    },
                    modifier = Modifier.clickable {
                        showSoundSheet = true
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                ListItem(
                    headlineContent = { Text(strings.vibrateTitle) },
                    supportingContent = { Text(strings.vibrateSubtitle) },
                    leadingContent = {
                        Icon(Icons.Default.Settings, contentDescription = null)
                    },
                    trailingContent = {
                        Switch(
                            checked = vibrateEnabled,
                            onCheckedChange = { enabled ->
                                vibrateEnabled = enabled
                                settings.vibrateEnabled = enabled
                                if (enabled) {
                                    vibrateTestPulse(context)
                                }
                            }
                        )
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                ListItem(
                    headlineContent = { Text(strings.flashTitle) },
                    supportingContent = { Text(strings.flashSubtitle) },
                    leadingContent = {
                        Icon(Icons.Default.FlashlightOn, contentDescription = null)
                    },
                    trailingContent = {
                        Switch(
                            checked = flashEnabled,
                            onCheckedChange = { enabled ->
                                flashEnabled = enabled
                                settings.flashEnabled = enabled
                                if (enabled) {
                                    triggerTestBlink()
                                }
                            }
                        )
                    }
                )
            }

            val screenAndLanguageSettings: @Composable () -> Unit = {
                SettingsSectionLabel(strings.screenSection)

                ListItem(
                    headlineContent = { Text(strings.wakeScreenTitle) },
                    supportingContent = { Text(strings.wakeScreenSubtitle) },
                    leadingContent = {
                        Icon(Icons.Default.Notifications, contentDescription = null)
                    },
                    trailingContent = {
                        Switch(
                            checked = wakeOnAlert,
                            onCheckedChange = onWakeOnAlertToggle
                        )
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                ListItem(
                    headlineContent = { Text(strings.keepScreenOnTitle) },
                    supportingContent = { Text(strings.keepScreenOnSubtitle) },
                    leadingContent = {
                        Icon(Icons.Default.Settings, contentDescription = null)
                    },
                    trailingContent = {
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = onKeepScreenOnToggle
                        )
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsChoice(
                    label = strings.languageLabel,
                    icon = Icons.Default.Language,
                    options = listOf(strings.systemDefault) + AppLanguage.entries.map { it.nativeName },
                    selected = languageOverride?.let { it.ordinal + 1 } ?: 0,
                    enabled = !isWaitingForConfirmation,
                    onSelect = { onLanguageChange(AppLanguage.entries.getOrNull(it - 1)) }
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val scrollModifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
                if (maxWidth >= 600.dp && maxWidth > maxHeight) {
                    Row(
                        modifier = scrollModifier.padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            appearanceSettings()
                            screenAndLanguageSettings()
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            signalSettings()
                        }
                    }
                } else {
                    Column(modifier = scrollModifier) {
                        appearanceSettings()
                        signalSettings()
                        screenAndLanguageSettings()
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp)
            ) {
                val wideLayout = maxWidth >= 568.dp && maxWidth > maxHeight
                if (wideLayout) {
                    val expanded = maxWidth >= 800.dp
                    val cardWidth = (maxWidth - 16.dp) / 2
                    val orbitDiameter = minOf(
                        (maxHeight - 60.dp).coerceIn(96.dp, 264.dp),
                        (cardWidth - 36.dp) * 0.62f
                    )
                    val preferredDigits = if (expanded) 38.4f else 28f
                    val digitSize = minOf(preferredDigits, orbitDiameter.value * 0.21f).sp
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            timerCard(orbitDiameter, true, digitSize, 140.dp)
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = if (expanded) Modifier.widthIn(max = 240.dp).fillMaxWidth()
                                    else Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                presets()
                                timerControls()
                            }
                        }
                    }
                } else {
                    // Барабан на 30% выше прежнего
                    val pickerHeight = (maxHeight * 0.38f * 1.3f).coerceIn(182.dp, 312.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 2.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (timerState.isRunning) Arrangement.spacedBy(18.dp)
                            else Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                    ) {
                        presets()
                        timerCard(264.dp, false, 36.sp, pickerHeight)
                        timerControls()
                    }
                }
            }
        }
    }

    editingPreset?.takeUnless { timerState.isRunning }?.let { index ->
        PresetEditor(
            initialSeconds = presetSeconds[index],
            onDismiss = { editingPreset = null },
            onSave = { duration ->
                settings.setPresetSeconds(index, duration)
                presetSeconds = presetSeconds.toMutableList().also { it[index] = duration }
                editingPreset = null
            }
        )
    }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text(strings.stopDialogTitle) },
            text = { Text(strings.stopDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStopDialog = false
                        val stopIntent = Intent(context, TimerService::class.java).apply {
                            action = TimerService.ACTION_STOP
                        }
                        context.startService(stopIntent)
                    }
                ) {
                    Text(strings.stopButton, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showSoundSheet) {
        SoundBrowserSheet(
            settings = settings,
            currentTitle = ringtoneTitle,
            onConfirmLap = if (isWaitingForConfirmation) ::confirmLap else null,
            onDismiss = { showSoundSheet = false },
            onSelected = { title, uriStr ->
                settings.ringtoneUri = uriStr
                settings.customRingtoneTitle = title
                ringtoneTitle = title
                showSoundSheet = false
            }
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingsChoice(
    label: String,
    icon: ImageVector,
    options: List<String>,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit
) {
    var expanded by remember(enabled) { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(label) },
        supportingContent = { Text(options[selected]) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        modifier = Modifier.clickable(enabled = enabled) { expanded = true }
    )
    if (expanded) {
        Dialog(onDismissRequest = { expanded = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(label, style = MaterialTheme.typography.headlineSmall)
                    }
                    val listHeight = LocalConfiguration.current.screenHeightDp.dp * 0.60f
                    Column(
                        modifier = Modifier.heightIn(max = listHeight).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        options.forEachIndexed { index, option ->
                            Surface(
                                onClick = {
                                    expanded = false
                                    onSelect(index)
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (index == selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(option, modifier = Modifier.weight(1f))
                                    if (index == selected) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val ORBIT_TILT_DEGREES = -18f
// Размер шара относительно области рисования
private const val ORBIT_RADIUS_FACTOR = 0.38f
// Наклонный овал, по которому летает шарик: на 10% больше исходного
private const val ORBIT_ELLIPSE_SCALE = 1.1f
// Россыпь звёзд: сетка 10×8 с случайным сдвигом в каждой ячейке — звёзды покрывают всю карточку
// равномерно, без пустых дыр и кучек. Порядок перемешан, чтобы на узком экране брать первые 50.
private fun generateStars(seed: Int): List<Offset> {
    val random = Random(seed)
    val cols = 10
    val rows = 8
    return List(cols * rows) { cell ->
        val x = (cell % cols + 0.1f + random.nextFloat() * 0.8f) / cols
        val y = (cell / cols + 0.1f + random.nextFloat() * 0.8f) / rows
        Offset(0.02f + x * 0.96f, 0.02f + y * 0.96f)
    }.shuffled(random)
}

@Composable
private fun starFieldModifier(animated: Boolean, lap: Int): Modifier {
    // Новая россыпь при каждом запуске таймера; на паузе, смене круга и повороте экрана — та же
    val starSeed = rememberSaveable { Random.nextInt() }
    val cardStars = remember(starSeed) { generateStars(starSeed) }
    var phaseStep by remember { mutableIntStateOf(0) }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(animated, windowFocused) {
        if (!animated || !windowFocused) return@LaunchedEffect

        // 20 кадров в секунду хватает для плавного мерцания; счётчик идёт по кругу раз в час
        while (true) {
            delay(50L)
            phaseStep = (phaseStep + 1) % 72_000
        }
    }

    // Падающая звезда: раз в 10–20 секунд короткий росчерк по фону. На паузе не появляется.
    val shooting = remember { Animatable(1f) }
    var shotFrom by remember { mutableStateOf(Offset.Zero) }
    var shotAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated, windowFocused) {
        if (!animated || !windowFocused) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(10_000L, 20_000L))
            shotFrom = Offset(0.1f + Random.nextFloat() * 0.6f, 0.05f + Random.nextFloat() * 0.35f)
            shotAngle = Math.toRadians(20.0 + Random.nextDouble() * 25.0).toFloat()
            shooting.snapTo(0f)
            shooting.animateTo(1f, tween(durationMillis = 900, easing = LinearOutSlowInEasing))
        }
    }

    // Волна яркости от центра при новом круге
    val wave = remember { Animatable(1f) }
    var seenLap by remember { mutableIntStateOf(lap) }
    LaunchedEffect(lap) {
        if (lap > seenLap) {
            wave.snapTo(0f)
            wave.animateTo(1f, tween(durationMillis = 1400, easing = FastOutSlowInEasing))
        }
        seenLap = lap
    }

    return Modifier.drawBehind {
        val count = if (size.width >= 360.dp.toPx()) 60 else 38 // из 80 перемешанных: остаются равномерно
        val time = phaseStep * 0.05f // секунды
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxDistance = center.getDistance()
        val waveProgress = wave.value
        val waveRadius = waveProgress * maxDistance * 1.15f
        val waveWidth = 48.dp.toPx()
        repeat(count) { index ->
            val star = cardStars[index]
            val position = Offset(star.x * size.width, star.y * size.height)
            // Четыре размера (порядок звёзд перемешан, поэтому распределение случайное):
            // 5% крупные, 15% средние, 30% мелкие, 50% совсем мелкие
            val tier = when (index % 20) {
                0 -> 3
                in 1..3 -> 2
                in 4..9 -> 1
                else -> 0
            }
            // Мерцание только у средних и крупных: две волны с разной частотой дают неровный ритм
            // 1–3 секунды, у каждой звезды свой. Мелкие висят неподвижно.
            val flicker = if (tier >= 2) {
                val f1 = 0.35f + ((index * 37) % 100) / 100f * 0.5f
                val f2 = 0.9f + ((index * 61) % 100) / 100f * 0.7f
                val wave1 = sin(2f * PI.toFloat() * f1 * time + index * 1.7f)
                val wave2 = sin(2f * PI.toFloat() * f2 * time + index * 2.9f)
                0.6f * wave1 + 0.4f * wave2 // от -1 до 1
            } else {
                0f
            }
            val boost = if (waveProgress < 1f) {
                val d = ((position - center).getDistance() - waveRadius) / waveWidth
                exp(-d * d) * (1f - waveProgress * 0.6f)
            } else {
                0f
            }
            val baseOpacity = when (tier) {
                3 -> 0.95f * (0.7f + 0.3f * flicker) // 40–100%
                2 -> 0.85f * (0.7f + 0.3f * flicker)
                1 -> 0.35f + (index % 3) * 0.05f
                else -> 0.2f + (index % 4) * 0.05f
            }
            val opacity = (baseOpacity + boost * 0.6f).coerceIn(0f, 1f)
            val radius = when (tier) {
                3 -> 1.8.dp.toPx()
                2 -> 1.3.dp.toPx()
                1 -> 0.95.dp.toPx()
                else -> 0.65.dp.toPx()
            }
            drawCircle(
                color = Color(0xFFE0EAFF).copy(alpha = opacity),
                radius = radius * (1f + boost * 0.9f) * (1f + 0.12f * flicker),
                center = position
            )

            // Крупные изредка дают короткий блик-крестик: раз в 6–11 секунд на 0,6 секунды
            if (tier == 3) {
                val cycle = 6f + (index % 5) * 1.2f
                val local = (time + index * 2.3f) % cycle
                if (local < 0.6f) {
                    val glint = sin(PI.toFloat() * local / 0.6f)
                    val ray = radius * (2.5f + 4.5f * glint)
                    val rayColor = Color.White.copy(alpha = 0.75f * glint)
                    val stroke = 0.7.dp.toPx()
                    drawLine(rayColor, position - Offset(ray, 0f), position + Offset(ray, 0f), stroke, StrokeCap.Round)
                    drawLine(rayColor, position - Offset(0f, ray), position + Offset(0f, ray), stroke, StrokeCap.Round)
                }
            }
        }

        val shot = shooting.value
        if (shot < 1f) {
            val direction = Offset(cos(shotAngle), sin(shotAngle))
            val travel = size.width * 0.35f
            val head = Offset(shotFrom.x * size.width, shotFrom.y * size.height) + direction * (travel * shot)
            val tail = head - direction * (70.dp.toPx() * (1f - shot * 0.5f))
            val fade = if (shot < 0.15f) shot / 0.15f else (1f - shot) / 0.85f
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0xFFE0EAFF).copy(alpha = 0.8f * fade)),
                    start = tail,
                    end = head
                ),
                start = tail,
                end = head,
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f * fade),
                radius = 1.4.dp.toPx(),
                center = head
            )
        }
    }
}

private fun orbitBallPosition(center: Offset, radius: Float, angle: Float): Offset {
    val phase = Math.toRadians(angle.toDouble())
    val tilt = Math.toRadians(ORBIT_TILT_DEGREES.toDouble())
    val x = radius * 1.12f * ORBIT_ELLIPSE_SCALE * cos(phase)
    val y = radius * 0.42f * ORBIT_ELLIPSE_SCALE * sin(phase)
    return center + Offset(
        (x * cos(tilt) - y * sin(tilt)).toFloat(),
        (x * sin(tilt) + y * cos(tilt)).toFloat()
    )
}

@Composable
fun Orbit3DCountdown(
    remainingText: String,
    lapText: String,
    progress: Float,
    isWaitingOk: Boolean,
    canSpark: Boolean,
    diameter: Dp,
    digitSize: TextUnit
) {
    val scope = rememberCoroutineScope()
    val sparkProgress = remember { Animatable(1f) }
    var sparkOrigin by remember { mutableStateOf(Offset.Zero) }
    var sparkJob by remember { mutableStateOf<Job?>(null) }
    val infiniteTransition = rememberInfiniteTransition(label = "orbit3d")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isWaitingOk) 450 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val orbitAngle = remember { mutableFloatStateOf(0f) }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(canSpark, windowFocused) {
        if (!windowFocused) return@LaunchedEffect

        val orbitPeriodNs = if (canSpark) 8_000_000_000f else 32_000_000_000f
        var previous = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val advance = (frame - previous) / orbitPeriodNs
            orbitAngle.floatValue = (orbitAngle.floatValue + advance * 360f) % 360f
            previous = frame
        }
    }

    val primaryColor = if (isWaitingOk) Color(0xFFEF4444) else Color(0xFF38BDF8)
    val secondaryColor = if (isWaitingOk) Color(0xFFF97316) else Color(0xFF34D399)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(diameter + 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.size(diameter).pointerInput(canSpark) {
                if (!canSpark) return@pointerInput

                detectTapGestures { tap ->
                    val center = Offset(size.width / 2f, size.height / 2f + 6f)
                    val radius = minOf(size.width, size.height) * ORBIT_RADIUS_FACTOR
                    val ball = orbitBallPosition(center, radius, orbitAngle.value)
                    if ((tap - ball).getDistance() <= 24.dp.toPx()) {
                        sparkJob?.cancel()
                        sparkJob = scope.launch {
                            sparkOrigin = ball
                            sparkProgress.snapTo(0f)
                            sparkProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(570, easing = LinearOutSlowInEasing)
                            )
                        }
                    }
                }
            }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f + 6f
            val baseRadius = minOf(w, h) * ORBIT_RADIUS_FACTOR
            val radius = baseRadius * (if (isWaitingOk) pulse else 1f)

            drawOval(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(cx - radius * 0.85f, cy + radius * 0.72f),
                size = Size(radius * 1.7f, radius * 0.34f)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.18f),
                        Color(0xFF0F172A).copy(alpha = 0.85f),
                        Color(0xFF020617).copy(alpha = 0.95f)
                    ),
                    center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
                    radius = radius * 1.15f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 14f, cap = StrokeCap.Round)
            )

            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(secondaryColor, primaryColor, secondaryColor)
                ),
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 14f, cap = StrokeCap.Round)
            )

            rotate(degrees = ORBIT_TILT_DEGREES, pivot = Offset(cx, cy)) {
                drawOval(
                    color = primaryColor.copy(alpha = 0.35f),
                    topLeft = Offset(cx - radius * 1.12f * ORBIT_ELLIPSE_SCALE, cy - radius * 0.42f * ORBIT_ELLIPSE_SCALE),
                    size = Size(radius * 2.24f * ORBIT_ELLIPSE_SCALE, radius * 0.84f * ORBIT_ELLIPSE_SCALE),
                    style = Stroke(width = 3f)
                )
            }
            val ball = orbitBallPosition(Offset(cx, cy), radius, orbitAngle.value)
            drawCircle(color = Color.White, radius = 7f, center = ball)
            drawCircle(color = primaryColor.copy(alpha = 0.45f), radius = 14f, center = ball)

            val burst = sparkProgress.value
            if (canSpark && burst < 1f) {
                val fade = 1f - burst
                val reach = 8.dp.toPx() + burst * 36.dp.toPx()
                repeat(8) { index ->
                    val angle = index * Math.PI / 4
                    val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                    val distance = reach * if (index % 2 == 0) 1f else 0.72f
                    val tip = sparkOrigin + direction * distance
                    val tail = tip - direction * (5.dp.toPx() * fade)
                    val color = if (index % 2 == 0) Color.White else secondaryColor
                    drawLine(
                        color = color.copy(alpha = fade),
                        start = tail,
                        end = tip,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = lapText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 13.sp,
                color = primaryColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = remainingText,
                fontSize = digitSize,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundBrowserSheet(
    settings: SettingsManager,
    currentTitle: String,
    onConfirmLap: (() -> Unit)?,
    onDismiss: () -> Unit,
    onSelected: (String, String?) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var previewRingtone by remember { mutableStateOf<Ringtone?>(null) }
    var playingUri by remember { mutableStateOf<String?>(null) }

    val soundOptions = remember(strings) {
        val list = mutableListOf<SoundOption>()
        val manager = RingtoneManager(context).apply {
            setType(
                RingtoneManager.TYPE_ALARM or
                    RingtoneManager.TYPE_NOTIFICATION or
                    RingtoneManager.TYPE_RINGTONE
            )
        }
        val cursor = try {
            manager.cursor
        } catch (_: Exception) {
            null
        }
        if (cursor != null && cursor.moveToFirst()) {
            val seenUris = mutableSetOf<String>()
            do {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: continue
                val uri = manager.getRingtoneUri(cursor.position)?.toString() ?: continue
                if (seenUris.add(uri)) {
                    list.add(SoundOption(title = title, uriString = uri))
                }
            } while (cursor.moveToNext())
        }
        list
    }

    var selectedTitle by remember { mutableStateOf(currentTitle) }
    var selectedUri by remember {
        mutableStateOf(
            settings.ringtoneUri
        )
    }

    fun stopPreview() {
        try {
            previewPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            previewPlayer = null
        }
        try {
            previewRingtone?.stop()
        } catch (_: Exception) {
        } finally {
            previewRingtone = null
        }
        playingUri = null
    }

    fun playPreview(uriString: String?) {
        val wasSamePlaying = !uriString.isNullOrBlank() && playingUri == uriString
        stopPreview()
        if (uriString.isNullOrBlank() || wasSamePlaying) return

        val uri = Uri.parse(uriString)
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = false
                setOnCompletionListener {
                    playingUri = null
                }
                prepare()
                start()
            }
            previewPlayer = mp
            playingUri = uriString
        } catch (_: Exception) {
            stopPreview()
            try {
                val rt = RingtoneManager.getRingtone(context, uri)
                if (rt != null) {
                    rt.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                    rt.play()
                    previewRingtone = rt
                    playingUri = uriString
                }
            } catch (_: Exception) {
                stopPreview()
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            val fileName = resolveFileName(context, uri) ?: strings.customAudioFile
            val uriStr = uri.toString()
            selectedTitle = fileName
            selectedUri = uriStr
            playPreview(uriStr)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopPreview()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onConfirmLap != null) {
                Button(
                    onClick = {
                        stopPreview()
                        onConfirmLap()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.okButton)
                }
            }

            Text(
                text = strings.soundSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.soundSheetHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = {
                    stopPreview()
                    filePickerLauncher.launch(arrayOf("audio/*"))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.pickFromDevice)
            }

            if (selectedUri != null && soundOptions.none { it.uriString == selectedUri }) {
                val isPlayingCustom = playingUri == selectedUri
                ListItem(
                    headlineContent = { Text(selectedTitle, fontWeight = FontWeight.SemiBold) },
                    supportingContent = {
                        Text(if (isPlayingCustom) strings.playingNow else strings.customAudioFile)
                    },
                    leadingContent = {
                        RadioButton(
                            selected = true,
                            onClick = { playPreview(selectedUri) }
                        )
                    },
                    trailingContent = {
                        IconButton(onClick = { playPreview(selectedUri) }) {
                            Icon(
                                imageVector = if (isPlayingCustom) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = strings.previewAction
                            )
                        }
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.clickable {
                        playPreview(selectedUri)
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                items(soundOptions) { item ->
                    val isSelected = if (item.uriString == null) {
                        selectedUri == null
                    } else {
                        item.uriString == selectedUri
                    }
                    val isPlayingThis = !item.uriString.isNullOrBlank() && playingUri == item.uriString

                    ListItem(
                        headlineContent = {
                            Text(
                                text = item.title,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        supportingContent = if (isPlayingThis) {
                            { Text(strings.playingNow, color = MaterialTheme.colorScheme.primary) }
                        } else {
                            null
                        },
                        leadingContent = {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedTitle = item.title
                                    selectedUri = item.uriString
                                    playPreview(item.uriString)
                                }
                            )
                        },
                        trailingContent = {
                            if (item.uriString != null) {
                                IconButton(
                                    onClick = {
                                        selectedTitle = item.title
                                        selectedUri = item.uriString
                                        playPreview(item.uriString)
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = strings.previewAction,
                                        tint = if (isPlayingThis)
                                            MaterialTheme.colorScheme.primary
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        modifier = Modifier.clickable {
                            selectedTitle = item.title
                            selectedUri = item.uriString
                            playPreview(item.uriString)
                        }
                    )
                    HorizontalDivider()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        stopPreview()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = {
                        stopPreview()
                        onSelected(selectedTitle, selectedUri)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.select, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun resolveFileName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                cursor.getString(nameIndex)
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun vibrateTestPulse(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val effect = VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, audioAttrs)
        }
    } catch (_: Exception) {
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetChip(
    label: String,
    editLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).combinedClickable(
                onLongClickLabel = editLabel,
                onLongClick = onEdit,
                onClick = onClick
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = if (label.length > 5) 10.sp else 12.sp)
        }
    }
}

@Composable
private fun PresetEditor(
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    var hours by rememberSaveable { mutableIntStateOf(initialSeconds / 3600) }
    var minutes by rememberSaveable { mutableIntStateOf(initialSeconds / 60 % 60) }
    var seconds by rememberSaveable { mutableIntStateOf(initialSeconds % 60) }
    val duration = hours * 3600 + minutes * 60 + seconds

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editPreset) },
        text = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                WheelPickerColumn(strings.hours, hours, 0..23, textColor, pickerWidth = 60.dp) { hours = it }
                WheelPickerColumn(strings.minutes, minutes, 0..59, textColor, pickerWidth = 60.dp) { minutes = it }
                WheelPickerColumn(strings.seconds, seconds, 0..59, textColor, pickerWidth = 60.dp) { seconds = it }
            }
        },
        confirmButton = {
            TextButton(enabled = duration > 0, onClick = { onSave(duration) }) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun RecentChip(
    label: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (label == null) 0.35f else 1f)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                .then(if (label != null) Modifier.clickable(onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (label != null) {
                Text(label, fontWeight = FontWeight.SemiBold, fontSize = if (label.length > 5) 10.sp else 12.sp)
            }
        }
    }
}

// Двоеточие между барабанами: та же надпись-пустышка сверху, что у барабана,
// поэтому оно стоит ровно на оси выбранных чисел.
@Composable
private fun WheelColon(pickerHeight: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(" ", style = MaterialTheme.typography.labelMedium)
        Box(modifier = Modifier.height(pickerHeight), contentAlignment = Alignment.Center) {
            Text(":", fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

// Барабан выбора: выбранное число по центру, соседние уменьшаются и тускнеют —
// третье от центра совсем мелкое, для эффекта удаления.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WheelPickerColumn(
    label: String,
    value: Int,
    range: IntRange,
    textColor: Int,
    pickerWidth: Dp = 76.dp,
    pickerHeight: Dp = 140.dp,
    onValueChange: (Int) -> Unit
) {
    // Шаг подбираем так, чтобы по высоте влезало ровно по три числа с каждой стороны от центра
    val itemHeight = maxOf(38.dp, pickerHeight / 7)
    val count = range.last - range.first + 1
    val total = count * 1000 // «бесконечная» прокрутка по кругу, как было
    fun indexFor(v: Int, near: Int) = near - Math.floorMod(near - (v - range.first), count)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = indexFor(value, total / 2)
    )
    val fling = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    val color = Color(textColor)
    val sidePadding = ((pickerHeight - itemHeight) / 2).coerceAtLeast(0.dp)

    fun centeredIndex(): Int? {
        val info = listState.layoutInfo
        val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
        return info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - center) }?.index
    }

    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    // Число в центре сменилось — сразу сообщаем (раньше ждали остановки и сравнивали со старым значением)
    LaunchedEffect(listState) {
        snapshotFlow { centeredIndex() }.collect { idx ->
            if (idx != null) {
                val v = range.first + idx % count
                if (v != currentValue) currentOnChange(v)
            }
        }
    }
    // Значение поменяли снаружи (пресет, история) — докручиваем барабан
    LaunchedEffect(value) {
        val current = centeredIndex() ?: return@LaunchedEffect
        if (range.first + current % count != value && !listState.isScrollInProgress) {
            listState.scrollToItem(indexFor(value, current + count / 2))
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyColumn(
            state = listState,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = sidePadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(pickerWidth).height(pickerHeight)
        ) {
            items(total) { index ->
                val itemValue = range.first + index % count
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clickable { scope.launch { listState.animateScrollToItem(index) } }
                        .graphicsLayer {
                            val info = listState.layoutInfo
                            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            val distance = if (item == null) 3f
                                else kotlin.math.abs(item.offset + item.size / 2f - center) / item.size
                            // база 32sp: центр ≈48sp, 1-й ряд ≈28sp, 2-й ≈22sp, 3-й ≈13sp, 4-го нет
                            val scale = when {
                                distance <= 1f -> 1.5f - 0.62f * distance
                                distance <= 2f -> 0.88f - 0.18f * (distance - 1f)
                                else -> (0.7f - 0.28f * (distance - 2f)).coerceAtLeast(0.3f)
                            }
                            scaleX = scale
                            scaleY = scale
                            alpha = if (distance > 3.4f) 0f else (1f - 0.25f * distance).coerceIn(0.15f, 1f)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format("%02d", itemValue),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
