package pl.metronom.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pl.metronom.Metronom

private val SZYBKIE = listOf(2 to 4, 3 to 4, 3 to Metronom.BEZ_AKCENTU, 4 to 4, 6 to 8)

/**
 * Metrum (pkt 4.5): szybkie wybory i „···” z arkuszem licznik / mianownik.
 * „3/3” (prośba Pawła) = trzy uderzenia bez wyróżnienia „raz”.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MetrumRow(beats: Int, noteValue: Int, onMetrum: (Int, Int) -> Unit) {
    var arkusz by remember { mutableStateOf(false) }
    val wSzybkich = (beats to noteValue) in SZYBKIE
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)) {
        for ((b, v) in SZYBKIE) {
            val opis = if (v == Metronom.BEZ_AKCENTU) "Metrum 3/3: trzy uderzenia bez wyróżnienia raz" else null
            Wybor("$b/$v", wybrany = beats == b && noteValue == v, opis = opis, minSzer = 52.dp) { onMetrum(b, v) }
        }
        if (wSzybkich) {
            Wybor("···", wybrany = false, opis = "Inne metrum", minSzer = 52.dp) { arkusz = true }
        } else {
            Wybor("$beats/$noteValue", wybrany = true, opis = "Metrum $beats/$noteValue, zmień", minSzer = 52.dp) { arkusz = true }
        }
    }
    if (arkusz) {
        val k = LocalKolory.current
        val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ModalBottomSheet(
            onDismissRequest = { arkusz = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = shape,
            containerColor = k.tlo,
            contentColor = k.tekst,
            scrimColor = k.tekst.copy(alpha = 0.18f),
            dragHandle = null,
            modifier = Modifier.border(1.dp, k.linia, shape),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "METRUM",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.24.em, color = k.drugi),
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Kolko(
                        wartosci = (Metronom.MIN_BEATS..Metronom.MAX_BEATS).toList(),
                        wybrana = beats,
                        opis = "Licznik metrum",
                    ) { onMetrum(it, if (noteValue == Metronom.BEZ_AKCENTU) 4 else noteValue) }
                    Box(
                        Modifier
                            .padding(horizontal = 18.dp)
                            .width(1.dp)
                            .height(64.dp)
                            .background(k.linia),
                    )
                    Kolko(
                        wartosci = Metronom.NOTE_VALUES,
                        wybrana = if (noteValue == Metronom.BEZ_AKCENTU) 4 else noteValue,
                        opis = "Mianownik metrum",
                    ) { onMetrum(beats, it) }
                }
            }
        }
    }
}

/** Przycisk wyboru: wybrany Medium `tekst` z kropką `akcent` pod spodem, pozostałe Light `drugi`. */
@Composable
internal fun Wybor(
    tekst: String,
    wybrany: Boolean,
    opis: String? = null,
    minSzer: androidx.compose.ui.unit.Dp = 56.dp,
    onClick: () -> Unit,
) {
    val k = LocalKolory.current
    Column(
        Modifier
            .widthIn(min = minSzer)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = wybrany
                if (opis != null) contentDescription = opis
            }
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            tekst,
            style = TextStyle(
                fontSize = 17.sp,
                fontWeight = if (wybrany) FontWeight.Medium else FontWeight.Light,
                color = if (wybrany) k.tekst else k.drugi,
            ),
        )
        if (wybrany) {
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(k.akcent),
            )
        }
    }
}

/**
 * Kółko wyboru: bieżąca wartość 28 sp, sąsiednie 15 sp. Przesunięcie palcem w pionie albo dotknięcie sąsiada
 * zmienia wartość od razu.
 */
@Composable
private fun Kolko(wartosci: List<Int>, wybrana: Int, opis: String, onWybor: (Int) -> Unit) {
    val k = LocalKolory.current
    val i = wartosci.indexOf(wybrana).coerceAtLeast(0)
    val idx by rememberUpdatedState(i)
    val wybierz by rememberUpdatedState(onWybor)
    var suma by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier
            .width(96.dp)
            .semantics { contentDescription = "$opis: $wybrana" }
            .pointerInput(wartosci) {
                val krok = 36.dp.toPx()
                detectVerticalDragGestures(onDragEnd = { suma = 0f }, onDragCancel = { suma = 0f }) { ch, dy ->
                    ch.consume()
                    suma += dy
                    while (suma <= -krok && idx < wartosci.lastIndex) {
                        suma += krok
                        wybierz(wartosci[idx + 1])
                    }
                    while (suma >= krok && idx > 0) {
                        suma -= krok
                        wybierz(wartosci[idx - 1])
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Sasiad(wartosci.getOrNull(i - 1)) { wybierz(it) }
        Box(Modifier.height(56.dp), contentAlignment = Alignment.Center) {
            Text("$wybrana", style = TextStyle(fontSize = 28.sp, color = k.tekst))
        }
        Sasiad(wartosci.getOrNull(i + 1)) { wybierz(it) }
    }
}

@Composable
private fun Sasiad(v: Int?, onClick: (Int) -> Unit) {
    val k = LocalKolory.current
    Box(
        Modifier
            .size(width = 96.dp, height = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(if (v != null) Modifier.clickable { onClick(v) } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (v != null) Text("$v", style = TextStyle(fontSize = 15.sp, color = k.drugi))
    }
}
