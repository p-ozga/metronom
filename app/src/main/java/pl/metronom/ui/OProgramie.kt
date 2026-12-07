package pl.metronom.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pl.metronom.BuildConfig
import pl.metronom.core.Klik

/** Okno „O programie” z wyborem motywu i dźwięku (pkt 6). Pełny ekran nad ekranem głównym. */
@Composable
internal fun OProgramie(
    motyw: Motyw,
    klik: Klik,
    onMotyw: (Motyw) -> Unit,
    onKlik: (Klik) -> Unit,
    onZamknij: () -> Unit,
) {
    val k = LocalKolory.current
    Box(
        Modifier
            .fillMaxSize()
            .background(k.tlo)
            // dotknięcia nie przechodzą do ekranu pod spodem
            .clickable(enabled = true, onClick = {}, indication = null, interactionSource = null)
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "O programie",
                    modifier = Modifier.semantics { heading() },
                    style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Light, color = k.tekst),
                )
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.dp, k.linia, CircleShape)
                        .clickable(onClick = onZamknij)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Zamknij"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(14.dp)) {
                        val w = 1.2.dp.toPx()
                        drawLine(k.tekst, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = w)
                        drawLine(k.tekst, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = w)
                    }
                }
            }

            Sekcja("MOTYW") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (m in Motyw.entries) {
                        Probka(m, wybrany = m == motyw, Modifier.weight(1f)) { onMotyw(m) }
                    }
                }
            }
            Kreska()
            Sekcja("DŹWIĘK") {
                Akapit("Każde uderzenie brzmi tak samo. „Raz” jest wyróżniony tylko na ekranie i możesz to wyłączyć przełącznikiem „raz”.")
                Akapit("Dźwięk tyknięcia, wahadło i ikony są zrobione w tym programie.")
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (kl in Klik.entries) {
                        Wybor(kl.nazwa, wybrany = kl == klik, opis = "Dźwięk: ${kl.nazwa}") { onKlik(kl) }
                    }
                }
                Text(
                    "${klik.opis.replaceFirstChar { it.uppercase() }}. Oba dźwięki są generowane w programie – to nie są nagrania.",
                    style = TextStyle(fontSize = 12.sp, color = k.drugi, lineHeight = 17.sp),
                )
            }
            Kreska()
            Sekcja("NIE NASZE") {
                Pozycja("Kotlin, biblioteka standardowa, kotlinx.coroutines", "JetBrains · Apache 2.0")
                Pozycja("AndroidX Core, Activity, Lifecycle", "Google / AOSP · Apache 2.0")
                Pozycja("Jetpack Compose, Material 3", "Google / AOSP · Apache 2.0")
                Pozycja("Czcionka Roboto", "systemowa czcionka telefonu, nie jest dołączona do programu")
                Pozycja("Włoskie nazwy tempa", "tradycyjne określenia, zakresy BPM umowne")
            }
            Kreska()
            Sekcja("AUTORSTWO") {
                Akapit("Program napisał Claude (model AI firmy Anthropic). Pomysł i potrzeba: Paweł, który pomógł też w wyglądzie i dźwięku kliknięcia.")
            }
            Text(
                "wersja ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                style = TextStyle(fontSize = 12.sp, color = k.drugi, textAlign = TextAlign.Center),
            )
        }
    }
}

@Composable
private fun Sekcja(tytul: String, content: @Composable () -> Unit) {
    val k = LocalKolory.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            tytul,
            modifier = Modifier.semantics { heading() },
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.24.em, color = k.drugi),
        )
        content()
    }
}

@Composable
private fun Kreska() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalKolory.current.linia),
    )
}

@Composable
private fun Akapit(t: String) {
    Text(t, style = TextStyle(fontSize = 14.sp, lineHeight = 21.sp, color = LocalKolory.current.tekst))
}

@Composable
private fun Pozycja(nazwa: String, opis: String) {
    val k = LocalKolory.current
    Column(Modifier.padding(bottom = 2.dp)) {
        Text(nazwa, style = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, color = k.tekst))
        Text(opis, style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, color = k.drugi))
    }
}

/** Próbka motywu: koło w kolorze tła motywu z kropką akcentu; wybrana ma obręcz w akcencie bieżącego motywu. */
@Composable
private fun Probka(m: Motyw, wybrany: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val k = LocalKolory.current
    val mk = m.kolory
    Column(
        modifier
            .height(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = wybrany
                contentDescription = "Motyw ${m.nazwa}"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .then(if (wybrany) Modifier.border(2.dp, k.akcent, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(mk.tlo)
                    .then(if (m == Motyw.MGLA) Modifier.border(1.dp, mk.linia, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(mk.akcent),
                )
            }
        }
        Text(
            m.nazwa,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = if (wybrany) FontWeight.Medium else FontWeight.Normal,
                color = if (wybrany) k.tekst else k.drugi,
            ),
        )
    }
}
