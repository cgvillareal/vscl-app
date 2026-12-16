package ar.gob.santacruzdellago.vscl.feature.digest.domain

/** Lo que el vecino escribió en el buscador, ya interpretado. */
sealed interface DigestQuery {
    data object All : DigestQuery

    /** “470” o “470-2026” (también “ord 470/2026”). */
    data class ByNumber(val number: Int, val year: Int? = null) : DigestQuery

    /** Palabras sin signos, en minúscula; cada una se busca como prefijo. */
    data class ByWords(val words: List<String>) : DigestQuery

    companion object {
        private val NUMBER = Regex("""^(?:ord(?:enanza)?\.?\s*)?(?:n[°º]?\s*)?(\d{1,4})(?:\s*[-/]\s*(\d{4}))?$""")
        private val NON_WORD = Regex("""[^\p{L}\p{N}]+""")
        private const val MIN_WORD_LENGTH = 2

        fun parse(text: String): DigestQuery {
            val clean = text.trim().lowercase()
            NUMBER.find(clean)?.let { match ->
                val (number, year) = match.destructured
                return ByNumber(number.toInt(), year.toIntOrNull())
            }
            // Palabras de una letra (“a”, “y”) no aportan y harían coincidir casi todo.
            val words = clean.split(NON_WORD).filter { it.length >= MIN_WORD_LENGTH }
            return if (words.isEmpty()) All else ByWords(words)
        }
    }
}
