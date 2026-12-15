package ar.gob.santacruzdellago.vscl.feature.claims.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityBadge
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.R
import ar.gob.santacruzdellago.vscl.feature.claims.labelRes
import ar.gob.santacruzdellago.vscl.feature.claims.toLevel
import ar.gob.santacruzdellago.vscl.feature.claims.toLocalText
import java.time.Instant
import org.koin.compose.viewmodel.koinViewModel

data class ClaimsCallbacks(
    val onNewClaim: () -> Unit = {},
    val onOpenClaim: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
)

@Composable
fun ClaimsRoute(
    onNewClaim: () -> Unit,
    onOpenClaim: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClaimsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ClaimsScreen(state, ClaimsCallbacks(onNewClaim, onOpenClaim, viewModel::refresh), modifier)
}

@Composable
fun ClaimsScreen(state: ClaimsUiState, callbacks: ClaimsCallbacks, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            state.error?.let { StaleDataNotice(it.asString(), callbacks.onRetry) }
            when {
                state.isLoading -> LoadingState()

                state.mine.isEmpty() && state.following.isEmpty() -> EmptyState(
                    title = stringResource(R.string.feature_claims_empty),
                    body = stringResource(R.string.feature_claims_empty_hint),
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(
                        start = Dimens.SpaceM,
                        end = Dimens.SpaceM,
                        top = Dimens.SpaceM,
                        bottom = FAB_SPACE,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                ) {
                    section(R.string.feature_claims_mine, state.mine, callbacks.onOpenClaim)
                    section(R.string.feature_claims_following, state.following, callbacks.onOpenClaim)
                }
            }
        }
        val newClaim = stringResource(R.string.feature_claims_new)
        ExtendedFloatingActionButton(
            onClick = callbacks.onNewClaim,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(newClaim) },
            // El texto del botón extendido no llega a la semántica fusionada: TalkBack decía solo “Botón”.
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Dimens.SpaceM)
                .semantics { contentDescription = newClaim },
        )
    }
}

private fun LazyListScope.section(title: Int, claims: List<Claim>, onOpen: (String) -> Unit) {
    if (claims.isEmpty()) return
    item(key = "titulo-$title") {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }.padding(vertical = Dimens.SpaceXs),
        )
    }
    items(claims, key = { it.id }) { claim -> ClaimCard(claim, onClick = { onOpen(claim.id) }) }
}

@Composable
private fun ClaimCard(claim: Claim, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(claim.typeName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                SeverityBadge(claim.severity.toLevel())
            }
            Text(
                text = when (claim.syncState) {
                    SyncState.PENDING -> stringResource(R.string.feature_claims_pending_short)
                    SyncState.FAILED -> stringResource(R.string.feature_claims_failed_short)
                    SyncState.SENT -> "${claim.code.orEmpty()} · ${stringResource(claim.status.labelRes())}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (claim.syncState ==
                    SyncState.FAILED
                ) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = claim.createdAt.toLocalText(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val FAB_SPACE = Dimens.SpaceL * 4

@Preview(showBackground = true)
@Composable
private fun ClaimsScreenPreview() {
    val now = Instant.parse("2026-12-15T12:00:00Z")
    VsclTheme {
        ClaimsScreen(
            state = ClaimsUiState(
                isLoading = false,
                mine = listOf(
                    Claim(
                        "1",
                        "R-2026-000123",
                        "Bache",
                        ClaimStatus.EN_CURSO,
                        ClaimSeverity.ALTA,
                        ClaimSeverity.ALTA,
                        "Pozo",
                        createdAt = now,
                    ),
                    Claim(
                        "2",
                        null,
                        "Luminaria",
                        ClaimStatus.RECIBIDO,
                        ClaimSeverity.MEDIA,
                        ClaimSeverity.MEDIA,
                        "Apagada",
                        createdAt = now,
                        syncState = SyncState.PENDING,
                    ),
                ),
            ),
            callbacks = ClaimsCallbacks(),
        )
    }
}
