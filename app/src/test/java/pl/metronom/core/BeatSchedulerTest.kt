package pl.metronom.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToLong
import kotlin.random.Random

class BeatSchedulerTest {
    private val sr = 48000
    private val click = ClickSound.generate(sr)

    /** Gra [seconds] sekund w blokach o losowej długości; zwraca cały strumień. */
    private fun play(
        s: BeatScheduler,
        seconds: Double,
        seed: Int = 1,
        beforeBlock: (BeatScheduler) -> Unit = {},
    ): FloatArray {
        val total = (seconds * s.sampleRate).toInt()
        val out = FloatArray(total)
        val rnd = Random(seed)
        var pos = 0
        while (pos < total) {
            beforeBlock(s)
            val n = minOf(total - pos, 1 + rnd.nextInt(2000))
            s.render(out, pos, n)
            pos += n
        }
        return out
    }

    /** Wszystkie uderzenia (log trzyma tylko ostatnie, więc zbieramy po każdym bloku). */
    private fun playCollect(s: BeatScheduler, seconds: Double, seed: Int = 1, beforeBlock: (BeatScheduler) -> Unit = {}): Pair<FloatArray, List<Beat>> {
        val beats = LinkedHashMap<Long, Beat>()
        val total = (seconds * s.sampleRate).toInt()
        val out = FloatArray(total)
        val rnd = Random(seed)
        var pos = 0
        while (pos < total) {
            beforeBlock(s)
            val n = minOf(total - pos, 1 + rnd.nextInt(2000))
            s.render(out, pos, n)
            pos += n
            for (b in s.log.all()) beats[b.number] = b
        }
        return out to beats.values.toList()
    }

    @Test
    fun beatsAreSampleExactWithoutDrift() {
        // 97 BPM przy 44,1 kHz: odstęp 27278,35… próbki – ułamek nie może się kumulować
        val rate = 44100
        val s = BeatScheduler(rate, ClickSound.generate(rate), bpm = 97.0, beatsPerBar = 3, firstBeatFrame = 100)
        // pół godziny w blokach losowej długości (bez trzymania całego strumienia w pamięci)
        val buf = FloatArray(2000)
        val rnd = Random(7)
        val all = LinkedHashMap<Long, Beat>()
        while (s.writePosition < 30L * 60 * rate) {
            s.render(buf, 0, 1 + rnd.nextInt(buf.size))
            for (b in s.log.all()) all[b.number] = b
        }
        val beats = all.values.toList()
        val interval = rate * 60.0 / 97.0
        assertTrue(beats.size > 2900)
        for (b in beats) {
            assertEquals("uderzenie ${b.number}", (100 + b.number * interval).roundToLong(), b.frame)
        }
    }

    @Test
    fun outputDoesNotDependOnBlockSize() {
        val a = play(BeatScheduler(sr, click, 133.0, 4), 20.0, seed = 1)
        val b = play(BeatScheduler(sr, click, 133.0, 4), 20.0, seed = 99)
        assertArrayEquals(a, b, 0f)
    }

    @Test
    fun everyBeatSoundsExactlyTheSame() {
        // „raz”, środek i ostatnie uderzenie taktu – próbka w próbkę ten sam dźwięk
        val s = BeatScheduler(sr, click, 150.0, 3, firstBeatFrame = 0)
        val (out, beats) = playCollect(s, 12.0)
        assertTrue(beats.size >= 25)
        val indices = beats.map { it.indexInBar }.toSet()
        assertEquals(setOf(0, 1, 2), indices)
        for (b in beats) {
            if (b.frame + click.size > out.size) continue
            val seg = out.copyOfRange(b.frame.toInt(), b.frame.toInt() + click.size)
            assertArrayEquals("uderzenie ${b.number} (w takcie ${b.indexInBar + 1})", click, seg, 0f)
        }
    }

    @Test
    fun onlyClicksAreAudible() {
        val s = BeatScheduler(sr, click, 60.0, 4, firstBeatFrame = 0)
        val (out, beats) = playCollect(s, 10.0)
        val clickRegions = beats.map { it.frame until it.frame + click.size }
        for (i in out.indices) {
            if (out[i] != 0f) {
                assertTrue("dźwięk poza tyknięciem w próbce $i", clickRegions.any { i.toLong() in it })
            }
        }
    }

    @Test
    fun barCountingInThree() {
        val s = BeatScheduler(sr, click, 120.0, 3)
        val (_, beats) = playCollect(s, 6.0)
        beats.forEachIndexed { i, b ->
            assertEquals(i.toLong(), b.number)
            assertEquals(i % 3, b.indexInBar)
            assertEquals(3, b.beatsPerBar)
        }
    }

    @Test
    fun tempoChangeCountsFromLastBeat() {
        val s = BeatScheduler(sr, click, 60.0, 4, firstBeatFrame = 0)
        var changed = false
        val (_, beats) = playCollect(s, 8.0) { sch ->
            if (!changed && sch.writePosition >= (2.2 * sr).toLong()) {
                sch.setTempo(120.0)
                changed = true
            }
        }
        // uderzenia 0, 1, 2 co sekundę; zmiana w 2,2 s – dalej co pół sekundy od ostatniego (2 s)
        assertEquals(0L, beats[0].frame)
        assertEquals(48000L, beats[1].frame)
        assertEquals(96000L, beats[2].frame)
        assertEquals(96000L + 24000L, beats[3].frame)
        assertEquals(96000L + 48000L, beats[4].frame)
    }

