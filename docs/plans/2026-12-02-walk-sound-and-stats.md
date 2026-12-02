# План: отдельный звук прогулки, откат 30 с, экран статистики прогулок

Дата: 2026-12-02. Продолжение плана `2026-12-02-folder-sound-and-walk-mode.md` (уже реализован в ветке `feature/folder-walk`).

## Как работать по плану

1. Работать в ветке `feature/folder-walk` (она уже есть и в ней всё предыдущее). В `main` не мерджить, ничего не пушить: пуш в `main` автоматически выпускает публичный релиз.
2. После каждой задачи запусти проверку:
   `export ANDROID_HOME=~/Library/Android/sdk && ./gradlew --offline testDebugUnitTest assembleDebug -q; echo "EXIT=$?"`
   Если `EXIT=0`, **сразу** поменяй `- [ ]` на `- [x]` у этой задачи в этом файле. Только потом бери следующую.
3. Задачи с проверкой на телефоне не отмечай: пометь «ждёт проверки пользователем» и иди дальше.
4. Если план расходится с реальным кодом — не выдумывай, остановись и опиши расхождение.
5. Не читать и не трогать `~/.android/looptimer` (ключ подписи).
6. Коммить по этапам, в конце сообщения строка `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.

Код: `app/src/main/java/io/github/sergek76/looptimer/`, тесты: `app/src/test/java/io/github/sergek76/looptimer/`.

## Решения пользователя (не менять)

- **Обычный сигнал** (конец круга, в обоих режимах) — только одиночная мелодия + вибрация + вспышка, если включены. Папку для обычного сигнала выбрать **нельзя**.
- **Звук прогулки** — отдельная настройка, видна только при включённом режиме прогулок: свой переключатель вкл/выкл и выбор «мелодия или папка». Папка выбирается только здесь.
- **Порядок в режиме прогулок:** конец круга → играет обычный сигнал + вибрация + вспышка (если включены). Нажата «Начать прогулку» → обычный сигнал, вибрация и вспышка **полностью** останавливаются, начинает играть звук прогулки (если включён). Во время прогулки вибрации и вспышки нет.
- **Откат 30 с при старте звука прогулки из папки:**
  - если в текущем файле проиграно ≥ 30 с — играть этот файл с (место − 30 с);
  - если меньше 30 с и есть предыдущий файл — перейти в предыдущий файл на (его длина − (30 с − проиграно)), но не меньше 0;
  - у первого файла папки предыдущего нет (с последнего на первый по кругу **не** переходить) — играть первый файл с 0;
  - длину предыдущего файла узнать не удалось — играть текущий файл с 0.
  - Откат делать, только если запомненный файл найден в папке **по точному имени**. Если папка новая, места нет или файл заменён другим — без отката.
- **История прогулок** — отдельный экран, как настройки (не выезжающая шторка). Открывается значком-столбиками в шапке (он уже есть), назад стрелкой.
- **Периоды:** день / неделя / месяц / год, стрелки «назад» и «вперёд» листают на соседний период. Вперёд дальше текущего периода не листать (стрелка неактивна). Начало недели — по настройкам телефона: `WeekFields.of(Locale.getDefault()).firstDayOfWeek` (системная локаль, не язык приложения).
- Прогулка относится к суткам своего начала (как сейчас, `walkDay`).

## Этап A. Звук прогулки и откат

- [x] **A.1 Настройки звука прогулки (`SettingsManager.kt`).**
  - Добавить рядом с блоком «Режим прогулок»:
    - `walkSoundEnabled: Boolean`, ключ `walk_sound_enabled`, по умолчанию `true`;
    - `walkRingtoneUri: String?`, ключ `walk_ringtone_uri`, по умолчанию `null`;
    - `walkRingtoneTitle: String?`, ключ `walk_ringtone_title`, по умолчанию `null`.
  - Существующие `soundSourceIsFolder`, `soundFolderUri`, `soundFolderTitle`, `folderPosition` **не переименовывать**: теперь они относятся только к звуку прогулки. Над ними поправить комментарий: «Звук прогулки из папки».
  - Если `walkRingtoneUri == null`, звук прогулки-мелодия = основная мелодия `ringtoneUri`.
  - **Проверка:** `EXIT=0`.

- [x] **A.2 Чистая функция отката (`FolderPlayback.kt` + тест).**
  - Добавить:
    ```kotlin
    internal const val WALK_REWIND_MS = 30_000L

    /**
     * Откат перед продолжением: (индекс, позиция). prevDurationMs — длина файла index-1 (null, если не узнали).
     * pos >= rewind → тот же файл, pos - rewind. Иначе index == 0 → (0, 0).
     * Иначе prevDurationMs == null или <= 0 → (index, 0). Иначе (index-1, max(0, prevDuration - (rewind - pos))).
     */
    internal fun rewindPoint(index: Int, posMs: Long, rewindMs: Long, prevDurationMs: Long?): Pair<Int, Long>
    ```
  - Тесты в `FolderPlaybackTest.kt`:
    - `(3, 45_000, 30_000, 100_000)` → `(3, 15_000)`;
    - `(3, 30_000, 30_000, 100_000)` → `(3, 0)`;
    - `(3, 10_000, 30_000, 100_000)` → `(2, 80_000)`;
    - `(3, 10_000, 30_000, 5_000)` → `(2, 0)`;
    - `(0, 10_000, 30_000, 100_000)` → `(0, 0)`;
    - `(3, 10_000, 30_000, null)` → `(3, 0)`.
  - **Проверка:** `EXIT=0`.

- [x] **A.3 Разделить звуки в службе (`TimerService.kt`).**
  - `startSound()` разделить на две функции:
    - `startSignalSound()`: `if (!settings.soundEnabled) return`; играть **только** `settings.ringtoneUri` через `playSingleUri` (папку не смотреть).
    - `startWalkSound()`: `if (!settings.walkSoundEnabled) return`; если `settings.soundSourceIsFolder && settings.soundFolderUri != null` → `playFolder(...)`; иначе `val u = settings.walkRingtoneUri ?: settings.ringtoneUri`, и если не пусто — `playSingleUri(Uri.parse(u))`.
  - `triggerAlerts()` вызывает `startSignalSound()`.
  - `startWalk()`: заменить `stopEffects()` на `stopAlerts()` (останавливает и звук сигнала, и вибрацию со вспышкой; место в папке сохранится внутри `stopSound`, если папка вдруг играла). Затем, **после** `isWalking = true`, вызвать `startWalkSound()`.
  - В `restoreSession()` ветка `RestoreState.WALKING`: `startSound()` → `startWalkSound()`.
  - Проверить, что `soundShouldPlay()` (`isWaitingOk || isWalking`) по-прежнему подходит: сигнал играет пока `isWaitingOk`, звук прогулки — пока `isWalking`. Звук сигнала, который ещё готовится в момент нажатия «Начать прогулку», освобождается в `stopSound()` — убедиться, что это так (прочитать `stopSound` и слушатели `playSingleUri`).
  - Других вызовов `startSound()` не должно остаться (`grep`).
  - **Проверка:** `EXIT=0`.

- [x] **A.4 Откат в `playFolder` (`TimerService.kt`).**
  - После `val start = resumePoint(...)` и проверки на `null`:
    - если `settings.folderPosition` не `null`, его `folderUri == treeUri.toString()` и `tracks[start.first].name == saved.trackName` (точное совпадение) — вычислить откат:
      - `prevDuration` — только если `start.second < WALK_REWIND_MS && start.first > 0`: длина файла `tracks[start.first - 1]` через `MediaMetadataRetriever` (`setDataSource(applicationContext, trackUri(treeUri, tracks[start.first - 1].documentId))`, `extractMetadata(METADATA_KEY_DURATION)?.toLongOrNull()`, всё в `try/catch` → `null`, `release()` в `finally`), выполнять в `withContext(Dispatchers.IO)`;
      - `start = rewindPoint(start.first, start.second, WALK_REWIND_MS, prevDuration)`.
    - После вычисления повторить проверку `if (!soundShouldPlay()) return@launch` (пока читали длину, могли нажать стоп).
  - `start` сделать `var` или завести новую переменную — как удобнее.
  - Импорт `android.media.MediaMetadataRetriever`.
  - **Проверка:** `EXIT=0`.

- [x] **A.5 Строки (`Strings.kt`, все 9 языков).**
  - Добавить поля и переводы (в каждом языке, иначе `StringsTest` упадёт):
    - `walkSoundTitle` — ru «Звук прогулки», en «Walk sound»;
    - `walkSoundSubtitle` — ru «Играет во время прогулки», en «Plays during the walk»;
    - `periodDay`, `periodWeek`, `periodMonth`, `periodYear` — ru «День», «Неделя», «Месяц», «Год»; en «Day», «Week», «Month», «Year»;
    - `walkStatsTotal` — ru «Всего», en «Total»;
    - `walkStatsCount` — ru «Прогулок», en «Walks»;
    - `previousPeriod`, `nextPeriod` — ru «Предыдущий период», «Следующий период»; en «Previous period», «Next period» (для `contentDescription`).
  - Остальные языки (es, pt, de, fr, zh-CN, hi, it — смотри, какие есть в файле) — нормальный перевод.
  - **Проверка:** `EXIT=0`.

- [x] **A.6 Интерфейс выбора звуков (`MainActivity.kt`).**
  - `SoundBrowserSheet`: добавить параметр `allowFolder: Boolean`. При `false` пункт выбора папки не показывать.
  - Основная строка «Звук» (вызов около `showSoundSheet`): `allowFolder = false`. Подпись — всегда название мелодии (убрать ветку `if (soundSourceIsFolder)` в подписи основной строки). В `onSelected` основного выбора **убрать** `settings.soundSourceIsFolder = false` и `soundSourceIsFolder = false`: основной выбор больше не трогает папку прогулки.
  - Кнопку «Начать папку сначала» перенести под строку «Звук прогулки» (условие: `soundSourceIsFolder && !timerState.isRunning`).
  - В блоке настроек режима прогулок (рядом с переключателем `walkModeEnabled`, показывать только при `walkModeEnabled`) добавить строку «Звук прогулки»: по образцу основной строки «Звук» — подпись (если папка: название папки + текущий файл и место, как сейчас у основной строки; иначе `walkRingtoneTitle ?: ringtoneTitle`), шеврон, разделитель, `Switch` на `walkSoundEnabled`. Нажатие открывает второй `SoundBrowserSheet` с `allowFolder = true` (новое состояние `showWalkSoundSheet`):
    - `onSelected = { title, uriStr -> settings.walkRingtoneUri = uriStr; settings.walkRingtoneTitle = title; settings.soundSourceIsFolder = false; ... }`;
    - `onFolderSelected` — как сейчас у основного.
  - Условие закрытия экранов при сигнале (строка с `isWaitingForConfirmation && (showSettings || showSoundSheet || ...)`) дополнить `showWalkSoundSheet`. Там же, где сбрасывается `showSoundSheet = false`, сбрасывать и `showWalkSoundSheet`.
  - **Проверка:** `EXIT=0`.

- [x] **A.7 Фоновая анимация во время прогулки.** В `MainActivity.kt` в вызове `starFieldModifier(animated = ...)` убрать условие `&& !timerState.isWalking`. Анимация по-прежнему идёт только когда окно на экране (`windowFocused`). **Проверка:** `EXIT=0`.

## Этап B. Экран статистики прогулок

- [x] **B.1 Логика периодов (`WalkLog.kt` + тест `WalkLogTest.kt`).**
  - Добавить:
    ```kotlin
    enum class WalkPeriod { DAY, WEEK, MONTH, YEAR }

    /** Первый и последний день периода, содержащего anchor. */
    internal fun periodRange(p: WalkPeriod, anchor: LocalDate, firstDayOfWeek: DayOfWeek): Pair<LocalDate, LocalDate>

    /** Сдвиг anchor на delta периодов (±1). */
    internal fun shiftPeriod(p: WalkPeriod, anchor: LocalDate, delta: Int): LocalDate

    /** Прогулки, чей день (walkDay) в [from, to]. */
    internal fun walksIn(from: LocalDate, to: LocalDate, walks: List<Walk>, zone: ZoneId): List<Walk>

    /** Итог по каждому дню диапазона (все дни, нули тоже), по порядку. */
    internal fun dailyTotals(from: LocalDate, to: LocalDate, walks: List<Walk>, zone: ZoneId): List<Pair<LocalDate, Long>>

    /** Итог по месяцам года (12 пунктов). */
    internal fun monthlyTotals(year: Int, walks: List<Walk>, zone: ZoneId): List<Pair<YearMonth, Long>>
    ```
  - `periodRange` для WEEK: начало = `anchor.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))`, конец = начало + 6 дней.
  - Тесты: неделя с понедельника и с воскресенья для одной даты; месяц (февраль високосного года — 29 дней); год; `shiftPeriod` назад/вперёд для каждого вида; `dailyTotals` с днём без прогулок (0); прогулка через полночь относится к дню начала.
  - **Проверка:** `EXIT=0`.

- [x] **B.2 Экран истории вместо шторки (`MainActivity.kt`).**
  - `showWalkHistory` теперь открывает экран, как `showSettings`: в `TopAppBar` — заголовок `strings.walkHistoryTitle`, стрелка назад (`showWalkHistory = false`), в `actions` значков нет. Тело `Scaffold` при `showWalkHistory` — новая функция `WalkStatsScreen(settings, onChanged = { walksRefresh++ }, modifier = Modifier.padding(innerPadding))`.
  - Системная кнопка «Назад» (`BackHandler`, смотри как сделано для `showSettings`) закрывает экран истории.
  - Если `showSettings` и `showWalkHistory` одновременно невозможны — открытие одного закрывает другое.
  - При сигнале конца круга экран истории закрывается так же, как настройки (добавить `showWalkHistory` в то же условие и сброс).
  - Старую `WalkHistorySheet` удалить, её удаление прогулки долгим нажатием (с подтверждением) перенести в новый экран.
  - **Проверка:** `EXIT=0`.

- [x] **B.3 Содержимое `WalkStatsScreen`.**
  - Состояние: `period` (по умолчанию `DAY`), `anchor: LocalDate` (по умолчанию сегодня), список прогулок `settings.loadWalks()` (перечитывать после удаления).
  - Сверху ряд из 4 переключателей периода (`SingleChoiceSegmentedButtonRow` или `FilterChip` — что уже есть в зависимостях; проверь, есть ли `SegmentedButton` в текущей версии material3, иначе `FilterChip`).
  - Под ним строка: `IconButton` «‹» (`Icons.AutoMirrored.Filled.KeyboardArrowLeft`, `contentDescription = strings.previousPeriod`) — подпись периода — `IconButton` «›» (`KeyboardArrowRight`, `strings.nextPeriod`). Кнопка «›» неактивна, если следующий период начинается позже сегодняшнего дня.
  - Подпись периода (локаль приложения `Locale(settings.language.code)`):
    - день: `ofLocalizedDate(FormatStyle.FULL)`;
    - неделя: «d MMM – d MMM yyyy» (диапазон двух дат через `ofLocalizedDate(FormatStyle.MEDIUM)` через « – »);
    - месяц: `DateTimeFormatter.ofPattern("LLLL yyyy", locale)`;
    - год: число года.
  - Итоги периода: «Всего: N ч M мин» (`formatDuration`, уже есть) и «Прогулок: K».
  - Содержимое:
    - **День:** список прогулок дня — «HH:mm – HH:mm, длительность» (как было в шторке), долгое нажатие → подтверждение удаления.
    - **Неделя и месяц:** список дней диапазона с итогом за день (все дни, пустые — «—»), сегодняшний день выделить цветом `primary`. Нажатие на день → переключиться на `DAY` с этим днём.
    - **Год:** 12 строк по месяцам с итогом. Нажатие на месяц → `MONTH` с этим месяцем.
  - Нет прогулок в периоде — показать `strings.walkHistoryEmpty`.
  - **Проверка:** `EXIT=0`.

## Этап C. Документы

- [x] **C.1 CHANGELOG и ROADMAP.**
  - В `CHANGELOG.md`, раздел `## 1.2`, поправить пункты про папку и прогулки (по-английски): папка — только для звука прогулки; отдельный звук прогулки со своим переключателем; при старте прогулки звук папки отматывается на 30 с (с переходом в предыдущий файл); во время прогулки нет вибрации и вспышки; история прогулок — отдельный экран со статистикой за день, неделю, месяц и год.
  - В `ROADMAP.md` отметить, что экран истории сделан.
  - **Проверка:** `EXIT=0`.

- [ ] **C.2 Проверка на телефоне — вместе с пользователем.**
  - Обычный режим: сигнал — мелодия + вибрация + вспышка; папку выбрать нельзя.
  - Режим прогулок: сигнал → «Начать прогулку» → вибрация/вспышка стоп, играет звук прогулки; папка продолжает с отката 30 с; переход в предыдущий файл, если проиграно меньше 30 с.
  - Экран истории: периоды, листание, неделя начинается как в телефоне, удаление прогулки.
  - **Статус: ждёт проверки пользователем на телефоне.**
