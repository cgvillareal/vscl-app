package ar.gob.santacruzdellago.vscl.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun VsclTheme(
    brand: VsclBrand = VsclBrand.Vecino,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(brand, darkTheme),
        content = content,
    )
}

internal fun colorSchemeFor(brand: VsclBrand, darkTheme: Boolean): ColorScheme {
    val primary = when (brand) {
        VsclBrand.Vecino -> if (darkTheme) LakeBlueDark else LakeBlue
        VsclBrand.Gestion -> if (darkTheme) SlateDark else Slate
    }
    val primaryContainer = when (brand) {
        VsclBrand.Vecino -> LakeBlueContainer
        VsclBrand.Gestion -> SlateContainer
    }
    val secondary = if (darkTheme) SierraGreenDark else SierraGreen
    return if (darkTheme) {
        darkColorScheme(primary = primary, secondary = secondary, onPrimary = Color.Black)
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = SierraGreenContainer,
        )
    }
}
