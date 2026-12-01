# План реализации: «Сигнал из папки», «Режим прогулок», «Стоп только в приложении»

Источник требований: `ROADMAP.md` (разделы «Сигнал из папки» и «Режим „Прогулки“»).

Проект: Android, Kotlin 1.9, Jetpack Compose, minSdk 26, пакет `io.github.sergek76.looptimer`.

Все файлы кода лежат в `app/src/main/java/io/github/sergek76/looptimer/`. Ниже имя файла дано без этого пути. Тесты лежат в `app/src/test/java/io/github/sergek76/looptimer/`.

## Как работать по этому плану (обязательно)

**Ветка.** Работать в ветке `feature/folder-walk`. Если её ещё нет, создать от `main`: `git switch -c feature/folder-walk`. В `main` не коммитить и не пушить: пуш в `main` запускает автосборку релиза.

**Порядок задач:**
1. Выполняй задачи строго по порядку. Одна задача = одно логическое изменение.
2. После каждой задачи запусти проверку. Если она прошла, **сразу** поменяй `- [ ]` на `- [x]` у этой задачи в этом файле. Только потом бери следующую.
3. Если проверка не прошла, исправь, и только потом иди дальше. Задачу с непрошедшей проверкой не отмечай.
4. Если отклонился от плана (другое имя, другое место), допиши под задачей строку `> Отклонение: …`.
5. Задачи с пометкой «вместе с пользователем» отмечай только после его подтверждения.

**Коммиты.**
- В конце каждого этапа — коммит. Сообщение на английском, последняя строка `Co-Authored-By: …`, как в истории репо.
- Этот файл плана коммить вместе с кодом: галочки должны попасть в git.
- Пуш — только по команде пользователя.

**Стиль.**
- Не рефактори того, чего задача не требует.
- Комментарии в коде пиши на русском, в стиле существующих.
- Номер версии (`versionName` в `app/build.gradle.kts`) не меняй.

**Команда проверки** (из корня репо `/Users/sergio/Documents/MySoft/LoopTimer`):

```bash
export ANDROID_HOME=~/Library/Android/sdk && ./gradlew --offline testDebugUnitTest assembleDebug -q; echo "EXIT=$?"
```

Успех — `EXIT=0`. Предупреждения компилятора (`w: …`) ошибкой не считаются.

## Карта кода (что где сейчас)

**`TimerService.kt`** — вся логика таймера, служба на переднем плане.
- Команды: `ACTION_START`, `ACTION_OK`, `ACTION_PAUSE`, `ACTION_RESUME`, `ACTION_STOP`, `ACTION_REFRESH`, `ACTION_LAP_ALARM`.
- Их разбирает `onStartCommand`. Ветка `null` — это Android сам перезапустил службу.
- Состояние для экрана: `TimerUiState` в начале файла. Публикуется через `_state` в `companion object`.
- Ключевые функции:
  - `startSession`, `confirmNextLap`, `pauseSession`, `resumeSession`, `stopSession`;
  - `restoreSession`. Внутри неё `when (state)` по `RestoreState` **без `else`**, и `startForeground(...)` вызывается **до** этого `when`;
  - `startTicker`, `onLapAlarm`, `scheduleLapAlarm`/`cancelLapAlarm`, `enterWaitingOkState`;
  - `triggerAlerts`. Звук — через `MediaPlayer`; при ошибке вызывается `playRingtoneFallback`; вибрация и вспышка крутятся в цикле `alertJob`;
  - `stopAlerts` гасит всё сразу;
  - `acquireWakeLock`, `persist`, `buildNotification`, `notificationAction`.

**`TimerMath.kt`** — чистые расчёты без Android: `SavedSession`, `RestoreState`, `restoreState(...)`, `canRestore(...)`. Тесты: `TimerMathTest.kt`.

**`SettingsManager.kt`** — настройки.
- Настройки лежат в `SharedPreferences` `loop_timer_prefs`, сессия — в `loop_timer_session` (`saveSession`/`loadSession`/`clearSession`).
- `settings.language` — текущий язык приложения (`AppLanguage`, у него есть поле `code`).
- Чистые функции внизу файла тестируются в `SettingsLogicTest.kt`.

**`MainActivity.kt`** (~2750 строк).
- `LoopTimerScreen(...)` — главный экран. Внутри:
  - `timerState` — состояние из службы;
  - лямбда `timerCard` — карточка с отсчётом;
  - лямбда `timerControls` — кнопки: главная ОК/Пауза/Продолжить и `OutlinedButton` «Стоп» → `showStopDialog`;
  - экран настроек (`if (showSettings)`) с блоками `appearanceSettings`, `signalSettings`, `screenAndLanguageSettings`;
  - в конце функции диалоги в таком порядке: `showStopDialog`, `SoundBrowserSheet`, окно «круг закончился» поверх настроек.
- `SoundBrowserSheet(...)` — выбор мелодии: системные звуки и кнопка `strings.pickFromDevice` («Выбрать аудиофайл») с лаунчером `filePickerLauncher` (`OpenDocument`).
- `combinedClickable` и `ExperimentalFoundationApi` в файле уже используются.

**`Strings.kt`** — все тексты интерфейса.
- `data class AppStrings` и 9 экземпляров: `RuStrings`, `EnStrings`, `EsStrings`, `PtStrings`, `DeStrings`, `FrStrings`, `ZhStrings`, `HiStrings`, `ItStrings`.
- **Новое поле добавляй во все 9**, иначе не соберётся. `StringsTest` проверяет, что пустых строк нет.

