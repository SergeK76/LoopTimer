# План: мини-плеер на прогулке на Media3

> **Для исполнителя:** работай по задачам сверху вниз, отмечай `- [ ]` → `- [x]` сразу после проверки сборки. Задумка и решения Серджио — в `docs/plans/2026-12-02-walk-mini-player.md`, читать перед началом.

**Цель:** звук прогулки из папки играет через Media3 (ExoPlayer + MediaSession); на экране прогулки мини-плеер; управление из шторки, с экрана блокировки и с наушников; автопауза при звонке и при отключении наушников.

**Архитектура:** новый класс `WalkPlayer` владеет ExoPlayer и MediaSession и живёт внутри уже работающего `TimerService` (он и так foreground). Отдельного MediaSessionService не делаем: второй foreground-сервис на Android 12+ упирается в запрет запуска из фона. Карточку плеера в шторке даёт отдельное уведомление в стиле MediaStyle, привязанное к сессии (`MediaStyleNotificationHelper.MediaStyle(session)` — проверено по исходникам Media3: сессия и стиль работают без MediaSessionService). Экран читает состояние плеера из `StateFlow`, кнопки шлют intent в `TimerService` — как уже сделано для остальных кнопок.

**Что не трогаем:** сигнал конца круга и звук прогулки одиночной мелодией — они остаются на MediaPlayer. Плеер появляется только при звуке прогулки из папки.

**Стек:** Kotlin 1.9.24, AGP 8.5.0, compileSdk 34, Compose. Media3 **1.4.1** — последняя версия, которой хватает compileSdk 34: с 1.5.0 нужен compileSdk 35 (release notes Media3). Повышать compileSdk/AGP без согласия Серджио нельзя.

---

## Как работать по плану

1. Перед началом: `git switch -c feature/walk-player` от `main`. В `main` не мерджить, ничего не пушить: пуш в `main` выпускает публичный релиз.
2. Проверка после каждой задачи:
   `export ANDROID_HOME=~/Library/Android/sdk && ./gradlew --offline testDebugUnitTest assembleDebug -q; echo "EXIT=$?"`
   Исключение — задача 1: там первый раз скачивается Media3, запускать **без** `--offline`.
   Если `EXIT=0`, **сразу** отметь задачу `- [x]`, потом бери следующую.
