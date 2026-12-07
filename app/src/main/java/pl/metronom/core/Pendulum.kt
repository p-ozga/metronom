package pl.metronom.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp

/**
 * Ruch wahadła zsynchronizowany z dźwiękiem: w chwili każdego uderzenia wahadło jest w skrajnym
 * położeniu (na przemian lewo/prawo), między uderzeniami przechodzi przez środek jak prawdziwe wahadło.
 */
object PendulumMath {
    /**
     * Kąt (w jednostkach amplitudy, -1…1; dodatni = w prawo).
     * @param phase 0…1 – część drogi od ostatniego uderzenia do następnego.
     * @param beatNumber numer ostatniego uderzenia od startu (parzyste: wahadło w prawo).
     */
    fun angle(phase: Double, beatNumber: Long): Double {
        val side = if (beatNumber % 2L == 0L) 1.0 else -1.0
        return side * cos(PI * phase.coerceIn(0.0, 1.0))
    }

    /** Część drogi między uderzeniami. */
    fun phase(lastFrame: Long, nextFrame: Long, playhead: Double): Double {
        val span = (nextFrame - lastFrame).toDouble()
        if (span <= 0.0) return 1.0
        return ((playhead - lastFrame) / span).coerceIn(0.0, 1.0)
    }

    /** Błysk po uderzeniu (1 w chwili uderzenia, potem gaśnie). */
    fun flash(secondsSinceBeat: Double): Double =
        if (secondsSinceBeat < 0) 0.0 else exp(-secondsSinceBeat / 0.14)
}
