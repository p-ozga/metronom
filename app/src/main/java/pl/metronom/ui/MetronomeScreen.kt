package pl.metronom.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pl.metronom.BuildConfig
import pl.metronom.Metronom
import pl.metronom.core.PendulumMath
import pl.metronom.core.TapTempo
import pl.metronom.core.TempoNames
import kotlin.math.exp
import kotlin.math.roundToInt

/** Stan obrazu odświeżany co klatkę (czytany w fazie rysowania). */
internal class VisualState {
    /** -1…1 (amplituda). */
    var angle by mutableFloatStateOf(0f)

    /** 1 w chwili uderzenia, potem gaśnie. */
    var flash by mutableFloatStateOf(0f)

    /** Uderzenie w takcie, które właśnie brzmi (0 = „raz”), -1 = stoi. */
    var beatIndex by mutableIntStateOf(-1)

    /** Długość taktu z chwili uderzenia (0 = brak). */
    var barLength by mutableIntStateOf(0)
}

@Composable
fun MetronomeScreen(onStart: () -> Unit, onStop: () -> Unit) {
    val settings by Metronom.settings.collectAsStateWithLifecycle()
    val running by Metronom.running.collectAsStateWithLifecycle()
    val visual = remember { VisualState() }
    var showAbout by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        if (running) {
            while (isActive) {
                withFrameNanos { }
                val engine = Metronom.engine
                val log = engine.log ?: continue
                val ph = engine.playhead(System.nanoTime()) ?: continue
                val pos = log.locate(ph)
                if (pos == null) {
                    // przed pierwszym uderzeniem: wahadło dochodzi do skrajnego położenia
                    visual.angle = (ph / (engine.sampleRate * 0.06)).toFloat().coerceIn(0f, 1f)
                    continue
                }
                val phase = PendulumMath.phase(pos.last.frame, pos.nextFrame, ph)
                visual.angle = PendulumMath.angle(phase, pos.last.number).toFloat()
                visual.flash = PendulumMath.flash((ph - pos.last.frame) / engine.sampleRate).toFloat()
                visual.beatIndex = pos.last.indexInBar
                visual.barLength = pos.last.beatsPerBar
            }
        } else {
            // po zatrzymaniu wahadło spokojnie wraca do pionu
            val a0 = visual.angle
            val f0 = visual.flash
            visual.beatIndex = -1
            visual.barLength = 0
            val t0 = withFrameNanos { it }
            while (isActive) {
                val t = (withFrameNanos { it } - t0) / 1e9
                val k = exp(-t / 0.12).toFloat()
                visual.angle = a0 * k
                visual.flash = f0 * k
                if (k < 0.005f) {
                    visual.angle = 0f
                    visual.flash = 0f
                    break
                }
            }
        }
    }

    val tempo = TempoNames.forBpm(settings.bpm)

    Box(
        Modifier
            .fillMaxSize()
            .background(Tlo)
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            Text(
                tempo.name,
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 40.sp,
                    color = Atrament,
                ),
            )
            Text(
                "${tempo.opis} · ${tempo.odBpm}–${tempo.doBpm} BPM",
                style = TextStyle(fontSize = 13.sp, color = Szary),
            )

            PendulumView(
                visual = visual,
                bpm = settings.bpm,
                accentDownbeat = settings.showDownbeat,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            )

            BarCounter(visual, settings.beats, settings.showDownbeat, running)

            Spacer(Modifier.height(20.dp))
            TempoControl(settings.bpm) { bpm -> Metronom.update { it.copy(bpm = bpm) } }

            Spacer(Modifier.height(18.dp))
            MeterControl(
                beats = settings.beats,
                noteValue = settings.noteValue,
                onBeats = { n -> Metronom.update { it.copy(beats = n) } },
                onNoteValue = { v -> Metronom.update { it.copy(noteValue = v) } },
            )

            Row(
                Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("wyróżniaj „raz” (tylko na ekranie)", style = TextStyle(fontSize = 13.sp, color = Szary))
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = settings.showDownbeat,
                    onCheckedChange = { v -> Metronom.update { it.copy(showDownbeat = v) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Tlo,
                        checkedTrackColor = Mosiadz,
                        uncheckedThumbColor = Szary,
                        uncheckedTrackColor = Tlo,
                        uncheckedBorderColor = Cien,
                    ),
                )
            }

            Spacer(Modifier.height(10.dp))
            StartStopButton(running) { if (running) onStop() else onStart() }
            Spacer(Modifier.height(24.dp))
        }

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(36.dp)
                .clip(CircleShape)
                .border(1.dp, Cien, CircleShape)
                .clickable { showAbout = true }
                .semantics { contentDescription = "O programie" },
            contentAlignment = Alignment.Center,
        ) {
            Text("i", style = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = Szary))
        }
    }

    if (showAbout) AboutDialog { showAbout = false }
}

