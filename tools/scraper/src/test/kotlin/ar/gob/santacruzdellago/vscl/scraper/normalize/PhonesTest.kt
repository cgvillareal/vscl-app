package ar.gob.santacruzdellago.vscl.scraper.normalize

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource

class PhonesTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(
        "3541684159, +5493541684159",
        "+54 9 3541 68-4159, +5493541684159",
        "543541684159, +5493541684159",
        "03541 15 684159, +5493541684159",
        "0351 15 2411515, +5493512411515",
        "011 15 41234567, +5491141234567",
    )
    fun `whatsapp a E164 con el 9 de celular`(raw: String, expected: String) {
        assertEquals(expected, Phones.whatsapp(raw))
    }

    @ParameterizedTest
    @CsvSource("+543541574411, +543541574411", "(03541) 574411, +543541574411")
    fun `telefono de llamada a E164`(raw: String, expected: String) {
        assertEquals(expected, Phones.phone(raw))
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = ["123", "35416841590000", "abc"])
    fun `numeros invalidos devuelven null`(raw: String?) {
        assertNull(Phones.whatsapp(raw))
    }
}
