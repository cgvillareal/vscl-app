package ar.gob.santacruzdellago.vscl.scraper.normalize

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class LinksTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(
        "tel:+543541574411, PHONE",
        "mailto:hola@ejemplo.com, EMAIL",
        "https://wa.me/3541610200, WHATSAPP",
        "https://api.whatsapp.com/send?phone=3541610200, WHATSAPP",
        "https://maps.app.goo.gl/x8pSHNvApwVCUW8g6, MAPS",
        "https://www.google.com/maps/place/x, MAPS",
        "https://www.instagram.com/cabanasrosasdellago/, INSTAGRAM",
        "https://m.facebook.com/100054606932560/, FACEBOOK",
        "https://pekosmultiparque.com, WEBSITE",
        "https://santacruzdellago.gob.ar/turismo, IGNORED",
        "#anchor, IGNORED",
    )
    fun `clasifica enlaces de contacto`(href: String, kind: Links.Kind) {
        assertEquals(kind, Links.kindOf(href))
    }

    @Test
    fun `extrae el numero de whatsapp o null si el enlace esta vacio`() {
        assertEquals("3541610200", Links.whatsappNumber("https://wa.me/3541610200"))
        assertEquals("3541610200", Links.whatsappNumber("https://api.whatsapp.com/send?phone=3541610200&text=hola"))
        assertNull(Links.whatsappNumber("https://wa.me/"))
    }

    @Test
    fun `canoniza redes para compararlas`() {
        assertEquals(
            Links.canonical("https://www.facebook.com/elfarodecarpier"),
            Links.canonical("http://m.facebook.com/ElFaroDeCarpier/"),
        )
    }
}
