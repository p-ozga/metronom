package pl.metronom.core

import kotlin.math.PI
import kotlin.math.cos

/**
 * Ruch wahadła zsynchronizowany z dźwiękiem: w chwili każdego uderzenia wahadło jest w skrajnym
 * położeniu (na przemian lewo/prawo), między uderzeniami przechodzi przez środek jak prawdziwe wahadło.
 */
object PendulumMath {
    /**
     * Kąt (w jednostkach amplitudy, -1…1; dodatni = w prawo).
     * @param phase 0…1 – część drogi od ostatniego uderzenia do następnego.
     * @param beatNumber numer ostatniego uderzenia od startu (pierwsze uderzenie: lewo).
     */
    fun angle(phase: Double, beatNumber: Long): Double = side(beatNumber) * cos(PI * phase.coerceIn(0.0, 1.0))

    /** Strona, po której jest igła w chwili uderzenia: -1 lewo (pierwsze uderzenie), +1 prawo. */
    fun side(beatNumber: Long): Double = if (beatNumber % 2L == 0L) -1.0 else 1.0

    /** Położenie ciężarka na igle (część długości od osi): 20 BPM → 0,86, 300 BPM → 0,30. */
    fun weightPosition(bpm: Double): Double =
        0.86 - 0.56 * ((bpm - TempoNames.MIN_BPM) / (TempoNames.MAX_BPM - TempoNames.MIN_BPM)).coerceIn(0.0, 1.0)

    /**
     * Krycie błysku po uderzeniu: 1 → 0 w 140 ms (ease-out), a gdy odstęp uderzeń jest krótszy niż 280 ms –
     * w połowie odstępu.
     */
    fun flashAlpha(secondsSinceBeat: Double, beatPeriodSeconds: Double): Double {
        val d = minOf(0.14, beatPeriodSeconds / 2)
        if (secondsSinceBeat < 0 || secondsSinceBeat >= d) return 0.0
        val x = 1.0 - secondsSinceBeat / d
        return x * x
    }

    /** Część drogi między uderzeniami. */
    fun phase(lastFrame: Long, nextFrame: Long, playhead: Double): Double {
        val span = (nextFrame - lastFrame).toDouble()
        if (span <= 0.0) return 1.0
        return ((playhead - lastFrame) / span).coerceIn(0.0, 1.0)
    }

}
