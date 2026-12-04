package io.github.sergek76.looptimer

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
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.DocumentsContract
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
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
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import java.time.Instant
import java.time.temporal.WeekFields
import androidx.core.text.util.LocalePreferences
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.time.ZoneId
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.Checkbox
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.derivedStateOf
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
        // Процесс выгружали, а служба сама не поднялась — сессия сохранена: поднимаем её при открытии
        if (!TimerService.state.value.isRunning && SettingsManager(this).loadSession() != null) {
            try {
                startService(Intent(this, TimerService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    // Один раз при первом запуске: системный вопрос «разрешить работу без ограничений батареи».
    // Без этого Huawei и другие прошивки в режиме экономии усыпляют таймер при погашенном экране.
    private fun askBatteryExemptionOnce(settings: SettingsManager) {
        if (settings.batteryPromptShown) return
        settings.batteryPromptShown = true
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (pm.isIgnoringBatteryOptimizations(packageName)) return
            startActivity(
                Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:$packageName"))
            )
        } catch (_: Exception) {
            // на некоторых прошивках такого окна нет — просто пропускаем
        }
    }

    override fun onStop() {
        TimerService.setUiVisible(false)
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsManager(this)
        askBatteryExemptionOnce(settings)

        setContent {
            var themeMode by remember { mutableStateOf(settings.themeMode) }
            var darkPalette by remember { mutableIntStateOf(settings.darkPalette) }
            var lightPalette by remember { mutableIntStateOf(settings.lightPalette) }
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
            val palette = if (isDarkTheme) DarkPalettes[darkPalette] else LightPalettes[lightPalette]
            val colorScheme = palette.colorScheme()

            ProvideAppStrings(language = currentLanguage) {
                CompositionLocalProvider(
                    LocalOrbitColors provides palette.orbitColors(),
                    LocalSkyPalette provides DarkPalettes[if (isDarkTheme) darkPalette else lightPalette]
                ) {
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
                                // перерисовать уведомление на новом языке, если таймер идёт
                                if (TimerService.state.value.isRunning) {
                                    startService(
                                        Intent(this@MainActivity, TimerService::class.java)
                                            .setAction(TimerService.ACTION_REFRESH)
                                    )
                                }
                            },
                            themeMode = themeMode,
                            onThemeChange = {
                                themeMode = it
                                settings.themeMode = it
                            },
                            isDarkTheme = isDarkTheme,
                            paletteIndex = if (isDarkTheme) darkPalette else lightPalette,
                            onPaletteChange = {
                                if (isDarkTheme) {
                                    darkPalette = it
                                    settings.darkPalette = it
                                } else {
                                    lightPalette = it
                                    settings.lightPalette = it
                                }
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
    isDarkTheme: Boolean,
    paletteIndex: Int,
    onPaletteChange: (Int) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnToggle: (Boolean) -> Unit,
    wakeOnAlert: Boolean,
    onWakeOnAlertToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val timerState by TimerService.state.collectAsState()
    val walkPlayerUi by WalkPlayer.ui.collectAsState()
    val isWaitingForConfirmation = timerState.isRunning && timerState.isWaitingOk

    // Режим прогулок: секундомер и счёт прогулок за сегодняшние сутки (по поясу телефона)
    val nowElapsed by produceState(SystemClock.elapsedRealtime(), timerState.isWalking) {
        while (timerState.isWalking) {
            value = SystemClock.elapsedRealtime()
            delay(500L)
        }
    }
    val walkMs = if (timerState.isWalking) (nowElapsed - timerState.walkStartElapsed).coerceAtLeast(0L) else 0L
    var walksRefresh by remember { mutableIntStateOf(0) }
    val walks = remember(timerState.lapCount, timerState.isWalking, walksRefresh) { settings.loadWalks() }
    val today = LocalDate.now()
    val todayWalks = walksOn(today, walks, ZoneId.systemDefault())
    val todayCount = todayWalks.size + if (timerState.isWalking) 1 else 0
    val todayMs = todayWalks.sumOf { it.durationMs } + walkMs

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
    var walkModeEnabled by remember { mutableStateOf(settings.walkModeEnabled) }
    var weekStart by remember { mutableStateOf(settings.weekStart) }
    var showWalkHistory by rememberSaveable { mutableStateOf(false) }
    var displayMode by remember { mutableStateOf(settings.displayMode) }
    var ringtoneTitle by remember { mutableStateOf(settings.getRingtoneTitle(context, strings)) }
    var soundSourceIsFolder by remember { mutableStateOf(settings.soundSourceIsFolder) }
    var soundFolderTitle by remember { mutableStateOf(settings.soundFolderTitle ?: "") }
    var folderPosRefresh by remember { mutableIntStateOf(0) }
    var showSoundSheet by rememberSaveable { mutableStateOf(false) }
    var showWalkSoundSheet by rememberSaveable { mutableStateOf(false) }
    var walkSoundEnabled by remember { mutableStateOf(settings.walkSoundEnabled) }
    var walkTitleFromTag by remember { mutableStateOf(settings.walkTitleFromTag) }
    var walkRingtoneTitle by remember { mutableStateOf(settings.walkRingtoneTitle) }
    var showStopDialog by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var presetSeconds by remember { mutableStateOf(DEFAULT_PRESETS.indices.map(settings::getPresetSeconds)) }
    var editingPreset by rememberSaveable { mutableStateOf<Int?>(null) }
    var recentSeconds by remember { mutableStateOf(settings.getRecentSeconds()) }
    var showDeveloperPlanet by rememberSaveable { mutableStateOf(false) }
    var presetHintIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var openChoice by rememberSaveable { mutableStateOf<String?>(null) }
    // место в папке читаем заново при открытии настроек и после «Начать сначала»
    val folderPos = remember(folderPosRefresh, showSettings) {
        settings.folderPosition?.takeIf { it.folderUri == settings.soundFolderUri }
    }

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
        // своим столбцом: иначе в горизонтали внешний промежуток добавлялся к отступу между рядами
        if (!timerState.isRunning) Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetSeconds.forEachIndexed { index, duration ->
                    PresetChip(
                        label = formatDuration(duration * 1000L),
                        editLabel = strings.editPreset,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            applyTime(duration / 3600, duration / 60 % 60, duration % 60)
                            if (!settings.presetHintDismissed) {
                                presetHintIndex = if (presetHintIndex == index) null else index
                            }
                        },
                        onEdit = {
                            settings.presetHintDismissed = true // раз нашёл долгое нажатие — подсказка не нужна
                            presetHintIndex = null
                            editingPreset = index
                        },
                        hint = if (presetHintIndex == index) {
                            {
                                PresetHintBubble(
                                    onClose = { presetHintIndex = null },
                                    onNeverShow = {
                                        settings.presetHintDismissed = true
                                        presetHintIndex = null
                                    }
                                )
                            }
                        } else null
                    )
                }
            }
            // История: 4 последних запуска, самый старый справа
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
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

    // fill = карточка растягивается на всю доступную высоту (небо в вертикальном режиме)
    // Ночное небо на карточке в светлой теме выключено: светлое оформление так нравится больше.
    // Оставлено переключателем на случай, если захочется вернуть.
    val sky = LocalSkyPalette.current
    val nightSky = false
    val timerCard: @Composable (Dp, Boolean, TextUnit, Dp, Boolean) -> Unit = { orbitDiameter, wide, digitSize, pickerHeight, fill ->
        MaterialTheme(colorScheme = if (nightSky) sky.colorScheme() else MaterialTheme.colorScheme) {
        val cardPadding = if (wide) 12.dp else 20.dp
        Card(
            modifier = if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (nightSky) 1f else 0.45f)
            )
        ) {
            Column(
                modifier = Modifier
                    .then(if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                    .then(
                        if (timerState.isRunning && displayMode == DisplayMode.ORBIT_3D) {
                            starFieldModifier(
                                animated = !timerState.isPaused && !timerState.isWaitingOk,
                                lap = timerState.lapCount,
                                sessionElapsedMs = timerState.totalElapsedMillis
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(cardPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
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
                        if (timerState.isWalking) {
                            // на прогулке — классический вид: секундомер вверх, без орбиты
                            Text(
                                text = strings.walkLabel, // без номера — номер только в уведомлении
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = formatDuration(walkMs),
                                fontSize = if (wide) digitSize else 56.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else if (displayMode == DisplayMode.ORBIT_3D) {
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
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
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
                    val walksTodayText = "${strings.walksToday}: $todayCount · ${formatDuration(todayMs)}"
                    // на прогулке и в горизонтали — один блок, как в вертикали
                    if (wide && !timerState.isWalking && walkModeEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.width(orbitDiameter),
                                contentAlignment = Alignment.Center
                            ) { countdown() }
                            Text(
                                text = walksTodayText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        countdown()
                        if (walkModeEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = walksTodayText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                            nearRowsPush = if (wide) 10.dp else 0.dp,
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
                            nearRowsPush = if (wide) 10.dp else 0.dp,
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
                            nearRowsPush = if (wide) 10.dp else 0.dp,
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
    }

    // startHeight: в вертикали «Старт» высотой с пару «Пауза» + «Стоп», чтобы карточка не прыгала
    val timerControls: @Composable (Dp) -> Unit = { startHeight ->
        val totalMillis = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L

        if (timerState.isRunning) Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val (icon, label) = when {
                timerState.isWalking -> Icons.Default.Flag to strings.finishWalkButton
                isWaitingForConfirmation && walkModeEnabled -> Icons.Default.Check to strings.startWalkButton
                isWaitingForConfirmation -> Icons.Default.Check to strings.okButton
                timerState.isPaused -> Icons.Default.PlayArrow to strings.resumeButton
                else -> Icons.Default.Pause to strings.pauseButton
            }
            Button(
                onClick = {
                    if (timerState.isWalking) {
                        context.startService(
                            Intent(context, TimerService::class.java).setAction(TimerService.ACTION_WALK_END)
                        )
                    } else if (isWaitingForConfirmation) {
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
                Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }

            // досрочная прогулка: та же кнопка, что после сигнала, но во время отсчёта
            if (walkModeEnabled && !timerState.isWalking && !isWaitingForConfirmation) {
                Button(
                    onClick = {
                        context.startService(
                            Intent(context, TimerService::class.java).setAction(TimerService.ACTION_WALK_NOW)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.startWalkButton, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }

            OutlinedButton(
                onClick = { showStopDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.stopButton, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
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
                    .height(startHeight),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.startButton, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }

    BackHandler(enabled = showSettings || showWalkHistory) {
        showSoundSheet = false
        showWalkSoundSheet = false
        showSettings = false
        showWalkHistory = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            showWalkHistory -> strings.walkHistoryTitle
                            showSettings -> strings.settingsTitle
                            else -> "LoopTimer"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    if (showSettings || showWalkHistory) {
                        IconButton(onClick = {
                            showSettings = false
                            showWalkHistory = false
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                        }
                    }
                },
                actions = {
                    if (!showSettings && !showWalkHistory) {
                        // История прогулок — всегда в шапке; пусто, если прогулок не было
                        IconButton(onClick = { showSettings = false; showWalkHistory = true }) {
                            Icon(Icons.Default.BarChart, contentDescription = strings.walkHistoryTitle)
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, contentDescription = strings.settingsTitle)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (showWalkHistory) {
            WalkStatsScreen(
                settings = settings,
                onChanged = { walksRefresh++ },
                modifier = Modifier.padding(innerPadding)
            )
        } else if (showSettings) {
            val appearanceSettings: @Composable () -> Unit = {
                SettingsSectionLabel(strings.appearanceSection)
                SettingsChoice(
                    label = strings.themeLabel,
                    icon = Icons.Default.Palette,
                    options = listOf(strings.systemDefault, strings.lightTheme, strings.darkTheme),
                    selected = themeMode.ordinal,
                    enabled = !isWaitingForConfirmation,
                    expanded = openChoice == "theme" && !isWaitingForConfirmation,
                    onExpandedChange = { openChoice = if (it) "theme" else null },
                    onSelect = { onThemeChange(ThemeMode.entries[it]) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsChoice(
                    label = strings.colorsLabel,
                    icon = Icons.Default.ColorLens,
                    // в тёмной теме — тёмные палитры, в светлой — светлые; выбор запоминается для каждой
                    options = if (isDarkTheme) strings.darkPalettes else strings.lightPalettes,
                    selected = paletteIndex,
                    enabled = !isWaitingForConfirmation,
                    expanded = openChoice == "palette" && !isWaitingForConfirmation,
                    onExpandedChange = { openChoice = if (it) "palette" else null },
                    onSelect = { onPaletteChange(it) }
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

            // Раздел «Прогулки»: режим, звук прогулки, начало недели для статистики
            val walkSettings: @Composable () -> Unit = {
                SettingsSectionLabel(strings.walkSection)

                ListItem(
                    headlineContent = { Text(strings.walkModeTitle) },
                    supportingContent = {
                        Text(if (timerState.isRunning) strings.walkModeLocked else strings.walkModeSubtitle)
                    },
                    leadingContent = {
                        Icon(Icons.Default.DirectionsWalk, contentDescription = null)
                    },
                    trailingContent = {
                        Switch(
                            checked = walkModeEnabled,
                            enabled = !timerState.isRunning,
                            onCheckedChange = {
                                walkModeEnabled = it
                                settings.walkModeEnabled = it
                            }
                        )
                    }
                )

                if (walkModeEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Звук прогулки: играет после «Начать прогулку»; здесь можно выбрать и папку
                    ListItem(
                        headlineContent = { Text(strings.walkSoundTitle) },
                        supportingContent = {
                            if (soundSourceIsFolder) {
                                Column {
                                    Text("${strings.folderPrefix}$soundFolderTitle")
                                    folderPos?.let {
                                        Text("${strings.folderNowAt}${it.trackName} · ${formatDuration(it.positionMs)}")
                                    }
                                }
                            } else {
                                Text(walkRingtoneTitle ?: ringtoneTitle)
                            }
                        },
                        leadingContent = {
                            Icon(Icons.Default.DirectionsWalk, contentDescription = null)
                        },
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
                                    checked = walkSoundEnabled,
                                    onCheckedChange = { enabled ->
                                        walkSoundEnabled = enabled
                                        settings.walkSoundEnabled = enabled
                                    }
                                )
                            }
                        },
                        modifier = Modifier.clickable { showWalkSoundSheet = true }
                    )

                    if (soundSourceIsFolder && !timerState.isRunning) {
                        TextButton(
                            onClick = {
                                settings.folderPosition = null
                                folderPosRefresh++
                            },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(strings.folderRestart, textAlign = TextAlign.Center)
                        }
                    }

                    // Название файла в плеере прогулки: из тега или имя файла
                    if (soundSourceIsFolder) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsChoice(
                            label = strings.walkTitleLabel,
                            icon = Icons.Default.Title,
                            options = listOf(strings.walkTitleFromTag, strings.walkTitleFromFileName),
                            selected = if (walkTitleFromTag) 0 else 1,
                            enabled = true,
                            expanded = openChoice == "walkTitle",
                            onExpandedChange = { openChoice = if (it) "walkTitle" else null },
                            onSelect = {
                                walkTitleFromTag = it == 0
                                settings.walkTitleFromTag = it == 0
                            }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                val weekCodes = listOf("system", "mon", "sun")
                SettingsChoice(
                    label = strings.weekStartLabel,
                    icon = Icons.Default.DateRange,
                    options = listOf(strings.weekStartSystem, strings.weekStartMonday, strings.weekStartSunday),
                    selected = weekCodes.indexOf(weekStart).coerceAtLeast(0),
                    enabled = !isWaitingForConfirmation,
                    expanded = openChoice == "weekStart" && !isWaitingForConfirmation,
                    onExpandedChange = { openChoice = if (it) "weekStart" else null },
                    onSelect = {
                        weekStart = weekCodes[it]
                        settings.weekStart = weekCodes[it]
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

                // Android 14+: окно поверх блокировки требует отдельного разрешения, его могут выключить
                if (wakeOnAlert && Build.VERSION.SDK_INT >= 34) {
                    val ctx = LocalContext.current
                    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
                    var fsiAllowed by remember { mutableStateOf(true) }
                    DisposableEffect(lifecycleOwner) {
                        val nm = ctx.getSystemService(android.app.NotificationManager::class.java)
                        fsiAllowed = nm.canUseFullScreenIntent()
                        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) fsiAllowed = nm.canUseFullScreenIntent()
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }
                    if (!fsiAllowed) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                strings.fullScreenPermissionWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                try {
                                    ctx.startActivity(
                                        Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                                            .setData(Uri.parse("package:${ctx.packageName}"))
                                    )
                                } catch (_: Exception) {
                                }
                            }) { Text(strings.fullScreenPermissionButton, textAlign = TextAlign.Center) }
                        }
                    }
                }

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
                    options = listOf(strings.systemLanguage) + AppLanguage.entries.map { it.nativeName },
                    selected = languageOverride?.let { it.ordinal + 1 } ?: 0,
                    enabled = !isWaitingForConfirmation,
                    expanded = openChoice == "language" && !isWaitingForConfirmation,
                    onExpandedChange = { openChoice = if (it) "language" else null },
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
                            walkSettings()
                            VersionFooter(onSecret = { showDeveloperPlanet = true })
                        }
                    }
                } else {
                    Column(modifier = scrollModifier) {
                        appearanceSettings()
                        signalSettings()
                        walkSettings()
                        screenAndLanguageSettings()
                        VersionFooter(onSecret = { showDeveloperPlanet = true })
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
                    // Центрируем по всей высоте экрана вместе с шапкой: снизу добавляем отступ
                    // высотой с шапку, тогда середина блока совпадает с серединой экрана.
                    val headerHeight = innerPadding.calculateTopPadding()
                    // плеер прогулки — полосой снизу; прокручиваемая часть над ним короче на его высоту
                    val playerUi = if (timerState.isWalking) walkPlayerUi else null
                    val viewportHeight = if (playerUi != null) maxHeight - 64.dp - 8.dp else maxHeight
                    // Барабан по высоте свободного места: минус отступ под шапку, поля карточки и подписи
                    // Карточка с барабаном той же высоты, что правая группа (пресеты, история, «Старт»):
                    // меряем обе и подгоняем высоту барабана.
                    // Левая карточка одной высоты во всех состояниях (барабан, отсчёт, сигнал, прогулка):
                    // как у отсчёта — круг (диаметр + 20 dp) и поля карточки 12 dp сверху и снизу.
                    val wideCardHeight = orbitDiameter + 20.dp + 24.dp
                    // Барабан занимает всё, что в карточке осталось после подписей: меряем «обвязку» один раз
                    val layoutDensity = LocalDensity.current
                    var cardChromePx by remember { mutableIntStateOf(0) }
                    val widePickerHeight = if (cardChromePx > 0) {
                        (wideCardHeight - with(layoutDensity) { cardChromePx.toDp() }).coerceIn(96.dp, 320.dp)
                    } else {
                        140.dp
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                    // Карточка сразу под шапкой (без отступа сверху), снизу — свободное место.
                    // Прокрутка — на случай, если справа (пресеты и «Старт») не влезает по высоте.
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier.weight(1f).height(wideCardHeight)
                        ) {
                            // «обвязка» карточки с барабаном: всё, кроме самого барабана
                            Box(modifier = Modifier.wrapContentHeight(align = Alignment.Top, unbounded = true).onSizeChanged {
                                if (!timerState.isRunning && cardChromePx == 0) {
                                    cardChromePx = it.height - with(layoutDensity) { widePickerHeight.roundToPx() }
                                }
                            }) {
                                if (!timerState.isRunning && cardChromePx == 0) {
                                    // первый замер: карточка по содержимому, сразу после — по общей высоте
                                    timerCard(orbitDiameter, true, digitSize, widePickerHeight, false)
                                }
                            }
                            if (timerState.isRunning || cardChromePx > 0) {
                                timerCard(orbitDiameter, true, digitSize, widePickerHeight, true)
                            }
                        }
                        Box(
                            modifier = Modifier.weight(1f).heightIn(min = wideCardHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = if (expanded) Modifier.widthIn(max = 240.dp).fillMaxWidth()
                                    else Modifier.fillMaxWidth(),
                                // тот же шаг 12 dp, что между пресетами и «Недавними»
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                presets()
                                timerControls(64.dp)
                            }
                        }
                    }
                    }
                    playerUi?.let {
                        Spacer(Modifier.height(8.dp))
                        WalkPlayerBar(it, strings, wide = true)
                        // небольшой отступ от нижнего края экрана
                        Spacer(Modifier.height(8.dp))
                    }
                    }
                } else {
                    // Барабан на 30% выше прежнего, но так, чтобы влезли пресеты и «Старт» внизу
                    val pickerHeight = minOf(
                        (maxHeight * 0.38f * 1.3f).coerceIn(182.dp, 312.dp),
                        (maxHeight - 430.dp).coerceAtLeast(140.dp)
                    )
                    if (maxHeight >= 600.dp) {
                        // Кнопки всегда внизу (зона большого пальца), карточка — в свободном месте над ними.
                        // Во время отсчёта карточка-небо занимает всё это место, круг по центру.
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                // поле 48 dp сверху и снизу: «Старт» поднят на полкнопки от края
                                .padding(top = if (timerState.isRunning) 16.dp else 32.dp, bottom = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!timerState.isRunning) {
                                presets()
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            // плеер прогулки — наверху под шапкой, над карточкой прогулки
                            if (timerState.isWalking) walkPlayerUi?.let {
                                WalkPlayerBar(it, strings, wide = false)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                timerCard(264.dp, false, 36.sp, pickerHeight, timerState.isRunning)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            timerControls(64.dp + 16.dp + 64.dp)
                        }
                    } else Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 2.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (timerState.isRunning) Arrangement.spacedBy(18.dp)
                            else Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                    ) {
                        presets()
                        if (timerState.isWalking) walkPlayerUi?.let { WalkPlayerBar(it, strings, wide = false) }
                        timerCard(264.dp, false, 36.sp, pickerHeight, false)
                        timerControls(64.dp)
                    }
                }
            }
        }
    }

    if (showDeveloperPlanet) {
        DeveloperPlanetDialog(onDismiss = { showDeveloperPlanet = false })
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

    if (showSoundSheet) {
        SoundBrowserSheet(
            settings = settings,
            currentTitle = ringtoneTitle,
            onConfirmLap = null,
            allowFolder = false,
            onDismiss = { showSoundSheet = false },
            onFolderSelected = { },
            onSelected = { title, uriStr ->
                settings.ringtoneUri = uriStr
                settings.customRingtoneTitle = title
                ringtoneTitle = title
                showSoundSheet = false
            }
        )
    }

    if (showWalkSoundSheet) {
        SoundBrowserSheet(
            settings = settings,
            currentTitle = walkRingtoneTitle ?: ringtoneTitle,
            onConfirmLap = null,
            allowFolder = true,
            initialUri = settings.walkRingtoneUri ?: settings.ringtoneUri,
            onDismiss = { showWalkSoundSheet = false },
            onFolderSelected = { title ->
                soundSourceIsFolder = true
                soundFolderTitle = title
                folderPosRefresh++
                showWalkSoundSheet = false
            },
            onSelected = { title, uriStr ->
                settings.walkRingtoneUri = uriStr
                settings.walkRingtoneTitle = title
                walkRingtoneTitle = title
                settings.soundSourceIsFolder = false
                soundSourceIsFolder = false
                showWalkSoundSheet = false
            }
        )
    }

    // Круг закончился, а основной экран закрыт настройками, меню мелодий или пасхалкой —
    // показываем окно поверх всего. Оно стоит последним, чтобы быть сверху.
    if (isWaitingForConfirmation && (showSettings || showWalkHistory || showSoundSheet || showWalkSoundSheet || showDeveloperPlanet)) {
        AppDialog(
            icon = Icons.Default.Notifications,
            title = "${strings.lapPrefix}${timerState.lapCount}",
            onDismissRequest = {},
            dismissLabel = strings.stopButton,
            onDismissClick = { showStopDialog = true },
            confirmLabel = if (walkModeEnabled) strings.startWalkButton else strings.okButton,
            confirmIcon = Icons.Default.Check,
            onConfirm = ::confirmLap,
            stackButtons = true
        ) {
            Text(strings.lapEndedStatus, style = MaterialTheme.typography.bodyLarge)
        }
    }

    if (showStopDialog) {
        AppDialog(
            icon = Icons.Default.Stop,
            title = strings.stopDialogTitle,
            onDismissRequest = { showStopDialog = false },
            dismissLabel = strings.cancel,
            confirmLabel = strings.stopButton,
            confirmIcon = Icons.Default.Stop,
            onConfirm = {
                showStopDialog = false
                context.startService(Intent(context, TimerService::class.java).setAction(TimerService.ACTION_STOP))
            }
        ) {
            Text(
                if (timerState.isWalking) strings.stopDialogBodyWalking else strings.stopDialogBody,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

// Экран истории прогулок: итоги за день, неделю, месяц и год. Удаление — долгим нажатием на прогулку дня.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun WalkStatsScreen(settings: SettingsManager, onChanged: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val zone = ZoneId.systemDefault()
    val locale = Locale(settings.language.code)
    // Начало недели: настройка приложения; «как в телефоне» — через LocalePreferences
    // (понимает настройку «первый день недели» Android 14+), иначе по языку и региону телефона
    val firstDow = resolveWeekStart(
        settings.weekStart,
        try { LocalePreferences.getFirstDayOfWeek() } catch (_: Exception) { null },
        WeekFields.of(Locale.getDefault()).firstDayOfWeek
    )
    val today = LocalDate.now()
    var period by rememberSaveable { mutableStateOf(WalkPeriod.DAY) }
    var anchorEpochDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    val anchor = LocalDate.ofEpochDay(anchorEpochDay)
    var walks by remember { mutableStateOf(settings.loadWalks()) }
    var toDelete by remember { mutableStateOf<Walk?>(null) }

    val (from, to) = periodRange(period, anchor, firstDow)
    val inPeriod = walksIn(from, to, walks, zone)
    // Листаем сразу к ближайшему периоду с прогулками; нет данных в ту сторону — кнопка выключена
    val prevDay = prevDataDay(from, walks, zone)
    val nextDay = nextDataDay(to, walks, zone, today)

    val mediumDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val periodLabel = when (period) {
        WalkPeriod.DAY -> anchor.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
        WalkPeriod.WEEK -> "${from.format(mediumDate)} – ${to.format(mediumDate)}"
        WalkPeriod.MONTH -> anchor.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        WalkPeriod.YEAR -> anchor.year.toString()
    }
    val periodNames = listOf(strings.periodDay, strings.periodWeek, strings.periodMonth, strings.periodYear)
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
    val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", locale)
    val monthFormat = DateTimeFormatter.ofPattern("LLLL", locale)

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            WalkPeriod.entries.forEachIndexed { i, p ->
                SegmentedButton(
                    selected = period == p,
                    onClick = { period = p },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = WalkPeriod.entries.size),
                    // без галочки: выбранный период — жирным
                    icon = {}
                ) {
                    Text(
                        periodNames[i],
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        fontWeight = if (period == p) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { prevDay?.let { anchorEpochDay = it.toEpochDay() } },
                enabled = prevDay != null
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = strings.previousPeriod)
            }
            Text(
                text = periodLabel,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(
                onClick = { nextDay?.let { anchorEpochDay = it.toEpochDay() } },
                enabled = nextDay != null
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = strings.nextPeriod)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(
                "${strings.walkStatsTotal}: ${formatDuration(inPeriod.sumOf { it.durationMs })}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "${strings.walkStatsCount}: ${inPeriod.size}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        HorizontalDivider()

        if (inPeriod.isEmpty()) {
            Text(
                text = strings.walkHistoryEmpty,
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                when (period) {
                    WalkPeriod.DAY -> items(inPeriod.sortedBy { it.startEpochMs }) { w ->
                        // начало и длительность с секундами: «10:15 · длительность 27:13»
                        val a = Instant.ofEpochMilli(w.startEpochMs).atZone(zone).format(timeFormat)
                        val d = formatDuration(w.durationMs)
                        Text(
                            text = "$a · ${strings.walkDurationLabel} $d",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(onClick = {}, onLongClick = { toDelete = w })
                                .padding(vertical = 12.dp)
                        )
                    }
                    WalkPeriod.WEEK, WalkPeriod.MONTH -> items(dailyTotals(from, to, walks, zone)) { (day, ms) ->
                        val isToday = day == today
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    period = WalkPeriod.DAY
                                    anchorEpochDay = day.toEpochDay()
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                day.format(dayFormat),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                if (ms > 0L) formatDuration(ms) else "—",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    WalkPeriod.YEAR -> items(monthlyTotals(anchor.year, walks, zone)) { (month, ms) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    period = WalkPeriod.MONTH
                                    anchorEpochDay = month.atDay(1).toEpochDay()
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(month.format(monthFormat), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (ms > 0L) formatDuration(ms) else "—",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { w ->
        AppDialog(
            icon = Icons.Default.Delete,
            title = strings.deleteWalkTitle,
            onDismissRequest = { toDelete = null },
            dismissLabel = strings.cancel,
            confirmLabel = strings.deleteButton,
            confirmIcon = Icons.Default.Delete,
            destructive = true,
            onConfirm = {
                settings.deleteWalk(w)
                walks = settings.loadWalks()
                toDelete = null
                onChanged()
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
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (Int) -> Unit
) {
    ListItem(
        headlineContent = { Text(label) },
        supportingContent = { Text(options[selected]) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        modifier = Modifier.clickable(enabled = enabled) { onExpandedChange(true) }
    )
    if (expanded) {
        // широкое окно в горизонтали, чтобы три столбца не теснились
        val wideDialog = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp } && options.size > 6
        Dialog(
            onDismissRequest = { onExpandedChange(false) },
            properties = DialogProperties(usePlatformDefaultWidth = !wideDialog)
        ) {
            Surface(
                modifier = if (wideDialog) Modifier.widthIn(max = 640.dp).padding(horizontal = 24.dp) else Modifier,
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
                    val configuration = LocalConfiguration.current
                    val listHeight = configuration.screenHeightDp.dp * 0.60f
                    // в горизонтали длинные списки — в несколько столбцов, чтобы влезали без прокрутки:
                    // языки (10) — в три, палитры (6) — в два
                    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
                    val columns = when {
                        !landscape || options.size <= 4 -> 1
                        options.size > 6 -> 3
                        else -> 2
                    }
                    Column(
                        modifier = Modifier.heightIn(max = listHeight).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // если один пункт остался бы в последнем ряду один, первый («Системный»)
                        // ставим отдельной строкой на всю ширину — остальные ровной сеткой
                        val rows = if (columns > 1 && options.size % columns == 1) {
                            listOf(listOf(0)) + (1 until options.size).chunked(columns)
                        } else {
                            options.indices.chunked(columns)
                        }
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { index ->
                                    val option = options[index]
                                    Surface(
                                        onClick = {
                                            onExpandedChange(false)
                                            onSelect(index)
                                        },
                                        modifier = Modifier.weight(1f),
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
                                if (row.size in 2 until columns) Spacer(modifier = Modifier.weight(1f))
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
private fun starFieldModifier(
    animated: Boolean,
    lap: Int,
    meteors: Boolean = true,
    sessionElapsedMs: Long? = null // для гостей на карточке таймера; null — без гостей (пасхалка)
): Modifier {
    if (sessionElapsedMs != null) {
        // новый запуск таймера (общее время снова с нуля) — расписание гостей заново
        SideEffect { CardSky.syncSession(sessionElapsedMs) }
    }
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
            if (sessionElapsedMs != null) CardSky.tick(0.05f)
        }
    }

    // Падающая звезда: раз в 10–20 секунд короткий росчерк по фону. На паузе не появляется.
    val shooting = remember { Animatable(1f) }
    var shotFrom by remember { mutableStateOf(Offset.Zero) }
    var shotAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated, windowFocused) {
        if (!animated || !windowFocused || !meteors) return@LaunchedEffect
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
        // Плотность постоянная: примерно одна звезда на 2300 dp² (карточка 330×420 ≈ 60 звёзд)
        val areaDp = (size.width / density) * (size.height / density)
        val count = (areaDp / 2300f).toInt().coerceIn(30, cardStars.size)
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

            // Крупные изредка дают короткий блик-крестик: раз в 18–32 секунды на 0,6 секунды
            if (tier == 3) {
                val cycle = 18f + (index % 5) * 3.6f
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

        if (sessionElapsedMs != null) CardSky.visitors.forEach { drawFlyby(it, CardSky.clock, scale = 0.6f) }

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
    // Скорость шарика (1 — оборот за 8 секунд) меняется плавно, как у тела с инерцией:
    // конец круга — тормозит за 15 секунд до полной остановки; «ОК»/старт — разгоняется за 3 секунды;
    // пауза — за секунду сбавляет до четверти скорости.
    val orbitSpeed = remember { mutableFloatStateOf(0f) } // со старта тоже разгон
    val targetSpeed by rememberUpdatedState(
        when {
            isWaitingOk -> 0f
            canSpark -> 1f
            else -> 0.25f
        }
    )
    val waitingNow by rememberUpdatedState(isWaitingOk)
    LaunchedEffect(windowFocused) {
        if (!windowFocused) return@LaunchedEffect

        var previous = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val dt = (frame - previous) / 1_000_000_000f
            previous = frame
            val speed = orbitSpeed.floatValue
            val target = targetSpeed
            orbitSpeed.floatValue = when {
                speed < target -> (speed + dt / 3f).coerceAtMost(target)                          // разгон за 3 с
                speed > target && waitingNow -> (speed - dt / 15f).coerceAtLeast(target)          // торможение за 15 с
                speed > target -> (speed - dt).coerceAtLeast(target)                              // пауза — за секунду
                else -> speed
            }
            orbitAngle.floatValue = (orbitAngle.floatValue + orbitSpeed.floatValue * dt / 8f * 360f) % 360f
        }
    }

    val orbit = LocalOrbitColors.current
    val sky = LocalSkyPalette.current
    val primaryColor = if (isWaitingOk) Color(0xFFEF4444) else orbit.primary
    val secondaryColor = if (isWaitingOk) Color(0xFFF97316) else orbit.secondary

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
                        // непрозрачный: в светлой теме шар такой же тёмный, как в ночной, и «Круг №» читается
                        primaryColor.copy(alpha = 0.18f).compositeOver(sky.card),
                        sky.card,
                        sky.bg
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

            // Задняя половина орбиты и шарик на ней прячутся за глобус (вырезаем круг глобуса с кольцом),
            // передняя половина проходит перед ним.
            val globe = Path().apply { addOval(Rect(Offset(cx, cy), radius + 7f)) }
            val ovalTopLeft = Offset(cx - radius * 1.12f * ORBIT_ELLIPSE_SCALE, cy - radius * 0.42f * ORBIT_ELLIPSE_SCALE)
            val ovalSize = Size(radius * 2.24f * ORBIT_ELLIPSE_SCALE, radius * 0.84f * ORBIT_ELLIPSE_SCALE)
            rotate(degrees = ORBIT_TILT_DEGREES, pivot = Offset(cx, cy)) {
                clipPath(globe, clipOp = ClipOp.Difference) {
                    drawArc(primaryColor.copy(alpha = 0.35f), 180f, 180f, false, ovalTopLeft, ovalSize, style = Stroke(width = 3f))
                }
                drawArc(primaryColor.copy(alpha = 0.35f), 0f, 180f, false, ovalTopLeft, ovalSize, style = Stroke(width = 3f))
            }
            val ball = orbitBallPosition(Offset(cx, cy), radius, orbitAngle.value)
            val depth = sin(Math.toRadians(orbitAngle.value.toDouble())).toFloat() // -1 дальше всего, 1 ближе всего
            // перспектива: на передней дуге шарик ближе — крупнее (до 1,8×), к середине задней — прежний размер
            val ballScale = 1f + 0.8f * (depth + 1f) / 2f
            val drawBall = {
                drawCircle(color = Color.White, radius = 7f * ballScale, center = ball)
                drawCircle(color = primaryColor.copy(alpha = 0.45f), radius = 14f * ballScale, center = ball)
            }
            if (depth < 0f) clipPath(globe, clipOp = ClipOp.Difference) { drawBall() } else drawBall()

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
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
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
    allowFolder: Boolean,
    onDismiss: () -> Unit,
    onFolderSelected: (String) -> Unit,
    onSelected: (String, String?) -> Unit,
    initialUri: String? = settings.ringtoneUri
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
            initialUri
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

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            val id = try { DocumentsContract.getTreeDocumentId(uri) } catch (_: Exception) { "" }
            val title = id.substringAfterLast(':').substringAfterLast('/').ifBlank { strings.folderFallbackTitle }
            stopPreview()
            settings.soundSourceIsFolder = true
            settings.soundFolderUri = uri.toString()
            settings.soundFolderTitle = title
            settings.folderPosition = null
            onFolderSelected(title) // экран обновляет подпись и закрывает окно
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopPreview()
        }
    }

    // Открывается сразу целиком (кнопки видны), без полоски-«ручки» сверху
    ModalBottomSheet(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 20.dp, bottom = 24.dp),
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
                    Text(strings.okButton, textAlign = TextAlign.Center)
                }
            }

            Text(
                text = strings.soundSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (LocalConfiguration.current.screenWidthDp <= LocalConfiguration.current.screenHeightDp) {
                Text(
                    text = strings.soundSheetHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                Text(strings.pickFromDevice, textAlign = TextAlign.Center)
            }

            if (allowFolder) {
                OutlinedButton(
                    onClick = {
                        stopPreview()
                        folderPickerLauncher.launch(null)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Folder, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.pickFolder, textAlign = TextAlign.Center)
                }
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

            // Список занимает то, что осталось от экрана, чтобы кнопки внизу всегда были видны.
            // В горизонтали — два столбца.
            val configuration = LocalConfiguration.current
            val landscape = configuration.screenWidthDp > configuration.screenHeightDp
            val listHeight = (configuration.screenHeightDp.dp - if (landscape) 230.dp else 330.dp)
                .coerceIn(110.dp, 280.dp)
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (landscape) 2 else 1),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(listHeight)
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
                    Text(strings.cancel, textAlign = TextAlign.Center)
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
                    Text(strings.select, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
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
    onEdit: () -> Unit,
    hint: (@Composable () -> Unit)? = null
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
            hint?.invoke()
        }
    }
}

// Пузырь-подсказка под нажатым пресетом: со стрелкой на кнопку, сам исчезает через 6 секунд.
@Composable
private fun PresetHintBubble(onClose: () -> Unit, onNeverShow: () -> Unit) {
    val strings = LocalAppStrings.current
    val density = LocalDensity.current
    var arrowX by remember { mutableIntStateOf(0) }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        delay(6_000L)
        onClose()
    }
    val provider = remember(density) {
        BelowAnchorPositionProvider(
            marginPx = with(density) { 12.dp.roundToPx() },
            gapPx = with(density) { 4.dp.roundToPx() },
            onArrowX = { arrowX = it }
        )
    }
    val bubbleColor = MaterialTheme.colorScheme.inverseSurface
    Popup(popupPositionProvider = provider, onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .graphicsLayer {
                    alpha = appear.value
                    scaleX = 0.9f + 0.1f * appear.value
                    scaleY = 0.9f + 0.1f * appear.value
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                val x = arrowX.toFloat().coerceIn(18.dp.toPx(), size.width - 18.dp.toPx())
                drawPath(
                    Path().apply {
                        moveTo(x - 9.dp.toPx(), size.height)
                        lineTo(x, 0f)
                        lineTo(x + 9.dp.toPx(), size.height)
                        close()
                    },
                    color = bubbleColor
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bubbleColor,
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.inversePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            strings.presetHint,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    Row(modifier = Modifier.align(Alignment.End)) {
                        TextButton(onClick = onNeverShow) {
                            Text(strings.dontShowAgain, color = MaterialTheme.colorScheme.inversePrimary, textAlign = TextAlign.Center)
                        }
                        TextButton(onClick = onClose) {
                            Text(strings.okButton, color = MaterialTheme.colorScheme.inversePrimary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

// Ставит всплывашку под кнопкой и не даёт ей вылезти за края экрана
private class BelowAnchorPositionProvider(
    private val marginPx: Int,
    private val gapPx: Int,
    private val onArrowX: (Int) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val anchorCenter = anchorBounds.left + anchorBounds.width / 2
        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val x = (anchorCenter - popupContentSize.width / 2).coerceIn(marginPx, maxX)
        onArrowX(anchorCenter - x)
        return IntOffset(x, anchorBounds.bottom + gapPx)
    }
}

// Единый стиль всех всплывающих окон приложения (как у окон темы и языка):
// значок и заголовок сверху, содержимое, две равные кнопки снизу.
@Composable
private fun AppDialog(
    icon: ImageVector,
    title: String,
    onDismissRequest: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String? = null,
    onDismissClick: () -> Unit = onDismissRequest,
    confirmEnabled: Boolean = true,
    confirmIcon: ImageVector? = null,
    destructive: Boolean = false,
    stackButtons: Boolean = false, // кнопки друг под другом во всю ширину — для длинных надписей
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                }
                Column(modifier = Modifier.padding(horizontal = 8.dp), content = content)
                val confirmButton: @Composable (Modifier) -> Unit = { m ->
                    Button(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        modifier = m.height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = if (destructive) ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ) else ButtonDefaults.buttonColors()
                    ) {
                        if (confirmIcon != null) {
                            Icon(confirmIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(confirmLabel, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
                val dismissButton: @Composable (Modifier) -> Unit = { m ->
                    if (dismissLabel != null) {
                        OutlinedButton(
                            onClick = onDismissClick,
                            modifier = m.height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(dismissLabel, maxLines = 1, textAlign = TextAlign.Center) }
                    }
                }
                if (stackButtons) {
                    // главная кнопка сверху, «Стоп» под ней — обе во всю ширину, текст в одну строку
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        confirmButton(Modifier.fillMaxWidth())
                        dismissButton(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        dismissButton(Modifier.weight(1f))
                        confirmButton(Modifier.weight(1f))
                    }
                }
            }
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

    AppDialog(
        icon = Icons.Default.Edit,
        title = strings.editPreset,
        onDismissRequest = onDismiss,
        dismissLabel = strings.cancel,
        confirmLabel = strings.save,
        confirmEnabled = duration > 0,
        onConfirm = { onSave(duration) }
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            WheelPickerColumn(strings.hours, hours, 0..23, textColor, pickerWidth = 64.dp, pickerHeight = 152.dp, spreadFirstRow = true) { hours = it }
            WheelPickerColumn(strings.minutes, minutes, 0..59, textColor, pickerWidth = 64.dp, pickerHeight = 152.dp, spreadFirstRow = true) { minutes = it }
            WheelPickerColumn(strings.seconds, seconds, 0..59, textColor, pickerWidth = 64.dp, pickerHeight = 152.dp, spreadFirstRow = true) { seconds = it }
        }
    }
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
            Text(
                ":",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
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
    spreadFirstRow: Boolean = false, // ближние к центру ряды отодвинуть, дальние — придвинуть к ним
    nearRowsPush: Dp = 0.dp, // в горизонтали: отодвинуть все ряды от центра (зазор центр—1-й ряд ≈ вдвое больше)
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
    // выбранное (центральное) число — в цвет акцента палитры, как кнопка «Старт»
    val accent = MaterialTheme.colorScheme.primary
    val centered by remember { derivedStateOf { centeredIndex() } }
    val tickContext = LocalContext.current
    val tickVibrator = remember { wheelVibrator(tickContext) }
    LaunchedEffect(listState) {
        snapshotFlow { centeredIndex() }.collect { idx ->
            if (idx != null) {
                val v = range.first + idx % count
                if (v != currentValue) {
                    // микро-щелчок на каждом числе, только когда крутит пользователь
                    if (listState.isScrollInProgress) {
                        wheelTick(tickVibrator)
                    }
                    currentOnChange(v)
                }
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
                            if (spreadFirstRow && item != null) {
                                // сдвиг от центра: на 1-м ряду +7 dp, на 2-м +2 dp → зазор центр—1-й больше,
                                // 1-й—2-й меньше; плавно, по расстоянию
                                val push = when {
                                    distance <= 1f -> 7f * distance
                                    distance <= 2f -> 7f - 5f * (distance - 1f)
                                    else -> 2f
                                }
                                val side = if (item.offset + item.size / 2f < center) -1f else 1f
                                translationY = side * push * density
                            }
                            if (!spreadFirstRow && nearRowsPush > 0.dp && item != null) {
                                // плавно до 1-го ряда, дальше ряды сдвинуты так же; 3-й чуть поджат, чтобы не обрезался
                                val k = when {
                                    distance <= 1f -> distance
                                    distance <= 2f -> 1f
                                    else -> (1f - 0.5f * (distance - 2f)).coerceAtLeast(0.5f)
                                }
                                val side = if (item.offset + item.size / 2f < center) -1f else 1f
                                translationY = side * k * nearRowsPush.toPx()
                            }
                            alpha = if (distance > 3.4f) 0f else (1f - 0.25f * distance).coerceIn(0.15f, 1f)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format("%02d", itemValue),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (index == centered) accent else color,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// Строка версии внизу настроек. Семь быстрых тапов открывают пасхалку.
@Composable
private fun VersionFooter(onSecret: () -> Unit) {
    val context = LocalContext.current
    val version = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    var taps by remember { mutableIntStateOf(0) }
    var lastTap by remember { mutableLongStateOf(0L) }
    Text(
        text = "LoopTimer $version",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                val now = SystemClock.elapsedRealtime()
                taps = if (now - lastTap < 1500L) taps + 1 else 1
                lastTap = now
                if (taps >= 7) {
                    taps = 0
                    onSecret()
                }
            }
    )
}

private const val DEVELOPER_TELEGRAM = "sergek_76"

// Пасхалка: планета на звёздном фоне, по орбите летает значок Telegram.
// Тап по значку — искры и переход в чат разработчика. Тап мимо планеты — закрыть.
@Composable
private fun DeveloperPlanetDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val angle = remember { mutableFloatStateOf(90f) }
    val spark = remember { Animatable(1f) }
    var sparkAt by remember { mutableStateOf(Offset.Zero) }

    // Вход и выход через затемнение: 0 → экран темнеет → 0.5 чёрный → космос проявляется → 1
    // при повороте экрана окно пересоздаётся — затемнение повторять не нужно
    var revealed by rememberSaveable { mutableStateOf(false) }
    val reveal = remember { Animatable(if (revealed) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(closing) {
        if (!closing) {
            reveal.animateTo(1f, tween(durationMillis = 4000, easing = LinearEasing)) // 2 с темнеет + 2 с проявляется
            revealed = true
        } else {
            reveal.animateTo(0f, tween(durationMillis = 2000, easing = LinearEasing)) // выход быстрее: 1 + 1 с
            onDismiss()
        }
    }
    val close = { closing = true }

    val elapsed = rememberSaveable { mutableFloatStateOf(0f) } // секунд на экране пасхалки
    var roadsterShown by rememberSaveable { mutableStateOf(false) }
    // Сова приходит раз в 5 ± 1,5 минуты, каждый раз с новой грани и в новом месте
    fun nextOwlDelay() = 210f + Random.nextFloat() * 180f
    var owlAt by rememberSaveable { mutableFloatStateOf(nextOwlDelay()) }
    var owlEdge by rememberSaveable { mutableIntStateOf(Random.nextInt(4)) }
    var owlAlong by rememberSaveable { mutableFloatStateOf(0.25f + Random.nextFloat() * 0.5f) }
    var tapVisitor by remember { mutableIntStateOf(0) }
    val flybys = remember { mutableStateListOf<Flyby>() }

    LaunchedEffect(Unit) {
        var previous = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            angle.floatValue = (angle.floatValue + (frame - previous) / 10_000_000_000f * 360f) % 360f
            elapsed.floatValue += (frame - previous) / 1_000_000_000f
            previous = frame
            if (elapsed.floatValue > owlAt + OWL_SHOW_SECONDS) {
                owlAt = elapsed.floatValue + nextOwlDelay()
                owlEdge = Random.nextInt(4)
                owlAlong = 0.25f + Random.nextFloat() * 0.5f
            }
        }
    }
    // Кто пролетит следующим: обычно комета, изредка спутник или космонавт, кабриолет — один раз после 2 минут
    LaunchedEffect(Unit) {
        delay(2_000L)
        while (true) {
            val now = elapsed.floatValue
            val kind = when {
                !roadsterShown && now >= ROADSTER_AFTER_SECONDS -> VisitorKind.ROADSTER.also { roadsterShown = true }
                now >= 40f && Random.nextInt(4) == 0 ->
                    if (Random.nextBoolean()) VisitorKind.SATELLITE else VisitorKind.ASTRONAUT
                else -> VisitorKind.COMET
            }
            flybys.removeAll { now > it.start + it.duration }
            flybys.add(randomFlyby(kind, now))
            delay(Random.nextLong(15_000L, 30_000L)) // гость раз в 15–30 секунд
        }
    }

    fun openChat() {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$DEVELOPER_TELEGRAM"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }

    // Слой поверх экрана приложения, а не отдельное окно: окно на части телефонов (Xiaomi)
    // в горизонтали съезжало вниз на высоту строки состояния и низ с подписями обрезался.
    BackHandler(onBack = close)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (reveal.value * 2f).coerceAtMost(1f)))
        ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = ((reveal.value - 0.5f) * 2f).coerceIn(0f, 1f) }
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF020617), Color(0xFF0B1230), Color(0xFF020617)))
                )
                .then(starFieldModifier(animated = true, lap = 0, meteors = false)) // в космосе метеоров нет
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = close
                ),
            contentAlignment = Alignment.Center
        ) {
            // Планета — по центру свободного места, подписи прижаты к низу с одинаковым отступом
            // в любой ориентации; планета уменьшается, если по высоте тесно.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val now = elapsed.floatValue
                flybys.forEach { drawFlyby(it, now) }
            }
            val planetSize = minOf(320.dp, maxWidth * 0.9f, (maxHeight - 120.dp).coerceAtLeast(140.dp))
            // Вертикально планета ниже — центр на 2/3 высоты экрана, сверху больше чистого неба.
            // Горизонтально — по центру свободного места над подписями.
            val portrait = maxHeight > maxWidth
            val planetCanvas: @Composable (Modifier) -> Unit = { planetModifier ->
                Canvas(
                    modifier = planetModifier.size(planetSize).pointerInput(Unit) {
                        detectTapGestures { tap ->
                            val planetCenter = Offset(size.width / 2f, size.height / 2f)
                            val icon = planetIconPosition(planetCenter, size.width * 0.17f, angle.floatValue)
                            // Тап по планете по очереди зовёт гостей: комета, спутник, космонавт, кабриолет.
                            // Сова — только сама, после 5 минут на экране.
                            if ((tap - planetCenter).getDistance() <= size.width * 0.17f &&
                                (tap - icon).getDistance() > 36.dp.toPx()
                            ) {
                                val now = elapsed.floatValue
                                // кабриолет — только в каждом втором круге
                                val order = listOf(
                                    VisitorKind.COMET, VisitorKind.SATELLITE, VisitorKind.ASTRONAUT, VisitorKind.ROADSTER,
                                    VisitorKind.COMET, VisitorKind.SATELLITE, VisitorKind.ASTRONAUT
                                )
                                val kind = order[tapVisitor % order.size]
                                flybys.add(randomFlyby(kind, now))
                                tapVisitor++
                            } else if ((tap - icon).getDistance() <= 36.dp.toPx()) {
                                sparkAt = icon
                                scope.launch {
                                    spark.snapTo(0f)
                                    spark.animateTo(1f, tween(durationMillis = 570, easing = LinearOutSlowInEasing))
                                    openChat()
                                }
                            }
                        }
                    }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val planetRadius = size.width * 0.17f
                    val iconAngle = angle.floatValue
                    val behind = sin(Math.toRadians(iconAngle.toDouble())) < 0
                    val depth = (0.85f + 0.15f * sin(Math.toRadians(iconAngle.toDouble())).toFloat())

                    // орбита: задняя половина рисуется до планеты, передняя — после
                    val orbitTopLeft = Offset(center.x - planetRadius * 2.2f, center.y - planetRadius * 0.62f)
                    val orbitSize = Size(planetRadius * 4.4f, planetRadius * 1.24f)
                    val orbitColor = Color(0xFF7DD3FC).copy(alpha = 0.35f)
                    fun orbitHalf(front: Boolean) = rotate(degrees = ORBIT_TILT_DEGREES, pivot = center) {
                        drawArc(
                            color = orbitColor,
                            startAngle = if (front) 0f else 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = orbitTopLeft,
                            size = orbitSize,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                    orbitHalf(front = false)
                    val icon = planetIconPosition(center, planetRadius, iconAngle)
                    if (behind) drawTelegramIcon(icon, 17.dp.toPx() * depth, alpha = 0.75f)

                    // свечение атмосферы и сама планета
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF38BDF8).copy(alpha = 0.25f), Color.Transparent),
                            center = center,
                            radius = planetRadius * 1.5f
                        ),
                        radius = planetRadius * 1.5f,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF7DD3FC), Color(0xFF6366F1), Color(0xFF1E1B4B)),
                            center = center - Offset(planetRadius * 0.35f, planetRadius * 0.35f),
                            radius = planetRadius * 1.6f
                        ),
                        radius = planetRadius,
                        center = center
                    )

                    orbitHalf(front = true)
                    if (!behind) drawTelegramIcon(icon, 17.dp.toPx() * depth, alpha = 1f)

                    val burst = spark.value
                    if (burst < 1f) {
                        val fade = 1f - burst
                        val reach = 10.dp.toPx() + burst * 44.dp.toPx()
                        repeat(10) { index ->
                            val a = index * Math.PI / 5
                            val direction = Offset(cos(a).toFloat(), sin(a).toFloat())
                            val tip = sparkAt + direction * reach * (if (index % 2 == 0) 1f else 0.7f)
                            val tail = tip - direction * (6.dp.toPx() * fade)
                            drawLine(
                                color = (if (index % 2 == 0) Color.White else Color(0xFF2AABEE)).copy(alpha = fade),
                                start = tail,
                                end = tip,
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    if (!portrait) planetCanvas(Modifier)
                }
                Text(
                    text = "@$DEVELOPER_TELEGRAM",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable(onClick = ::openChat)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Text(
                    text = "Telegram",
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (portrait) {
                planetCanvas(Modifier.align(Alignment.TopCenter).offset(y = maxHeight * (2f / 3f) - planetSize / 2))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOwl(elapsed.floatValue - owlAt, owlEdge, owlAlong)
            }
        }
        }
    }
}

private fun planetIconPosition(center: Offset, planetRadius: Float, angle: Float): Offset {
    val phase = Math.toRadians(angle.toDouble())
    val tilt = Math.toRadians(ORBIT_TILT_DEGREES.toDouble())
    val x = planetRadius * 2.2f * cos(phase)
    val y = planetRadius * 0.62f * sin(phase)
    return center + Offset(
        (x * cos(tilt) - y * sin(tilt)).toFloat(),
        (x * sin(tilt) + y * cos(tilt)).toFloat()
    )
}

// Голубой круг с белым бумажным самолётиком
private fun DrawScope.drawTelegramIcon(center: Offset, radius: Float, alpha: Float) {
    drawCircle(color = Color(0xFF2AABEE).copy(alpha = alpha), radius = radius, center = center)
    val scale = radius / 12f
    fun point(x: Float, y: Float) = center + Offset((x - 12f) * scale, (y - 12f) * scale)
    val plane = Path().apply {
        val start = point(5f, 11.6f)
        moveTo(start.x, start.y)
        listOf(
            point(18.6f, 6.4f), point(16.3f, 17.6f), point(12.2f, 14.6f),
            point(10.2f, 16.6f), point(10.4f, 13.6f), point(15.6f, 8.9f), point(9.2f, 12.9f)
        ).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(plane, color = Color.White.copy(alpha = alpha))
}

// Щелчок барабана через вибромотор напрямую: системный «тактильный отклик» на части телефонов
// (например, Xiaomi) для такого щелчка ничего не делает.
private fun wheelVibrator(context: Context): Vibrator? = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
} catch (_: Exception) {
    null
}

private fun wheelTick(vibrator: Vibrator?) {
    if (vibrator == null || !vibrator.hasVibrator()) return
    try {
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        } else {
            VibrationEffect.createOneShot(8L, 60)
        }
        vibrator.vibrate(effect)
    } catch (_: Exception) {
    }
}

// Гости на карточке таймера: космонавт раз в 1,5–3,5 минуты, кабриолет раз в 2–5 минут.
// Часы идут только пока звёзды движутся: на паузе и при ожидании «ОК» гости замирают.
// Расписание живёт отдельно от экрана — открытие настроек его не сбрасывает, новый запуск таймера — сбрасывает.
private object CardSky {
    var clock = 0f
        private set
    val visitors = mutableListOf<Flyby>()
    private var lastElapsedMs = Long.MAX_VALUE
    private var nextAstronaut = 0f
    private var nextRoadster = 0f

    private fun astronautDelay() = 90f + Random.nextFloat() * 120f
    private fun roadsterDelay() = 120f + Random.nextFloat() * 180f

    fun syncSession(elapsedMs: Long) {
        if (elapsedMs + 1_000L < lastElapsedMs) {
            clock = 0f
            visitors.clear()
            nextAstronaut = astronautDelay()
            nextRoadster = roadsterDelay()
        }
        lastElapsedMs = elapsedMs
    }

    fun tick(seconds: Float) {
        clock += seconds
        if (clock >= nextAstronaut) {
            visitors += randomFlyby(VisitorKind.ASTRONAUT, clock)
            nextAstronaut = clock + astronautDelay()
        }
        if (clock >= nextRoadster) {
            visitors += randomFlyby(VisitorKind.ROADSTER, clock)
            nextRoadster = clock + roadsterDelay()
        }
        visitors.removeAll { clock > it.start + it.duration }
    }
}
