package pl.metronom.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import pl.metronom.core.TempoNames

/** Największe wychylenie wahadła (stopnie). */
private const val AMPLITUDE_DEG = 28f

/**
 * Wahadło metronomu na tle obrysu obudowy. Ciężarek przesuwa się po pręcie jak w prawdziwym metronomie:
 * im wolniej, tym wyżej. Kąt i błysk czytane są w fazie rysowania – ekran nie przebudowuje się co klatkę.
 */
@Composable
internal fun PendulumView(
    visual: VisualState,
    bpm: Int,
    accentDownbeat: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val pivot = Offset(w / 2f, h * 0.90f)
        val rod = h * 0.80f
        val thin = 1.5.dp.toPx()

        // obudowa: smukły trójkąt
        val body = Path().apply {
            moveTo(w / 2f, h * 0.04f)
            lineTo(w / 2f + rod * 0.36f, h * 0.97f)
            lineTo(w / 2f - rod * 0.36f, h * 0.97f)
            close()
        }
        drawPath(body, Cien, style = Stroke(width = thin, join = StrokeJoin.Round))

        // łuk zakresu wychylenia z kreskami na krańcach
        val arcR = rod * 0.93f
        drawArc(
            color = Cien,
            startAngle = -90f - AMPLITUDE_DEG,
            sweepAngle = 2 * AMPLITUDE_DEG,
            useCenter = false,
            topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
            size = Size(arcR * 2, arcR * 2),
            style = Stroke(width = thin, cap = StrokeCap.Round),
        )

        val flash = visual.flash
        val downbeat = visual.beatIndex == 0 && accentDownbeat
        val hit = if (downbeat) Mosiadz else Atrament
        val weightColor = lerp(Mosiadz.copy(alpha = 0.85f), hit, flash)

        rotate(visual.angle * AMPLITUDE_DEG, pivot) {
            val tip = Offset(pivot.x, pivot.y - rod)
            drawLine(Atrament, pivot, tip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            // ciężarek: 20 BPM wysoko (0,86 pręta), 300 BPM nisko (0,30)
            val t = (bpm - TempoNames.MIN_BPM).toFloat() / (TempoNames.MAX_BPM - TempoNames.MIN_BPM)
            val along = 0.86f - 0.56f * t.coerceIn(0f, 1f)
            val c = Offset(pivot.x, pivot.y - rod * along)
            val ww = 30.dp.toPx()
            val wh = 20.dp.toPx()
            if (flash > 0.01f) {
                drawCircle(hit.copy(alpha = 0.22f * flash), radius = ww * 1.25f, center = c)
            }
            drawRoundRect(
                color = weightColor,
                topLeft = Offset(c.x - ww / 2, c.y - wh / 2),
                size = Size(ww, wh),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
        }
        drawCircle(Atrament, radius = 5.dp.toPx(), center = pivot)
        drawCircle(Tlo, radius = 2.dp.toPx(), center = pivot)
    }
}
