package ar.gob.santacruzdellago.vscl.scraper.normalize

import java.util.Locale

/** Limpieza de textos del sitio: espacios, mayúsculas inconsistentes (“PARRILA DANIEL”, “el bosque”). */
object Text {

    private val SPANISH = Locale.forLanguageTag("es-AR")

    // Solo preposiciones y conjunciones: los artículos suelen ser parte del nombre (“Los Olmos”, “Las Majas”).
    private val CONNECTORS = setOf("de", "del", "y", "e", "en", "a", "al")
    private val WHITESPACE = Regex("""\s+""")
    private val ACRONYM_LENGTH = 2..3
    private val VOWELS = Regex("[AEIOUÁÉÍÓÚaeiouáéíóú]")

    fun collapse(text: String): String = text.replace('\u00A0', ' ').replace(WHITESPACE, " ").trim()

    /** “CABAÑAS LOS OLMOS” → “Cabañas Los Olmos”. Siglas sin vocales (XL) quedan igual. */
    fun titleCase(text: String): String = collapse(text)
        .split(' ')
        .mapIndexed { index, word ->
            val lower = word.lowercase(SPANISH)
            when {
                word.isAcronym() -> word
                index > 0 && lower in CONNECTORS -> lower
                else -> lower.replaceFirstChar { it.titlecase(SPANISH) }
            }
        }
        .joinToString(" ")

    /** “FÁBRICA DE ALFAJORES” → “Fábrica de alfajores”. */
    fun sentenceCase(text: String): String =
        collapse(text).lowercase(SPANISH).replaceFirstChar { it.titlecase(SPANISH) }

    private fun String.isAcronym(): Boolean = length in ACRONYM_LENGTH && all { it.isUpperCase() } && !contains(VOWELS)
}
