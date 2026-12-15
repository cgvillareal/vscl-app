package ar.gob.santacruzdellago.vscl.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

@Composable
fun VsclTheme(
    brand: VsclBrand = VsclBrand.Vecino,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSeverityPalette provides severityPaletteFor(darkTheme)) {
        MaterialTheme(colorScheme = colorSchemeFor(brand, darkTheme), content = content)
    }
}

/** Colores de marca de cada combinación de app y tema. */
private data class BrandColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
)

private fun brandColors(brand: VsclBrand, darkTheme: Boolean) = when (brand) {
    VsclBrand.Vecino -> if (darkTheme) {
        BrandColors(LakeBlueDark, OnLakeBlueDark, LakeBlueContainerDark, OnLakeBlueContainerDark)
    } else {
        BrandColors(LakeBlue, Color.White, LakeBlueContainer, OnLakeBlueContainer)
    }

    VsclBrand.Gestion -> if (darkTheme) {
        BrandColors(SlateDark, OnSlateDark, SlateContainerDark, OnSlateContainerDark)
    } else {
        BrandColors(Slate, Color.White, SlateContainer, OnSlateContainer)
    }
}

/**
 * Esquema completo: sin roles librados a los valores por defecto de Material 3 (violetas), que en
 * oscuro aparecían en banners, chips y diálogos.
 */
internal fun colorSchemeFor(brand: VsclBrand, darkTheme: Boolean): ColorScheme {
    val b = brandColors(brand, darkTheme)
    return if (darkTheme) darkScheme(brand, b) else lightScheme(brand, b)
}

private fun darkScheme(brand: VsclBrand, b: BrandColors): ColorScheme {
    val n = NeutralDark
    return darkColorScheme(
        primary = b.primary,
        onPrimary = b.onPrimary,
        primaryContainer = b.primaryContainer,
        onPrimaryContainer = b.onPrimaryContainer,
        inversePrimary = if (brand == VsclBrand.Vecino) LakeBlue else Slate,
        secondary = SierraGreenDark,
        onSecondary = OnSierraGreenDark,
        secondaryContainer = SierraGreenContainerDark,
        onSecondaryContainer = OnSierraGreenContainerDark,
        tertiary = SierraGreenDark,
        onTertiary = OnSierraGreenDark,
        tertiaryContainer = SierraGreenContainerDark,
        onTertiaryContainer = OnSierraGreenContainerDark,
        background = n.surface,
        onBackground = n.onSurface,
        surface = n.surface,
        onSurface = n.onSurface,
        surfaceVariant = n.surfaceVariant,
        onSurfaceVariant = n.onSurfaceVariant,
        surfaceTint = b.primary,
        inverseSurface = n.inverseSurface,
        inverseOnSurface = n.inverseOnSurface,
        outline = n.outline,
        outlineVariant = n.outlineVariant,
        surfaceBright = n.containerHighest,
        surfaceDim = n.surface,
        surfaceContainerLowest = n.containerLowest,
        surfaceContainerLow = n.containerLow,
        surfaceContainer = n.container,
        surfaceContainerHigh = n.containerHigh,
        surfaceContainerHighest = n.containerHighest,
    )
}

private fun lightScheme(brand: VsclBrand, b: BrandColors): ColorScheme {
    val n = NeutralLight
    return lightColorScheme(
        primary = b.primary,
        onPrimary = b.onPrimary,
        primaryContainer = b.primaryContainer,
        onPrimaryContainer = b.onPrimaryContainer,
        inversePrimary = if (brand == VsclBrand.Vecino) LakeBlueDark else SlateDark,
        secondary = SierraGreen,
        onSecondary = Color.White,
        secondaryContainer = SierraGreenContainer,
        onSecondaryContainer = OnSierraGreenContainer,
        tertiary = SierraGreen,
        onTertiary = Color.White,
        tertiaryContainer = SierraGreenContainer,
        onTertiaryContainer = OnSierraGreenContainer,
        background = n.surface,
        onBackground = n.onSurface,
        surface = n.surface,
        onSurface = n.onSurface,
        surfaceVariant = n.surfaceVariant,
        onSurfaceVariant = n.onSurfaceVariant,
        surfaceTint = b.primary,
        inverseSurface = n.inverseSurface,
        inverseOnSurface = n.inverseOnSurface,
        outline = n.outline,
        outlineVariant = n.outlineVariant,
        surfaceBright = n.containerLowest,
        surfaceDim = n.containerHighest,
        surfaceContainerLowest = n.containerLowest,
        surfaceContainerLow = n.containerLow,
        surfaceContainer = n.container,
        surfaceContainerHigh = n.containerHigh,
        surfaceContainerHighest = n.containerHighest,
    )
}