**Ресурсы.**
- `res/layout/notification_timer.xml` — разметка шторки: `notification_countdown` (`Chronometer`), `notification_fixed_time`, `notification_lap_status`, кнопки `notification_primary` и `notification_stop`.
- `res/drawable/ic_notification_*.xml` — иконки кнопок шторки. Галочка `ic_notification_ok.xml` нарисована линией (`strokeColor="#1E2B51"`).

## Решения, принятые по умолчанию

Пользователь может поменять любое из них. Если поменял — сначала правь план, потом пиши код.

**Сигнал из папки:**
- **Порядок файлов** — «естественный»: числа в имени сравниваются как числа (`2.mp3` идёт раньше `10.mp3`), регистр букв не учитывается.
- **Какие файлы берём** — только из самой папки, без вложенных. Файл подходит, если его MIME начинается с `audio/` **или** расширение одно из: `mp3, m4a, m4b, aac, ogg, opus, flac, wav`.
- **Перемотки назад** при продолжении нет.
- **Место запоминается вместе с адресом папки.** Если папку сменили, место не применяется, звук начинается с первого файла.
- **Сохранённого файла больше нет** — играем первый файл, который по тому же порядку идёт после него. Если такого нет — с начала.
- **Когда сохраняется место:**
  - при остановке звука («ОК», «Завершить прогулку», «Стоп»);
  - раз в 10 секунд, пока звук играет. Это нужно, чтобы место не потерялось, если Android выгрузит приложение.
- **Подпись в настройках:** под строкой «Звук» видно имя текущего файла и место в нём.
- **Как звучит папка.** Папка играет **как будильник** (`USAGE_ALARM`, `CONTENT_TYPE_SPEECH`) с запросом аудиофокуса. Решение пользователя: громкость — это громкость будильника, сигнал слышен и в беззвучном режиме. Музыка других приложений на время сигнала ставится на паузу.
- **Как звучит один файл.** Одиночная мелодия играет как будильник (`USAGE_ALARM`), как сейчас.
- **Переход между файлами.** На время переключения на следующий файл служба держит телефон бодрствующим (короткая блокировка сна до 15 с), чтобы следующий файл точно заиграл при выключенном экране.
- **Запасной звук,** если папка пуста или недоступна, — системный будильник `RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)`.

**Режим прогулок:**
- **Где включается:** переключатель в настройках, раздел «Сигнал». По умолчанию выключен.
- **Пока таймер запущен,** переключатель неактивен, под ним подпись «Остановите таймер, чтобы переключить».
- **К каким суткам относится прогулка** — к суткам своего **начала**, по поясу телефона.
- **Общее время сессии:** время прогулки в него входит, паузой не считается.
- **Удаление** ошибочной прогулки — долгим нажатием в истории, с подтверждением. Правки записи в этой версии нет.
- **Номер круга** в режиме прогулок не меняем. Дополнительно показываем «Прогулки сегодня: N · время». Текущая прогулка входит и в N, и во время.
- **Не в этой версии** (остаются в ROADMAP): напоминание о забытой прогулке, кнопка «тише/пауза звука», правка записи, выгрузка истории.

## Этап 1. «Стоп» только в приложении (оба режима)

- [x] **1.1 Убрать «Стоп» из шторки.**
  - `res/layout/notification_timer.xml`: удалить `ImageButton` с `android:id="@+id/notification_stop"`.
  - `TimerService.kt`, функция `buildNotification`: удалить две строки с `R.id.notification_stop`.
  - Файлы `ic_notification_stop.xml` и `bg_notification_stop.xml` не удалять.
  - **Проверка:** `EXIT=0`, в `TimerService.kt` нет `notification_stop`.
- [x] **1.2 Стоп из окна «круг закончился» — через подтверждение.**
  - В `MainActivity.kt`, `LoopTimerScreen`, найти последний `AppDialog` (условие `isWaitingForConfirmation && (showSettings || showSoundSheet || showDeveloperPlanet)`). Сейчас там `onDismissClick` останавливает таймер сразу. Заменить его на `{ showStopDialog = true }`.
  - Блок `if (showStopDialog) { … }` перенести **ниже** этого окна, в самый конец `LoopTimerScreen`, чтобы подтверждение было сверху.
  - **Проверка:** `EXIT=0`.
- [x] **Коммит этапа 1:** `Remove Stop from the notification; stop only from the app with confirmation`.

## Этап 2. Сигнал из папки

### 2A. Чистая логика и хранение

- [x] **2.1 Новый файл `FolderPlayback.kt` — только чистый Kotlin, без импортов `android.*`.**
  ```kotlin
  data class FolderTrack(val documentId: String, val name: String)
  data class FolderPosition(val folderUri: String, val trackName: String, val positionMs: Long)

  /** «Естественное» сравнение имён: без учёта регистра, цифровые куски — как числа ("2" < "10"). */
  internal val naturalNameOrder: Comparator<String>

  /** Сортировка по naturalNameOrder, при равенстве — по documentId. */
  internal fun sortTracks(tracks: List<FolderTrack>): List<FolderTrack>

  /** С какого файла и места начать: (индекс в sorted, позиция мс). Пустой список → null.
   *  saved == null или saved.folderUri != folderUri → (0, 0).
   *  Есть файл с именем saved.trackName → (его индекс, saved.positionMs).
   *  Нет → первый файл, у которого naturalNameOrder.compare(name, saved.trackName) > 0, позиция 0; нет и такого → (0, 0). */
  internal fun resumePoint(sorted: List<FolderTrack>, folderUri: String, saved: FolderPosition?): Pair<Int, Long>?

  /** Следующий индекс по кругу. size <= 0 → 0. */
  internal fun nextIndex(index: Int, size: Int): Int = if (size <= 0) 0 else (index + 1) % size

  /** Подходит ли файл: MIME начинается с "audio/" или расширение из списка (без учёта регистра). */
  internal fun isAudioFile(name: String, mime: String?): Boolean
  // список расширений: mp3, m4a, m4b, aac, ogg, opus, flac, wav
  ```
  - Тесты в новом `FolderPlaybackTest.kt` (JUnit 4, как в `TimerMathTest`):
    - `naturalNameOrder`: `"2.mp3" < "10.mp3"` и `"a.mp3"` == `"A.mp3"` по порядку;
    - `sortTracks`;
    - `resumePoint`: без сохранения, другая папка, существующий файл, удалённый файл (берётся следующий), удалённый последний файл (берётся первый), пустой список;
    - `nextIndex`: по кругу и при `size = 0`;
    - `isAudioFile`: `("x.MP3", null)` → true, `("x.m4b", "application/octet-stream")` → true, `("x.txt", "text/plain")` → false.
  - **Проверка:** `EXIT=0`.
