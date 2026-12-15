package ar.gob.santacruzdellago.vscl.scraper.normalize

/**
 * Normaliza teléfonos argentinos a E.164.
 * - WhatsApp exige el 9 de celular: `3541684159` → `+5493541684159`.
 * - Para llamar se respeta el número publicado: `+543541574411` → `+543541574411`.
 * Devuelve null si no quedan 10 dígitos nacionales (área + número).
 */
object Phones {

    private const val NATIONAL_LENGTH = 10
    private const val MOBILE_PREFIX = "15"
    private val AREA_CODE_LENGTHS = 4 downTo 2

    fun whatsapp(raw: String?): String? = national(raw)?.let { "+549$it" }

    fun phone(raw: String?): String? = national(raw)?.let { "+54$it" }

    /** Los 10 dígitos nacionales, sin 0, sin 54, sin 9 y sin el 15 de celular. */
    internal fun national(raw: String?): String? {
        var digits = raw?.filter(Char::isDigit).orEmpty()
        digits = digits.removePrefix("00").removePrefix("54")
        if (digits.length == NATIONAL_LENGTH + 1 && digits.startsWith("9")) digits = digits.drop(1)
        digits = digits.removePrefix("0")
        if (digits.length == NATIONAL_LENGTH + MOBILE_PREFIX.length) digits = withoutMobilePrefix(digits)
        return digits.takeIf { it.length == NATIONAL_LENGTH }
    }

    private fun withoutMobilePrefix(digits: String): String {
        val areaLength = AREA_CODE_LENGTHS.firstOrNull { digits.startsWith(MOBILE_PREFIX, startIndex = it) }
            ?: return digits
        return digits.removeRange(areaLength, areaLength + MOBILE_PREFIX.length)
    }
}
