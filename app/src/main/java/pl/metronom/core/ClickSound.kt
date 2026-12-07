package pl.metronom.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** Rodzaj tyknięcia do wyboru. Każde uderzenie w takcie brzmi zawsze tak samo – wybór dotyczy wszystkich. */
enum class Klik(val nazwa: String, val opis: String) {
    /** Wzorowany na tykaniu zegara: krótki, suchy, jasny. */
    ZEGAR("Zegar", "krótkie, suche tyknięcie jak zegar"),

    /** Wzorowany na mechanicznym metronomie: drewniany stuk z krótkim pogłosem obudowy. */
    METRONOM("Metronom", "drewniany stuk mechanicznego metronomu"),
}

/**
 * Dźwięki tyknięcia – w całości wygenerowane tutaj (żadnych nagrań ani cudzych próbek).
 * Szum jest deterministyczny (stałe ziarno), więc dźwięk jest za każdym razem identyczny.
 */
object ClickSound {
    fun generate(sampleRate: Int, klik: Klik = Klik.METRONOM): FloatArray = when (klik) {
        Klik.ZEGAR -> zegar(sampleRate)
        Klik.METRONOM -> metronom(sampleRate)
    }

    /** Tyknięcie zegara: ok. 25 ms, rezonanse 2,9 / 4,7 / 7,1 kHz i ułamek milisekundy trzasku. */
    private fun zegar(sr: Int): FloatArray {
        val n = (0.025 * sr).toInt()
        val out = FloatArray(n)
        val noise = Noise(0x2545F491)
        val hp = HighPass(sr, 2500.0)
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val crack = hp.next(noise.next()) * exp(-t / 0.0006)
            val ring = 0.55 * exp(-t / 0.0022) * sin(2 * PI * 2900.0 * t) +
                0.35 * exp(-t / 0.0016) * sin(2 * PI * 4700.0 * t + 0.7) +
                0.18 * exp(-t / 0.0011) * sin(2 * PI * 7100.0 * t + 1.9) +
                0.12 * exp(-t / 0.0040) * sin(2 * PI * 1150.0 * t)
            out[i] = (0.9 * crack + ring).toFloat()
        }
        return finish(out, sr, attack = 0.00015, fade = 0.003)
    }

    /**
     * Mechaniczny metronom: ostry trzask zapadki, drewniane drgania obudowy (0,9 / 1,85 / 3,3 kHz)
     * i ciche drugie dotknięcie zapadki 4 ms później. Ok. 60 ms.
     */
    private fun metronom(sr: Int): FloatArray {
        val n = (0.060 * sr).toInt()
        val out = FloatArray(n)
        val noise = Noise(0x6D2B79F5)
        val hp = HighPass(sr, 1800.0)
        val second = 0.004
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val nz = hp.next(noise.next())
            var crack = nz * exp(-t / 0.0009)
            val t2 = t - second
            if (t2 >= 0) crack += 0.35 * nz * exp(-t2 / 0.0007)
            val body = 0.60 * exp(-t / 0.0140) * sin(2 * PI * 900.0 * t) +
                0.45 * exp(-t / 0.0070) * sin(2 * PI * 1850.0 * t + 0.4) +
                0.28 * exp(-t / 0.0035) * sin(2 * PI * 3300.0 * t + 1.1) +
                0.10 * exp(-t / 0.0200) * sin(2 * PI * 420.0 * t)
            out[i] = (0.75 * crack + body).toFloat()
        }
        return finish(out, sr, attack = 0.0002, fade = 0.006)
    }

    private fun finish(out: FloatArray, sr: Int, attack: Double, fade: Double): FloatArray {
        val n = out.size
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val tail = (n - 1 - i).toDouble() / sr
            val a = if (t < attack) 0.5 - 0.5 * cos(PI * t / attack) else 1.0
            val f = if (tail < fade) 0.5 - 0.5 * cos(PI * tail / fade) else 1.0
            out[i] = (out[i] * a * f).toFloat()
        }
        var peak = 0f
        for (v in out) peak = maxOf(peak, abs(v))
        if (peak > 0f) {
            val g = 0.89f / peak
            for (i in out.indices) out[i] *= g
        }
        return out
    }

    /** Szum o stałym ziarnie (xorshift32), wartości -1…1. */
    private class Noise(seed: Int) {
        private var s = seed

        fun next(): Double {
            s = s xor (s shl 13)
            s = s xor (s ushr 17)
            s = s xor (s shl 5)
            return s / 2147483648.0
        }
    }

    /** Prosty filtr górnoprzepustowy 1. rzędu. */
    private class HighPass(sr: Int, fc: Double) {
        private val a = 1.0 / (1.0 + 2 * PI * fc / sr)
        private var prevIn = 0.0
        private var prevOut = 0.0

        fun next(x: Double): Double {
            val y = a * (prevOut + x - prevIn)
            prevIn = x
            prevOut = y
            return y
        }
    }
}
