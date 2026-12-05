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
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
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
import androidx.media3.session.MediaStyleNotificationHelper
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
    val totalElapsedMillis: Long = 0L,
    val isWalking: Boolean = false,
    val walkStartElapsed: Long = 0L
)

class TimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var settings: SettingsManager

    private var tickerJob: Job? = null
    private var alertJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var wakeLock: PowerManager.WakeLock? = null

    // сигнал из папки
    private var folderTreeUri: Uri? = null         // папка, которая играет сейчас; null — играет не папка
    private var folderTracks: List<FolderTrack> = emptyList()
    private var walkPlayer: WalkPlayer? = null     // плеер папки прогулки (Media3); null — папка не играет
    private var walkUiJob: Job? = null
    private var folderLoadJob: Job? = null
    private var folderSaveJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private var intervalMillis: Long = 0L
    private var lapStartElapsed: Long = 0L
    private var sessionStartElapsed: Long = 0L
    private var accumulatedPausedMillis: Long = 0L
    private var waitingStartElapsed: Long = 0L
    private var pausedAtElapsed: Long? = null
    private var currentLap: Int = 1
    private var isWaitingOk: Boolean = false

    // прогулка (режим прогулок): после сигнала идёт секундомер, звук продолжает играть
    private var isWalking: Boolean = false
    private var walkStartElapsed: Long = 0L
    private var walkStartEpochMs: Long = 0L
    private var walkPersistJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        settings = SettingsManager(this)
        createNotificationChannel()
        // Окно конца круга — только когда приложение не на экране: открыли приложение — убираем,
        // свернули, пока круг ждёт подтверждения, — показываем снова
        serviceScope.launch {
            uiVisible.collect { visible ->
                if (!isWaitingOk || !settings.wakeOnAlert) return@collect
                if (visible) cancelLapEndNotification() else postLapEndNotification()
            }
        }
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
            ACTION_OK -> when {
                isWalking -> Unit // на прогулке «ОК» не действует
                settings.walkModeEnabled && isWaitingOk -> startWalk()
                else -> confirmNextLap()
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
            ACTION_WALK_NOW -> startWalkEarly()
            ACTION_WALK_END -> finishWalk(startNextLap = true)
            ACTION_WALK_TOGGLE -> walkPlayer?.togglePause()
            ACTION_WALK_BACK -> walkPlayer?.back15()
            ACTION_WALK_FORWARD -> walkPlayer?.forward15()
            ACTION_WALK_PREV -> walkPlayer?.previous()
            ACTION_WALK_NEXT -> walkPlayer?.next()
            ACTION_WALK_SPEED -> {
                val tenths = clampWalkSpeed(intent.getIntExtra(EXTRA_WALK_SPEED, WALK_SPEED_NORMAL))
                settings.walkSpeedTenths = tenths
                walkPlayer?.setSpeed(tenths)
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
        walkPersistJob?.cancel()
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
        beginNextLap(now)
    }

    /** Общий хвост: начать следующий круг (после «ОК» или после конца прогулки). */
    private fun beginNextLap(now: Long) {
        currentLap += 1
        lapStartElapsed = now

        _state.value = _state.value.copy(
            isWaitingOk = false,
            isWalking = false,
            lapCount = currentLap,
            remainingMillis = intervalMillis
        )
        acquireWakeLock()
        updateNotification(intervalMillis)
        persist()
        scheduleLapAlarm()
        startTicker()
    }

    /** Конец прогулки: звук стоп, прогулка в историю, дальше новый круг (или стоп всей сессии). */
    private fun finishWalk(startNextLap: Boolean) {
        if (!isWalking) return
        walkPersistJob?.cancel()
        stopSound() // место в папке сохранится внутри
        settings.addWalk(Walk(walkStartEpochMs, System.currentTimeMillis()))
        isWalking = false
        if (startNextLap) beginNextLap(SystemClock.elapsedRealtime())
    }

    /** Режим прогулок: «ОК» после сигнала начинает прогулку. Звук играет дальше, вибрация и вспышка стоп. */
    private fun startWalk() {
        if (!_state.value.isRunning || !isWaitingOk) return

        val now = SystemClock.elapsedRealtime()
        if (waitingStartElapsed > 0L) {
            accumulatedPausedMillis += (now - waitingStartElapsed).coerceAtLeast(0L)
            waitingStartElapsed = 0L
        }

        stopAlerts() // сигнал, вибрация и вспышка — полностью стоп
        isWaitingOk = false
        isWalking = true
        walkStartElapsed = now
        walkStartEpochMs = System.currentTimeMillis()
        startWalkSound()
        acquireWakeLock(timeoutMs = 4 * 60 * 60 * 1000L)
        _state.value = _state.value.copy(isWaitingOk = false, isWalking = true, walkStartElapsed = now)
        updateNotification(0L)
        persist()
        startWalkPersister()
    }

    /** Досрочная прогулка: обрываем текущий отсчёт круга (или паузу) и сразу начинаем прогулку. */
    private fun startWalkEarly() {
        if (!_state.value.isRunning || isWalking || isWaitingOk || !settings.walkModeEnabled) return
        val now = SystemClock.elapsedRealtime()
        tickerJob?.cancel()
        cancelLapAlarm()
        pausedAtElapsed?.let { accumulatedPausedMillis += (now - it).coerceAtLeast(0L) }
        pausedAtElapsed = null
        _state.value = _state.value.copy(isPaused = false, remainingMillis = 0L, totalElapsedMillis = activeElapsedAt(now))
        // дальше — как после сигнала конца круга
        isWaitingOk = true
        waitingStartElapsed = now
        startWalk()
    }

    // Пока идёт прогулка, раз в минуту обновляем сохранённую сессию: из неё берётся
    // «последний момент жизни» на случай перезагрузки телефона
    private fun startWalkPersister() {
        walkPersistJob?.cancel()
        walkPersistJob = serviceScope.launch {
            while (isActive) {
                delay(60_000L)
                persist()
            }
        }
    }

    private fun pauseSession() {
        if (isWalking) return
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
                savedAtElapsed = SystemClock.elapsedRealtime(),
                walkStartElapsed = if (isWalking) walkStartElapsed else null,
                walkStartEpochMs = if (isWalking) walkStartEpochMs else null,
                savedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    /** Поднять сессию после перезапуска процесса. false — поднимать нечего (или телефон перезагружался). */
    private fun restoreSession(): Boolean {
        val now = SystemClock.elapsedRealtime()
        val saved = settings.loadSession()
        if (saved == null || !canRestore(saved, now)) {
            // телефон перезагрузился во время прогулки — сохраняем её до последнего сохранения сессии
            if (saved?.walkStartEpochMs != null && saved.savedAtEpochMs > saved.walkStartEpochMs) {
                settings.addWalk(Walk(saved.walkStartEpochMs, saved.savedAtEpochMs)) // конец — последнее сохранение, не «сейчас»
            }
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
        isWalking = saved.walkStartElapsed != null
        walkStartElapsed = saved.walkStartElapsed ?: 0L
        walkStartEpochMs = saved.walkStartEpochMs ?: 0L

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
            totalElapsedMillis = activeElapsedAt(frozenAt),
            isWalking = isWalking,
            walkStartElapsed = walkStartElapsed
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
            RestoreState.WALKING -> {
                acquireWakeLock(timeoutMs = 4 * 60 * 60 * 1000L)
                startWalkSound() // только звук прогулки, без вибрации и вспышки
                startWalkPersister()
            }
        }
        return true
    }

    private fun stopSession() {
        if (isWalking) finishWalk(startNextLap = false) // прогулка сохранится в истории
        tickerJob?.cancel()
        cancelLapAlarm()
        stopAlerts()
        releaseWakeLock()

        isWaitingOk = false
        isWalking = false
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
        if (isWalking) return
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
            if (!uiVisible.value) postLapEndNotification() // приложение на экране — там свои кнопки
        }

        startSignalSound()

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

    /** Обычный сигнал конца круга: только одиночная мелодия (папку не смотрим). */
    private fun startSignalSound() {
        if (!settings.soundEnabled) return
        val uriStr = settings.ringtoneUri
        if (!uriStr.isNullOrBlank()) playSingleUri(Uri.parse(uriStr))
    }

    /** Звук прогулки: папка или мелодия (если своей нет — основная). */
    private fun startWalkSound() {
        if (!settings.walkSoundEnabled) return
        val folder = settings.soundFolderUri
        if (settings.soundSourceIsFolder && folder != null) {
            playFolder(Uri.parse(folder))
            return
        }
        val u = settings.walkRingtoneUri ?: settings.ringtoneUri
        if (!u.isNullOrBlank()) {
            requestWalkFocus()
            playSingleUri(Uri.parse(u))
        }
    }

    /** Звук должен играть, пока ждём «ОК». */
    private fun soundShouldPlay(): Boolean = isWaitingOk || isWalking

    private fun playSingleUri(uri: Uri) {
        try {
            // звук готовится в фоне: медленный файл не подвесит кнопки и уведомление;
            // если «ОК» нажали раньше, чем звук готов, он уже не заиграет
            val mp = MediaPlayer().apply {
                setAudioAttributes(currentSoundAttrs())
                setDataSource(applicationContext, uri)
                isLooping = true
            }
            mp.setOnPreparedListener { prepared ->
                if (soundShouldPlay() && mediaPlayer === prepared) prepared.start()
            }
            mp.setOnErrorListener { failed, _, _ ->
                if (mediaPlayer === failed) {
                    mediaPlayer = null
                    failed.release()
                    if (soundShouldPlay()) playRingtoneFallback(uri)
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

    // Сигнал конца круга — как будильник: слышно наверняка.
    private val alarmAttrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    // Звук прогулки (папка или мелодия) — как музыка: кнопки громкости регулируют его
    // напрямую, звук идёт в наушники, во время звонка притихает.
    private val walkAttrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    /** На прогулке — как музыка, иначе (сигнал) — как будильник. */
    private fun currentSoundAttrs(): AudioAttributes = if (isWalking) walkAttrs else alarmAttrs

    private fun playFolder(treeUri: Uri) {
        folderLoadJob = serviceScope.launch {
            val tracks = withContext(Dispatchers.IO) { listFolderTracks(applicationContext, treeUri) }
            if (!soundShouldPlay()) return@launch // пока читали — нажали ОК/Стоп
            val saved = settings.folderPosition
            var start = resumePoint(tracks, treeUri.toString(), saved)
            if (start == null) { // пусто или нет доступа
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { playSingleUri(it) }
                return@launch
            }
            // откат на 30 с — только если запомненный файл найден по точному имени
            if (saved != null && saved.folderUri == treeUri.toString() && tracks[start.first].name == saved.trackName) {
                val idx = start.first
                val prevDuration = if (start.second < WALK_REWIND_MS && idx > 0) {
                    withContext(Dispatchers.IO) { trackDuration(treeUri, tracks[idx - 1]) }
                } else null
                start = rewindPoint(idx, start.second, WALK_REWIND_MS, prevDuration)
                if (!soundShouldPlay()) return@launch // пока читали длину — нажали стоп
            }
            folderTreeUri = treeUri
            folderTracks = tracks
            val wp = WalkPlayer(
                context = applicationContext,
                treeUri = treeUri,
                tracks = tracks,
                titleFromTag = { settings.walkTitleFromTag },
                onPositionChanged = { pos ->
                    // место пишем, только если играет выбранная сейчас папка (как раньше)
                    if (pos.folderUri == settings.soundFolderUri) settings.folderPosition = pos
                },
                onStateChanged = { updateWalkPlayerNotification() },
                onAllTracksFailed = { onWalkPlayerFailed() }
            )
            walkPlayer = wp
            wp.setSpeed(settings.walkSpeedTenths)
            wp.start(start.first, start.second) // аудиофокус ExoPlayer берёт сам
            startWalkUiUpdates()
            startFolderSaver()
        }
    }

    /** Длина файла в мс; не удалось узнать — null. */
    private fun trackDuration(treeUri: Uri, track: FolderTrack): Long? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(applicationContext, trackUri(treeUri, track.documentId))
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (_: Exception) {
            null
        } finally {
            try { r.release() } catch (_: Exception) {}
        }
    }

    private fun requestWalkFocus() {
        try {
            audioFocusRequest?.let {
                (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it)
            }
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(walkAttrs)
                .build()
            audioFocusRequest = request
            // результат не проверяем: играем в любом случае
            (getSystemService(Context.AUDIO_SERVICE) as AudioManager).requestAudioFocus(request)
        } catch (_: Exception) {
        }
    }

    /** Позиция в плеере сама в StateFlow не попадает: раз в секунду отдаём свежий снимок экрану. */
    private fun startWalkUiUpdates() {
        walkUiJob?.cancel()
        walkUiJob = serviceScope.launch {
            while (isActive) {
                walkPlayer?.publish()
                // экран не виден — не тратим батарею, ждём, пока откроют
                if (uiVisible.value) delay(1_000L) else uiVisible.first { it }
            }
        }
    }

    private fun startFolderSaver() {
        folderSaveJob?.cancel()
        folderSaveJob = serviceScope.launch {
            while (isActive) {
                delay(10_000L)
                walkPlayer?.savePosition()
            }
        }
    }

    /** Ни один файл папки не открылся: плеер закрыть, запасной системный будильник (как раньше). */
    private fun onWalkPlayerFailed() {
        walkUiJob?.cancel()
        walkPlayer?.let { wp -> walkPlayer = null; try { wp.release() } catch (_: Exception) {} }
        cancelWalkPlayerNotification()
        folderTreeUri = null
        if (soundShouldPlay()) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { playSingleUri(it) }
        }
    }

    /**
     * Карточка плеера прогулки в шторке и на экране блокировки — отдельно от уведомления таймера.
     * Android 13+ рисует кнопки сам по MediaSession (пауза, предыдущий/следующий файл);
     * Android 12 и ниже берёт пять кнопок из самого уведомления.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun updateWalkPlayerNotification() {
        val wp = walkPlayer ?: return
        val ui = WalkPlayer.ui.value ?: return
        val strings = settings.getStrings()
        val n = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_finish)
            .setContentTitle(ui.title)
            .setContentText(trackCounter(ui.index, ui.count))
            .setContentIntent(openAppPendingIntent())
            .setOngoing(ui.isPlaying)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_walk_prev, strings.playerPrevious, notificationAction(ACTION_WALK_PREV))
            .addAction(R.drawable.ic_walk_back, strings.playerBack15, notificationAction(ACTION_WALK_BACK))
            .addAction(
                if (ui.isPlaying) R.drawable.ic_walk_pause else R.drawable.ic_walk_play,
                strings.playerPlayPause, notificationAction(ACTION_WALK_TOGGLE)
            )
            .addAction(R.drawable.ic_walk_forward, strings.playerForward15, notificationAction(ACTION_WALK_FORWARD))
            .addAction(R.drawable.ic_walk_next, strings.playerNext, notificationAction(ACTION_WALK_NEXT))
            .setStyle(MediaStyleNotificationHelper.MediaStyle(wp.session).setShowActionsInCompactView(1, 2, 3))
            .build()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(WALK_PLAYER_NOTIFICATION_ID, n)
    }

    private fun cancelWalkPlayerNotification() {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(WALK_PLAYER_NOTIFICATION_ID)
    }

    /** Открыть приложение — то же, что по нажатию на уведомление таймера. */
    private fun openAppPendingIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun playRingtoneFallback(uri: Uri) {
        try {
            val rt = RingtoneManager.getRingtone(applicationContext, uri)
            if (rt != null) {
                rt.audioAttributes = currentSoundAttrs()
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
        stopEffects()
        stopSound()
        cancelLapEndNotification()
    }

    /** Вибрация и вспышка. Звук не трогает. */
    private fun stopEffects() {
        alertJob?.cancel()
        alertJob = null
        setTorchOffSafe()
    }

    /** Только звук (плеер и запасной рингтон). */
    private fun stopSound() {
        folderLoadJob?.cancel()
        folderSaveJob?.cancel()
        walkUiJob?.cancel()
        saveFolderPosition()
        audioFocusRequest?.let {
            try { (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) } catch (_: Exception) {}
        }
        audioFocusRequest = null
        walkPlayer?.let { wp ->
            walkPlayer = null
            try { wp.release() } catch (_: Exception) {}
        }
        cancelWalkPlayerNotification()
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
        folderTreeUri = null
    }

    /** Запомнить файл и место в нём — только если играет папка, которая выбрана сейчас (проверка в WalkPlayer-колбэке). */
    private fun saveFolderPosition() {
        walkPlayer?.savePosition()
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
    private fun acquireWakeLock(timeoutMs: Long = intervalMillis + 60 * 60 * 1000L) {
        releaseWakeLock()
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LoopTimer:ServiceWakeLock").apply {
                setReferenceCounted(false)
                acquire(timeoutMs)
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
            // Конец круга при «Будить телефон»: важный канал — всплывает поверх приложений,
            // на заблокированном экране открывает окно таймера. Сам молчит: звучат только сигналы.
            val lapChannel = NotificationChannel(
                LAP_CHANNEL_ID,
                settings.getStrings().lapAlertChannel,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(lapChannel)
        }
    }

    /** Окно конца круга: на блокировке — экран таймера поверх неё, иначе — всплывающее уведомление с кнопкой. */
    private fun postLapEndNotification() {
        val strings = settings.getStrings()
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val fullScreen = PendingIntent.getActivity(
            this, 2, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val confirmLabel = if (settings.walkModeEnabled) strings.startWalkButton else strings.okButton
        val n = NotificationCompat.Builder(this, LAP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle("${strings.lapPrefix}$currentLap")
            .setContentText(strings.lapEndedStatus)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // setSilent не ставим: он прячет уведомление в «тихую» группу, и оно не всплывает.
            // Тишину даёт сам канал (без звука и вибрации).
            .setOnlyAlertOnce(true)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .addAction(R.drawable.ic_notification_ok, confirmLabel, notificationAction(ACTION_OK))
            .setOngoing(true)
            .build()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(LAP_NOTIFICATION_ID, n)
    }

    private fun cancelLapEndNotification() {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(LAP_NOTIFICATION_ID)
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
        val walking = isWalking
        val countingDown = !isWaitingOk && !paused && !walking
        val lap = "${strings.lapPrefix}$currentLap"
        val status = when {
            // номер текущей прогулки за сегодня — как на главном экране
            walking -> {
                val n = walksOn(java.time.LocalDate.now(), settings.loadWalks(), java.time.ZoneId.systemDefault()).size + 1
                "${strings.walkNumberPrefix}$n"
            }
            isWaitingOk -> "$lap • ${strings.lapEndedStatus}"
            paused -> "$lap • ${strings.pausedStatus}"
            else -> lap
        }
        val (action, icon, label) = when {
            walking -> Triple(ACTION_WALK_END, R.drawable.ic_notification_finish, strings.finishWalkButton)
            isWaitingOk && settings.walkModeEnabled ->
                Triple(ACTION_OK, R.drawable.ic_notification_ok, strings.startWalkButton)
            isWaitingOk -> Triple(ACTION_OK, R.drawable.ic_notification_ok, strings.okButton)
            paused -> Triple(ACTION_RESUME, R.drawable.ic_notification_resume, strings.resumeButton)
            else -> Triple(ACTION_PAUSE, R.drawable.ic_notification_pause, strings.pauseButton)
        }
        val displayTime = formatDuration(((remainingMs + 999L) / 1000L) * 1000L)
        val content = RemoteViews(packageName, R.layout.notification_timer).apply {
            setViewVisibility(R.id.notification_countdown, if (countingDown || walking) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.notification_fixed_time, if (countingDown || walking) View.GONE else View.VISIBLE)
            if (walking) {
                // секундомер прогулки идёт вверх от начала прогулки
                setChronometerCountDown(R.id.notification_countdown, false)
                setChronometer(R.id.notification_countdown, walkStartElapsed, null, true)
            } else if (countingDown) {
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
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentText(if (countingDown || walking) status else "$displayTime • $status")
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
        const val ACTION_WALK_NOW = "io.github.sergek76.looptimer.action.WALK_NOW"
        const val ACTION_WALK_END = "io.github.sergek76.looptimer.action.WALK_END"
        const val ACTION_WALK_TOGGLE = "io.github.sergek76.looptimer.action.WALK_TOGGLE"
        const val ACTION_WALK_BACK = "io.github.sergek76.looptimer.action.WALK_BACK"
        const val ACTION_WALK_FORWARD = "io.github.sergek76.looptimer.action.WALK_FORWARD"
        const val ACTION_WALK_PREV = "io.github.sergek76.looptimer.action.WALK_PREV"
        const val ACTION_WALK_NEXT = "io.github.sergek76.looptimer.action.WALK_NEXT"
        const val ACTION_WALK_SPEED = "io.github.sergek76.looptimer.action.WALK_SPEED"
        const val EXTRA_WALK_SPEED = "walk_speed_tenths"
        const val ACTION_REFRESH = "io.github.sergek76.looptimer.action.REFRESH"
        const val ACTION_LAP_ALARM = "io.github.sergek76.looptimer.action.LAP_ALARM"
        const val EXTRA_INTERVAL_MS = "io.github.sergek76.looptimer.extra.INTERVAL_MS"

        const val CHANNEL_ID = "looptimer_channel"
        const val LAP_CHANNEL_ID = "looptimer_lap_end"
        const val LAP_NOTIFICATION_ID = 1003
        const val NOTIFICATION_ID = 1001
        const val WALK_PLAYER_NOTIFICATION_ID = 1002

        private val _state = MutableStateFlow(TimerUiState())
        val state: StateFlow<TimerUiState> = _state.asStateFlow()

        // Виден ли сейчас экран приложения: от этого зависит, как часто обновлять отсчёт
        private val uiVisible = MutableStateFlow(false)

        fun setUiVisible(visible: Boolean) {
            uiVisible.value = visible
        }
    }
}
