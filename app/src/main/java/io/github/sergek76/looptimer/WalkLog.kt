package io.github.sergek76.looptimer

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Журнал прогулок без Android — чтобы его проверяли автотесты.

data class Walk(val startEpochMs: Long, val endEpochMs: Long) {
    val durationMs: Long get() = (endEpochMs - startEpochMs).coerceAtLeast(0L)
}

/** Хранение строкой: прогулки через ';', поля через ','. Пример: "1700000000000,1700000600000;…" */
internal fun serializeWalks(walks: List<Walk>): String =
    walks.joinToString(";") { "${it.startEpochMs},${it.endEpochMs}" }

/** Битые куски пропускаются, null/пусто → пустой список. */
internal fun parseWalks(raw: String?): List<Walk> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(';').mapNotNull { part ->
        val f = part.split(',')
        if (f.size != 2) return@mapNotNull null
        val a = f[0].trim().toLongOrNull() ?: return@mapNotNull null
        val b = f[1].trim().toLongOrNull() ?: return@mapNotNull null
        Walk(a, b)
    }
}

/** Сутки прогулки — по началу, в заданном поясе. */
internal fun walkDay(walk: Walk, zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(walk.startEpochMs).atZone(zone).toLocalDate()

/** По суткам: новые сутки первыми; внутри суток — по началу, ранние первыми. */
internal fun groupByDay(walks: List<Walk>, zone: ZoneId): List<Pair<LocalDate, List<Walk>>> =
    walks.groupBy { walkDay(it, zone) }
        .toSortedMap(compareByDescending { it })
        .map { (day, list) -> day to list.sortedBy { it.startEpochMs } }

internal fun walksOn(day: LocalDate, walks: List<Walk>, zone: ZoneId): List<Walk> =
    walks.filter { walkDay(it, zone) == day }