- [x] **2.2 Хранение в `SettingsManager.kt`.** Свойства по образцу соседних (`prefs`):
  - `soundSourceIsFolder: Boolean` — ключ `sound_source_folder`, по умолчанию `false`;
  - `soundFolderUri: String?` — `sound_folder_uri`;
  - `soundFolderTitle: String?` — `sound_folder_title`;
  - `folderPosition: FolderPosition?` — три ключа: `folder_position_uri`, `folder_track_name`, `folder_position_ms`.
    - `get`: если нет `folder_track_name` или `folder_position_uri`, вернуть `null`.
    - `set(null)`: удалить все три ключа.
  - **Проверка:** `EXIT=0`.

### 2B. Чтение папки (Android)

- [x] **2.3 Новый файл `FolderReader.kt`** (Android-код отдельно от чистого `FolderPlayback.kt`):
  ```kotlin
  /** Аудиофайлы в самой папке (без вложенных), отсортированные. Любая ошибка → пустой список. */
  fun listFolderTracks(context: Context, treeUri: Uri): List<FolderTrack>
  fun trackUri(treeUri: Uri, documentId: String): Uri =
      DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
  ```
  - Реализация `listFolderTracks`:
    1. `val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))`.
    2. `context.contentResolver.query(children, arrayOf(COLUMN_DOCUMENT_ID, COLUMN_DISPLAY_NAME, COLUMN_MIME_TYPE), null, null, null)`, где колонки — из `DocumentsContract.Document`.
    3. Пропускать папки (`MIME_TYPE_DIR`) и всё, что не проходит `isAudioFile`.
    4. Вернуть `sortTracks(...)`.
    5. Обернуть всё в `try { … } catch (_: Exception) { emptyList() }`.
  - **Проверка:** `EXIT=0`. Автотестом не покрывается, проверяется на телефоне в 2.9.

### 2C. Воспроизведение в службе (`TimerService.kt`)

- [x] **2.4 Разделить `stopAlerts()`** на две функции:
  - `stopSound()` — всё про `mediaPlayer` и `ringtone`;
  - `stopEffects()` — `alertJob?.cancel()`, `alertJob = null`, `setTorchOffSafe()`.

  `stopAlerts()` остаётся и вызывает обе. Поведение не меняется.
  - **Проверка:** `EXIT=0`.
- [x] **2.5 Поля и сохранение места.**
  - Новые поля службы:
    ```kotlin
    private var folderTreeUri: Uri? = null         // папка, которая играет сейчас; null — играет не папка
    private var folderTracks: List<FolderTrack> = emptyList()
    private var folderIndex: Int = 0
    private var mediaPlayerPrepared = false        // true после onPrepared; false при создании/освобождении плеера
    private var folderErrorStreak = 0
    private var folderLoadJob: Job? = null
    private var folderSaveJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    ```
  - Функция `saveFolderPosition()`. Если `folderTreeUri != null && mediaPlayer != null && mediaPlayerPrepared && folderIndex in folderTracks.indices`:
    - записать `settings.folderPosition = FolderPosition(folderTreeUri.toString(), folderTracks[folderIndex].name, mediaPlayer!!.currentPosition.toLong())`;
    - но **только если** `folderTreeUri.toString() == settings.soundFolderUri`. Пользователь мог сменить папку, пока играла старая.
  - В `stopSound()`, в самом начале:
    1. `folderLoadJob?.cancel()`, `folderSaveJob?.cancel()`;
    2. `saveFolderPosition()`;
    3. отпустить аудиофокус (`audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }`, `audioFocusRequest = null`);
    4. дальше освобождение плеера, как было;
    5. в конце `mediaPlayerPrepared = false`, `folderTreeUri = null`.
  - **Проверка:** `EXIT=0`.
