package pl.metronom.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Motywy kolorystyczne (projekt „Mgła”): układ i ruch wspólne, zmieniają się tylko kolory. */
enum class Motyw(val nazwa: String, val jasny: Boolean) {
    MGLA("Mgła", true),
    GRAFIT("Grafit", false),
    CZERN("Czerń", false),
    ;

    val kolory: MetronomColors
        get() = when (this) {
            MGLA -> MetronomColors(
                tlo = Color(0xFFE9EDF0),
                tekst = Color(0xFF1F2B36),
                drugi = Color(0xFF56677A),
                linia = Color(0xFFC9D3DB),
                kreska = Color(0xFF9FAEBB),
                akcent = Color(0xFF3D5A73),
            )
            GRAFIT -> MetronomColors(
                tlo = Color(0xFF23272B),
                tekst = Color(0xFFE1E6EA),
                drugi = Color(0xFF9AA6B2),
                linia = Color(0xFF3A424A),
                kreska = Color(0xFF5D6975),
                akcent = Color(0xFF8CB0CF),
            )
            CZERN -> MetronomColors(
                tlo = Color(0xFF000000),
                tekst = Color(0xFFE4E9ED),
                drugi = Color(0xFF8D9BA8),
                linia = Color(0xFF26303A),
                kreska = Color(0xFF4A5866),
                akcent = Color(0xFF7FA3C2),
            )
        }
}

/** Tokeny kolorów (PROJEKT_UI_MGLA.md, pkt 2). */
@Immutable
data class MetronomColors(
    val tlo: Color,
    val tekst: Color,
    val drugi: Color,
    val linia: Color,
    val kreska: Color,
    val akcent: Color,
)

val LocalKolory = staticCompositionLocalOf { Motyw.MGLA.kolory }

/** Motyw z płynnym przejściem kolorów (200 ms) przy zmianie. */
@Composable
fun MetronomTheme(motyw: Motyw, content: @Composable () -> Unit) {
    val k = motyw.kolory
    val spec = tween<Color>(200)
    val tlo by animateColorAsState(k.tlo, spec, label = "tlo")
    val tekst by animateColorAsState(k.tekst, spec, label = "tekst")
    val drugi by animateColorAsState(k.drugi, spec, label = "drugi")
    val linia by animateColorAsState(k.linia, spec, label = "linia")
    val kreska by animateColorAsState(k.kreska, spec, label = "kreska")
    val akcent by animateColorAsState(k.akcent, spec, label = "akcent")
    CompositionLocalProvider(
        LocalKolory provides MetronomColors(tlo, tekst, drugi, linia, kreska, akcent),
        content = content,
    )
}
