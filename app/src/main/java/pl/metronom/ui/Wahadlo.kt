package pl.metronom.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.setValue
import pl.metronom.core.PendulumMath
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Stan obrazu odświeżany co klatkę; czytany w fazie rysowania, więc ekran nie przebudowuje się co klatkę. */
internal class VisualState {
    /** Wychylenie igły w jednostkach amplitudy (-1 lewo … 1 prawo). */
    var angle by mutableFloatStateOf(0f)

    /** Krycie błysku uderzenia (0…1). */
    var flash by mutableFloatStateOf(0f)

    /** Strona błysku: -1 lewo, 1 prawo. */
    var flashSide by mutableFloatStateOf(-1f)

    /** Uderzenie w takcie, które właśnie brzmi (0 = „raz”), -1 = metronom stoi. */
    var beatIndex by mutableIntStateOf(-1)

    /** Długość taktu z chwili uderzenia (0 = brak). */
    var barLength by mutableIntStateOf(0)
}

/** Największe wychylenie igły (stopnie). */
private const val AMPLITUDA = 28f

/**
 * Wahadło (PROJEKT_UI_MGLA.md, pkt 4.2): oś na dole, igła wychyla się u góry, ciężarek przesuwa się z tempem.
 * Wymiary projektu odnoszą się do pola 355 × 275 dp; rysunek skaluje się proporcjonalnie, oś zostaje na dole pośrodku.
 */
@Composable
internal fun Wahadlo(visual: VisualState, bpm: Int, modifier: Modifier = Modifier) {
    val k = LocalKolory.current
    val pos by animateFloatAsState(
        PendulumMath.weightPosition(bpm.toDouble()).toFloat(),
        tween(150),
        label = "ciezarek",
    )
    Canvas(modifier) {
        val s = min(size.width / 355.dp.toPx(), size.height / 275.dp.toPx())
        fun u(v: Float) = v.dp.toPx() * s
        val pivot = Offset(size.width / 2f, size.height - u(10f))
        fun polar(r: Float, deg: Float): Offset {
            val a = Math.toRadians(deg.toDouble())
            return Offset(pivot.x + r * sin(a).toFloat(), pivot.y - r * cos(a).toFloat())
        }

        // łuk wychylenia
        val arcR = u(252f)
        drawArc(
            color = k.linia,
            startAngle = -90f - AMPLITUDA,
            sweepAngle = 2 * AMPLITUDA,
            useCenter = false,
            topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
            size = Size(arcR * 2, arcR * 2),
            style = Stroke(width = u(1f)),
        )
        // podziałka co 7°
        for (i in -3..3) {
            val d = i * 7f
            drawLine(k.kreska, polar(u(246f), d), polar(u(258f), d), strokeWidth = u(1f))
        }
        // kreski skrajne – tu pada uderzenie
        for (d in listOf(-AMPLITUDA, AMPLITUDA)) {
            drawLine(k.akcent, polar(u(240f), d), polar(u(264f), d), strokeWidth = u(1.5f))
        }
        // podstawka
        drawLine(
            k.kreska,
            Offset(pivot.x - u(20f), size.height - u(2f)),
            Offset(pivot.x + u(20f), size.height - u(2f)),
            strokeWidth = u(1f),
        )
        // błysk uderzenia przy końcu igły w skrajnym położeniu
        val flash = visual.flash
        if (flash > 0.003f) {
            drawCircle(
                color = k.akcent.copy(alpha = k.akcent.alpha * flash),
                radius = u(15f),
                center = polar(u(230f), visual.flashSide * AMPLITUDA),
                style = Stroke(width = u(1f)),
            )
        }
        // igła z ciężarkiem
        rotate(visual.angle * AMPLITUDA, pivot) {
            val len = u(230f)
            drawLine(k.tekst, pivot, Offset(pivot.x, pivot.y - len), strokeWidth = u(1.2f))
            drawCircle(k.akcent, radius = u(9f), center = Offset(pivot.x, pivot.y - len * pos))
        }
        os(pivot, u(4f), u(1f), k)
    }
}

private fun DrawScope.os(c: Offset, r: Float, w: Float, k: MetronomColors) {
    drawCircle(k.tlo, radius = r, center = c)
    drawCircle(k.tekst, radius = r - w / 2, center = c, style = Stroke(width = w))
}