- [x] **2.6 Вынести выбор звука из `triggerAlerts()`.**
  - Перенести текущий код запуска одиночного звука (от `val uriStr = settings.ringtoneUri` до конца блока `if (settings.soundEnabled …)`) в две функции:
    - `playSingleUri(uri: Uri)` — сам `MediaPlayer` с `USAGE_ALARM` и `playRingtoneFallback` при ошибке;
    - `startSound()`:
      ```kotlin
      private fun startSound() {
          if (!settings.soundEnabled) return
          val folder = settings.soundFolderUri
          if (settings.soundSourceIsFolder && folder != null) { playFolder(Uri.parse(folder)); return }
          val uriStr = settings.ringtoneUri
          if (!uriStr.isNullOrBlank()) playSingleUri(Uri.parse(uriStr))
      }
      ```
  - `triggerAlerts()` теперь вызывает `startSound()` вместо перенесённого блока. Остальное в ней (`wakeScreenBriefly`, `alertJob`) не трогать.
  - Добавить функцию `soundShouldPlay(): Boolean = isWaitingOk`. В 3.5 она станет `isWaitingOk || isWalking`.
  - Во **всех** местах одиночного звука, где сейчас проверяется `isWaitingOk` (в `setOnPreparedListener` и в `setOnErrorListener`), заменить проверку на `soundShouldPlay()`.
  - **Проверка:** `EXIT=0`, сигнал с одиночной мелодией работает как раньше.
- [x] **2.7 Воспроизведение папки.**
  - `playFolder(treeUri: Uri)`:
    ```kotlin
    folderLoadJob = serviceScope.launch {
        val tracks = withContext(Dispatchers.IO) { listFolderTracks(applicationContext, treeUri) }
        if (!soundShouldPlay()) return@launch                 // пока читали — нажали ОК/Стоп
        val start = resumePoint(tracks, treeUri.toString(), settings.folderPosition)
        if (start == null) {                                  // пусто или нет доступа
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { playSingleUri(it) }
            return@launch
        }
        folderTreeUri = treeUri; folderTracks = tracks; folderErrorStreak = 0
        requestFolderFocus()
        playTrack(start.first, start.second)
        startFolderSaver()
    }
    ```
  - `requestFolderFocus()`:
    - `AudioManager.requestAudioFocus(AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(folderAttrs).build())`;
    - запрос сохранить в `audioFocusRequest`;
    - результат запроса не проверять: играем в любом случае.
    - Атрибуты: `folderAttrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()`.
  - `startFolderSaver()`: `folderSaveJob = serviceScope.launch { while (isActive) { delay(10_000L); saveFolderPosition() } }`.
  - `playTrack(index: Int, startMs: Long)`:
    0. **Страховка на переход между файлами.** Первой строкой взять короткую блокировку сна: `trackSwitchLock.acquire(15_000L)`. Это гарантия, что телефон не уснёт в паузе между закрытием старого файла и стартом нового (пауза бывает на Huawei в режиме экономии). Блокировка снимается сама через 15 с; дополнительно отпустить её в `setOnPreparedListener` после `start()` и в `stopSound()` (`if (trackSwitchLock.isHeld) trackSwitchLock.release()`, в `try/catch`).
       - Поле службы: `private val trackSwitchLock by lazy { (getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LoopTimer:TrackSwitch").apply { setReferenceCounted(false) } }`.
       - Основную блокировку службы (`acquireWakeLock`) не трогать: эта — отдельная и короткая.
    1. Освободить текущий плеер (`mediaPlayer?.release()`, `mediaPlayer = null`, `mediaPlayerPrepared = false`), `folderIndex = index`.
    2. В `try { … } catch (_: Exception) { onTrackError() }`:
       - `val mp = MediaPlayer()`;
       - `setAudioAttributes(folderAttrs)`;
       - `setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)`;
       - `isLooping = false`;
       - `setDataSource(applicationContext, trackUri(folderTreeUri!!, folderTracks[index].documentId))`;
       - навесить слушатели (ниже);
       - `mediaPlayer = mp`, `mp.prepareAsync()`.
    3. Слушатели. Каждый первым делом проверяет `if (mediaPlayer !== этот mp) return` (`true` для error):
       - `setOnPreparedListener`: `mediaPlayerPrepared = true`, `folderErrorStreak = 0`. Если `startMs > 0` — `seekTo(startMs, MediaPlayer.SEEK_CLOSEST)`. Если `soundShouldPlay()` — `start()`.
       - `setOnCompletionListener`: `settings.folderPosition = FolderPosition(folderTreeUri.toString(), folderTracks[nextIndex(folderIndex, folderTracks.size)].name, 0L)`, затем `playTrack(nextIndex(folderIndex, folderTracks.size), 0L)`.
       - `setOnErrorListener`: `onTrackError()`, вернуть **`true`**. С `true` completion не сработает второй раз.
  - `onTrackError()`: `folderErrorStreak += 1`.
    - Если `folderErrorStreak >= folderTracks.size`: освободить плеер, `folderTreeUri = null`, затем `RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { playSingleUri(it) }`.
    - Иначе, если `soundShouldPlay()`: `playTrack(nextIndex(folderIndex, folderTracks.size), 0L)`.
  - Нужные импорты: `android.media.AudioFocusRequest`, `android.media.AudioManager`, `android.media.RingtoneManager` (уже есть), `kotlinx.coroutines.withContext` (уже есть).
  - **Проверка:** `EXIT=0`.

### 2D. Интерфейс выбора (`MainActivity.kt`, `Strings.kt`)

