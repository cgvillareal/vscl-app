package ar.gob.santacruzdellago.vscl.scraper.normalize

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class TextTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(
        "CABAÑAS LO DEL CHAVO, Cabañas Lo del Chavo",
        "cabañas mirador de luz, Cabañas Mirador de Luz",
        "'  ALMA,   CAFÉ Y DELICIAS ', 'Alma, Café y Delicias'",
        "CONFITERIA PEKO'S, Confiteria Peko's",
        "XL CASA DE COMIDAS, XL Casa de Comidas",
        "DE LAS SIERRAS, De Las Sierras",
        "CABAÑAS LOS OLMOS, Cabañas Los Olmos",
        "Alquileres La Buena Onda, Alquileres La Buena Onda",
    )
    fun `title case en espanol`(raw: String, expected: String) {
        assertEquals(expected, Text.titleCase(raw))
    }

    @ParameterizedTest
    @CsvSource("FÁBRICA DE ALFAJORES, Fábrica de alfajores", "HELADERÍA, Heladería")
    fun `sentence case para rubros`(raw: String, expected: String) {
        assertEquals(expected, Text.sentenceCase(raw))
    }
}
