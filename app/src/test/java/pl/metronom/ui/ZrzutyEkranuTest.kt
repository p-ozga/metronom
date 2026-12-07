package pl.metronom.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import org.junit.Rule
import org.junit.Test
import pl.metronom.Settings

/*
 * Zrzuty ekranu z prawdziwego Compose na JVM (bez telefonu), w rozmiarze Xperii 10 VI (1080 × 2520, 440 dpi):
 *   gradle :app:recordPaparazziDebug  → app/src/test/snapshots/images (PNG)
 * Stany z PROJEKT_UI_MGLA.md, pkt 7.
 */
class ZrzutyEkranuTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 1080,
            screenHeight = 2520,
            xdpi = 449,
            ydpi = 449,
            density = Density.create(440),
        ),
        showSystemUi = false,
        maxPercentDifference = 0.1,
    )

    private fun ekran(
        nazwa: String,
        s: Settings,
        gra: Boolean = false,
        oProgramie: Boolean = false,
        v: VisualState.() -> Unit = {},
    ) = paparazzi.snapshot(nazwa) {
        val visual = VisualState().apply(v)
        EkranMetronomu(
            settings = s,
            gra = gra,
            visual = visual,
            oProgramie = oProgramie,
            onOProgramie = {},
            onStartStop = {},
            onZmiana = {},
            onProbaKliku = {},
        )
    }

    private val mgla = Settings(bpm = 96, beats = 3, noteValue = 4, motyw = Motyw.MGLA)

    @Test fun s1_stoi_mgla() = ekran("s1_stoi_mgla", mgla)

    @Test fun s2_gra_raz_mgla() = ekran("s2_gra_raz_mgla", mgla, gra = true) {
        angle = -1f
        flash = 1f
        flashSide = -1f
        beatIndex = 0
        barLength = 3
    }

    @Test fun s3_gra_dwa_grafit() = ekran("s3_gra_dwa_grafit", mgla.copy(motyw = Motyw.GRAFIT), gra = true) {
        angle = 0.55f
        flash = 0.4f
        flashSide = 1f
        beatIndex = 1
        barLength = 3
    }

    @Test fun s4_raz_wylaczony_czern() = ekran(
        "s4_raz_wylaczony_czern",
        mgla.copy(motyw = Motyw.CZERN, showDownbeat = false),
        gra = true,
    ) {
        angle = -1f
        flash = 1f
        flashSide = -1f
        beatIndex = 0
        barLength = 3
    }

    @Test fun s5a_20bpm_mgla() = ekran("s5a_20bpm_mgla", mgla.copy(bpm = 20))

    @Test fun s5b_300bpm_12_8_grafit() = ekran(
        "s5b_300bpm_12_8_grafit",
        mgla.copy(bpm = 300, beats = 12, noteValue = 8, motyw = Motyw.GRAFIT),
        gra = true,
    ) {
        angle = 0.2f
        beatIndex = 10
        barLength = 12
    }

    @Test fun s5c_5_4_czern() = ekran("s5c_5_4_czern", mgla.copy(bpm = 132, beats = 5, motyw = Motyw.CZERN))

    @Test fun s7_metrum_3_3_mgla() = ekran(
        "s7_metrum_3_3_mgla",
        mgla.copy(noteValue = pl.metronom.Metronom.BEZ_AKCENTU),
        gra = true,
    ) {
        angle = -1f
        flash = 1f
        flashSide = -1f
        beatIndex = 0
        barLength = 3
    }

    @Test fun s6a_o_programie_mgla() = ekran("s6a_o_programie_mgla", mgla, oProgramie = true)

    @Test fun s6b_o_programie_czern() = ekran("s6b_o_programie_czern", mgla.copy(motyw = Motyw.CZERN), oProgramie = true)
}