- [x] **2.8 Кнопка «Выбрать папку» и строка «Звук».**
  - **Новые строки** в `AppStrings` и **во всех 9 языках**:
    - `pickFolder` — «Выбрать папку»;
    - `folderPrefix` — «Папка: »;
    - `folderRestart` — «Начать папку сначала»;
    - `folderFallbackTitle` — «Папка»;
    - `folderNowAt` — «Сейчас: ».
  - **`SoundBrowserSheet`:**
    - Добавить параметр `onFolderSelected: (String) -> Unit`.
    - Под кнопкой `strings.pickFromDevice` добавить такую же `OutlinedButton` с иконкой `Icons.Default.Folder` и текстом `strings.pickFolder`.
    - Лаунчер:
      ```kotlin
      val folderPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
          if (uri != null) {
              try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
              val id = try { DocumentsContract.getTreeDocumentId(uri) } catch (_: Exception) { "" }
              val title = id.substringAfterLast(':').substringAfterLast('/').ifBlank { strings.folderFallbackTitle }
              stopPreview()
              onFolderSelected(title)   // сохранение — у вызывающего
              settings.soundSourceIsFolder = true
              settings.soundFolderUri = uri.toString()
              settings.soundFolderTitle = title
              settings.folderPosition = null
          }
      }
      ```
      Кнопка вызывает `folderPickerLauncher.launch(null)`.
  - **`LoopTimerScreen`:**
    - Рядом с `ringtoneTitle` завести состояние:
      ```kotlin
      var soundSourceIsFolder by remember { mutableStateOf(settings.soundSourceIsFolder) }
      var soundFolderTitle by remember { mutableStateOf(settings.soundFolderTitle ?: "") }
      ```
    - В вызове `SoundBrowserSheet`:
      - `onFolderSelected = { title -> soundSourceIsFolder = true; soundFolderTitle = title; showSoundSheet = false }`;
      - в существующий `onSelected` добавить `settings.soundSourceIsFolder = false` и `soundSourceIsFolder = false`.
  - **`signalSettings`, строка «Звук», `supportingContent`:**
    - если `soundSourceIsFolder` — `Text("${strings.folderPrefix}$soundFolderTitle")`, а под ним (вторая строка в `Column`) `Text("${strings.folderNowAt}${pos.trackName} · ${formatDuration(pos.positionMs)}")`;
    - `pos` = `settings.folderPosition`, только если `pos?.folderUri == settings.soundFolderUri`;
    - иначе `Text(ringtoneTitle)`, как сейчас.
  - **Кнопка «Начать папку сначала»:** только при `soundSourceIsFolder` и выключенном таймере (`!timerState.isRunning`), под строкой «Звук» — `TextButton(onClick = { settings.folderPosition = null; folderPosRefresh++ }) { Text(strings.folderRestart) }`.
    - `folderPosRefresh` — `var folderPosRefresh by remember { mutableIntStateOf(0) }`.
    - `pos` читать через `remember(folderPosRefresh, showSettings) { settings.folderPosition }`, чтобы подпись обновлялась.
  - **Проверка:** `EXIT=0` (`StringsTest` проверит все языки).
- [ ] **2.9 Проверка на телефоне — вместе с пользователем.**
  - Собрать `./gradlew --offline prepareReleaseApk`. Ключ подписи лежит локально у пользователя. Файл появится в `app/build/outputs/distribution/`.
  - Сценарий:
    1. Выбрать папку с файлами `1.mp3`, `2.mp3`, `10.mp3`, круг 20 с.
    2. Сигнал → послушать 15 с → «ОК».
    3. В настройках видно имя файла и место.
    4. Следующий сигнал продолжает с того же места.
    5. Порядок файлов 1 → 2 → 10.
  - Отметить `[x]` только после подтверждения пользователя.
  - **Статус: ждёт проверки пользователем на телефоне.**
- [x] **Коммит этапа 2:** `Play the signal from a folder, resuming where it stopped`.

## Этап 3. Режим прогулок

### 3A. Чистая логика и хранение

- [x] **3.1 Новый файл `WalkLog.kt` — чистый Kotlin + `java.time` (доступен на minSdk 26):**
  ```kotlin
  data class Walk(val startEpochMs: Long, val endEpochMs: Long) {
      val durationMs: Long get() = (endEpochMs - startEpochMs).coerceAtLeast(0L)
  }
  /** Хранение строкой: прогулки через ';', поля через ','. Пример: "1700000000000,1700000600000;…" */
  internal fun serializeWalks(walks: List<Walk>): String
  internal fun parseWalks(raw: String?): List<Walk>   // битые куски пропускать, null/пусто → emptyList()
  /** Сутки прогулки — по началу, в заданном поясе. */
  internal fun walkDay(walk: Walk, zone: ZoneId): LocalDate
  /** По суткам: новые сутки первыми; внутри суток — по началу, ранние первыми. */
  internal fun groupByDay(walks: List<Walk>, zone: ZoneId): List<Pair<LocalDate, List<Walk>>>
  internal fun walksOn(day: LocalDate, walks: List<Walk>, zone: ZoneId): List<Walk>
  ```
  - Тесты в `WalkLogTest.kt`, пояс задавать явно (`ZoneId.of("Europe/Moscow")`):
    - туда-обратно через сериализацию;
    - битая строка;
    - прогулка 23:50–00:20 относится к дню начала;
    - порядок групп и порядок внутри суток;
    - `walksOn`.
  - **Проверка:** `EXIT=0`.
- [x] **3.2 Хранение в `SettingsManager.kt`.**
  - `walkModeEnabled: Boolean` — ключ `walk_mode_enabled`, по умолчанию `false`.
  - Отдельные `private val walkPrefs = context.getSharedPreferences("loop_timer_walks", Context.MODE_PRIVATE)`. Не в сессии: `clearSession()` не должен стирать историю.
  - `fun loadWalks(): List<Walk> = parseWalks(walkPrefs.getString("walks", null))`.
  - `fun addWalk(w: Walk)` и `fun deleteWalk(w: Walk)`: прочитать, изменить список, записать `serializeWalks(...)`.
  - **Проверка:** `EXIT=0`.