3. Задачи с проверкой на телефоне не отмечай: пометь «ждёт проверки пользователем» и иди дальше.
4. Если план расходится с кодом или API Media3 1.4.1 не такое, как в плане, — не выдумывай: проверь по документации Media3 (context7 `/androidx/media`), а если не сходится — остановись и опиши расхождение.
5. Не читать и не трогать `~/.android/looptimer` (ключ подписи).
6. Коммит после каждого этапа, в конце сообщения строка `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

Код: `app/src/main/java/io/github/sergek76/looptimer/`, тесты: `app/src/test/java/io/github/sergek76/looptimer/`.

## Решения Серджио (не менять)

- Плеер виден только на прогулке и только когда звук прогулки идёт из папки.
- **Портрет:** плеер **наверху**, сразу под шапкой, над карточкой прогулки (внизу у «Завершить прогулку» его не ставить — промахнуться на ходу). Две строки подписи (название бегущей строкой, если не влезает; под ним «3/12 · 12:04 / 41:30»), под ними полоса из пяти кнопок высотой 64 dp: предыдущий файл, −15 с, пауза/играть, +15 с, следующий файл. Тонкая полоска прогресса по нижнему краю полосы. Ниже — карточка прогулки без изменений, затем «Завершить прогулку» и «Стоп».
- **Горизонталь:** плеер — одна полоса во всю ширину снизу экрана: слева название (бегущая строка) и «3/12», в центре те же пять кнопок **того же размера и шага, что в портрете**, справа «12:04 / 41:30». Всё свободное место — названию.
- **Название:** настройка прогулки «Название файла: тег / имя файла». «Тег» по умолчанию: название из тега, если тега нет — имя файла без расширения. «Имя файла»: всегда имя файла без расширения.
- **Пауза** — только звук, секундомер прогулки идёт.
- **Автопауза** при звонке (после — продолжить) и при отключении наушников / Bluetooth.
- **«Предыдущий»:** если с начала файла прошло больше 3 с — в начало файла, иначе в предыдущий файл.
- **Место в папке:** как сейчас каждые 10 с, при смене файла и при остановке, **плюс** сразу при паузе и перемотке.
- После последнего файла папка идёт с начала (как сейчас).
- Откат 30 с при старте прогулки — правила как сейчас (`rewindPoint`, только при точном совпадении имени файла).
- Наушники: стандартные команды Android через MediaSession; «перемотка» = ±15 с, «следующий/предыдущий» = файл.

---

## Этап A. Подключение Media3

### - [x] A.1 Зависимости

**Файл:** `app/build.gradle.kts`, блок `dependencies`.

Добавить:

```kotlin
    // Плеер звука прогулки: кнопки наушников, шторка, пауза при звонке
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
```

Проверка — **без** `--offline` (скачать библиотеки):
`export ANDROID_HOME=~/Library/Android/sdk && ./gradlew testDebugUnitTest assembleDebug -q; echo "EXIT=$?"`

Если сборка падает с ошибкой про `minCompileSdk` — **остановиться** и сообщить: значит, 1.4.1 тоже требует compileSdk выше 34.

---

## Этап B. Логика без Android (с автотестами)

### - [x] B.1 Название файла и подпись «3/12»

**Файл:** `FolderPlayback.kt` (дописать в конец). **Тест:** `FolderPlaybackTest.kt`.

Сначала тесты:

```kotlin
    @Test
    fun displayTitle_tagUsedWhenPresent() {
        assertEquals("Глава 1", walkTrackTitle(tagTitle = "Глава 1", fileName = "01.mp3", useTag = true))
    }

    @Test
    fun displayTitle_blankTagFallsBackToFileName() {
        assertEquals("01 Начало", walkTrackTitle(tagTitle = "  ", fileName = "01 Начало.mp3", useTag = true))
        assertEquals("01 Начало", walkTrackTitle(tagTitle = null, fileName = "01 Начало.mp3", useTag = true))
    }

    @Test
    fun displayTitle_fileNameModeIgnoresTag() {
        assertEquals("01 Начало", walkTrackTitle(tagTitle = "Глава 1", fileName = "01 Начало.mp3", useTag = false))
    }

    @Test
    fun displayTitle_nameWithoutExtensionKeptAsIs() {
        assertEquals("README", walkTrackTitle(tagTitle = null, fileName = "README", useTag = false))
        assertEquals("a.b", walkTrackTitle(tagTitle = null, fileName = "a.b.mp3", useTag = false))
    }

    @Test
    fun trackCounter_isOneBased() {
        assertEquals("3/12", trackCounter(index = 2, count = 12))
    }
```

Запустить `./gradlew --offline testDebugUnitTest -q` — должны упасть (функций нет).

Потом код:

```kotlin
/** Что показать как название файла на прогулке. useTag — настройка «тег», иначе «имя файла». */
internal fun walkTrackTitle(tagTitle: String?, fileName: String, useTag: Boolean): String {
    if (useTag && !tagTitle.isNullOrBlank()) return tagTitle.trim()
    val dot = fileName.lastIndexOf('.')
    return if (dot > 0) fileName.substring(0, dot) else fileName
}

/** «3/12»: номер файла с единицы / всего файлов. */
internal fun trackCounter(index: Int, count: Int): String = "${index + 1}/$count"
```

Проверка сборки, отметить.

### - [x] B.2 Настройка «Название файла: тег / имя файла»

**Файл:** `SettingsManager.kt`, сразу после `walkRingtoneTitle`. **Тест:** не нужен (простое поле, как соседние).

```kotlin
    // Название файла в плеере прогулки: true — из тега (нет тега — имя файла), false — имя файла
    var walkTitleFromTag: Boolean
        get() = prefs.getBoolean("walk_title_from_tag", true)
        set(value) = prefs.edit().putBoolean("walk_title_from_tag", value).apply()
