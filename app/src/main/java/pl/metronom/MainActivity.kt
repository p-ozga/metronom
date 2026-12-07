package pl.metronom

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import pl.metronom.ui.MetronomeScreen
import pl.metronom.ui.Motyw

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        // niezależnie od odpowiedzi metronom gra; bez zgody tylko nie widać powiadomienia
        Metronom.start(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ustawPaski(Metronom.settings.value.motyw)
        super.onCreate(savedInstanceState)
        setContent {
            MetronomeScreen(
                onStart = ::startMetronome,
                onStop = { Metronom.stop(this) },
            )
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    // ekran nie gaśnie sam, gdy metronom gra (wyłączenie przyciskiem – gra dalej)
                    Metronom.running.collect { on ->
                        if (on) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                }
                launch {
                    Metronom.settings.map { it.motyw }.distinctUntilChanged().collect { ustawPaski(it) }
                }
            }
        }
    }

    /** Przezroczyste paski systemu: przy Mgle ciemne ikony, przy Grafit i Czerń jasne; tło okna w kolorze motywu. */
    private fun ustawPaski(m: Motyw) {
        val styl = if (m.jasny) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = styl, navigationBarStyle = styl)
        window.setBackgroundDrawable(ColorDrawable(m.kolory.tlo.toArgb()))
    }

    private fun startMetronome() {
        val prefs = getSharedPreferences("metronom", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !prefs.getBoolean("askedNotifications", false)
        ) {
            prefs.edit().putBoolean("askedNotifications", true).apply()
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            Metronom.start(this)
        }
    }
}
