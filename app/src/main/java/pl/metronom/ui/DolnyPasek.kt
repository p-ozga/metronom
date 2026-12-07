package pl.metronom.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pl.metronom.core.TapTempo

/** Dolny pasek (pkt 4.6): STUKNIJ | Start/Stop | przełącznik „raz”. */
@Composable
internal fun DolnyPasek(
    gra: Boolean,
    wyrozniajRaz: Boolean,
    /** false w metrum „3/3” – tam „raz” nigdy nie jest wyróżniony, przełącznik jest wyłączony i przygaszony. */
    razDostepny: Boolean,
    onStartStop: () -> Unit,
    onTap: (Int) -> Unit,
    onRaz: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(72.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Stuknij(onTap)
        StartStop(gra, onStartStop)
        PrzelacznikRaz(wyrozniajRaz && razDostepny, razDostepny, onRaz)
    }
}

@Composable
private fun Stuknij(onTap: (Int) -> Unit) {
    val k = LocalKolory.current
    val tap = remember { TapTempo() }
    val alpha = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .size(width = 96.dp, height = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                tap.tap(System.nanoTime())?.let(onTap)
                scope.launch {
                    alpha.snapTo(1f)
                    alpha.animateTo(0.5f, tween(70))
                    alpha.animateTo(1f, tween(70))
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = "Stuknij tempo"
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            "STUKNIJ",
            modifier = Modifier.graphicsLayer { this.alpha = alpha.value },
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.18.em, color = k.akcent),
        )
    }
}

@Composable
private fun StartStop(gra: Boolean, onClick: () -> Unit) {
    val k = LocalKolory.current
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .border(1.5.dp, k.akcent, CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = if (gra) "Stop" else "Start"
            },
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(gra, animationSpec = tween(120), label = "startstop") { on ->
            if (on) {
                Canvas(Modifier.size(16.dp)) {
                    drawRoundRect(k.akcent, cornerRadius = CornerRadius(2.dp.toPx()))
                }
            } else {
                Canvas(
                    Modifier
                        .offset(x = 2.dp)
                        .size(18.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val p = Path().apply {
                        moveTo(w * 0.1f, 0f)
                        lineTo(w, h / 2f)
                        lineTo(w * 0.1f, h)
                        close()
                    }
                    drawPath(p, k.akcent)
                }
            }
        }
    }
}

@Composable
private fun PrzelacznikRaz(wl: Boolean, dostepny: Boolean, onChange: (Boolean) -> Unit) {
    val k = LocalKolory.current
    val tor by animateColorAsState(if (wl) k.akcent else k.linia, tween(150), label = "tor")
    val x by animateDpAsState(if (wl) 16.dp else 2.dp, tween(150), label = "kciuk")
    Row(
        Modifier
            .size(width = 96.dp, height = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .graphicsLayer { alpha = if (dostepny) 1f else 0.4f }
            .clickable(enabled = dostepny) { onChange(!wl) }
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                contentDescription = "Wyróżniaj raz"
                toggleableState = ToggleableState(wl)
                stateDescription = when {
                    !dostepny -> "w metrum 3/3 bez wyróżnienia"
                    wl -> "włączone"
                    else -> "wyłączone"
                }
            },
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("raz", style = TextStyle(fontSize = 13.sp, color = k.drugi))
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(width = 32.dp, height = 18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tor),
        ) {
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .offset(x = x)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(k.tlo),
            )
        }
    }
}
