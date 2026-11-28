package com.example.looptimer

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
    fun getRecentSeconds(): List<Int> =
        prefs.getString("recent_seconds", "").orEmpty()
            .split(',').mapNotNull { it.toIntOrNull() }.filter { it in 1..86399 }.take(4)

    fun addRecentSeconds(seconds: Int): List<Int> {
        val updated = (listOf(seconds) + getRecentSeconds().filter { it != seconds }).take(4)
        prefs.edit().putString("recent_seconds", updated.joinToString(",")).apply()
        return updated
    }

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
        get() = prefs.getString("ringtone_uri", null)?.takeIf { it.isNotBlank() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString()
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.toString()
        set(value) = prefs.edit().putString("ringtone_uri", value ?: "").apply()

    // Выключатель звука. Если раньше была выбрана «Без звука» — звук считается выключенным.
    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", prefs.getString("ringtone_uri", null) != "")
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
