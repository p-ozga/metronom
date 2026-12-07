package pl.metronom.core

/**
 * Tradycyjne włoskie określenia tempa z umownymi zakresami BPM.
 *
 * Źródła podają zakresy, które na siebie zachodzą – tu każde tempo ma dokładnie jedną nazwę
 * (zakresy przylegają do siebie bez dziur i bez nakładania), żeby nazwa nie „migała” przy suwaku.
 */
data class TempoName(
    val name: String,
    /** Krótki opis po polsku. */
    val opis: String,
    /** Najmniejsze BPM tej nazwy (włącznie). */
    val odBpm: Int,
    /** Największe BPM tej nazwy (włącznie). */
    val doBpm: Int,
)

object TempoNames {
    const val MIN_BPM = 20
    const val MAX_BPM = 300

    val all: List<TempoName> = listOf(
        TempoName("Larghissimo", "najwolniej, jak się da", MIN_BPM, 24),
        TempoName("Grave", "poważnie, bardzo wolno", 25, 39),
        TempoName("Largo", "szeroko, wolno", 40, 59),
        TempoName("Larghetto", "dość szeroko", 60, 65),
        TempoName("Adagio", "spokojnie, swobodnie", 66, 75),
        TempoName("Andante", "w tempie spokojnego kroku", 76, 107),
        TempoName("Moderato", "umiarkowanie", 108, 119),
        TempoName("Allegro", "szybko, wesoło", 120, 155),
        TempoName("Vivace", "żywo", 156, 175),
        TempoName("Presto", "bardzo szybko", 176, 199),
        TempoName("Prestissimo", "najszybciej", 200, MAX_BPM),
    )

    /** Nazwa tempa dla danego BPM (wartości spoza zakresu są przycinane do 20–300). */
    fun forBpm(bpm: Int): TempoName {
        val b = bpm.coerceIn(MIN_BPM, MAX_BPM)
        return all.first { b in it.odBpm..it.doBpm }
    }
}
