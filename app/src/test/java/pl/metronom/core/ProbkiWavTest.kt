package pl.metronom.core

import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Zapisuje próbki obu dźwięków (96 BPM, 3/4, 8 s) do katalogu app/build/probki (pliki WAV) – do odsłuchu na komputerze.
 * To nie jest sprawdzenie, tylko wygodny podgląd dźwięku bez telefonu.
 */
class ProbkiWavTest {
    @Test
    fun zapiszProbki() {
        val sr = 48000
        val dir = File("build/probki").apply { mkdirs() }
        for (k in Klik.entries) {
            val s = BeatScheduler(sr, ClickSound.generate(sr, k), 96.0, 3, firstBeatFrame = sr / 10L)
            val out = FloatArray(sr * 8)
            s.render(out, 0, out.size)
            zapiszWav(File(dir, "Metronom-klik-${k.name.lowercase()}-96bpm.wav"), out, sr)
        }
    }

    private fun zapiszWav(f: File, x: FloatArray, sr: Int) {
        val data = ByteBuffer.allocate(x.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (v in x) data.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()).putInt(36 + x.size * 2).put("WAVE".toByteArray())
        h.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(sr).putInt(sr * 2).putShort(2).putShort(16)
        h.put("data".toByteArray()).putInt(x.size * 2)
        f.writeBytes(h.array() + data.array())
    }
}