- [x] **3.3 Сессия помнит прогулку.**
  - `TimerMath.kt`, в конец `SavedSession` добавить поля со значениями по умолчанию (чтобы старые вызовы в тестах собирались):
    ```kotlin
    val walkStartElapsed: Long? = null,
    val walkStartEpochMs: Long? = null,
    val savedAtEpochMs: Long = 0L
    ```
  - В `enum RestoreState` добавить `WALKING`.
  - В `restoreState(...)` поставить первой веткой `saved.walkStartElapsed != null -> RestoreState.WALKING`.
  - `TimerService.restoreSession()`: в `when (state)` **сразу** добавить ветку `RestoreState.WALKING -> Unit // заполнится в 3.9`. Без неё сборка упадёт.
  - `SettingsManager.saveSession`/`loadSession`: ключи `walk_start`, `walk_start_epoch` (`-1L` = нет, как `paused_at`) и `saved_at_epoch`.
  - В `TimerService.persist()` передавать `savedAtEpochMs = System.currentTimeMillis()`. Прогулочные поля пока `null`: их начнёт заполнять 3.4.
  - Тест в `TimerMathTest.kt`: сессия с `walkStartElapsed = 1L` → `RestoreState.WALKING`.
  - **Проверка:** `EXIT=0`.

### 3B. Строки (нужны дальше в службе и шторке)

- [x] **3.4a Строки — в `AppStrings` и во все 9 языков:**
  - `walkModeTitle` — «Режим прогулок»;
  - `walkModeSubtitle` — «После сигнала — прогулка с секундомером»;
  - `walkModeLocked` — «Остановите таймер, чтобы переключить»;
  - `startWalkButton` — «Начать прогулку»;
  - `finishWalkButton` — «Завершить прогулку»;
  - `walkStatus` — «Прогулка»;
  - `walksToday` — «Прогулки сегодня»;
  - `walkHistoryTitle` — «История прогулок»;
  - `walkHistoryEmpty` — «Пока нет прогулок»;
  - `deleteWalkTitle` — «Удалить прогулку?»;
  - `deleteButton` — «Удалить»;
  - `stopDialogBodyWalking` — «Текущая прогулка сохранится в истории.».
  - **Проверка:** `EXIT=0`.

### 3C. Логика службы (`TimerService.kt`)

- [x] **3.4 Состояние прогулки.**
  - В `TimerUiState` добавить `isWalking: Boolean = false` и `walkStartElapsed: Long = 0L`.
  - Поля службы: `isWalking = false`, `walkStartElapsed = 0L`, `walkStartEpochMs = 0L`.
  - В `persist()` передавать:
    - `walkStartElapsed = if (isWalking) walkStartElapsed else null`;
    - `walkStartEpochMs = if (isWalking) walkStartEpochMs else null`.
  - `soundShouldPlay()` теперь `isWaitingOk || isWalking`.
  - В `acquireWakeLock` добавить параметр `timeoutMs: Long = intervalMillis + 60 * 60 * 1000L`. Существующие вызовы не менять.
  - **Проверка:** `EXIT=0`.
- [x] **3.5 Начало прогулки.**
  - В `onStartCommand`, ветка `ACTION_OK`:
    ```kotlin
    ACTION_OK -> when {
        isWalking -> Unit                                   // на прогулке «ОК» не действует
        settings.walkModeEnabled && isWaitingOk -> startWalk()
        else -> confirmNextLap()
    }
    ```
  - `startWalk()`:
    1. `val now = SystemClock.elapsedRealtime()`. Ожидание до нажатия прибавить к `accumulatedPausedMillis` и обнулить `waitingStartElapsed` — ровно как первые строки `confirmNextLap`.
    2. `stopEffects()`: вибрация и вспышка стоп, **звук не трогать**.
    3. `isWaitingOk = false`, `isWalking = true`, `walkStartElapsed = now`, `walkStartEpochMs = System.currentTimeMillis()`.
    4. `acquireWakeLock(timeoutMs = 4 * 60 * 60 * 1000L)`.
    5. `_state.value = _state.value.copy(isWaitingOk = false, isWalking = true, walkStartElapsed = now)`.
    6. `updateNotification(0L)`, `persist()`.
    7. Запустить сохранение сессии во время прогулки: `walkPersistJob = serviceScope.launch { while (isActive) { delay(60_000L); persist() } }`. Поле `walkPersistJob: Job?` новое. Это держит `savedAtEpochMs` свежим (нужно в 3.9).
  - **Проверка:** `EXIT=0`.
- [x] **3.6 Конец прогулки и следующий круг.**
  - Вынести общий хвост `confirmNextLap` в `beginNextLap(now: Long)`: `currentLap += 1`, `lapStartElapsed = now`, `_state` (`isWaitingOk = false`, `isWalking = false`, `lapCount`, `remainingMillis = intervalMillis`), `acquireWakeLock()`, `updateNotification(intervalMillis)`, `persist()`, `scheduleLapAlarm()`, `startTicker()`. `confirmNextLap` вызывает его после `stopAlerts()` и `isWaitingOk = false`.
  - Новая константа `ACTION_WALK_END = "io.github.sergek76.looptimer.action.WALK_END"`, ветка в `onStartCommand`: `ACTION_WALK_END -> finishWalk(startNextLap = true)`.
  - `finishWalk(startNextLap: Boolean)`:
    1. `if (!isWalking) return`.
    2. `walkPersistJob?.cancel()`.
    3. `stopSound()` — место в папке сохранится внутри.
    4. `settings.addWalk(Walk(walkStartEpochMs, System.currentTimeMillis()))`.
    5. `isWalking = false`.
    6. Если `startNextLap` — `beginNextLap(SystemClock.elapsedRealtime())`.
  - **Проверка:** `EXIT=0`.
