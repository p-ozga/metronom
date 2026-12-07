package pl.metronom.core

import kotlin.math.roundToInt

/** „Stuknij tempo”: średni odstęp z ostatnich stuknięć → BPM. Przerwa dłuższa niż [resetAfterNanos] zaczyna od nowa. */
class TapTempo(
    private val resetAfterNanos: Long = 2_000_000_000L,
    private val maxTaps: Int = 6,
) {
    private val taps = ArrayDeque<Long>()

    /** Zwraca BPM albo null, gdy stuknięć jest jeszcze za mało. */
    fun tap(nanos: Long): Int? {
        if (taps.isNotEmpty() && nanos - taps.last() > resetAfterNanos) taps.clear()
        taps.addLast(nanos)
        if (taps.size > maxTaps) taps.removeFirst()
        if (taps.size < 2) return null
        val avg = (taps.last() - taps.first()).toDouble() / (taps.size - 1)
        if (avg <= 0.0) return null
        return (60e9 / avg).roundToInt().coerceIn(TempoNames.MIN_BPM, TempoNames.MAX_BPM)
    }
}