    @Test
    fun fasterTempoNeverPlacesBeatInThePast() {
        val s = BeatScheduler(sr, click, 30.0, 4, firstBeatFrame = 0)
        var changed = false
        val (_, beats) = playCollect(s, 6.0) { sch ->
            if (!changed && sch.writePosition >= (1.7 * sr).toLong()) {
                sch.setTempo(300.0)
                changed = true
            }
        }
        // drugie uderzenie przy 300 BPM wypadłoby 0,2 s po pierwszym (już minęło) – gra od razu, potem co 0,2 s
        val second = beats[1].frame
        assertTrue(second >= (1.7 * sr).toLong() && second < (1.75 * sr).toLong())
        for (i in 2 until beats.size) assertEquals(9600L, beats[i].frame - beats[i - 1].frame)
    }

    @Test
    fun meterChangeStartsNewBarOnNextBeat() {
        val s = BeatScheduler(sr, click, 120.0, 4, firstBeatFrame = 0)
        var changed = false
        val (_, beats) = playCollect(s, 5.0) { sch ->
            // po 2. uderzeniu taktu 4/4 przechodzimy na 3/4
            if (!changed && sch.writePosition > 24000L * 1 + 10) {
                sch.setBeatsPerBar(3)
                changed = true
            }
        }
        assertEquals(listOf(0, 1, 0, 1, 2, 0, 1, 2), beats.take(8).map { it.indexInBar })
        assertEquals(3, beats[2].beatsPerBar)
        // rytm się nie przesuwa
        for (i in 1 until beats.size) assertEquals(24000L, beats[i].frame - beats[i - 1].frame)
    }

    @Test
    fun locateFindsLastAndNextBeat() {
        val s = BeatScheduler(sr, click, 120.0, 3, firstBeatFrame = 1000)
        val out = FloatArray(30000)
        s.render(out, 0, out.size)
        assertEquals(null, s.log.locate(500.0))
        val p = s.log.locate(2000.0)!!
        assertEquals(1000L, p.last.frame)
        assertEquals(25000L, p.nextFrame)
        val q = s.log.locate(26000.0)!!
        assertEquals(25000L, q.last.frame)
        assertEquals(1, q.last.indexInBar)
        assertEquals(49000L, q.nextFrame) // planowane, jeszcze nie wpisane
    }

    @Test
    fun pendulumIsAtExtremeOnEveryBeat() {
        // pierwsze uderzenie: lewo, potem na przemian
        assertEquals(-1.0, PendulumMath.angle(0.0, 0), 1e-9)
        assertEquals(1.0, PendulumMath.angle(1.0, 0), 1e-9)
        assertEquals(1.0, PendulumMath.angle(0.0, 1), 1e-9)
        assertEquals(0.0, PendulumMath.angle(0.5, 7), 1e-9)
        assertEquals(-1.0, PendulumMath.side(0), 1e-9)
        assertEquals(1.0, PendulumMath.side(1), 1e-9)
        assertEquals(0.25, PendulumMath.phase(100, 500, 200.0), 1e-9)
    }

    @Test
    fun weightAndFlash() {
        assertEquals(0.86, PendulumMath.weightPosition(20.0), 1e-9)
        assertEquals(0.30, PendulumMath.weightPosition(300.0), 1e-9)
        assertEquals(0.708, PendulumMath.weightPosition(96.0), 1e-9)
        assertEquals(1.0, PendulumMath.flashAlpha(0.0, 1.0), 1e-9)
        assertEquals(0.0, PendulumMath.flashAlpha(0.14, 1.0), 1e-9)
        // 300 BPM: odstęp 200 ms → błysk skrócony do 100 ms
        assertEquals(0.0, PendulumMath.flashAlpha(0.10, 0.2), 1e-9)
        assertTrue(PendulumMath.flashAlpha(0.05, 0.2) > 0.0)
    }

    @Test
    fun soundChangeStartsOnNextBeatAndNeverCutsAClick() {
        val zegar = ClickSound.generate(sr, Klik.ZEGAR)
        val metronom = ClickSound.generate(sr, Klik.METRONOM)
        val s = BeatScheduler(sr, metronom, 120.0, 3, firstBeatFrame = 0)
        var changed = false
        // zmiana 10 ms po drugim uderzeniu – w trakcie trwającego tyknięcia
        val (out, beats) = playCollect(s, 4.0) { sch ->
            if (!changed && sch.writePosition >= 24000L + 480) {
                sch.setClick(zegar)
                changed = true
            }
        }
        for (b in beats) {
            val expected = if (b.number <= 1) metronom else zegar
            if (b.frame + expected.size > out.size) continue
            val seg = out.copyOfRange(b.frame.toInt(), b.frame.toInt() + expected.size)
            assertArrayEquals("uderzenie ${b.number}", expected, seg, 0f)
        }
    }

    @Test
    fun clickSoundsAreDeterministicAndShortEnough() {
        for (k in Klik.entries) {
            val a = ClickSound.generate(sr, k)
            val b = ClickSound.generate(sr, k)
            assertArrayEquals(a, b, 0f)
            // krótsze niż odstęp przy 300 BPM (200 ms), więc tyknięcia nigdy się nie nakładają
            assertTrue(a.size < sr / 5)
            assertTrue(a.maxOf { kotlin.math.abs(it) } <= 0.9f)
            assertEquals(0f, a.last(), 1e-3f)
        }
    }

    @Test
    fun tapTempo() {
        val t = TapTempo()
        assertEquals(null, t.tap(0))
        assertEquals(120, t.tap(500_000_000))
        assertEquals(120, t.tap(1_000_000_000))
        // długa przerwa: liczenie od nowa
        assertEquals(null, t.tap(5_000_000_000))
        assertEquals(60, t.tap(6_000_000_000))
    }
}
