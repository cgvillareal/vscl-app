package ar.gob.santacruzdellago.vscl.feature.digest.domain

/**
 * El digesto publica los títulos en mayúsculas (“AUTORIZACIÓN AL D.E.M. A INSTALAR…”).
 * Se muestran en oración: primera letra en mayúscula y siglas con puntos intactas (“D.E.M.”).
 */
object TitleCase {

    private val ACRONYM = Regex("""^(\p{L}\.)+\p{L}?\.?$""")

    fun sentence(title: String): String {
        val words = title.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
        return words.mapIndexed { index, word ->
            when {
                ACRONYM.matches(word) -> word
                index == 0 -> word.lowercase().replaceFirstChar(Char::uppercaseChar)
                else -> word.lowercase()
            }
        }.joinToString(" ")
    }
}
