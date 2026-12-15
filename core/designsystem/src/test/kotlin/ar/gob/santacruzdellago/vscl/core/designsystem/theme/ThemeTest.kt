package ar.gob.santacruzdellago.vscl.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun `texto con contraste AA en todos los roles, claro y oscuro`() {
        schemes().forEach { (name, s) ->
            val pairs = mapOf(
                "onPrimary/primary" to (s.onPrimary to s.primary),
                "onPrimaryContainer/primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
                "onSecondary/secondary" to (s.onSecondary to s.secondary),
                "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
                "onTertiaryContainer/tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
                "onErrorContainer/errorContainer" to (s.onErrorContainer to s.errorContainer),
                "onSurface/surface" to (s.onSurface to s.surface),
                "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
                "onSurfaceVariant/surfaceContainerHighest" to (s.onSurfaceVariant to s.surfaceContainerHighest),
                "primary/surface (botones de texto)" to (s.primary to s.surface),
                "error/surface" to (s.error to s.surface),
                "inverseOnSurface/inverseSurface (snackbar)" to (s.inverseOnSurface to s.inverseSurface),
            )
            pairs.forEach { (role, colors) -> assertContrast("$name $role", colors.first, colors.second, TEXT) }
            assertContrast("$name outline/surface", s.outline, s.surface, GRAPHIC)
        }
    }

    @Test
    fun `severidad legible en claro y oscuro`() {
        listOf(false, true).forEach { dark ->
            val surface = colorSchemeFor(VsclBrand.Vecino, dark).surface
            val palette = severityPaletteFor(dark)
            listOf("baja" to palette.low, "media" to palette.medium, "alta" to palette.high).forEach { (name, c) ->
                val label = "${if (dark) "oscuro" else "claro"} $name"
                assertContrast("$label: texto del chip", c.onContainer, c.container, TEXT)
                assertContrast("$label: acento sobre la superficie", c.accent, surface, GRAPHIC)
            }
        }
    }

    @Test
    fun `ningun rol queda con el violeta por defecto de Material 3`() {
        val baselinePurples = setOf(Color(0xFF6650A4), Color(0xFFD0BCFF), Color(0xFFEADDFF), Color(0xFF4F378B))
        schemes().forEach { (name, s) ->
            listOf(s.primary, s.primaryContainer, s.secondaryContainer, s.tertiary, s.surfaceTint).forEach {
                assertTrue("$name usa $it", it !in baselinePurples)
            }
        }
    }

    private fun schemes(): List<Pair<String, ColorScheme>> = VsclBrand.entries.flatMap { brand ->
        listOf(false, true).map { dark -> "$brand ${if (dark) "oscuro" else "claro"}" to colorSchemeFor(brand, dark) }
    }

    private fun assertContrast(label: String, foreground: Color, background: Color, minimum: Double) {
        val ratio = contrast(foreground, background)
        assertTrue("$label: %.2f < %.1f".format(ratio, minimum), ratio >= minimum)
    }

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + LUMINANCE_OFFSET) / (dark + LUMINANCE_OFFSET)
    }

    private companion object {
        const val TEXT = 4.5
        const val GRAPHIC = 3.0
        const val LUMINANCE_OFFSET = 0.05
    }
}