- [x] **3.7 Стоп во время прогулки сохраняет её.** Первой строкой `stopSession()`: `if (isWalking) finishWalk(startNextLap = false)`. Ещё `stopSession()` ставит `isWalking = false`. `_state` и так сбрасывается в `TimerUiState()`.
  - **Проверка:** `EXIT=0`.
- [x] **3.8 Защиты.**
  - `onLapAlarm()`: в начало `if (isWalking) return`.
  - `pauseSession()`: в начало `if (isWalking) return`.
  - `onDestroy()`: добавить `walkPersistJob?.cancel()`.
  - **Проверка:** `EXIT=0`.
- [x] **3.9 Восстановление после выгрузки процесса.** В `restoreSession()`:
  1. Там, где восстанавливаются поля из `saved` (до `_state.value = TimerUiState(...)`), добавить:
     - `isWalking = saved.walkStartElapsed != null`;
     - `walkStartElapsed = saved.walkStartElapsed ?: 0L`;
     - `walkStartEpochMs = saved.walkStartEpochMs ?: 0L`.
  2. В создаваемый `TimerUiState(...)` добавить `isWalking = isWalking, walkStartElapsed = walkStartElapsed`. Тогда шторка, которая строится до `when`, сразу будет прогулочной.
  3. Ветку `RestoreState.WALKING` заменить на: `acquireWakeLock(timeoutMs = 4 * 60 * 60 * 1000L)`, `startSound()` (без вибрации и вспышки), запуск `walkPersistJob`, как в 3.5.
  4. **Перезагрузка во время прогулки.** В начале `restoreSession()`, в ветке `saved == null || !canRestore(saved, now)`, **перед** `settings.clearSession()`:
     ```kotlin
     if (saved?.walkStartEpochMs != null && saved.savedAtEpochMs > saved.walkStartEpochMs) {
         settings.addWalk(Walk(saved.walkStartEpochMs, saved.savedAtEpochMs))   // конец — последнее сохранение, не «сейчас»
     }
     ```
  - **Проверка:** `EXIT=0`.

### 3D. Шторка

- [x] **3.10 Иконка финиша** — новый `res/drawable/ic_notification_finish.xml`:
  ```xml
  <vector xmlns:android="http://schemas.android.com/apk/res/android"
      android:width="24dp" android:height="24dp"
      android:viewportWidth="24" android:viewportHeight="24">
      <path android:fillColor="#1E2B51" android:pathData="M14.4,6L14,4H5v17h2v-7h5.6l0.4,2h7V6z" />
  </vector>
  ```
  Перед этим открыть `ic_notification_ok.xml`. Если там другие `width`/`height`/`viewport`, взять их; цвет оставить `#1E2B51`.
  - **Проверка:** `EXIT=0`.
- [x] **3.11 `buildNotification` для прогулки.**
  - Завести `val walking = isWalking`. Поменять `countingDown` на `!isWaitingOk && !paused && !walking`.
  - **Статус:** первой веткой `walking -> "${strings.walkStatus} • $lap"`.
  - **Кнопка**, первыми ветками `when` для `(action, icon, label)`:
    - `walking -> Triple(ACTION_WALK_END, R.drawable.ic_notification_finish, strings.finishWalkButton)`;
    - `isWaitingOk && settings.walkModeEnabled -> Triple(ACTION_OK, R.drawable.ic_notification_ok, strings.startWalkButton)`.
  - **В `RemoteViews`**, отдельная ветка до существующего `if (countingDown)`, при `walking`:
    - `notification_countdown` видим, `notification_fixed_time` скрыт;
    - `setChronometerCountDown(R.id.notification_countdown, false)`;
    - `setChronometer(R.id.notification_countdown, walkStartElapsed, null, true)`.
  - **`setContentText`:** при `walking` — просто `status`.
  - **Проверка:** `EXIT=0`.

### 3E. Интерфейс (`MainActivity.kt`)

- [x] **3.12 Переключатель в настройках.**
  - В `signalSettings`, после строки «Вспышка», добавить `HorizontalDivider` и `ListItem` по образцу «Вспышки»:
    - иконка `Icons.Default.DirectionsWalk`;
    - заголовок `walkModeTitle`;
    - `supportingContent` — `walkModeLocked`, если `timerState.isRunning`, иначе `walkModeSubtitle`;
    - `Switch(checked = walkModeEnabled, enabled = !timerState.isRunning, onCheckedChange = { walkModeEnabled = it; settings.walkModeEnabled = it })`;
    - состояние `var walkModeEnabled by remember { mutableStateOf(settings.walkModeEnabled) }` — рядом с `flashEnabled`.
  - Ниже, только при `walkModeEnabled`: `ListItem` с заголовком `walkHistoryTitle`, иконкой `Icons.Default.History` и `ChevronRight` в `trailingContent`. `Modifier.clickable { showWalkHistory = true }`, где `var showWalkHistory by rememberSaveable { mutableStateOf(false) }`.
  - **Проверка:** `EXIT=0`.
