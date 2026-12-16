package ar.gob.santacruzdellago.vscl.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// Contrastes verificados en ThemeTest: texto ≥ 4,5:1 (AA) y elementos gráficos ≥ 3:1, en claro y oscuro.

// App del vecino: azul lago (primario) y verde sierras (secundario).
internal val LakeBlue = Color(0xFF1F6F9F)
internal val LakeBlueContainer = Color(0xFFCDE6F7)
internal val OnLakeBlueContainer = Color(0xFF001E30)
internal val LakeBlueDark = Color(0xFF8CCBF2)
internal val OnLakeBlueDark = Color(0xFF00344F)
internal val LakeBlueContainerDark = Color(0xFF004C6F)
internal val OnLakeBlueContainerDark = Color(0xFFCDE6F7)

internal val SierraGreen = Color(0xFF4E7A3A)
internal val SierraGreenContainer = Color(0xFFD5EBC6)
internal val OnSierraGreenContainer = Color(0xFF0F2005)
internal val SierraGreenDark = Color(0xFFB1D49B)
internal val OnSierraGreenDark = Color(0xFF1F3611)
internal val SierraGreenContainerDark = Color(0xFF365223)
internal val OnSierraGreenContainerDark = Color(0xFFD5EBC6)

// VSCL Gestión: pizarra.
internal val Slate = Color(0xFF24394A)
internal val SlateContainer = Color(0xFFD3E1EC)
internal val OnSlateContainer = Color(0xFF0C1D2A)
internal val SlateDark = Color(0xFFA9C3D8)
internal val OnSlateDark = Color(0xFF112634)
internal val SlateContainerDark = Color(0xFF2D4658)
internal val OnSlateContainerDark = Color(0xFFD3E1EC)

// Neutros levemente azulados (sin el violeta por defecto de Material 3).
internal object NeutralLight {
    val surface = Color(0xFFF8F9FC)
    val onSurface = Color(0xFF191C1F)
    val surfaceVariant = Color(0xFFDDE3EA)
    val onSurfaceVariant = Color(0xFF41484D)
    val outline = Color(0xFF71787E)
    val outlineVariant = Color(0xFFC1C7CE)
    val containerLowest = Color(0xFFFFFFFF)
    val containerLow = Color(0xFFF2F3F6)
    val container = Color(0xFFECEEF1)
    val containerHigh = Color(0xFFE6E8EB)
    val containerHighest = Color(0xFFE1E2E5)
    val inverseSurface = Color(0xFF2E3134)
    val inverseOnSurface = Color(0xFFEFF0F4)
}

internal object NeutralDark {
    val surface = Color(0xFF111417)
    val onSurface = Color(0xFFE1E2E6)
    val surfaceVariant = Color(0xFF41484D)
    val onSurfaceVariant = Color(0xFFC1C7CE)
    val outline = Color(0xFF8B9198)
    val outlineVariant = Color(0xFF41484D)
    val containerLowest = Color(0xFF0C0F11)
    val containerLow = Color(0xFF191C1F)
    val container = Color(0xFF1D2023)
    val containerHigh = Color(0xFF272A2D)
    val containerHighest = Color(0xFF323538)
    val inverseSurface = Color(0xFFE1E2E6)
    val inverseOnSurface = Color(0xFF2E3134)
}

// Severidad: siempre acompañada de texto. Acento (punto, semáforo) y chip con texto.
internal val SeverityLow = Color(0xFF3F7A2E)
internal val SeverityLowContainer = Color(0xFFDDEFD3)
internal val SeverityMedium = Color(0xFF9A6500)
internal val SeverityMediumContainer = Color(0xFFFFE9B8)
internal val SeverityHigh = Color(0xFFBA1A1A)
internal val SeverityHighContainer = Color(0xFFFFDAD6)
internal val SeverityOnContainer = Color(0xFF1B1B1F)

// En oscuro: acentos más claros (el rojo de claro queda por debajo de 3:1) y chips oscuros con texto claro.
internal val SeverityLowDark = Color(0xFF8FD17A)
internal val SeverityLowContainerDark = Color(0xFF23421A)
internal val OnSeverityLowContainerDark = Color(0xFFDDEFD3)
internal val SeverityMediumDark = Color(0xFFF0B44C)
internal val SeverityMediumContainerDark = Color(0xFF4D3500)
internal val OnSeverityMediumContainerDark = Color(0xFFFFE9B8)
internal val SeverityHighDark = Color(0xFFFF8A80)
internal val SeverityHighContainerDark = Color(0xFF690005)
internal val OnSeverityHighContainerDark = Color(0xFFFFDAD6)
