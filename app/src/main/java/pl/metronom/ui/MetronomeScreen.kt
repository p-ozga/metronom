package pl.metronom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.isActive
import pl.metronom.Metronom
import pl.metronom.Settings
import pl.metronom.core.Klik
import pl.metronom.core.PendulumMath
import kotlin.math.exp

/** Ekran główny według projektu „Mgła” (docs/PROJEKT_UI_MGLA.md) – stan z silnika i ustawień. */
@Composable
fun MetronomeScreen(onStart: () -> Unit, onStop: () -> Unit) {
    val settings by Metronom.settings.collectAsStateWithLifecycle()
    val gra by Metronom.running.collectAsStateWithLifecycle()
    val visual = remember { VisualState() }
    var oProgramie by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(gra) { animujWahadlo(gra, visual) }

    EkranMetronomu(
        settings = settings,
        gra = gra,
        visual = visual,
        oProgramie = oProgramie,
        onOProgramie = { oProgramie = it },
        onStartStop = { if (gra) onStop() else onStart() },
        onZmiana = { zmiana -> Metronom.update(zmiana) },
        onProbaKliku = { Metronom.engine.preview(it) },
    )
}

/** Sam wygląd ekranu (bez silnika) – używany też do zrzutów ekranu w testach. */
@Composable
internal fun EkranMetronomu(
    settings: Settings,
    gra: Boolean,
    visual: VisualState,
    oProgramie: Boolean,
    onOProgramie: (Boolean) -> Unit,
    onStartStop: () -> Unit,
    onZmiana: ((Settings) -> Settings) -> Unit,
    onProbaKliku: (Klik) -> Unit,
) {
    MetronomTheme(settings.motyw) {
        val k = LocalKolory.current
        Box(
            Modifier
                .fillMaxSize()
                .background(k.tlo),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Naglowek { onOProgramie(true) }
                Wahadlo(
                    visual = visual,
                    bpm = settings.bpm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 160.dp),
                )
                Licznik(visual, settings.beats, settings.wyrozniajRaz, gra)
                PokretloTempa(settings.bpm) { bpm -> onZmiana { it.copy(bpm = bpm) } }
                MetrumRow(settings.beats, settings.noteValue) { b, v ->
                    onZmiana { it.copy(beats = b, noteValue = v) }
                }
                DolnyPasek(
                    gra = gra,
                    wyrozniajRaz = settings.showDownbeat,
                    razDostepny = !settings.bezAkcentu,
                    onStartStop = onStartStop,
                    onTap = { bpm -> onZmiana { it.copy(bpm = bpm) } },
                    onRaz = { v -> onZmiana { it.copy(showDownbeat = v) } },
                )
            }

            AnimatedVisibility(
                visible = oProgramie,
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 12 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 12 },
            ) {
                OProgramie(
                    motyw = settings.motyw,
                    klik = settings.klik,
                    onMotyw = { m -> onZmiana { it.copy(motyw = m) } },
                    onKlik = { kl ->
                        onZmiana { it.copy(klik = kl) }
                        onProbaKliku(kl)
                    },
                    onZamknij = { onOProgramie(false) },
                )
            }
            BackHandler(enabled = oProgramie) { onOProgramie(false) }
        }
    }
}

@Composable
private fun Naglowek(onInfo: () -> Unit) {
    val k = LocalKolory.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("metronom", style = TextStyle(fontSize = 12.sp, letterSpacing = 0.32.em, color = k.drugi))
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(1.dp, k.linia, CircleShape)
                .clickable(onClick = onInfo)
                .semantics {
                    role = Role.Button
                    contentDescription = "O programie"
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("i", style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Light, color = k.drugi))
        }
    }
}

/**
 * Pętla obrazu: co klatkę pyta silnik, którą próbkę słychać teraz w głośniku, i z dziennika uderzeń wylicza
 * wychylenie igły, błysk i bieżące uderzenie taktu. Po zatrzymaniu igła wraca do pionu (zanik ok. 120 ms).
 */
private suspend fun animujWahadlo(gra: Boolean, v: VisualState) {
    if (gra) {
        while (kotlin.coroutines.coroutineContext.isActive) {
            withFrameNanos { }
            val engine = Metronom.engine
            val log = engine.log ?: continue
            val ph = engine.playhead(System.nanoTime()) ?: continue
            val sr = engine.sampleRate.toDouble()
            val pos = log.locate(ph)
            if (pos == null) {
                // przed pierwszym uderzeniem: igła dochodzi z pionu do lewego skrajnego położenia (ok. 60 ms)
                v.angle = -(ph / (sr * 0.06)).toFloat().coerceIn(0f, 1f)
                continue
            }
            val phase = PendulumMath.phase(pos.last.frame, pos.nextFrame, ph)
            v.angle = PendulumMath.angle(phase, pos.last.number).toFloat()
            v.flashSide = PendulumMath.side(pos.last.number).toFloat()
            v.flash = PendulumMath.flashAlpha(
                (ph - pos.last.frame) / sr,
                (pos.nextFrame - pos.last.frame) / sr,
            ).toFloat()
            v.beatIndex = pos.last.indexInBar
            v.barLength = pos.last.beatsPerBar
        }
    } else {
        val a0 = v.angle
        v.flash = 0f
        v.beatIndex = -1
        v.barLength = 0
        val t0 = withFrameNanos { it }
        while (kotlin.coroutines.coroutineContext.isActive) {
            val t = (withFrameNanos { it } - t0) / 1e9
            val kz = exp(-t / 0.04).toFloat() // ok. 120 ms do pionu, bez kołysania
            v.angle = a0 * kz
            if (kz < 0.01f) {
                v.angle = 0f
                break
            }
        }
    }
}
