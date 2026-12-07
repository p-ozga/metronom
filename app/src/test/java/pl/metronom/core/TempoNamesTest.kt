package pl.metronom.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TempoNamesTest {
    @Test
    fun everyBpmHasExactlyOneName() {
        for (bpm in TempoNames.MIN_BPM..TempoNames.MAX_BPM) {
            val matching = TempoNames.all.count { bpm in it.odBpm..it.doBpm }
            assertEquals("BPM $bpm", 1, matching)
        }
    }

    @Test
    fun rangesAreContiguousAndAscending() {
        val all = TempoNames.all
        assertEquals(TempoNames.MIN_BPM, all.first().odBpm)
        assertEquals(TempoNames.MAX_BPM, all.last().doBpm)
        for (i in 1 until all.size) {
            assertEquals(all[i - 1].doBpm + 1, all[i].odBpm)
            assertTrue(all[i].odBpm <= all[i].doBpm)
        }
    }

    @Test
    fun typicalTempos() {
        assertEquals("Largo", TempoNames.forBpm(50).name)
        assertEquals("Larghetto", TempoNames.forBpm(60).name)
        assertEquals("Adagio", TempoNames.forBpm(70).name)
        assertEquals("Andante", TempoNames.forBpm(90).name)
        assertEquals("Moderato", TempoNames.forBpm(112).name)
        assertEquals("Allegro", TempoNames.forBpm(120).name)
        assertEquals("Allegro", TempoNames.forBpm(155).name)
        assertEquals("Vivace", TempoNames.forBpm(156).name)
        assertEquals("Presto", TempoNames.forBpm(180).name)
        assertEquals("Prestissimo", TempoNames.forBpm(240).name)
    }

    @Test
    fun boundaries() {
        assertEquals("Andante", TempoNames.forBpm(107).name)
        assertEquals("Moderato", TempoNames.forBpm(108).name)
        assertEquals("Adagio", TempoNames.forBpm(75).name)
        assertEquals("Andante", TempoNames.forBpm(76).name)
    }

    @Test
    fun outOfRangeIsClamped() {
        assertEquals("Larghissimo", TempoNames.forBpm(1).name)
        assertEquals("Prestissimo", TempoNames.forBpm(1000).name)
    }
}
