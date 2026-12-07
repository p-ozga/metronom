package pl.metronom

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.metronom.audio.MetronomeEngine
import pl.metronom.core.Klik
import pl.metronom.core.TempoNames
import pl.metronom.ui.Motyw

/** Ustawienia metronomu. BPM = uderzenia (tyknięcia) na minutę – jedno na każdą jednostkę metrum. */
data class Settings(
    val bpm: Int = 80,
    /** Licznik metrum: liczba uderzeń w takcie. */
    val beats: Int = 3,
    /**
     * Mianownik metrum: wartość nuty jednego uderzenia (2, 4, 8, 16) – tylko do zapisu metrum.
     * Wyjątek: 3 oznacza metrum „3/3” Pawła – trzy uderzenia bez wyróżnienia „raz”.
     */
    val noteValue: Int = 4,
    /** Czy „raz” wyróżniać na ekranie (dźwięk jest zawsze taki sam). */
    val showDownbeat: Boolean = true,
    /** Motyw kolorystyczny ekranu. */
    val motyw: Motyw = Motyw.MGLA,
    /** Rodzaj tyknięcia (wspólny dla wszystkich uderzeń). */
    val klik: Klik = Klik.METRONOM,
) {
    /** Metrum „3/3”: trzy uderzenia, żadne nie jest wyróżnione. */
    val bezAkcentu: Boolean get() = noteValue == Metronom.BEZ_AKCENTU

    /** Czy „raz” wyróżniać na ekranie: przełącznik „raz” włączony i metrum nie jest „3/3”. */
    val wyrozniajRaz: Boolean get() = showDownbeat && !bezAkcentu
}

/** Wspólny stan programu: ekran i usługa pierwszoplanowa korzystają z tego samego silnika. */
object Metronom {
    const val MIN_BEATS = 1
    const val MAX_BEATS = 12
    val NOTE_VALUES = listOf(2, 4, 8, 16)

    /** Mianownik metrum „3/3” (trzy uderzenia bez wyróżnienia „raz”). */
    const val BEZ_AKCENTU = 3

    val engine = MetronomeEngine()

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val p = prefs(context)
        val s = Settings(
            bpm = p.getInt("bpm", 80).coerceIn(TempoNames.MIN_BPM, TempoNames.MAX_BPM),
            beats = p.getInt("beats", 3).coerceIn(MIN_BEATS, MAX_BEATS),
            noteValue = p.getInt("noteValue", 4).takeIf { it in NOTE_VALUES || it == BEZ_AKCENTU } ?: 4,
            showDownbeat = p.getBoolean("showDownbeat", true),
            motyw = Motyw.entries.firstOrNull { it.name == p.getString("motyw", null) } ?: Motyw.MGLA,
            klik = Klik.entries.firstOrNull { it.name == p.getString("klik", null) } ?: Klik.METRONOM,
        )
        _settings.value = s
        engine.setBpm(s.bpm)
        engine.setBeatsPerBar(s.beats)
        engine.setKlik(s.klik)
    }

    fun update(change: (Settings) -> Settings) {
        val old = _settings.value
        val s = change(old).let {
            it.copy(
                bpm = it.bpm.coerceIn(TempoNames.MIN_BPM, TempoNames.MAX_BPM),
                beats = it.beats.coerceIn(MIN_BEATS, MAX_BEATS),
            )
        }
        if (s == old) return
        _settings.value = s
        engine.setBpm(s.bpm)
        engine.setBeatsPerBar(s.beats)
        engine.setKlik(s.klik)
        appContext?.let { ctx ->
            prefs(ctx).edit()
                .putInt("bpm", s.bpm)
                .putInt("beats", s.beats)
                .putInt("noteValue", s.noteValue)
                .putBoolean("showDownbeat", s.showDownbeat)
                .putString("motyw", s.motyw.name)
                .putString("klik", s.klik.name)
                .apply()
        }
    }

    internal fun setRunning(value: Boolean) {
        _running.value = value
    }

    fun start(context: Context) {
        ContextCompat.startForegroundService(
            context,
            Intent(context, MetronomService::class.java).setAction(MetronomService.ACTION_START),
        )
    }

    fun stop(context: Context) {
        context.startService(Intent(context, MetronomService::class.java).setAction(MetronomService.ACTION_STOP))
    }

    private fun prefs(context: Context) = context.getSharedPreferences("metronom", Context.MODE_PRIVATE)
}
