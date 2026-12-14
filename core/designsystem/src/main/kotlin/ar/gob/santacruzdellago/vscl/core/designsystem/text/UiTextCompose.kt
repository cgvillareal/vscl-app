package ar.gob.santacruzdellago.vscl.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import ar.gob.santacruzdellago.vscl.core.common.text.UiText

/** Resuelve un [UiText] dentro de Compose; se recalcula si cambia la configuración. */
@Composable
@ReadOnlyComposable
fun UiText.asString(): String = asString(LocalResources.current)
