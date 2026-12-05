package io.github.sergek76.looptimer

import android.content.Context
import android.content.res.Resources
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns

enum class DisplayMode {
    CLASSIC,
    ORBIT_3D
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

val DEFAULT_PRESETS = listOf(900, 1800, 2700, 3600)

class SettingsManager(context: Context) {
    private val prefs = context.getSharedPreferences("loop_timer_prefs", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    var hours: Int
        get() = prefs.getInt("hours", 0)
        set(value) = prefs.edit().putInt("hours", value.coerceIn(0, 23)).apply()

    var minutes: Int
        get() = prefs.getInt("minutes", 1)
        set(value) = prefs.edit().putInt("minutes", value.coerceIn(0, 59)).apply()

    var seconds: Int
        get() = prefs.getInt("seconds", 0)
        set(value) = prefs.edit().putInt("seconds", value.coerceIn(0, 59)).apply()

    fun getPresetSeconds(index: Int): Int =
        prefs.getInt("preset_seconds_$index", DEFAULT_PRESETS[index]).coerceIn(1, 86399)

    fun setPresetSeconds(index: Int, seconds: Int) {
        prefs.edit().putInt("preset_seconds_$index", seconds.coerceIn(1, 86399)).apply()
    }

    // Последние 4 запущенных интервала: самый свежий первым
    fun getRecentSeconds(): List<Int> = parseRecent(prefs.getString("recent_seconds", null))

    fun addRecentSeconds(seconds: Int): List<Int> {
        val updated = mergeRecent(getRecentSeconds(), seconds)
        prefs.edit().putString("recent_seconds", updated.joinToString(",")).apply()
        return updated
    }

    // Идущая сессия таймера — на случай, если Android перезапустит процесс приложения
    private val sessionPrefs = context.getSharedPreferences("loop_timer_session", Context.MODE_PRIVATE)

    fun saveSession(s: SavedSession) {
        sessionPrefs.edit()
            .putLong("interval", s.intervalMs)
            .putInt("lap", s.lap)
            .putLong("lap_start", s.lapStartElapsed)
            .putLong("session_start", s.sessionStartElapsed)
            .putLong("paused_total", s.accumulatedPausedMs)
            .putLong("paused_at", s.pausedAtElapsed ?: -1L)
            .putLong("waiting_since", s.waitingSinceElapsed ?: -1L)
            .putLong("saved_at", s.savedAtElapsed)
            .putLong("walk_start", s.walkStartElapsed ?: -1L)
            .putLong("walk_start_epoch", s.walkStartEpochMs ?: -1L)
            .putLong("saved_at_epoch", s.savedAtEpochMs)
            .apply()
    }

    fun loadSession(): SavedSession? {
        if (!sessionPrefs.contains("interval")) return null
        return SavedSession(
            intervalMs = sessionPrefs.getLong("interval", 0L),
            lap = sessionPrefs.getInt("lap", 1),
            lapStartElapsed = sessionPrefs.getLong("lap_start", 0L),
            sessionStartElapsed = sessionPrefs.getLong("session_start", 0L),
            accumulatedPausedMs = sessionPrefs.getLong("paused_total", 0L),
            pausedAtElapsed = sessionPrefs.getLong("paused_at", -1L).takeIf { it >= 0L },
            waitingSinceElapsed = sessionPrefs.getLong("waiting_since", -1L).takeIf { it >= 0L },
            savedAtElapsed = sessionPrefs.getLong("saved_at", 0L),
            walkStartElapsed = sessionPrefs.getLong("walk_start", -1L).takeIf { it >= 0L },
            walkStartEpochMs = sessionPrefs.getLong("walk_start_epoch", -1L).takeIf { it >= 0L },
            savedAtEpochMs = sessionPrefs.getLong("saved_at_epoch", 0L)
        )
    }

    fun clearSession() {
        sessionPrefs.edit().clear().apply()
    }

    // Подсказку «удерживайте пресет» больше не показывать (галочка или пресет уже меняли)
    var presetHintDismissed: Boolean
        get() = prefs.getBoolean("preset_hint_dismissed", false)
        set(value) = prefs.edit().putBoolean("preset_hint_dismissed", value).apply()

    // Системный запрос «работать без ограничений батареи» уже показывали — второй раз не спрашиваем
    var batteryPromptShown: Boolean
        get() = prefs.getBoolean("battery_prompt_shown", false)
        set(value) = prefs.edit().putBoolean("battery_prompt_shown", value).apply()

    // номер палитры отдельно для тёмной и светлой темы
    var darkPalette: Int
        get() = prefs.getInt("dark_palette", 0).coerceIn(0, DarkPalettes.lastIndex)
        set(value) = prefs.edit().putInt("dark_palette", value).apply()

    var lightPalette: Int
        get() = prefs.getInt("light_palette", 0).coerceIn(0, LightPalettes.lastIndex)
        set(value) = prefs.edit().putInt("light_palette", value).apply()

    var languageOverride: AppLanguage?
        get() = prefs.getString("language", null)?.let { AppLanguage.fromCode(it) }
        set(value) = prefs.edit().putString("language", value?.code).apply()

    val language: AppLanguage
        get() = languageOverride
            ?: AppLanguage.fromCode(Resources.getSystem().configuration.locales[0].language)

    var vibrateEnabled: Boolean
        get() = prefs.getBoolean("vibrate_enabled", true)
        set(value) = prefs.edit().putBoolean("vibrate_enabled", value).apply()

    var flashEnabled: Boolean
        get() = prefs.getBoolean("flash_enabled", false)
        set(value) = prefs.edit().putBoolean("flash_enabled", value).apply()

    // Звук прогулки из папки: файлы папки по порядку, место запоминается
    var soundSourceIsFolder: Boolean
        get() = prefs.getBoolean("sound_source_folder", false)
        set(value) = prefs.edit().putBoolean("sound_source_folder", value).apply()

    var soundFolderUri: String?
        get() = prefs.getString("sound_folder_uri", null)
        set(value) = prefs.edit().putString("sound_folder_uri", value).apply()

    var soundFolderTitle: String?
        get() = prefs.getString("sound_folder_title", null)
        set(value) = prefs.edit().putString("sound_folder_title", value).apply()

    var folderPosition: FolderPosition?
        get() {
            val uri = prefs.getString("folder_position_uri", null) ?: return null
            val name = prefs.getString("folder_track_name", null) ?: return null
            return FolderPosition(uri, name, prefs.getLong("folder_position_ms", 0L))
        }
        set(value) {
            val e = prefs.edit()
            if (value == null) {
                e.remove("folder_position_uri").remove("folder_track_name").remove("folder_position_ms")
            } else {
                e.putString("folder_position_uri", value.folderUri)
                    .putString("folder_track_name", value.trackName)
                    .putLong("folder_position_ms", value.positionMs)
            }
            e.apply()
        }

    // Начало недели для статистики прогулок: "system" (как в телефоне), "mon", "sun"
    var weekStart: String
        get() = prefs.getString("week_start", "system") ?: "system"
        set(value) = prefs.edit().putString("week_start", value).apply()

    // Режим прогулок: после сигнала — прогулка с секундомером
    var walkModeEnabled: Boolean
        get() = prefs.getBoolean("walk_mode_enabled", false)
        set(value) = prefs.edit().putBoolean("walk_mode_enabled", value).apply()

    // Звук прогулки: свой переключатель и своя мелодия (null — берётся основная мелодия)
    var walkSoundEnabled: Boolean
        get() = prefs.getBoolean("walk_sound_enabled", true)
        set(value) = prefs.edit().putBoolean("walk_sound_enabled", value).apply()

    var walkRingtoneUri: String?
        get() = prefs.getString("walk_ringtone_uri", null)
        set(value) = prefs.edit().putString("walk_ringtone_uri", value).apply()

    var walkRingtoneTitle: String?
        get() = prefs.getString("walk_ringtone_title", null)
        set(value) = prefs.edit().putString("walk_ringtone_title", value).apply()

    // Название файла в плеере прогулки: true — из тега (нет тега — имя файла), false — имя файла
    var walkTitleFromTag: Boolean
        get() = prefs.getBoolean("walk_title_from_tag", true)
        set(value) = prefs.edit().putBoolean("walk_title_from_tag", value).apply()

    // Скорость плеера прогулки в десятых: 10 = 1,0×, от 5 (0,5×) до 20 (2×). Одна на все прогулки
    var walkSpeedTenths: Int
        get() = clampWalkSpeed(prefs.getInt("walk_speed_tenths", WALK_SPEED_NORMAL))
        set(value) = prefs.edit().putInt("walk_speed_tenths", clampWalkSpeed(value)).apply()

    // История прогулок — отдельно от сессии: clearSession() её не стирает
    private val walkPrefs = context.getSharedPreferences("loop_timer_walks", Context.MODE_PRIVATE)

    fun loadWalks(): List<Walk> = parseWalks(walkPrefs.getString("walks", null))

    fun addWalk(w: Walk) {
        walkPrefs.edit().putString("walks", serializeWalks(loadWalks() + w)).apply()
    }

    fun deleteWalk(w: Walk) {
        val list = loadWalks().toMutableList()
        list.remove(w) // одну запись, даже если есть полный двойник
        walkPrefs.edit().putString("walks", serializeWalks(list)).apply()
    }

    var keepScreenOn: Boolean
        get() = prefs.getBoolean("keep_screen_on", false)
        set(value) = prefs.edit().putBoolean("keep_screen_on", value).apply()

    var wakeOnAlert: Boolean
        get() = prefs.getBoolean("wake_on_alert", true)
        set(value) = prefs.edit().putBoolean("wake_on_alert", value).apply()

    var themeMode: ThemeMode
        get() {
            val savedMode = prefs.getString("theme_mode", null)
            return ThemeMode.entries.firstOrNull { it.name == savedMode } ?: when {
                !prefs.contains("is_dark_theme") -> ThemeMode.SYSTEM
                prefs.getBoolean("is_dark_theme", true) -> ThemeMode.DARK
                else -> ThemeMode.LIGHT
            }
        }
        set(value) = prefs.edit().putString("theme_mode", value.name).apply()

    var displayMode: DisplayMode
        get() = try {
            DisplayMode.valueOf(prefs.getString("display_mode", DisplayMode.ORBIT_3D.name) ?: DisplayMode.ORBIT_3D.name)
        } catch (_: Exception) {
            DisplayMode.ORBIT_3D
        }
        set(value) = prefs.edit().putString("display_mode", value.name).apply()

    var ringtoneUri: String?
        // Пустое значение осталось от старой строки «Без звука» — тогда берём стандартный будильник
        get() = resolveRingtoneUri(prefs.getString("ringtone_uri", null)) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.toString()
        }
        set(value) = prefs.edit().putString("ringtone_uri", value ?: "").apply()