```

Проверка сборки, отметить. **Коммит этапов A–B.**

---

## Этап C. WalkPlayer — плеер прогулки на Media3

### - [x] C.1 Класс WalkPlayer

**Создать:** `WalkPlayer.kt`.

Задачи класса: собрать ExoPlayer с плейлистом из файлов папки, MediaSession, отдавать состояние для экрана, сохранять место, пропускать битые файлы.

```kotlin
package io.github.sergek76.looptimer

import android.content.Context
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
    val isPlaying: Boolean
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
            isPlaying = player.isPlaying
        )
    }

    companion object {
        private val _ui = MutableStateFlow<WalkPlayerUi?>(null)
        val ui: StateFlow<WalkPlayerUi?> = _ui.asStateFlow()
    }
}
```

Важно проверить при написании (по документации Media3 1.4.1, не по памяти):
- `ExoPlayer.Builder.setMaxSeekToPreviousPositionMs` есть в 1.4.1;
- тег берётся из `player.mediaMetadata.title` (Media3 заполняет его из ID3 после загрузки файла);
- `onPlayerError` после ошибки оставляет плеер в `STATE_IDLE`, поэтому нужен `prepare()`.

Проверка сборки, отметить.

---

## Этап D. TimerService переходит на WalkPlayer

### - [x] D.1 Папка прогулки играет через WalkPlayer

**Файл:** `TimerService.kt`.

1. Поле: `private var walkPlayer: WalkPlayer? = null`.
2. `playFolder(treeUri)`: всё до вычисления `start` (чтение папки, `resumePoint`, откат 30 с) **оставить как есть**. Заменить хвост:

   было:
   ```kotlin
            folderTreeUri = treeUri
            folderTracks = tracks
            folderErrorStreak = 0
            requestWalkFocus()
            playTrack(start.first, start.second)
            startFolderSaver()
   ```
   стало:
   ```kotlin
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
            wp.start(start.first, start.second) // аудиофокус ExoPlayer берёт сам
            startFolderSaver()
   ```
3. `startFolderSaver()`: в цикле вместо `saveFolderPosition()` звать `walkPlayer?.savePosition()`.
4. `saveFolderPosition()`: тело заменить на `walkPlayer?.savePosition()`.
5. `stopSound()`: перед блоком `mediaPlayer?.let { ... }` добавить
   ```kotlin
        walkPlayer?.let { wp ->
            walkPlayer = null
            try { wp.release() } catch (_: Exception) {}
        }
        cancelWalkPlayerNotification()
   ```
   (`saveFolderPosition()` в начале `stopSound()` оставить — теперь он сохраняет место из WalkPlayer.)
6. Новый метод — замена `onTrackError` для папки:
   ```kotlin
    /** Ни один файл папки не открылся: плеер закрыть, запасной системный будильник (как раньше). */
    private fun onWalkPlayerFailed() {
        walkPlayer?.let { wp -> walkPlayer = null; try { wp.release() } catch (_: Exception) {} }
        cancelWalkPlayerNotification()
        folderTreeUri = null
        if (soundShouldPlay()) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { playSingleUri(it) }
        }
    }
   ```
7. Удалить ставшие ненужными: `playTrack`, `onTrackError`, `trackSwitchLock`, `releaseTrackSwitchLock`, `folderIndex`, `mediaPlayerPrepared`, `folderErrorStreak` и их использования. `requestWalkFocus()` **оставить** — он нужен одиночной мелодии прогулки. Перед удалением — `grep`, что больше нигде не используются.
8. `onDestroy()`: ничего добавлять не надо, `stopAlerts()` → `stopSound()` закроет плеер.

Проверка сборки, отметить.

### - [x] D.2 Кнопки плеера для экрана

**Файл:** `TimerService.kt`.

В `companion object` добавить:
```kotlin
        const val ACTION_WALK_TOGGLE = "io.github.sergek76.looptimer.action.WALK_TOGGLE"
        const val ACTION_WALK_BACK = "io.github.sergek76.looptimer.action.WALK_BACK"
        const val ACTION_WALK_FORWARD = "io.github.sergek76.looptimer.action.WALK_FORWARD"
        const val ACTION_WALK_PREV = "io.github.sergek76.looptimer.action.WALK_PREV"
        const val ACTION_WALK_NEXT = "io.github.sergek76.looptimer.action.WALK_NEXT"
