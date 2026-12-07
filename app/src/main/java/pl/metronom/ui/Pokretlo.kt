package pl.metronom.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pl.metronom.core.TempoNames
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val ZAKRES = 150f // tor od −150° do +150° (0° = góra)

private fun katDla(bpm: Int): Float =
    -ZAKRES + 2 * ZAKRES * (bpm - TempoNames.MIN_BPM) / (TempoNames.MAX_BPM - TempoNames.MIN_BPM).toFloat()

/** Pokrętło tempa z przyciskami − i + (pkt 4.4). */
@Composable
internal fun PokretloTempa(bpm: Int, onBpm: (Int) -> Unit) {
    val current by rememberUpdatedState(bpm)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val d = min(230.dp, maxWidth - 116.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            KrokButton("−", "Wolniej o 1 BPM") { onBpm(current - 1) }
            Pokretlo(bpm, d, onBpm)
            KrokButton("+", "Szybciej o 1 BPM") { onBpm(current + 1) }
        }
    }
}

@Composable
private fun Pokretlo(bpm: Int, d: androidx.compose.ui.unit.Dp, onBpm: (Int) -> Unit) {
    val k = LocalKolory.current
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(bpm)
    val zmien by rememberUpdatedState(onBpm)
    val tempo = TempoNames.forBpm(bpm)
    Box(
        Modifier
            .size(d)
            .semantics {
                contentDescription = "Pokrętło tempa 20–300 BPM, ${tempo.name}"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    bpm.toFloat(),
                    TempoNames.MIN_BPM.toFloat()..TempoNames.MAX_BPM.toFloat(),
                    TempoNames.MAX_BPM - TempoNames.MIN_BPM - 1,
                )
                setProgress { v ->
                    onBpm(v.roundToInt())
                    true
                }
            }
            .pointerInput(Unit) {
                val f = size.width / 230f
                val r = 108f * f
                val c = Offset(size.width / 2f, size.height / 2f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dist = hypot(down.position.x - c.x, down.position.y - c.y)
                    // tylko pierścień; środek pokrętła nie reaguje na dotyk
                    if (dist < r * 0.62f || dist > r + 26f * f + 20f) return@awaitEachGesture
                    down.consume()
                    var last = current
                    fun ustaw(p: Offset) {
                        val a = Math.toDegrees(atan2((p.x - c.x).toDouble(), (c.y - p.y).toDouble())).toFloat()
                        val v = if (a < -ZAKRES || a > ZAKRES) {
                            // dolna przerwa: zostajemy na bliższym końcu (bez przeskoku 300 → 20)
                            if (last > (TempoNames.MIN_BPM + TempoNames.MAX_BPM) / 2) TempoNames.MAX_BPM else TempoNames.MIN_BPM
                        } else {
                            (TempoNames.MIN_BPM + (a + ZAKRES) / (2 * ZAKRES) * (TempoNames.MAX_BPM - TempoNames.MIN_BPM)).roundToInt()
                        }
                        if (v != last) {
                            if (v / 10 != last / 10) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            last = v
                            zmien(v)
                        }
                    }
                    ustaw(down.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        ch.consume()
                        ustaw(ch.position)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val f = size.width / 230.dp.toPx()
            val r = 108.dp.toPx() * f
            val c = Offset(size.width / 2f, size.height / 2f)
            val tl = Offset(c.x - r, c.y - r)
            val sz = Size(2 * r, 2 * r)
            // tor: Compose liczy kąty od godziny 3 zgodnie z zegarem, więc −150° od góry = 120°
            drawArc(k.linia, 120f, 300f, false, tl, sz, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
            val kat = katDla(bpm)
            drawArc(k.akcent, 120f, kat + ZAKRES, false, tl, sz, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            val a = Math.toRadians(kat.toDouble())
            val g = Offset(c.x + r * sin(a).toFloat(), c.y - r * cos(a).toFloat())
            drawCircle(k.akcent, radius = 8.dp.toPx(), center = g)
            drawCircle(k.tlo, radius = 3.dp.toPx(), center = g)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "$bpm",
                    modifier = Modifier.alignByBaseline(),
                    style = TextStyle(fontSize = 76.sp, fontWeight = FontWeight.Thin, color = k.tekst, lineHeight = 1.em),
                )
                Text(
                    "BPM",
                    modifier = Modifier.alignByBaseline(),
                    style = TextStyle(fontSize = 11.sp, letterSpacing = 0.12.em, color = k.drugi),
                )
            }
            Spacer(Modifier.height(6.dp))
            NazwaTempa(tempo.name)
            Spacer(Modifier.height(2.dp))
            Text(
                "${tempo.opis}\n${tempo.odBpm}–${tempo.doBpm}",
                style = TextStyle(fontSize = 11.sp, color = k.drugi, textAlign = TextAlign.Center, lineHeight = 15.sp),
            )
        }
    }
}

/** Nazwa tempa: nowa od razu w pełnej jasności, stara znika w 120 ms. */
@Composable
private fun NazwaTempa(nazwa: String) {
    val k = LocalKolory.current
    var shown by remember { mutableStateOf(nazwa) }
    var old by remember { mutableStateOf<String?>(null) }
    val oldAlpha = remember { Animatable(0f) }
    LaunchedEffect(nazwa) {
        if (nazwa != shown) {
            old = shown
            shown = nazwa
            oldAlpha.snapTo(1f)
            oldAlpha.animateTo(0f, tween(120))
            old = null
        }
    }
    val style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, color = k.akcent)
    Box(contentAlignment = Alignment.Center) {
        old?.let { Text(it, modifier = Modifier.graphicsLayer { alpha = oldAlpha.value }, style = style) }
        Text(shown, style = style)
    }
}

/** Okrągły przycisk 48 dp; przytrzymany powtarza krok (start po 0,4 s, potem co 60 ms). */
@Composable
internal fun KrokButton(znak: String, opis: String, onStep: () -> Unit) {
    val k = LocalKolory.current
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(1.dp, k.linia, CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = opis
            }
            .pointerInput(Unit) {
                coroutineScope {
                    detectTapGestures(onPress = {
                        val job = launch {
                            step()
                            delay(400)
                            while (isActive) {
                                step()
                                delay(60)
                            }
                        }
                        tryAwaitRelease()
                        job.cancel()
                    })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(znak, style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Light, color = k.tekst))
    }
}
