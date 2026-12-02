package io.github.sergek76.looptimer

// Логика «сигнала из папки» без Android — чтобы её проверяли автотесты.

data class FolderTrack(val documentId: String, val name: String)

/** Где остановились: папка, имя файла и место в нём. */
data class FolderPosition(val folderUri: String, val trackName: String, val positionMs: Long)

private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "m4b", "aac", "ogg", "opus", "flac", "wav")

/** Режет строку на куски: цифры отдельно, всё остальное отдельно (в нижнем регистре). */
private fun nameChunks(s: String): List<String> {
    val out = ArrayList<String>()
    var i = 0
    while (i < s.length) {
        val digit = s[i].isDigit()
        var j = i
        while (j < s.length && s[j].isDigit() == digit) j++
        out.add(s.substring(i, j).lowercase())
        i = j
    }
    return out
}

private fun compareChunks(a: String, b: String): Int {
    val aDigit = a.isNotEmpty() && a[0].isDigit()
    val bDigit = b.isNotEmpty() && b[0].isDigit()
    if (aDigit && bDigit) {
        // числа без ведущих нулей: сначала по длине, потом по цифрам
        val x = a.trimStart('0')
        val y = b.trimStart('0')
        if (x.length != y.length) return x.length.compareTo(y.length)
        return x.compareTo(y)
    }
    return a.compareTo(b)
}

/** «Естественное» сравнение имён: без учёта регистра, цифровые куски — как числа ("2" < "10"). */
internal val naturalNameOrder: Comparator<String> = Comparator { a, b ->
    val x = nameChunks(a)
    val y = nameChunks(b)
    var i = 0
    while (i < x.size && i < y.size) {
        val c = compareChunks(x[i], y[i])
        if (c != 0) return@Comparator c
        i++
    }
    x.size.compareTo(y.size)
}

/** Сортировка по naturalNameOrder, при равенстве — по documentId. */
internal fun sortTracks(tracks: List<FolderTrack>): List<FolderTrack> =
    tracks.sortedWith(compareBy<FolderTrack, String>(naturalNameOrder) { it.name }.thenBy { it.documentId })

/**
 * С какого файла и места начать: (индекс в sorted, позиция мс). Пустой список → null.
 * Нет сохранения или другая папка → с начала. Файла с сохранённым именем нет →
 * первый файл, который по порядку идёт после него (с нуля); нет и такого → с начала.
 */
internal fun resumePoint(sorted: List<FolderTrack>, folderUri: String, saved: FolderPosition?): Pair<Int, Long>? {
    if (sorted.isEmpty()) return null
    if (saved == null || saved.folderUri != folderUri) return 0 to 0L
    val exact = sorted.indexOfFirst { it.name == saved.trackName }
    if (exact >= 0) return exact to saved.positionMs
    val after = sorted.indexOfFirst { naturalNameOrder.compare(it.name, saved.trackName) > 0 }
    return if (after >= 0) after to 0L else 0 to 0L
}

/** Следующий индекс по кругу. size <= 0 → 0. */
internal fun nextIndex(index: Int, size: Int): Int = if (size <= 0) 0 else (index + 1) % size

/** Подходит ли файл: MIME начинается с "audio/" или расширение из списка (без учёта регистра). */
internal fun isAudioFile(name: String, mime: String?): Boolean {
    if (mime != null && mime.startsWith("audio/")) return true
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext in AUDIO_EXTENSIONS
}

internal const val WALK_REWIND_MS = 30_000L

/**
 * Откат перед продолжением: (индекс, позиция). prevDurationMs — длина файла index-1 (null, если не узнали).
 * pos >= rewind → тот же файл, pos - rewind. Иначе index == 0 → (0, 0).
 * Иначе prevDurationMs == null или <= 0 → (index, 0). Иначе (index-1, max(0, prevDuration - (rewind - pos))).
 */
internal fun rewindPoint(index: Int, posMs: Long, rewindMs: Long, prevDurationMs: Long?): Pair<Int, Long> {
    if (posMs >= rewindMs) return index to (posMs - rewindMs)
    if (index == 0) return 0 to 0L
    if (prevDurationMs == null || prevDurationMs <= 0L) return index to 0L
    return (index - 1) to maxOf(0L, prevDurationMs - (rewindMs - posMs))
}

/** Что показать как название файла на прогулке. useTag — настройка «тег», иначе «имя файла». */
internal fun walkTrackTitle(tagTitle: String?, fileName: String, useTag: Boolean): String {
    if (useTag && !tagTitle.isNullOrBlank()) return tagTitle.trim()
    val dot = fileName.lastIndexOf('.')
    return if (dot > 0) fileName.substring(0, dot) else fileName
}

/** «3/12»: номер файла с единицы / всего файлов. */
internal fun trackCounter(index: Int, count: Int): String = "${index + 1}/$count"
