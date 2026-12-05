package io.github.sergek76.looptimer

import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Что показывает мини-плеер. null в WalkPlayer.ui — плеера нет. */
data class WalkPlayerUi(
    val title: String,
    val index: Int,
    val count: Int,
    val positionMs: Long,
    val durationMs: Long,   // 0 — длина пока неизвестна
    val isPlaying: Boolean,
    val speedTenths: Int = WALK_SPEED_NORMAL
)

internal const val WALK_SEEK_STEP_MS = 15_000L
internal const val WALK_PREV_THRESHOLD_MS = 3_000L

/**
 * Звук прогулки из папки на Media3. Живёт внутри TimerService, только на прогулке.
 * Пауза при звонке и при отключении наушников — силами ExoPlayer
 * (handleAudioFocus = true, handleAudioBecomingNoisy = true), см. developer.android.com/media/optimize/audio-focus.
 */
@OptIn(UnstableApi::class)
class WalkPlayer(
    private val context: Context,
    private val treeUri: Uri,
    private val tracks: List<FolderTrack>,
    private val titleFromTag: () -> Boolean,
    private val onPositionChanged: (FolderPosition) -> Unit,  // сохранить место (TimerService → settings)
    private val onStateChanged: () -> Unit,                    // обновить уведомление-плеер
    private val onAllTracksFailed: () -> Unit                  // ни один файл не открылся
) {
    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            /* handleAudioFocus = */ true
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .setSeekBackIncrementMs(WALK_SEEK_STEP_MS)
        .setSeekForwardIncrementMs(WALK_SEEK_STEP_MS)
        .setMaxSeekToPreviousPositionMs(WALK_PREV_THRESHOLD_MS)
        .build()

    val session: MediaSession = MediaSession.Builder(context, player)
        .setId("looptimer_walk")
        .setCallback(object : MediaSession.Callback {
            // Наушники: «следующий / предыдущий» перехватываем, остальное Media3 обрабатывает сам
            override fun onMediaButtonEvent(
                session: MediaSession,
                controllerInfo: MediaSession.ControllerInfo,
                intent: Intent
            ): Boolean {
                @Suppress("DEPRECATION")
                val ev = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
                // Наушники: «следующий / предыдущий» = перемотка ±15 с, как в плеерах аудиокниг
                // (решение Серджио). Файлы листаются с экрана и из шторки — их это не касается.
                if (ev != null) {
                    val forward = ev.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT || ev.keyCode == KeyEvent.KEYCODE_MEDIA_SKIP_FORWARD
                    val back = ev.keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS || ev.keyCode == KeyEvent.KEYCODE_MEDIA_SKIP_BACKWARD
                    if (forward || back) {
                        if (ev.action == KeyEvent.ACTION_DOWN && ev.repeatCount == 0) {
                            if (forward) player.seekForward() else player.seekBack()
                        }
                        return true // обработали сами, Media3 файл не переключает
                    }
                }
                return false
            }
        })
        .build()

    private var errorStreak = 0

    init {
        player.setMediaItems(tracks.map { t ->
            MediaItem.Builder()
                .setUri(trackUri(treeUri, t.documentId))
                .setMediaId(t.name)
                .setMediaMetadata(MediaMetadata.Builder().setDisplayTitle(t.name).build())
                .build()
        })
        player.repeatMode = Player.REPEAT_MODE_ALL // после последнего файла — с начала папки
        player.addListener(object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                publish()
                onStateChanged()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) errorStreak = 0
                if (!isPlaying) savePosition() // пауза, звонок, отключили наушники
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                savePosition() // перемотка, смена файла, переход по кругу
            }

            override fun onPlayerError(error: PlaybackException) {
                errorStreak += 1
                if (errorStreak >= tracks.size) {
                    onAllTracksFailed()
                    return
                }
                // файл не открылся — следующий по кругу
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        })
    }

    /** Начать с файла index, с места startMs. */
    fun start(index: Int, startMs: Long) {
        player.seekTo(index, startMs)
        player.prepare()
        player.play()
    }

    fun togglePause() { if (player.isPlaying) player.pause() else player.play() }
    fun back15() = player.seekBack()
    fun forward15() = player.seekForward()
    fun previous() = player.seekToPrevious()   // порог 3 с — WALK_PREV_THRESHOLD_MS
    fun next() = player.seekToNextMediaItem()
    /** Скорость в десятых (10 = 1×). Тон голоса ExoPlayer сохраняет сам. */
    fun setSpeed(tenths: Int) = player.setPlaybackSpeed(clampWalkSpeed(tenths) / 10f)

    fun savePosition() {
        val i = player.currentMediaItemIndex
        if (i !in tracks.indices) return
        onPositionChanged(FolderPosition(treeUri.toString(), tracks[i].name, player.currentPosition.coerceAtLeast(0L)))
    }

    /** Остановить и освободить. Место сохраняется. После release() объект не использовать. */
    fun release() {
        savePosition()
        _ui.value = null
        session.release()
        player.release()
    }

    /** Свежий снимок для экрана (позиция идёт сама, поэтому экран зовёт это раз в секунду). */
    fun publish() {
        val i = player.currentMediaItemIndex
        if (i !in tracks.indices) return
        val tag = player.mediaMetadata.title?.toString()
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        _ui.value = WalkPlayerUi(
            title = walkTrackTitle(tag, tracks[i].name, titleFromTag()),
            index = i,
            count = tracks.size,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            isPlaying = player.isPlaying,
            speedTenths = Math.round(player.playbackParameters.speed * 10)
        )
    }

    companion object {
        private val _ui = MutableStateFlow<WalkPlayerUi?>(null)
        val ui: StateFlow<WalkPlayerUi?> = _ui.asStateFlow()
    }
}
