package io.github.sergek76.looptimer

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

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

enum class WalkPeriod { DAY, WEEK, MONTH, YEAR }

/** Первый и последний день периода, содержащего anchor. */
internal fun periodRange(p: WalkPeriod, anchor: LocalDate, firstDayOfWeek: DayOfWeek): Pair<LocalDate, LocalDate> =
    when (p) {
        WalkPeriod.DAY -> anchor to anchor
        WalkPeriod.WEEK -> {
            val start = anchor.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
            start to start.plusDays(6)
        }
        WalkPeriod.MONTH -> anchor.withDayOfMonth(1) to anchor.with(TemporalAdjusters.lastDayOfMonth())
        WalkPeriod.YEAR -> anchor.withDayOfYear(1) to anchor.with(TemporalAdjusters.lastDayOfYear())
    }

/** Сдвиг anchor на delta периодов (±1). */
internal fun shiftPeriod(p: WalkPeriod, anchor: LocalDate, delta: Int): LocalDate = when (p) {
    WalkPeriod.DAY -> anchor.plusDays(delta.toLong())
    WalkPeriod.WEEK -> anchor.plusWeeks(delta.toLong())
    WalkPeriod.MONTH -> anchor.plusMonths(delta.toLong())
    WalkPeriod.YEAR -> anchor.plusYears(delta.toLong())
}

/** Прогулки, чей день (walkDay) в [from, to]. */
internal fun walksIn(from: LocalDate, to: LocalDate, walks: List<Walk>, zone: ZoneId): List<Walk> =
    walks.filter { val d = walkDay(it, zone); !d.isBefore(from) && !d.isAfter(to) }

/** Итог по каждому дню диапазона (все дни, нули тоже), по порядку. */
internal fun dailyTotals(from: LocalDate, to: LocalDate, walks: List<Walk>, zone: ZoneId): List<Pair<LocalDate, Long>> {
    val byDay = walks.groupBy { walkDay(it, zone) }.mapValues { (_, l) -> l.sumOf { it.durationMs } }
    val out = ArrayList<Pair<LocalDate, Long>>()
    var d = from
    while (!d.isAfter(to)) {
        out.add(d to (byDay[d] ?: 0L))
        d = d.plusDays(1)
    }
    return out
}

/** Итог по месяцам года (12 пунктов). */
internal fun monthlyTotals(year: Int, walks: List<Walk>, zone: ZoneId): List<Pair<YearMonth, Long>> {
    val byMonth = walks.groupBy { YearMonth.from(walkDay(it, zone)) }.mapValues { (_, l) -> l.sumOf { it.durationMs } }
    return (1..12).map { m -> YearMonth.of(year, m).let { it to (byMonth[it] ?: 0L) } }
}

/** Куда листать назад: последний день с прогулкой раньше from. Нет такого → null (кнопка выключена). */
internal fun prevDataDay(from: LocalDate, walks: List<Walk>, zone: ZoneId): LocalDate? =
    walks.map { walkDay(it, zone) }.filter { it.isBefore(from) }.maxOrNull()

/**
 * Куда листать вперёд: ближайший день с прогулкой позже to, или сегодня (если сегодня позже to) —
 * чтобы всегда можно было вернуться к текущему периоду. Нет ни того ни другого → null.
 */
internal fun nextDataDay(to: LocalDate, walks: List<Walk>, zone: ZoneId, today: LocalDate): LocalDate? {
    val later = walks.map { walkDay(it, zone) }.filter { it.isAfter(to) }
    val withToday = if (today.isAfter(to)) later + today else later
    return withToday.minOrNull()
}

/** Код дня недели как у LocalePreferences ("mon", "sun", …) → DayOfWeek; неизвестный/пустой → null. */
internal fun dayOfWeekFromCode(code: String?): DayOfWeek? = when (code) {
    "mon" -> DayOfWeek.MONDAY
    "tue" -> DayOfWeek.TUESDAY
    "wed" -> DayOfWeek.WEDNESDAY
    "thu" -> DayOfWeek.THURSDAY
    "fri" -> DayOfWeek.FRIDAY
    "sat" -> DayOfWeek.SATURDAY
    "sun" -> DayOfWeek.SUNDAY
    else -> null
}

/**
 * Начало недели. choice — настройка приложения: "mon", "sun" или "system".
 * "system" → systemCode (что сообщил телефон), не понятно → fallback (по языку/региону).
 */
internal fun resolveWeekStart(choice: String, systemCode: String?, fallback: DayOfWeek): DayOfWeek =
    when (choice) {
        "mon" -> DayOfWeek.MONDAY
        "sun" -> DayOfWeek.SUNDAY
        else -> dayOfWeekFromCode(systemCode) ?: fallback
    }

/** Длительность прогулки словами: «27 мин», «1 ч 05 мин». Округление до минуты, секунд нет. */
internal fun walkDurationText(ms: Long, unitHour: String, unitMinute: String): String {
    val totalMin = (ms.coerceAtLeast(0L) + 30_000L) / 60_000L
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h == 0L) "$m $unitMinute" else "$h $unitHour ${m.toString().padStart(2, '0')} $unitMinute"
}
