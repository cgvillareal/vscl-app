package ar.gob.santacruzdellago.vscl.core.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {

    @Test
    fun `vecino usa azul lago y gestion usa pizarra`() {
        assertEquals(LakeBlue, colorSchemeFor(VsclBrand.Vecino, darkTheme = false).primary)
        assertEquals(Slate, colorSchemeFor(VsclBrand.Gestion, darkTheme = false).primary)
    }

    @Test
    fun `las dos apps comparten el verde sierras como secundario`() {
        VsclBrand.entries.forEach { brand ->
            assertEquals(SierraGreen, colorSchemeFor(brand, darkTheme = false).secondary)
            assertEquals(SierraGreenDark, colorSchemeFor(brand, darkTheme = true).secondary)
        }
    }
}
