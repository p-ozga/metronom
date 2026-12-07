package pl.metronom.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Licznik miary (pkt 4.3): duża cyfra bieżącego uderzenia | kreska | kropki taktu z podpisem „Z n”. */
@Composable
internal fun Licznik(visual: VisualState, beats: Int, wyrozniajRaz: Boolean, gra: Boolean) {
    val k = LocalKolory.current
    val index = if (gra) visual.beatIndex else -1
    val n = if (gra && visual.barLength > 0) visual.barLength else beats
    val raz = index == 0 && wyrozniajRaz
    val numer = if (index >= 0) index + 1 else 1
    val dwucyfrowa = numer >= 10 || n >= 10
    Row(
        Modifier
            .height(120.dp)
            .semantics { contentDescription = if (index >= 0) "Uderzenie $numer z $n" else "Takt z $n uderzeń" },
        horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.widthIn(min = 84.dp), contentAlignment = Alignment.Center) {
            Text(
                "$numer",
                style = TextStyle(
                    fontSize = if (dwucyfrowa) 104.sp else 124.sp,
                    lineHeight = 1.em,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                    fontWeight = if (raz) FontWeight.Light else FontWeight.Thin,
                    color = when {
                        index < 0 -> k.linia
                        raz -> k.akcent
                        else -> k.tekst
                    },
                    textAlign = TextAlign.Center,
                ),
            )
        }
        Box(
            Modifier
                .width(1.dp)
                .height(64.dp)
                .background(k.linia),
        )
        Column {
            val male = n >= 8
            val d = if (male) 10.dp else 14.dp
            Row(horizontalArrangement = Arrangement.spacedBy(if (male) 8.dp else 12.dp)) {
                for (i in 0 until n) {
                    val kolor = when {
                        i != index -> k.linia
                        i == 0 && wyrozniajRaz -> k.akcent
                        else -> k.tekst
                    }
                    Box(
                        Modifier
                            .size(d)
                            .clip(CircleShape)
                            .background(kolor),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Z $n", style = TextStyle(fontSize = 12.sp, letterSpacing = 0.14.em, color = k.drugi))
        }
    }
}
