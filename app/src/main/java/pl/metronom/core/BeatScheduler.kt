package pl.metronom.core

import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Planowanie uderzeń co do próbki.
 *
 * Wywoływane z wątku dźwięku: [render] wypełnia kolejny blok próbek i wpisuje tyknięcie dokładnie
 * w tej próbce, w której wypada uderzenie. Położenie uderzeń liczone jest od „kotwicy”
 * (`kotwica + n · odstęp`, w liczbach zmiennoprzecinkowych) i dopiero potem zaokrąglane –
 * błąd zaokrąglenia nie narasta, więc metronom nie „odpływa” nawet po godzinie.
 *
 * Zmiana tempa liczy się od ostatniego uderzenia, zmiana metrum zaczyna nowy takt od następnego uderzenia.
 * Każde uderzenie dostaje IDENTYCZNY dźwięk [click]; numer uderzenia w takcie trafia tylko do [log] (dla obrazu).
 *
 * Klasa nie jest wielowątkowa – ustawienia zmienia ten sam wątek, który woła [render]
 * (wyjątek: [log], który czyta wątek obrazu).
 */
class BeatScheduler(
    val sampleRate: Int,
    click: FloatArray,
    bpm: Double,
    beatsPerBar: Int,
    /** Klatka pierwszego uderzenia (krótka cisza na start, żeby nie uciąć pierwszego tyknięcia). */
    firstBeatFrame: Long = 0L,
) {
    var bpm: Double = bpm
        private set
    var beatsPerBar: Int = beatsPerBar
        private set

    private var interval = framesPerBeat(bpm)
    private var anchor = firstBeatFrame.toDouble()
    private var sinceAnchor = 0L

    /** Klatka (zaokrąglona) następnego uderzenia. */
    var nextBeatFrame: Long = firstBeatFrame
        private set

    /** Numer następnego uderzenia w takcie (0 = „raz”). */
    private var nextIndexInBar = 0

    /** Numer następnego uderzenia od startu. */
    private var nextNumber = 0L

    /** Klatka początku następnego bloku. */
    var writePosition = 0L
        private set

    /** Pozycja w trwającym tyknięciu (-1 = cisza). */
    private var clickPos = -1

    val log = BeatLog()

    private var click: FloatArray = click

    /** Nowy dźwięk – wchodzi od następnego uderzenia, żeby żadne tyknięcie nie zostało ucięte ani zmieszane. */
    private var pendingClick: FloatArray? = null

    fun setClick(newClick: FloatArray) {
        pendingClick = newClick
    }

    init {
        require(sampleRate > 0)
        require(beatsPerBar >= 1)
        log.planNext(nextBeatFrame)
    }

    fun framesPerBeat(bpm: Double): Double = sampleRate * 60.0 / bpm

    fun setTempo(newBpm: Double) {
        require(newBpm > 0)
        if (newBpm == bpm) return
        if (sinceAnchor > 0) {
            // nowa kotwica = ostatnie uderzenie, od niego liczymy nowy odstęp
            anchor += (sinceAnchor - 1) * interval
            sinceAnchor = 1
        }
        bpm = newBpm
        interval = framesPerBeat(newBpm)
        replanNext()
    }

    /** Nowe metrum – następne uderzenie będzie „raz”. */
    fun setBeatsPerBar(n: Int) {
        require(n >= 1)
        if (n == beatsPerBar) return
        beatsPerBar = n
        nextIndexInBar = 0
    }

    private fun replanNext() {
        val exact = anchor + sinceAnchor * interval
        val frame = exact.roundToLong()
        if (frame < writePosition) {
            // uderzenie wypadłoby w przeszłości (przyspieszenie) – gramy je od razu i stąd liczymy dalej
            anchor = writePosition.toDouble()
            sinceAnchor = 0
            nextBeatFrame = writePosition
        } else {
            nextBeatFrame = frame
        }
        log.planNext(nextBeatFrame)
    }

    /** Wypełnia `out[offset until offset+frames]` (mono) kolejnym kawałkiem strumienia. */
    fun render(out: FloatArray, offset: Int, frames: Int) {
        out.fill(0f, offset, offset + frames)
        val end = writePosition + frames
        var pos = 0
        while (pos < frames) {
            val beatAt = if (nextBeatFrame < end) (nextBeatFrame - writePosition).toInt() else frames
            if (clickPos >= 0) {
                val count = minOf(beatAt - pos, click.size - clickPos)
                if (count > 0) {
                    System.arraycopy(click, clickPos, out, offset + pos, count)
                    clickPos += count
                }
                if (clickPos >= click.size) clickPos = -1
            }
            if (beatAt >= frames) break
            // uderzenie: zawsze ten sam dźwięk, od jego pierwszej próbki
            log.add(nextBeatFrame, nextIndexInBar, beatsPerBar, nextNumber)
            pendingClick?.let {
                click = it
                pendingClick = null
            }
            clickPos = 0
            pos = beatAt
            advance()
        }
        writePosition = end
    }

    private fun advance() {
        sinceAnchor++
        nextNumber++
        nextIndexInBar = (nextIndexInBar + 1) % beatsPerBar
        nextBeatFrame = max((anchor + sinceAnchor * interval).roundToLong(), nextBeatFrame + 1)
        log.planNext(nextBeatFrame)
    }
}

/** Uderzenie, które już zostało wpisane do strumienia. */
data class Beat(
    val frame: Long,
    /** 0 = „raz”. */
    val indexInBar: Int,
    val beatsPerBar: Int,
    /** Numer od startu (0, 1, 2, …). */
    val number: Long,
)

/**
 * Ostatnie uderzenia + planowane następne – wspólne dla wątku dźwięku (zapis) i obrazu (odczyt).
 */
class BeatLog(private val capacity: Int = 32) {
    private val beats = ArrayDeque<Beat>(capacity)
    private var plannedNext = 0L

    @Synchronized
    fun add(frame: Long, indexInBar: Int, beatsPerBar: Int, number: Long) {
        if (beats.size == capacity) beats.removeFirst()
        beats.addLast(Beat(frame, indexInBar, beatsPerBar, number))
    }

    @Synchronized
    fun planNext(frame: Long) {
        plannedNext = frame
    }

    @Synchronized
    fun all(): List<Beat> = beats.toList()

    /**
     * Gdzie jest odtwarzanie w klatce [playhead]: ostatnie uderzenie, które już zabrzmiało,
     * i klatka następnego. `null` = pierwsze uderzenie jeszcze nie zabrzmiało.
     */
    @Synchronized
    fun locate(playhead: Double): BeatPosition? {
        var idx = -1
        for (i in beats.indices.reversed()) {
            if (beats[i].frame <= playhead) {
                idx = i
                break
            }
        }
        if (idx < 0) return null
        val next = if (idx + 1 < beats.size) beats[idx + 1].frame else plannedNext
        return BeatPosition(beats[idx], next)
    }
}

data class BeatPosition(val last: Beat, val nextFrame: Long)
