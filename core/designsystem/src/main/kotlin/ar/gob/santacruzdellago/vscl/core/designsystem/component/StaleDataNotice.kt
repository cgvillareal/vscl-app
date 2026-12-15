package ar.gob.santacruzdellago.vscl.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import ar.gob.santacruzdellago.vscl.core.designsystem.R
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme

/**
 * Aviso no bloqueante de offline-first: el refresco falló y se muestra lo guardado.
 * La pantalla sigue usable debajo.
 */
@Composable
fun StaleDataNotice(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = Dimens.MinTouchTarget)
                .padding(horizontal = Dimens.SpaceM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.core_designsystem_retry))
                }
            }
        }
    }
}

@Preview
@Composable
private fun StaleDataNoticePreview() {
    VsclTheme {
        StaleDataNotice(message = "Sin conexión. Te mostramos los últimos datos guardados.", onRetry = {})
    }
}
