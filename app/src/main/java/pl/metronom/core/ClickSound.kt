package pl.metronom.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Dźwięk tyknięcia – w całości wygenerowany tutaj (żadnych nagrań ani cudzych próbek).
 *
 * Krótki „drewniany” stuk: dwa tłumione tony (1,3 kHz i 3,1 kHz) z bardzo krótkim narastaniem.
 * Program używa JEDNEGO takiego dźwięku dla każdego uderzenia – także dla „raz” i ostatniego w takcie.
 */
object ClickSound {
    /** Długość tyknięcia w sekundach. */
    const val LENGTH_S = 0.045

    fun generate(sampleRate: Int): FloatArray {
        val n = (LENGTH_S * sampleRate).toInt()
        val out = FloatArray(n)
        val attack = 0.0008
        val fade = 0.005
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val a = if (t < attack) 0.5 - 0.5 * cos(PI * t / attack) else 1.0
            val tail = (n - 1 - i).toDouble() / sampleRate
            val f = if (tail < fade) 0.5 - 0.5 * cos(PI * tail / fade) else 1.0
            val body = 0.75 * exp(-t / 0.010) * sin(2 * PI * 1300.0 * t)
            val tick = 0.35 * exp(-t / 0.0035) * sin(2 * PI * 3100.0 * t + 0.3)
            out[i] = (a * f * (body + tick)).toFloat()
        }
        var peak = 0f
        for (v in out) peak = maxOf(peak, abs(v))
        if (peak > 0f) {
            val g = 0.85f / peak
            for (i in out.indices) out[i] *= g
        }
        return out
    }
}
