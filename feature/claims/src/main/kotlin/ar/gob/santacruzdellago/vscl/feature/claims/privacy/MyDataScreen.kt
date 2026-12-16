package ar.gob.santacruzdellago.vscl.feature.claims.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.R
import org.koin.compose.viewmodel.koinViewModel

/** Política publicada junto con los datos de la app (GitHub Pages). */
const val PRIVACY_POLICY_URL = "https://cgvillareal.github.io/vscl-app/privacidad.html"

data class MyDataCallbacks(
    val onAskToDelete: () -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    val onOpenPolicy: () -> Unit = {},
    val onDone: () -> Unit = {},
)

@Composable
fun MyDataRoute(onDone: () -> Unit, modifier: Modifier = Modifier, viewModel: MyDataViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val external = rememberExternalActions()
    MyDataScreen(
        state = state,
        callbacks = MyDataCallbacks(
            onAskToDelete = viewModel::askToDelete,
            onDismiss = viewModel::dismissConfirmation,
            onConfirmDelete = viewModel::delete,
            onOpenPolicy = { external.openWeb(PRIVACY_POLICY_URL) },
            onDone = onDone,
        ),
        modifier = modifier,
    )
}

@Composable
fun MyDataScreen(state: MyDataUiState, callbacks: MyDataCallbacks, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.SpaceM),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
    ) {
        if (state.deleted) {
            Deleted(callbacks.onDone)
            return@Column
        }
        Section(R.string.feature_claims_privacy_stored_title, R.string.feature_claims_privacy_stored_body)
        Section(R.string.feature_claims_privacy_delete_title, R.string.feature_claims_privacy_delete_body)
        OutlinedButton(onClick = callbacks.onOpenPolicy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.feature_claims_privacy_policy))
        }
        state.error?.let { error ->
            Text(
                text = error.asString(),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Button(
            onClick = callbacks.onAskToDelete,
            enabled = !state.isDeleting,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isDeleting) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(end = Dimens.SpaceS),
                    strokeWidth = Dimens.SpaceXs,
                )
            }
            Text(stringResource(R.string.feature_claims_privacy_delete))
        }
    }
    if (state.confirming) {
        AlertDialog(
            onDismissRequest = callbacks.onDismiss,
            title = { Text(stringResource(R.string.feature_claims_privacy_confirm_title)) },
            text = { Text(stringResource(R.string.feature_claims_privacy_confirm_body)) },
            confirmButton = {
                TextButton(onClick = callbacks.onConfirmDelete) {
                    Text(
                        stringResource(R.string.feature_claims_privacy_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = callbacks.onDismiss) { Text(stringResource(R.string.feature_claims_cancel)) }
            },
        )
    }
}

@Composable
private fun Section(title: Int, body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(body), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Deleted(onDone: () -> Unit) {
    Text(
        stringResource(R.string.feature_claims_privacy_deleted),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.feature_claims_privacy_done))
    }
}

@Preview(showBackground = true)
@Composable
private fun MyDataPreview() {
    VsclTheme { MyDataScreen(MyDataUiState(), MyDataCallbacks()) }
}

@Preview(showBackground = true)
@Composable
private fun MyDataDeletedPreview() {
    VsclTheme { MyDataScreen(MyDataUiState(deleted = true), MyDataCallbacks()) }
}
