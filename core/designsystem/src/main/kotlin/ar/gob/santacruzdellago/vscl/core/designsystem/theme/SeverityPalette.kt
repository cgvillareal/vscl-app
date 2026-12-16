package ar.gob.santacruzdellago.vscl.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colores de un nivel de severidad: acento (punto, semáforo) y chip (fondo y texto). */
data class SeverityColors(val accent: Color, val container: Color, val onContainer: Color)

/** Paleta de severidad del tema en curso: en oscuro los acentos son más claros y los chips, oscuros. */
data class SeverityPalette(val low: SeverityColors, val medium: SeverityColors, val high: SeverityColors)

internal fun severityPaletteFor(darkTheme: Boolean): SeverityPalette = if (darkTheme) {
    SeverityPalette(
        low = SeverityColors(SeverityLowDark, SeverityLowContainerDark, OnSeverityLowContainerDark),
        medium = SeverityColors(SeverityMediumDark, SeverityMediumContainerDark, OnSeverityMediumContainerDark),
        high = SeverityColors(SeverityHighDark, SeverityHighContainerDark, OnSeverityHighContainerDark),
    )
} else {
    SeverityPalette(
        low = SeverityColors(SeverityLow, SeverityLowContainer, SeverityOnContainer),
        medium = SeverityColors(SeverityMedium, SeverityMediumContainer, SeverityOnContainer),
        high = SeverityColors(SeverityHigh, SeverityHighContainer, SeverityOnContainer),
    )
}

val LocalSeverityPalette = staticCompositionLocalOf { severityPaletteFor(darkTheme = false) }
