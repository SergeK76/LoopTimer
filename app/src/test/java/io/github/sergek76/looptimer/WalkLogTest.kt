package io.github.sergek76.looptimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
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
}
