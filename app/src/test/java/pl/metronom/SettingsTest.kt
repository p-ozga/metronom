package pl.metronom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {
    @Test
    fun trzyTrzecieNigdyNieWyrozniaRaz() {
        val s = Settings(beats = 3, noteValue = Metronom.BEZ_AKCENTU, showDownbeat = true)
        assertTrue(s.bezAkcentu)
        assertFalse(s.wyrozniajRaz)
    }

    @Test
    fun zwykleMetrumSluchaPrzelacznika() {
        assertTrue(Settings(beats = 3, noteValue = 4, showDownbeat = true).wyrozniajRaz)
        assertFalse(Settings(beats = 3, noteValue = 4, showDownbeat = false).wyrozniajRaz)
        assertFalse(Settings(beats = 3, noteValue = 4).bezAkcentu)
    }
}
