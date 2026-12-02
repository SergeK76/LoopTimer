package io.github.sergek76.looptimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class WalkLogTest {

    private val zone = ZoneId.of("Europe/Moscow")

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int): Long =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant().toEpochMilli()

    private fun walk(y: Int, m: Int, d: Int, h1: Int, m1: Int, h2: Int, m2: Int) =
        Walk(at(y, m, d, h1, m1), at(y, m, d, h2, m2))

    @Test
    fun serialize_roundTrip() {
        val walks = listOf(Walk(1_700_000_000_000L, 1_700_000_600_000L), Walk(5L, 9L))
        assertEquals(walks, parseWalks(serializeWalks(walks)))
    }

    @Test
    fun parse_emptyAndNull() {
        assertTrue(parseWalks(null).isEmpty())
        assertTrue(parseWalks("").isEmpty())
    }

    @Test
    fun parse_skipsBrokenParts() {
        val parsed = parseWalks("1,2;oops;3,x;4,5,6;7,8")
        assertEquals(listOf(Walk(1L, 2L), Walk(7L, 8L)), parsed)
    }

    @Test
    fun walkAcrossMidnight_belongsToStartDay() {
        val w = walk(2026, 12, 1, 23, 50, 0, 20).let { Walk(it.startEpochMs, at(2026, 12, 2, 0, 20)) }
        assertEquals(LocalDate.of(2026, 12, 1), walkDay(w, zone))
        assertEquals(30 * 60_000L, w.durationMs)
    }

    @Test
    fun groupByDay_newestDayFirst_earliestWalkFirst() {
        val a = walk(2026, 12, 1, 10, 0, 10, 30)
        val b = walk(2026, 12, 2, 15, 0, 15, 20)
        val c = walk(2026, 12, 2, 9, 0, 9, 10)
        val groups = groupByDay(listOf(a, b, c), zone)
        assertEquals(listOf(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)), groups.map { it.first })
        assertEquals(listOf(c, b), groups[0].second)
        assertEquals(listOf(a), groups[1].second)
    }

    @Test
    fun walksOn_filtersByDay() {
        val a = walk(2026, 12, 1, 10, 0, 10, 30)
        val b = walk(2026, 12, 2, 15, 0, 15, 20)
        assertEquals(listOf(b), walksOn(LocalDate.of(2026, 12, 2), listOf(a, b), zone))
        assertTrue(walksOn(LocalDate.of(2026, 12, 3), listOf(a, b), zone).isEmpty())
    }

    @Test
    fun duration_neverNegative() {
        assertEquals(0L, Walk(10L, 5L).durationMs)
    }

    @Test
    fun periodRange_weekMondayAndSunday() {
        val d = LocalDate.of(2026, 12, 2) // среда
        assertEquals(LocalDate.of(2026, 11, 30) to LocalDate.of(2026, 12, 6), periodRange(WalkPeriod.WEEK, d, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 11, 29) to LocalDate.of(2026, 12, 5), periodRange(WalkPeriod.WEEK, d, DayOfWeek.SUNDAY))
    }

    @Test
    fun periodRange_dayMonthYear() {
        val d = LocalDate.of(2028, 2, 10)
        assertEquals(d to d, periodRange(WalkPeriod.DAY, d, DayOfWeek.MONDAY))
        val (from, to) = periodRange(WalkPeriod.MONTH, d, DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2028, 2, 1), from)
        assertEquals(LocalDate.of(2028, 2, 29), to)
        assertEquals(LocalDate.of(2028, 1, 1) to LocalDate.of(2028, 12, 31), periodRange(WalkPeriod.YEAR, d, DayOfWeek.MONDAY))
    }

    @Test
    fun shiftPeriod_backAndForward() {
        val d = LocalDate.of(2026, 3, 31)
        assertEquals(LocalDate.of(2026, 3, 30), shiftPeriod(WalkPeriod.DAY, d, -1))
        assertEquals(LocalDate.of(2026, 4, 7), shiftPeriod(WalkPeriod.WEEK, d, 1))
        assertEquals(LocalDate.of(2026, 2, 28), shiftPeriod(WalkPeriod.MONTH, d, -1))
        assertEquals(LocalDate.of(2025, 3, 31), shiftPeriod(WalkPeriod.YEAR, d, -1))
        assertEquals(LocalDate.of(2027, 3, 31), shiftPeriod(WalkPeriod.YEAR, d, 1))
    }

    @Test
    fun dailyTotals_includesEmptyDays() {
        val a = walk(2026, 12, 1, 10, 0, 10, 30)
        val totals = dailyTotals(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 2), listOf(a), zone)
        assertEquals(listOf(0L, 30 * 60_000L, 0L), totals.map { it.second })
    }

    @Test
    fun dailyTotals_midnightWalkCountsOnStartDay() {
        val w = Walk(at(2026, 12, 1, 23, 50), at(2026, 12, 2, 0, 20))
        val totals = dailyTotals(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), listOf(w), zone)
        assertEquals(listOf(30 * 60_000L, 0L), totals.map { it.second })
        assertEquals(listOf(w), walksIn(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), listOf(w), zone))
    }

    @Test
    fun monthlyTotals_twelveMonths() {
        val a = walk(2026, 3, 5, 10, 0, 10, 10)
        val totals = monthlyTotals(2026, listOf(a), zone)
        assertEquals(12, totals.size)
        assertEquals(10 * 60_000L, totals.first { it.first == YearMonth.of(2026, 3) }.second)
        assertEquals(0L, totals.first { it.first == YearMonth.of(2026, 4) }.second)
    }

    @Test
    fun prevDataDay_skipsEmptyPeriods() {
        val a = walk(2026, 11, 3, 10, 0, 10, 10)
        val b = walk(2026, 11, 20, 10, 0, 10, 10)
        assertEquals(LocalDate.of(2026, 11, 20), prevDataDay(LocalDate.of(2026, 12, 1), listOf(a, b), zone))
        assertEquals(LocalDate.of(2026, 11, 3), prevDataDay(LocalDate.of(2026, 11, 20), listOf(a, b), zone))
        assertEquals(null, prevDataDay(LocalDate.of(2026, 11, 3), listOf(a, b), zone))
        assertEquals(null, prevDataDay(LocalDate.of(2026, 12, 1), emptyList(), zone))
    }

    @Test
    fun nextDataDay_dataOrToday() {
        val today = LocalDate.of(2026, 12, 2)
        val a = walk(2026, 11, 3, 10, 0, 10, 10)
        val b = walk(2026, 11, 20, 10, 0, 10, 10)
        assertEquals(LocalDate.of(2026, 11, 20), nextDataDay(LocalDate.of(2026, 11, 3), listOf(a, b), zone, today))
        // данных позже нет, но текущий период ещё впереди — ведём к сегодняшнему дню
        assertEquals(today, nextDataDay(LocalDate.of(2026, 11, 20), listOf(a, b), zone, today))
        // уже в текущем периоде — дальше некуда
        assertEquals(null, nextDataDay(today, listOf(a, b), zone, today))
    }

    @Test
    fun resolveWeekStart_choices() {
        assertEquals(DayOfWeek.MONDAY, resolveWeekStart("mon", "sun", DayOfWeek.SUNDAY))
        assertEquals(DayOfWeek.SUNDAY, resolveWeekStart("sun", "mon", DayOfWeek.MONDAY))
        assertEquals(DayOfWeek.MONDAY, resolveWeekStart("system", "mon", DayOfWeek.SUNDAY))
        assertEquals(DayOfWeek.SATURDAY, resolveWeekStart("system", "sat", DayOfWeek.SUNDAY))
        assertEquals(DayOfWeek.SUNDAY, resolveWeekStart("system", "", DayOfWeek.SUNDAY))
        assertEquals(DayOfWeek.MONDAY, resolveWeekStart("system", null, DayOfWeek.MONDAY))
    }

    @Test
    fun walkDurationText_minutesOnly() {
        assertEquals("27 мин", walkDurationText(27 * 60_000L + 10_000L, "ч", "мин"))
    }

    @Test
    fun walkDurationText_roundsToNearestMinute() {
        assertEquals("28 мин", walkDurationText(27 * 60_000L + 30_000L, "ч", "мин"))
        assertEquals("0 мин", walkDurationText(20_000L, "ч", "мин"))
    }

    @Test
    fun walkDurationText_hoursWithPaddedMinutes() {
        assertEquals("1 ч 05 мин", walkDurationText(65 * 60_000L, "ч", "мин"))
        assertEquals("2 ч 00 мин", walkDurationText(120 * 60_000L, "ч", "мин"))
    }
}
