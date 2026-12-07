package pl.metronom.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import android.os.SystemClock
import android.util.Log
import pl.metronom.core.BeatLog
import pl.metronom.core.BeatScheduler
import pl.metronom.core.ClickSound
import pl.metronom.core.Klik

/**
 * Strumień dźwięku metronomu: własny wątek wypełnia `AudioTrack` (tryb strumieniowy, float, mono)
 * blokami z [BeatScheduler] – tyknięcia trafiają w konkretne próbki, więc rytm nie zależy
 * od opóźnień wątków ani od tego, czy ekran jest włączony.
 *
 * Obraz (wahadło) pyta [playhead] – którą klatkę strumienia słychać teraz w głośniku
 * (`AudioTrack.getTimestamp`, czyli z uwzględnieniem opóźnienia wyjścia).
 */
class MetronomeEngine {
    @Volatile private var wantedBpm = 80.0
    @Volatile private var wantedBeats = 3
    @Volatile private var wantedKlik = Klik.METRONOM

    @Volatile private var running = false
    private var thread: Thread? = null

    @Volatile var sampleRate = 48000
        private set

    /** Dziennik uderzeń bieżącego odtwarzania (null, gdy nie gra). */
    @Volatile var log: BeatLog? = null
        private set

    // ostatni znacznik czasu odtwarzania: klatka ↔ czas (System.nanoTime)
    @Volatile private var stampFrame = 0L
    @Volatile private var stampNanos = 0L
    @Volatile private var stampValid = false

    fun setBpm(bpm: Int) {
        wantedBpm = bpm.toDouble()
    }

    fun setBeatsPerBar(n: Int) {
        wantedBeats = n
    }

    fun setKlik(k: Klik) {
        wantedKlik = k
    }

    val isRunning: Boolean get() = running

    @Synchronized
    fun start() {
        if (running) return
        running = true
        stampValid = false
        val t = Thread({ loop() }, "metronom-dzwiek")
        thread = t
        t.start()
    }

    @Synchronized
    fun stop() {
        if (!running) return
        running = false
        thread?.join(500)
        thread = null
        log = null
    }

    /** Jedno tyknięcie na próbę (przy wyborze dźwięku, gdy metronom stoi). */
    fun preview(k: Klik) {
        if (running) return // gra: nowy dźwięk i tak wejdzie od następnego uderzenia
        Thread({
            try {
                val sr = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC).takeIf { it > 0 } ?: 48000
                // krótka cisza z przodu, żeby wejście ścieżki nie ucięło początku tyknięcia
                val lead = sr / 50
                val click = ClickSound.generate(sr, k)
                val data = FloatArray(lead + click.size)
                System.arraycopy(click, 0, data, lead, click.size)
                val t = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sr)
                            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(data.size * 4)
                    .build()
                t.write(data, 0, data.size, AudioTrack.WRITE_BLOCKING)
                t.play()
                Thread.sleep(300)
                t.release()
            } catch (e: Exception) {
                Log.w(TAG, "Próbka dźwięku", e)
            }
        }, "metronom-proba").start()
    }

    /** Klatka strumienia słyszana w chwili [nowNanos] (System.nanoTime) albo null przed startem dźwięku. */
    fun playhead(nowNanos: Long): Double? {
        if (!running || !stampValid) return null
        return stampFrame + (nowNanos - stampNanos) * sampleRate / 1e9
    }

    private fun loop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val sr = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC).takeIf { it > 0 } ?: 48000
        sampleRate = sr
        val chunk = sr / 100 // 10 ms
        val minBytes = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        // ok. 80 ms bufora: bezpiecznie przy wygaszonym ekranie; rytm i tak jest liczony co do próbki
        val bytes = maxOf(minBytes * 2, chunk * 8 * 4)
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sr)
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(bytes)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Nie udało się otworzyć wyjścia dźwięku", e)
            running = false
            return
        }

        var klik = wantedKlik
        val scheduler = BeatScheduler(
            sampleRate = sr,
            click = ClickSound.generate(sr, klik),
            bpm = wantedBpm,
            beatsPerBar = wantedBeats,
            firstBeatFrame = (sr * 0.06).toLong(),
        )
        log = scheduler.log
        val buf = FloatArray(chunk)
        val ts = AudioTimestamp()
        var started = false
        var lastStamp = 0L
        try {
            while (running) {
                scheduler.setTempo(wantedBpm)
                scheduler.setBeatsPerBar(wantedBeats)
                if (wantedKlik != klik) {
                    klik = wantedKlik
                    scheduler.setClick(ClickSound.generate(sr, klik))
                }
                scheduler.render(buf, 0, chunk)
                var done = 0
                while (done < chunk && running) {
                    val r = track.write(buf, done, chunk - done, AudioTrack.WRITE_BLOCKING)
                    if (r < 0) {
                        Log.e(TAG, "AudioTrack.write: $r")
                        running = false
                        break
                    }
                    done += r
                }
                if (!started && scheduler.writePosition >= chunk * 3) {
                    track.play()
                    started = true
                }
                if (started) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastStamp >= 100 || !stampValid) {
                        lastStamp = now
                        if (track.getTimestamp(ts) && ts.framePosition > 0) {
                            stampFrame = ts.framePosition
                            stampNanos = ts.nanoTime
                            stampValid = true
                        }
                    }
                }
            }
        } finally {
            stampValid = false
            try {
                track.pause()
                track.flush()
            } catch (_: IllegalStateException) {
            }
            track.release()
        }
    }

    private companion object {
        const val TAG = "Metronom"
    }
}