```

В `onStartCommand` в `when (intent?.action)` рядом с `ACTION_WALK_END`:
```kotlin
            ACTION_WALK_TOGGLE -> walkPlayer?.togglePause()
            ACTION_WALK_BACK -> walkPlayer?.back15()
            ACTION_WALK_FORWARD -> walkPlayer?.forward15()
            ACTION_WALK_PREV -> walkPlayer?.previous()
            ACTION_WALK_NEXT -> walkPlayer?.next()
```

Проверка сборки, отметить.

### - [x] D.3 Карточка плеера в шторке и на экране блокировки

> **Расхождение с планом (исполнитель, 2026-12-02).** Проверено по байткоду media3-session 1.4.1 (`PlayerWrapper.createPlaybackStateCompat`): в системную карточку Android 13+ попадают только кнопки `setCustomLayout` с собственной командой сессии (`SessionCommand`, код `COMMAND_CODE_CUSTOM`), и только если она разрешена «контроллеру уведомления», который создаёт `MediaSessionService`. Без `MediaSessionService` разрешённые команды остаются по умолчанию — кнопки −15 / +15 в карточке Android 13+ **не появятся**. Кнопки с `setPlayerCommand` туда не попадают вовсе. Поэтому `setCustomLayout` не делали. Сделано: карточка `MediaStyle(session)`, пять действий для Android 12 и ниже (компактно — −15, пауза, +15). На Android 13+ карточка покажет пауза/играть и предыдущий/следующий файл. Как получить ±15 на Android 13+ — решать Серджио.

**Файл:** `TimerService.kt`.

Отдельное уведомление `WALK_PLAYER_NOTIFICATION_ID = 1002` в том же канале `CHANNEL_ID`, стиль `MediaStyleNotificationHelper.MediaStyle(session)` из media3-session. Нажатие на карточку открывает приложение (тот же `PendingIntent`, что у основного уведомления — взять из `buildNotification`).

Кнопки −15 / +15 в системной карточке: на Android 13+ кнопки карточки берутся из сессии. Задать их через `session.setCustomLayout(...)` (в 1.4.1 так называется; `setMediaButtonPreferences` появился позже) кнопками `CommandButton.Builder().setIconResId(...)` / `.setPlayerCommand(Player.COMMAND_SEEK_BACK)` и `COMMAND_SEEK_FORWARD`. Иконки-константы `CommandButton.ICON_SKIP_BACK_15` / `ICON_SKIP_FORWARD_15` появились в 1.4.0 — проверить по документации 1.4.1, как их задать в этой версии. Для Android 12 и ниже добавить в само уведомление пять действий (`notificationAction(ACTION_WALK_PREV)` и т. д., иконки — новые векторные `ic_walk_*` в `res/drawable`, по образцу существующих `ic_notification_*`), компактный вид — `setShowActionsInCompactView(1, 2, 3)`.

```kotlin
    private fun updateWalkPlayerNotification() {
        val wp = walkPlayer ?: return
        val ui = WalkPlayer.ui.value ?: return
        val n = NotificationCompat.Builder(this, CHANNEL_ID) // так же собрано основное уведомление
            .setSmallIcon(R.drawable.ic_notification_finish)
            .setContentTitle(ui.title)
            .setContentText(trackCounter(ui.index, ui.count))
            .setOngoing(ui.isPlaying)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setStyle(MediaStyleNotificationHelper.MediaStyle(wp.session))
            // .addAction(...) × 5 для Android 12 и ниже
            .build()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(WALK_PLAYER_NOTIFICATION_ID, n)
    }

    private fun cancelWalkPlayerNotification() {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(WALK_PLAYER_NOTIFICATION_ID)
    }