/** Licznik miary: duża cyfra bieżącego uderzenia i kropki całego taktu. */
@Composable
private fun BarCounter(visual: VisualState, beats: Int, accentDownbeat: Boolean, running: Boolean) {
    val index = visual.beatIndex
    val length = if (running && visual.barLength > 0) visual.barLength else beats
    val downbeat = index == 0 && accentDownbeat
    Text(
        if (index >= 0) "${index + 1}" else "1",
        modifier = Modifier.graphicsLayer {
            alpha = if (visual.beatIndex >= 0) 0.6f + 0.4f * visual.flash else 0.25f
        },
        style = TextStyle(
            fontSize = 76.sp,
            fontWeight = FontWeight.Light,
            color = if (downbeat) Mosiadz else Atrament,
            textAlign = TextAlign.Center,
        ),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until length) {
            val big = i == 0 && accentDownbeat
            val d: Dp = if (big) 14.dp else 10.dp
            val active = i == index
            val color = when {
                active && big -> Mosiadz
                active -> Atrament
                big -> Mosiadz.copy(alpha = 0.35f)
                else -> Cien
            }
            Box(
                Modifier
                    .size(d)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TempoControl(bpm: Int, onBpm: (Int) -> Unit) {
    val current by rememberUpdatedState(bpm)
    val tap = remember { TapTempo() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        RepeatButton("−", "Wolniej") { onBpm(current - 1) }
        Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$bpm", style = TextStyle(fontSize = 56.sp, fontWeight = FontWeight.Light, color = Atrament))
            Text("BPM", style = TextStyle(fontSize = 12.sp, letterSpacing = 3.sp, color = Szary))
        }
        RepeatButton("+", "Szybciej") { onBpm(current + 1) }
    }
    Slider(
        value = bpm.toFloat(),
        onValueChange = { onBpm(it.roundToInt()) },
        valueRange = TempoNames.MIN_BPM.toFloat()..TempoNames.MAX_BPM.toFloat(),
        colors = SliderDefaults.colors(
            thumbColor = Atrament,
            activeTrackColor = Atrament,
            inactiveTrackColor = Cien,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
    PillButton("stuknij tempo") {
        tap.tap(System.nanoTime())?.let(onBpm)
    }
}

/** Metrum jako ułamek: licznik (liczba uderzeń) z przyciskami, pod kreską mianownik do wyboru. */
@Composable
private fun MeterControl(beats: Int, noteValue: Int, onBeats: (Int) -> Unit, onNoteValue: (Int) -> Unit) {
    val current by rememberUpdatedState(beats)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("METRUM", style = TextStyle(fontSize = 11.sp, letterSpacing = 3.sp, color = Szary))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RepeatButton("−", "Mniej uderzeń w takcie", repeat = false) {
                onBeats((current - 1).coerceAtLeast(Metronom.MIN_BEATS))
            }
            Text(
                "$beats",
                modifier = Modifier.width(72.dp),
                style = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Light, color = Atrament, textAlign = TextAlign.Center),
            )
            RepeatButton("+", "Więcej uderzeń w takcie", repeat = false) {
                onBeats((current + 1).coerceAtMost(Metronom.MAX_BEATS))
            }
        }
        Box(
            Modifier
                .width(150.dp)
                .height(1.dp)
                .background(Szary),
        )
        Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (v in Metronom.NOTE_VALUES) {
                val sel = v == noteValue
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onNoteValue(v) }
                        .semantics {
                            role = Role.RadioButton
                            contentDescription = "mianownik $v"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$v",
                        style = TextStyle(
                            fontSize = if (sel) 30.sp else 20.sp,
                            fontWeight = FontWeight.Light,
                            color = if (sel) Atrament else Szary.copy(alpha = 0.6f),
                        ),
                    )
                }
            }
        }
    }
}