- [x] **3.13 Главный экран во время прогулки.**
  - Внутри `LoopTimerScreen` (после `timerState`):
    ```kotlin
    val nowElapsed by produceState(SystemClock.elapsedRealtime(), timerState.isWalking) {
        while (timerState.isWalking) { value = SystemClock.elapsedRealtime(); delay(500L) }
    }
    val walkMs = if (timerState.isWalking) (nowElapsed - timerState.walkStartElapsed).coerceAtLeast(0L) else 0L
    var walksRefresh by remember { mutableIntStateOf(0) }
    val walks = remember(timerState.lapCount, timerState.isWalking, walksRefresh) { settings.loadWalks() }
    val today = LocalDate.now()
    val todayWalks = walksOn(today, walks, ZoneId.systemDefault())
    val todayCount = todayWalks.size + if (timerState.isWalking) 1 else 0
    val todayMs = todayWalks.sumOf { it.durationMs } + walkMs
    ```
    Импорты: `android.os.SystemClock`, `java.time.LocalDate`, `java.time.ZoneId`, `androidx.compose.runtime.produceState`.
  - **`timerCard`, ветка `if (timerState.isRunning)`:**
    - при `timerState.isWalking` вместо `countdown()` показать классический вид, **не** `Orbit3DCountdown`: `Text(strings.walkStatus, labelLarge, primary, Bold)`, `Spacer(10.dp)`, `Text(formatDuration(walkMs), тем же размером, что и обратный отсчёт)`;
    - в `starFieldModifier` поменять `animated` на `!timerState.isPaused && !timerState.isWaitingOk && !timerState.isWalking`;
    - «Общее время» — `formatDuration(timerState.totalElapsedMillis + walkMs)`, чтобы не стояло на месте во время прогулки. Переменная `elapsed`.
    - Если `settings.walkModeEnabled`, под строкой «Общее время» (в обоих вариантах раскладки: `wide` и обычной) добавить `Text("${strings.walksToday}: $todayCount · ${formatDuration(todayMs)}", bodyMedium, onSurfaceVariant)`.
  - **`timerControls`, главная кнопка:**
    - `timerState.isWalking` → иконка `Icons.Default.Flag`, текст `finishWalkButton`, по нажатию `context.startService(Intent(context, TimerService::class.java).setAction(TimerService.ACTION_WALK_END))`;
    - `isWaitingForConfirmation && settings.walkModeEnabled` → иконка `Icons.Default.Check`, текст `startWalkButton`, нажатие как сейчас (`confirmLap()`).
  - **Окно «круг закончился» поверх настроек:** `confirmLabel = if (settings.walkModeEnabled) strings.startWalkButton else strings.okButton`.
  - **Диалог стопа:** тело — `if (timerState.isWalking) strings.stopDialogBodyWalking else strings.stopDialogBody`.
  - **Проверка:** `EXIT=0`.
- [x] **3.14 Экран истории.**
  - Новая функция в `MainActivity.kt`:
    ```kotlin
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    private fun WalkHistorySheet(settings: SettingsManager, onDismiss: () -> Unit, onChanged: () -> Unit)
    ```
  - Устройство: `ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true))`. Внутри — заголовок `walkHistoryTitle` и `LazyColumn`.
  - Данные:
    - `var walks by remember { mutableStateOf(settings.loadWalks()) }`;
    - группы через `groupByDay(walks, ZoneId.systemDefault())`;
    - локаль: `val locale = Locale(settings.language.code)`.
  - Строки списка:
    - заголовок суток: `DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)` + « — » + `formatDuration(сумма за сутки)`;
    - прогулка: `"чч:мм–чч:мм · длительность"`, где время — `DateTimeFormatter.ofPattern("HH:mm")` от `Instant.ofEpochMilli(...).atZone(zone)`, а длительность — `formatDuration(durationMs)`.
  - Долгое нажатие на прогулку (`Modifier.combinedClickable(onClick = {}, onLongClick = { toDelete = w })`) открывает `AppDialog`:
    - заголовок `deleteWalkTitle`;
    - кнопка подтверждения `deleteButton`, отмена `strings.cancel`;
    - подтверждение: `settings.deleteWalk(w)`, `walks = settings.loadWalks()`, `onChanged()`;
    - сигнатуру `AppDialog` посмотреть в файле и использовать как у диалога стопа.
  - Пустой список → `Text(strings.walkHistoryEmpty)`.
  - Показ в `LoopTimerScreen` рядом с `if (showSoundSheet)`: `if (showWalkHistory) WalkHistorySheet(settings, onDismiss = { showWalkHistory = false }, onChanged = { walksRefresh++ })`.
  - **Проверка:** `EXIT=0`.
- [ ] **3.15 Проверка на телефоне — вместе с пользователем.**
  1. Включить режим, круг 20 с. Сигнал → в шторке «Начать прогулку» (галочка). Нажать: звук играет дальше, в шторке секундомер вверх и флажок.
  2. Флажок → звук стоп, новый круг. В истории появилась прогулка, «Прогулки сегодня» обновилось.
  3. Начать прогулку → в приложении «Стоп» → подтверждение → прогулка в истории.
  4. Удалить прогулку долгим нажатием.
  5. Выключить режим → всё как раньше. Пока таймер идёт, переключатель неактивен.

  Отметить `[x]` только после подтверждения пользователя.

  **Статус: ждёт проверки пользователем на телефоне.**
- [x] **Коммит этапа 3:** `Add walk mode with stopwatch and daily walk history`.

## Этап 4. Документы

- [ ] **4.1** `CHANGELOG.md`: в `## Unreleased` добавить пункты на английском, в стиле файла:
  - стоп только в приложении;
  - сигнал из папки с запоминанием места;
  - режим прогулок с историей по дням.
- [ ] **4.2** `ROADMAP.md`: сделанные разделы пометить «Сделано, см. CHANGELOG». Отложенными оставить: напоминание о забытой прогулке, пауза/громкость звука на прогулке, правка записи, выгрузка истории.
- [ ] **Коммит этапа 4:** `Update changelog and roadmap`.