```

Основное уведомление собрано через `NotificationCompat.Builder` с `setContentIntent(openPendingIntent)` (в `buildNotification`) — взять тот же `openPendingIntent`. `MediaStyleNotificationHelper.MediaStyle` — стиль для `NotificationCompat` из media3-session.

Проверка сборки, отметить. **Коммит этапов C–D.**

---

## Этап E. Экран

### - [x] E.1 Строки на 9 языках

**Файл:** `Strings.kt`. В `data class AppStrings` и во все 9 языков добавить поля (рядом с `finishWalkButton`):

| поле | ru | en | es | pt | de | fr | zh | hi | it |
|---|---|---|---|---|---|---|---|---|---|
| `walkTitleLabel` | Название файла | File title | Título del archivo | Título do arquivo | Dateititel | Titre du fichier | 文件标题 | फ़ाइल का नाम | Titolo del file |
| `walkTitleFromTag` | Из тега | From tag | De la etiqueta | Da etiqueta | Aus Tag | Depuis le tag | 来自标签 | टैग से | Dal tag |
| `walkTitleFromFileName` | Имя файла | File name | Nombre del archivo | Nome do arquivo | Dateiname | Nom du fichier | 文件名 | फ़ाइल नाम | Nome del file |
| `playerPrevious` | Предыдущий файл | Previous file | Archivo anterior | Arquivo anterior | Vorherige Datei | Fichier précédent | 上一个文件 | पिछली फ़ाइल | File precedente |
| `playerBack15` | Назад 15 секунд | Back 15 seconds | Atrás 15 segundos | Voltar 15 segundos | 15 Sekunden zurück | Reculer de 15 secondes | 后退 15 秒 | 15 सेकंड पीछे | Indietro di 15 secondi |
| `playerPlayPause` | Пауза / играть | Pause / play | Pausa / reproducir | Pausar / tocar | Pause / Wiedergabe | Pause / lecture | 暂停 / 播放 | रोकें / चलाएँ | Pausa / riproduci |
| `playerForward15` | Вперёд 15 секунд | Forward 15 seconds | Adelante 15 segundos | Avançar 15 segundos | 15 Sekunden vor | Avancer de 15 secondes | 前进 15 秒 | 15 सेकंड आगे | Avanti di 15 secondi |
| `playerNext` | Следующий файл | Next file | Archivo siguiente | Próximo arquivo | Nächste Datei | Fichier suivant | 下一个文件 | अगली फ़ाइल | File successivo |

`StringsTest.kt` уже проверяет, что строки не пустые во всех языках — после добавления он должен проходить.

Проверка сборки, отметить.

### - [x] E.2 Компонент WalkPlayerBar

> **Сверено (исполнитель).** Иконок «15» в material-icons-extended 1.6.8 нет (есть 5/10/30) — взяты `Replay` и `AutoMirrored.Filled.Forward` без цифры.

**Создать:** `WalkPlayerBar.kt`. Один компонент, два вида: `wide = false` (портрет) и `wide = true` (горизонталь).

```kotlin
package io.github.sergek76.looptimer

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val PLAYER_BUTTON_WIDTH = 56.dp   // одинаковый шаг кнопок в портрете и горизонтали
private val PLAYER_HEIGHT = 64.dp         // высота как у кнопок «Завершить» и «Стоп»

private fun sendWalk(context: Context, action: String) {
    context.startService(Intent(context, TimerService::class.java).setAction(action))
}

