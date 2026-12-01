package io.github.sergek76.looptimer

// Расчёты таймера без Android — чтобы их проверяли автотесты (app/src/test).
// Все моменты — по SystemClock.elapsedRealtime(): эти часы идут и во сне телефона,
// переживают перезапуск процесса, но обнуляются при перезагрузке.

/** Сохранённая сессия таймера — чтобы поднять её, если Android перезапустит процесс. */
data class SavedSession(
    val intervalMs: Long,
    val lap: Int,
    val lapStartElapsed: Long,
    val sessionStartElapsed: Long,
    val accumulatedPausedMs: Long,
    val pausedAtElapsed: Long?,
    val waitingSinceElapsed: Long?,
    val savedAtElapsed: Long,
    val walkStartElapsed: Long? = null,
    val walkStartEpochMs: Long? = null,
    val savedAtEpochMs: Long = 0L
)

enum class RestoreState { COUNTING, PAUSED, WAITING_OK, LAP_ENDED_WHILE_AWAY, WALKING }

/** Время «в работе»: от старта сессии минус паузы и ожидания «ОК». */
internal fun activeElapsed(now: Long, sessionStart: Long, accumulatedPausedMs: Long): Long =
    (now - sessionStart - accumulatedPausedMs).coerceAtLeast(0L)

/** После паузы круг сдвигается на её длину: возвращает новый старт круга и новую сумму пауз. */
internal fun shiftAfterPause(lapStart: Long, accumulatedPausedMs: Long, pausedAt: Long, now: Long): Pair<Long, Long> {
    val pause = (now - pausedAt).coerceAtLeast(0L)
    return (lapStart + pause) to (accumulatedPausedMs + pause)
}

/** Сессию можно поднять, если она есть и телефон не перезагружался (часы не пошли с нуля). */
internal fun canRestore(saved: SavedSession?, now: Long): Boolean =
    saved != null && saved.intervalMs > 0L && now >= saved.savedAtElapsed

/** В каком состоянии продолжить после перезапуска процесса. */
internal fun restoreState(saved: SavedSession, now: Long): RestoreState = when {
    saved.walkStartElapsed != null -> RestoreState.WALKING
    saved.waitingSinceElapsed != null -> RestoreState.WAITING_OK
    saved.pausedAtElapsed != null -> RestoreState.PAUSED
    now >= saved.lapStartElapsed + saved.intervalMs -> RestoreState.LAP_ENDED_WHILE_AWAY
    else -> RestoreState.COUNTING
}