    // Выключатель звука. Если раньше была выбрана «Без звука» — звук считается выключенным.
    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", soundEnabledByDefault(prefs.getString("ringtone_uri", null)))
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()

    var customRingtoneTitle: String?
        get() = prefs.getString("custom_ringtone_title", null)
        set(value) = prefs.edit().putString("custom_ringtone_title", value).apply()

    fun getStrings(): AppStrings = stringsFor(language)

    fun getRingtoneTitle(context: Context = appContext, strings: AppStrings = getStrings()): String {
        val uriStr = ringtoneUri ?: return strings.noSound
        val legacySilent = prefs.getString("ringtone_uri", null) == ""
        if (!customRingtoneTitle.isNullOrBlank() && !legacySilent) {
            return customRingtoneTitle!!
        }
        return try {
            val uri = Uri.parse(uriStr)
            val rt = RingtoneManager.getRingtone(context, uri)
            val title = rt?.getTitle(context)
            if (!title.isNullOrBlank()) {
                title
            } else {
                resolveDisplayName(context, uri) ?: strings.customAudioFile
            }
        } catch (_: Exception) {
            strings.customAudioFile
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}

// Правила ниже вынесены в простые функции, чтобы их проверяли автотесты (app/src/test)

/** История «Недавние»: из сохранённой строки «900,1800» — до 4 корректных интервалов. */
internal const val WALK_SPEED_MIN = 5
internal const val WALK_SPEED_MAX = 20
internal const val WALK_SPEED_NORMAL = 10

internal fun clampWalkSpeed(tenths: Int): Int = tenths.coerceIn(WALK_SPEED_MIN, WALK_SPEED_MAX)

/** «1,2×» — разделитель как в системе (запятая или точка). */
internal fun walkSpeedLabel(tenths: Int, separator: Char): String =
    "${tenths / 10}$separator${tenths % 10}×"

internal fun parseRecent(raw: String?): List<Int> =
    raw.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..86399 }.take(4)

/** Новый запуск встаёт первым, повтор не дублируется, хранится не больше 4. */
internal fun mergeRecent(current: List<Int>, seconds: Int): List<Int> =
    (listOf(seconds) + current.filter { it != seconds }).take(4)

/** Пустая строка — след старой опции «Без звука»: тогда мелодия по умолчанию. */
internal fun resolveRingtoneUri(stored: String?, fallback: () -> String?): String? =
    stored?.takeIf { it.isNotBlank() } ?: fallback()

/** Если раньше была выбрана «Без звука» (пустая строка) — звук считается выключенным. */
internal fun soundEnabledByDefault(storedRingtone: String?): Boolean = storedRingtone != ""

fun formatDuration(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format("%02d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
}