@Composable
private fun PlayerButtons(ui: WalkPlayerUi, strings: AppStrings) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        val items: List<Triple<ImageVector, String, String>> = listOf(
            Triple(Icons.Default.SkipPrevious, strings.playerPrevious, TimerService.ACTION_WALK_PREV),
            Triple(Icons.Default.Replay, strings.playerBack15, TimerService.ACTION_WALK_BACK),       // иконку «15» подобрать из material-icons-extended (Replay10/Forward10 есть, 15 — проверить)
            Triple(if (ui.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, strings.playerPlayPause, TimerService.ACTION_WALK_TOGGLE),
            Triple(Icons.Default.Forward10, strings.playerForward15, TimerService.ACTION_WALK_FORWARD),
            Triple(Icons.Default.SkipNext, strings.playerNext, TimerService.ACTION_WALK_NEXT)
        )
        items.forEach { (icon, label, action) ->
            IconButton(onClick = { sendWalk(context, action) }, modifier = Modifier.width(PLAYER_BUTTON_WIDTH)) {
                Icon(icon, contentDescription = label, tint = if (action == TimerService.ACTION_WALK_TOGGLE)
                    MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeTitle(text: String, modifier: Modifier = Modifier) {
    // бегущая строка только если не влезает — basicMarquee так и работает
    Text(text, maxLines = 1, modifier = modifier.basicMarquee(), style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun WalkPlayerBar(ui: WalkPlayerUi, strings: AppStrings, wide: Boolean, modifier: Modifier = Modifier) {
    val time = "${formatDuration(ui.positionMs)} / ${if (ui.durationMs > 0) formatDuration(ui.durationMs) else "--:--"}"
    val progress = if (ui.durationMs > 0) (ui.positionMs.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f
    val counter = trackCounter(ui.index, ui.count)

    if (!wide) {
        Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            MarqueeTitle(ui.title)
            Text("$counter · $time", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(PLAYER_HEIGHT).clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.align(Alignment.Center)) { PlayerButtons(ui, strings) }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.BottomStart))
            }
        }
    } else {
        Box(modifier.fillMaxWidth().height(PLAYER_HEIGHT).clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MarqueeTitle(ui.title)
                    Text(counter, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                PlayerButtons(ui, strings)
                Text(time, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(96.dp),
                    maxLines = 1, overflow = TextOverflow.Clip)
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.BottomStart))
        }
    }
}
```

Уточнить при написании: есть ли в `material-icons-extended` иконки «назад/вперёд 15» (`Replay`, `Forward10`, `Forward30` точно есть; если 15 нет — `Replay` и `Forward` без цифры, цифра уже в подписи для озвучки). `basicMarquee` в версии Compose из BOM 2024.06 — проверить, помечен ли ещё экспериментальным. `formatDuration` уже общая функция (в `SettingsManager.kt`), импорт не нужен.

Проверка сборки, отметить.

### - [x] E.3 Плеер на экране прогулки

> **Расхождение с планом (исполнитель).** В горизонтали `Row` лежит внутри прокручиваемого `Box` (`verticalScroll`), там `weight(1f)` у `Row` невозможен. Сделано по замыслу: в `Column` обёрнут весь прокручиваемый блок (ему `weight(1f)`), плеер — под ним во всю ширину; высота для центровки (`viewportHeight`) уменьшена на высоту плеера с отступом.

**Файл:** `MainActivity.kt`.

1. Состояние: рядом с `val timerState ...` добавить
   ```kotlin
    val walkPlayerUi by WalkPlayer.ui.collectAsState()
   ```
   Позиция в плеере сама в `StateFlow` не обновляется. Тикер `startTicker()` на прогулке **не работает** (он останавливается при конце круга), поэтому в `TimerService` нужен свой цикл, по образцу тикера:
   ```kotlin
    private var walkUiJob: Job? = null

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
   ```
   Запускать в `playFolder` сразу после `wp.start(...)`, отменять (`walkUiJob?.cancel()`) в `stopSound()` и `onWalkPlayerFailed()`.
2. **Портрет** — плеер над карточкой прогулки, `timerControls` не трогать. Две ветки портрета:
   - `maxHeight >= 600.dp` (колонка с кнопками внизу): сразу после блока `if (!timerState.isRunning) { presets() ... }` и перед `Box(... weight(1f))` с `timerCard(...)`:
     ```kotlin
                            if (timerState.isWalking) walkPlayerUi?.let {
                                WalkPlayerBar(it, strings, wide = false)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
     ```
   - маленький экран (прокручиваемая колонка `presets(); timerCard(...); timerControls(64.dp)`): тот же вызов `WalkPlayerBar(..., wide = false)` перед `timerCard(...)` (отступ там задаёт `spacedBy`, `Spacer` не нужен).
   Порядок сверху вниз: шапка, подпись и кнопки плеера, карточка прогулки, «Завершить прогулку», «Стоп».
3. **Горизонталь** — ветка, где карточка таймера и `presets()`+`timerControls(64.dp)` стоят в `Row`. Обернуть этот `Row` в `Column` и под ним добавить:
   ```kotlin
            if (timerState.isWalking) walkPlayerUi?.let {
                Spacer(Modifier.height(8.dp))
                WalkPlayerBar(it, strings, wide = true)
            }
   ```
   Высоту `Row` при этом ограничить `Modifier.weight(1f)`, чтобы плеер не вытолкнуло за экран.

Проверка сборки, отметить. Вид на телефоне — **ждёт проверки пользователем**.

### - [x] E.4 Переключатель «Название файла» в настройках прогулки

> **Отклонение (исполнитель).** Переключатель стоит в конце блока прогулки — после кнопки «Начать папку сначала», а не сразу после строки «Звук прогулки», чтобы не отрывать эту кнопку от строки папки.

**Файл:** `MainActivity.kt`, блок `if (walkModeEnabled) { ... }` в настройках, после `ListItem` «Звук прогулки», показывать только при `soundSourceIsFolder`.

По образцу соседнего `SettingsChoice` (начало недели):
```kotlin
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
```
и рядом с `var walkSoundEnabled by remember ...`:
```kotlin
    var walkTitleFromTag by remember { mutableStateOf(settings.walkTitleFromTag) }
```
Сигнатуру `SettingsChoice` сверить с существующей (параметры выше взяты из вызова «Начало недели»).

Проверка сборки, отметить. **Коммит этапа E.**

---

## Этап F. Проверка на телефоне (Серджио)

Собрать debug-APK, поставить. Все пункты — **ждут проверки пользователем**:

- [ ] F.1 Прогулка из папки: плеер виден в портрете наверху под шапкой, в горизонтали — полосой снизу; кнопки одного размера в обеих ориентациях.
- [ ] F.2 Длинное название бежит строкой, короткое стоит. Переключатель «тег / имя файла» меняет название.
- [ ] F.3 ±15 с, следующий/предыдущий файл (правило 3 с), пауза — секундомер прогулки при этом идёт.
- [ ] F.4 Откат 30 с при старте прогулки работает как раньше, в т. ч. переход в предыдущий файл.
- [ ] F.5 Место сохраняется: пауза → закрыть приложение из списка недавних → новая прогулка начинается с отката от места паузы.
- [ ] F.6 Карточка плеера в шторке и на экране блокировки: пять кнопок работают. Как уживается с уведомлением таймера.
- [ ] F.7 Наушники Marshall: пауза, следующий/предыдущий, перемотка, двойное нажатие.
- [ ] F.8 Выдернуть наушник / выключить Bluetooth — пауза. Входящий звонок — пауза, после звонка играет дальше.
- [ ] F.9 Конец последнего файла — играет первый. Битый файл в папке — пропускается.
- [ ] F.10 «Завершить прогулку» и «Стоп» — звук стоп, карточка плеера пропадает. Сигнал конца круга и одиночная мелодия прогулки работают как раньше.

После проверки: CHANGELOG, ROADMAP (раздел «Мини-плеер» → «Сделано»), README — отдельно, по согласию Серджио.
