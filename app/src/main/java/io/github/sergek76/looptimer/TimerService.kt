package io.github.sergek76.looptimer

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class TimerUiState(
    val isRunning: Boolean = false,
    val isWaitingOk: Boolean = false,
    val isPaused: Boolean = false,
    val lapCount: Int = 1,
    val totalIntervalMillis: Long = 0L,
    val remainingMillis: Long = 0L,
    val totalElapsedMillis: Long = 0L
)

class TimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var settings: SettingsManager

    private var tickerJob: Job? = null
    private var alertJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var intervalMillis: Long = 0L
    private var lapStartElapsed: Long = 0L
    private var sessionStartElapsed: Long = 0L
    private var accumulatedPausedMillis: Long = 0L
    private var waitingStartElapsed: Long = 0L
    private var pausedAtElapsed: Long? = null
    private var currentLap: Int = 1
    private var isWaitingOk: Boolean = false

    override fun onCreate() {
        super.onCreate()
        settings = SettingsManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val requested = intent.getLongExtra(EXTRA_INTERVAL_MS, 0L)
                val fallback = ((settings.hours * 3600L) + (settings.minutes * 60L) + settings.seconds) * 1000L
                val chosen = if (requested > 0L) requested else fallback
                if (chosen > 0L) {
                    startSession(chosen)
                }
            }
            ACTION_OK -> {
                confirmNextLap()
            }
            // системная побудка на конец круга: телефон мог спать и отсчёт стоял —
            // сигналим сразу. Если Android выгрузил процесс — сначала поднимаем сессию
            ACTION_LAP_ALARM -> {
                if (_state.value.isRunning) onLapAlarm()
                else if (!restoreSession()) {
                    // службу подняли «на передний план» — Android требует показать уведомление,
                    // даже если поднимать нечего; затем сразу гасим
                    startForeground(NOTIFICATION_ID, buildNotification(0L))
                    stopSession()
                }
            }
            ACTION_PAUSE -> pauseSession()
            ACTION_RESUME -> resumeSession()
            ACTION_STOP -> {
                stopSession()
            }
            // язык поменяли во время отсчёта — пересобрать уведомление с новыми надписями
            ACTION_REFRESH -> if (_state.value.isRunning) updateNotification(_state.value.remainingMillis)
            // Android сам перезапустил службу после выгрузки процесса (команды нет) — поднимаем сессию
            null -> if (!_state.value.isRunning && !restoreSession()) stopSelf()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        tickerJob?.cancel()
        stopAlerts()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startSession(durationMs: Long) {
        stopAlerts()
        tickerJob?.cancel()

        val now = SystemClock.elapsedRealtime()
        intervalMillis = durationMs
        currentLap = 1
        isWaitingOk = false
        lapStartElapsed = now
        sessionStartElapsed = now
        accumulatedPausedMillis = 0L
        waitingStartElapsed = 0L
        pausedAtElapsed = null

        acquireWakeLock()
        startForeground(NOTIFICATION_ID, buildNotification(durationMs))
        persist()
        scheduleLapAlarm()

        _state.value = TimerUiState(
            isRunning = true,
            isWaitingOk = false,
            lapCount = currentLap,
            totalIntervalMillis = intervalMillis,
            remainingMillis = intervalMillis,
            totalElapsedMillis = 0L
        )

        startTicker()
    }

    private fun confirmNextLap() {
        if (!_state.value.isRunning || !isWaitingOk) return

        val now = SystemClock.elapsedRealtime()
        if (waitingStartElapsed > 0L) {
            accumulatedPausedMillis += (now - waitingStartElapsed).coerceAtLeast(0L)
            waitingStartElapsed = 0L
        }

        stopAlerts()
        isWaitingOk = false
        currentLap += 1
        lapStartElapsed = now

        _state.value = _state.value.copy(
            isWaitingOk = false,
            lapCount = currentLap,
            remainingMillis = intervalMillis
        )
        acquireWakeLock()
        updateNotification(intervalMillis)
        persist()
        scheduleLapAlarm()
        startTicker()
    }

    private fun pauseSession() {
        if (!_state.value.isRunning || isWaitingOk || pausedAtElapsed != null) return

        val now = SystemClock.elapsedRealtime()
        val lapEndElapsed = lapStartElapsed + intervalMillis
        if (now >= lapEndElapsed) {
            tickerJob?.cancel()
            enterWaitingOkState(lapEndElapsed, activeElapsedAt(lapEndElapsed))
            return
        }

        pausedAtElapsed = now
        tickerJob?.cancel()
        cancelLapAlarm()
        releaseWakeLock()
        val remaining = lapEndElapsed - now
        _state.value = _state.value.copy(
            isPaused = true,
            remainingMillis = remaining,
            totalElapsedMillis = activeElapsedAt(now)
        )
        updateNotification(remaining)
        persist()
    }

    private fun resumeSession() {
        val pausedAt = pausedAtElapsed ?: return
        val (newLapStart, newPaused) =
            shiftAfterPause(lapStartElapsed, accumulatedPausedMillis, pausedAt, SystemClock.elapsedRealtime())
        pausedAtElapsed = null
        lapStartElapsed = newLapStart
        accumulatedPausedMillis = newPaused
        _state.value = _state.value.copy(isPaused = false)
        acquireWakeLock()
        updateNotification(_state.value.remainingMillis)
        persist()
        scheduleLapAlarm()
        startTicker()
    }

    private fun activeElapsedAt(now: Long): Long =
        activeElapsed(now, sessionStartElapsed, accumulatedPausedMillis)

    private fun persist() {
        settings.saveSession(
            SavedSession(
                intervalMs = intervalMillis,
                lap = currentLap,
                lapStartElapsed = lapStartElapsed,
                sessionStartElapsed = sessionStartElapsed,
                accumulatedPausedMs = accumulatedPausedMillis,
                pausedAtElapsed = pausedAtElapsed,
                waitingSinceElapsed = if (isWaitingOk) waitingStartElapsed else null,
                savedAtElapsed = SystemClock.elapsedRealtime()
            )
        )
    }

    /** Поднять сессию после перезапуска процесса. false — поднимать нечего (или телефон перезагружался). */
    private fun restoreSession(): Boolean {
        val now = SystemClock.elapsedRealtime()
        val saved = settings.loadSession()
        if (saved == null || !canRestore(saved, now)) {
            settings.clearSession()
            return false
        }
        intervalMillis = saved.intervalMs
        currentLap = saved.lap
        lapStartElapsed = saved.lapStartElapsed
        sessionStartElapsed = saved.sessionStartElapsed
        accumulatedPausedMillis = saved.accumulatedPausedMs
        pausedAtElapsed = saved.pausedAtElapsed
        isWaitingOk = saved.waitingSinceElapsed != null
        waitingStartElapsed = saved.waitingSinceElapsed ?: 0L

        val lapEnd = lapStartElapsed + intervalMillis
        val state = restoreState(saved, now)
        val remaining = when (state) {
            RestoreState.PAUSED -> lapEnd - (pausedAtElapsed ?: now)
            RestoreState.COUNTING -> lapEnd - now
            else -> 0L
        }
        val frozenAt = pausedAtElapsed ?: saved.waitingSinceElapsed ?: minOf(now, lapEnd)
        _state.value = TimerUiState(
            isRunning = true,
            isWaitingOk = isWaitingOk,
            isPaused = pausedAtElapsed != null,
            lapCount = currentLap,
            totalIntervalMillis = intervalMillis,
            remainingMillis = remaining,
            totalElapsedMillis = activeElapsedAt(frozenAt)
        )
        // Android 12+ может не разрешить снова стать постоянной службой из фона —
        // тогда хотя бы показываем обычное уведомление, отсчёт продолжается
        try {
            startForeground(NOTIFICATION_ID, buildNotification(remaining))
        } catch (_: Exception) {
            updateNotification(remaining)
        }
        when (state) {
            RestoreState.COUNTING -> {
                acquireWakeLock()
                scheduleLapAlarm()
                startTicker()
            }
            RestoreState.LAP_ENDED_WHILE_AWAY -> enterWaitingOkState(lapEnd, activeElapsedAt(lapEnd))
            RestoreState.WAITING_OK -> {
                acquireWakeLock()
                triggerAlerts()
            }
            RestoreState.PAUSED -> Unit
        }
        return true
    }

    private fun stopSession() {
        tickerJob?.cancel()
        cancelLapAlarm()
        stopAlerts()
        releaseWakeLock()

        isWaitingOk = false
        pausedAtElapsed = null
        currentLap = 1
        _state.value = TimerUiState()
        settings.clearSession()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                val lapEndElapsed = lapStartElapsed + intervalMillis
                val remaining = lapEndElapsed - now
                if (remaining <= 0L) {
                    enterWaitingOkState(lapEndElapsed, activeElapsedAt(lapEndElapsed))
                    break
                }

                _state.value = _state.value.copy(
                    remainingMillis = remaining,
                    totalElapsedMillis = activeElapsedAt(now)
                )

                if (uiVisible.value) {
                    delay(200L)
                } else {
                    // Экран приложения не виден — не пересчитываем 5 раз в секунду,
                    // а спим до конца круга. Шторка тикает сама (Chronometer).
                    // Если приложение откроют раньше — просыпаемся сразу.
                    withTimeoutOrNull(remaining) { uiVisible.first { it } }
                }
            }
        }
    }

    /** Сработала системная побудка. Круг уже кончился — сигналим; пришла чуть раньше — переставляем. */
    private fun onLapAlarm() {
        if (isWaitingOk || pausedAtElapsed != null) return
        val lapEndElapsed = lapStartElapsed + intervalMillis
        if (SystemClock.elapsedRealtime() >= lapEndElapsed - 500L) {
            tickerJob?.cancel()
            enterWaitingOkState(lapEndElapsed, activeElapsedAt(lapEndElapsed))
        } else {
            scheduleLapAlarm()
        }
    }

    // Побудка на конец круга через системный будильник Android (setAlarmClock):
    // единственный вид побудки, который Huawei/EMUI и режим экономии не откладывают.
    // Звука от системы нет — она лишь будит службу, мелодию играет сам таймер.
    // Побочный эффект: значок будильника в строке состояния, пока идёт круг.
    private fun scheduleLapAlarm() {
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val remaining = (lapStartElapsed + intervalMillis - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        val triggerAt = System.currentTimeMillis() + remaining
        val operation = lapAlarmIntent()
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                val show = PendingIntent.getActivity(
                    this, 2, Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), operation)
            } else {
                // точные побудки запрещены — хотя бы та, что работает в режиме сна
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            }
        } catch (_: Exception) {
            // на крайний случай остаётся внутренний отсчёт
        }
    }

    private fun cancelLapAlarm() {
        try {
            (getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(lapAlarmIntent())
        } catch (_: Exception) {
        }
    }

    private fun lapAlarmIntent(): PendingIntent = PendingIntent.getForegroundService(
        this, 3,
        Intent(this, TimerService::class.java).setAction(ACTION_LAP_ALARM),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun enterWaitingOkState(nowElapsed: Long, totalElapsed: Long) {
        cancelLapAlarm()
        isWaitingOk = true
        acquireWakeLock() // сигнал повторяется, пока не нажмут ОК — продлеваем и здесь
        waitingStartElapsed = nowElapsed
        _state.value = _state.value.copy(
            isRunning = true,
            isWaitingOk = true,
            lapCount = currentLap,
            totalIntervalMillis = intervalMillis,
            remainingMillis = 0L,
            totalElapsedMillis = totalElapsed
        )
        updateNotification(0L)
        persist()
        triggerAlerts()
    }

    private fun triggerAlerts() {
        stopAlerts()

        if (settings.wakeOnAlert) {
            wakeScreenBriefly()
        }

        val uriStr = settings.ringtoneUri
        if (settings.soundEnabled && !uriStr.isNullOrBlank()) {
            val uri = Uri.parse(uriStr)
            try {
                // звук готовится в фоне: медленный файл не подвесит кнопки и уведомление;
                // если «ОК» нажали раньше, чем звук готов, он уже не заиграет
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, uri)
                    isLooping = true
                }
                mp.setOnPreparedListener { prepared ->
                    if (isWaitingOk && mediaPlayer === prepared) prepared.start()
                }
                mp.setOnErrorListener { failed, _, _ ->
                    if (mediaPlayer === failed) {
                        mediaPlayer = null
                        failed.release()
                        if (isWaitingOk) playRingtoneFallback(uri)
                    }
                    true
                }
                mediaPlayer = mp
                mp.prepareAsync()
            } catch (_: Exception) {
                mediaPlayer?.release()
                mediaPlayer = null
                playRingtoneFallback(uri)
            }
        }

        alertJob = serviceScope.launch {
            while (isActive && isWaitingOk) {
                if (settings.vibrateEnabled) {
                    vibratePulse()
                }
                if (settings.flashEnabled) {
                    blinkTorch()
                }
                delay(1100L)
            }
        }
    }

    private fun playRingtoneFallback(uri: Uri) {
        try {
            val rt = RingtoneManager.getRingtone(applicationContext, uri)
            if (rt != null) {
                rt.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    rt.isLooping = true
                }
                rt.play()
                ringtone = rt
            }
        } catch (_: Exception) {
        }
    }

    private fun stopAlerts() {
        alertJob?.cancel()
        alertJob = null
        // плеер может быть ещё в подготовке — тогда stop() недоступен, но release() всё равно нужен
        mediaPlayer?.let { mp ->
            mediaPlayer = null
            try { if (mp.isPlaying) mp.stop() } catch (_: Exception) {}
            try { mp.release() } catch (_: Exception) {}
        }
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        } finally {
            ringtone = null
        }
        setTorchOffSafe()
    }

    private fun vibratePulse() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val effect = VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect)
            }
        } catch (_: Exception) {
        }
    }

    private fun findFlashCameraId(cameraManager: CameraManager): String? {
        return cameraManager.cameraIdList.firstOrNull { id ->
            try {
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } catch (_: Exception) {
                false
            }
        } ?: cameraManager.cameraIdList.firstOrNull()
    }

    private suspend fun blinkTorch() {
        withContext(Dispatchers.IO) {
            try {
                val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val cameraId = findFlashCameraId(cameraManager) ?: return@withContext
                cameraManager.setTorchMode(cameraId, true)
                delay(250L)
                cameraManager.setTorchMode(cameraId, false)
            } catch (_: Exception) {
            }
        }
    }

    private fun setTorchOffSafe() {
        try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = findFlashCameraId(cameraManager) ?: return
            cameraManager.setTorchMode(cameraId, false)
        } catch (_: Exception) {
        }
    }

    private fun wakeScreenBriefly() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "LoopTimer:AlertWakeLock"
            )
            wl.acquire(3_000L)
        } catch (_: Exception) {
        }
    }

    // Не даём процессору уснуть до конца текущего круга (+1 час запаса).
    // Вызывается на каждом круге заново, поэтому длинные сессии не упираются в лимит.
    private fun acquireWakeLock() {
        releaseWakeLock()
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LoopTimer:ServiceWakeLock").apply {
                setReferenceCounted(false)
                acquire(intervalMillis + 60 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                Strings.get(settings.language, "channel_name"),
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(remainingMs: Long): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val strings = settings.getStrings()
        val paused = pausedAtElapsed != null
        val countingDown = !isWaitingOk && !paused
        val lap = "${strings.lapPrefix}$currentLap"
        val status = when {
            isWaitingOk -> "$lap • ${strings.lapEndedStatus}"
            paused -> "$lap • ${strings.pausedStatus}"
            else -> lap
        }
        val (action, icon, label) = when {
            isWaitingOk -> Triple(ACTION_OK, R.drawable.ic_notification_ok, strings.okButton)
            paused -> Triple(ACTION_RESUME, R.drawable.ic_notification_resume, strings.resumeButton)
            else -> Triple(ACTION_PAUSE, R.drawable.ic_notification_pause, strings.pauseButton)
        }
        val displayTime = formatDuration(((remainingMs + 999L) / 1000L) * 1000L)
        val content = RemoteViews(packageName, R.layout.notification_timer).apply {
            setViewVisibility(R.id.notification_countdown, if (countingDown) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.notification_fixed_time, if (countingDown) View.GONE else View.VISIBLE)
            if (countingDown) {
                setChronometerCountDown(R.id.notification_countdown, true)
                setChronometer(R.id.notification_countdown, lapStartElapsed + intervalMillis, null, true)
            } else {
                setChronometer(R.id.notification_countdown, SystemClock.elapsedRealtime(), null, false)
                setTextViewText(R.id.notification_fixed_time, displayTime)
            }
            setTextViewText(R.id.notification_lap_status, status)
            setImageViewResource(R.id.notification_primary, icon)
            setContentDescription(R.id.notification_primary, label)
            setOnClickPendingIntent(R.id.notification_primary, notificationAction(action))
            setContentDescription(R.id.notification_stop, strings.stopButton)
            setOnClickPendingIntent(R.id.notification_stop, notificationAction(ACTION_STOP))
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentText(if (countingDown) status else "$displayTime • $status")
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            // Android 12+ по умолчанию прячет уведомление сервиса первые 10 секунд
            // (кнопки у нас свои, система их не считает) — показываем сразу
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(content)
            .setCustomBigContentView(content)
            .build()
    }

    private fun notificationAction(action: String): PendingIntent {
        val intent = Intent(this, TimerService::class.java).setAction(action)
        return PendingIntent.getService(this, 1, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun updateNotification(remainingMs: Long) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(remainingMs))
    }

    companion object {
        const val ACTION_START = "io.github.sergek76.looptimer.action.START"
        const val ACTION_OK = "io.github.sergek76.looptimer.action.OK"
        const val ACTION_PAUSE = "io.github.sergek76.looptimer.action.PAUSE"
        const val ACTION_RESUME = "io.github.sergek76.looptimer.action.RESUME"
        const val ACTION_STOP = "io.github.sergek76.looptimer.action.STOP"
        const val ACTION_REFRESH = "io.github.sergek76.looptimer.action.REFRESH"
        const val ACTION_LAP_ALARM = "io.github.sergek76.looptimer.action.LAP_ALARM"
        const val EXTRA_INTERVAL_MS = "io.github.sergek76.looptimer.extra.INTERVAL_MS"

        const val CHANNEL_ID = "looptimer_channel"
        const val NOTIFICATION_ID = 1001

        private val _state = MutableStateFlow(TimerUiState())
        val state: StateFlow<TimerUiState> = _state.asStateFlow()

        // Виден ли сейчас экран приложения: от этого зависит, как часто обновлять отсчёт
        private val uiVisible = MutableStateFlow(false)

        fun setUiVisible(visible: Boolean) {
            uiVisible.value = visible
        }
    }
}
