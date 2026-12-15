package ar.gob.santacruzdellago.vscl.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Colores de lo que se dibuja sobre el mapa. Los tiles de OSM son claros también en tema oscuro, así que
 * los pines usan siempre los colores de marca del tema claro (los del oscuro son pálidos y se pierden).
 */
object MapColors {
    val accommodation: Color = LakeBlue
    val gastronomy: Color = SierraGreen
    val pin: Color = SeverityHigh
}