/** Przycisk z napisem; przytrzymany powtarza krok (gdy [repeat]). */
@Composable
private fun RepeatButton(label: String, description: String, repeat: Boolean = true, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .border(1.dp, Cien, CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .pointerInput(repeat) {
                coroutineScope {
                    detectTapGestures(onPress = {
                        val job = launch {
                            step()
                            if (repeat) {
                                delay(420)
                                while (isActive) {
                                    step()
                                    delay(60)
                                }
                            }
                        }
                        tryAwaitRelease()
                        job.cancel()
                    })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Light, color = Atrament))
    }
}

@Composable
private fun PillButton(label: String, size: TextUnit = 13.sp, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, Cien, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
    ) {
        Text(label, style = TextStyle(fontSize = size, letterSpacing = 1.sp, color = Szary))
    }
}

@Composable
private fun StartStopButton(running: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(76.dp)
            .clip(CircleShape)
            .border(1.5.dp, if (running) Mosiadz else Atrament, CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = if (running) "Zatrzymaj" else "Start"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) {
            if (running) {
                val s = size.minDimension * 0.78f
                drawRect(
                    Mosiadz,
                    topLeft = Offset((size.width - s) / 2, (size.height - s) / 2),
                    size = androidx.compose.ui.geometry.Size(s, s),
                )
            } else {
                val p = Path().apply {
                    moveTo(size.width * 0.18f, 0f)
                    lineTo(size.width, size.height / 2)
                    lineTo(size.width * 0.18f, size.height)
                    close()
                }
                drawPath(p, Atrament)
            }
        }
    }
}

@Composable
private fun AboutDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color1C,
        title = {
            Text(
                "Metronom ${BuildConfig.VERSION_NAME}",
                style = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 24.sp, color = Atrament),
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AboutText(
                    "Każde uderzenie brzmi tak samo – także „raz” i ostatnie w takcie. " +
                        "„Raz” jest wyróżniony wyłącznie na ekranie (można to wyłączyć). " +
                        "BPM to liczba uderzeń na minutę: jedno tyknięcie na każdą jednostkę metrum.",
                )
                AboutText(
                    "Dźwięk tyknięcia, wahadło i ikona są zrobione w tym programie – bez cudzych nagrań, próbek i grafik. " +
                        "Rytm liczony jest co do próbki dźwięku; metronom gra też przy wygaszonym ekranie.",
                )
                AboutHeader("Elementy, które nie są nasze")
                AboutText("• Kotlin, biblioteka standardowa Kotlina i kotlinx.coroutines – JetBrains, licencja Apache 2.0.")
                AboutText(
                    "• AndroidX (Core, Activity, Lifecycle) oraz Jetpack Compose z Material 3 – Google / Android Open Source Project, " +
                        "licencja Apache 2.0.",
                )
                AboutText("• Czcionki: systemowe czcionki telefonu (nie są dołączone do programu).")
                AboutText(
                    "• Włoskie nazwy tempa to tradycyjne określenia muzyczne; przypisane im zakresy BPM są umowne " +
                        "(różne źródła podają je nieco inaczej).",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Zamknij", color = Atrament) }
        },
    )
}

private val Color1C = androidx.compose.ui.graphics.Color(0xFF1C1B1A)

@Composable
private fun AboutHeader(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Atrament),
    )
}

@Composable
private fun AboutText(text: String) {
    Text(text, modifier = Modifier.padding(bottom = 6.dp), style = TextStyle(fontSize = 13.sp, color = Szary, lineHeight = 18.sp))
}
