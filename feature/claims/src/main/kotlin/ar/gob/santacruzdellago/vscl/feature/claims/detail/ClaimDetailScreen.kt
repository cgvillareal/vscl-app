package ar.gob.santacruzdellago.vscl.feature.claims.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.SubmitRejection
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.claims.domain.severityAdjusted
import ar.gob.santacruzdellago.vscl.core.claims.domain.severityReason
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityBadge
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityLevel
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.component.accent
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.R
import ar.gob.santacruzdellago.vscl.feature.claims.labelRes
import ar.gob.santacruzdellago.vscl.feature.claims.messageRes
import ar.gob.santacruzdellago.vscl.feature.claims.toLevel
import ar.gob.santacruzdellago.vscl.feature.claims.toLocalText
import java.time.Instant
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

data class ClaimDetailCallbacks(
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onDiscard: () -> Unit = {},
    val resolved: ResolvedCallbacks = ResolvedCallbacks(),
)

@Composable
fun ClaimDetailRoute(
    claimId: String,
    onClosed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClaimDetailViewModel = koinViewModel { parametersOf(claimId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onClosed.collect { onClosed() } }
    ClaimDetailScreen(
        state,
        ClaimDetailCallbacks(
            onRefresh = viewModel::refresh,
            onRetry = viewModel::onRetry,
            onDiscard = viewModel::onDiscard,
            resolved = ResolvedCallbacks(
                onStars = viewModel::onStars,
                onComment = viewModel::onRatingComment,
                onSendRating = viewModel::onSendRating,
                onReopen = viewModel::onReopen,
            ),
        ),
        modifier,
    )
}

/**
 * Boceto 8: estado, severidad con su motivo, plazo con semáforo y texto, e historial. Si está resuelto,
 * suma el boceto 10: antes y después, calificación y reapertura.
 */
@Composable
fun ClaimDetailScreen(state: ClaimDetailUiState, callbacks: ClaimDetailCallbacks, modifier: Modifier = Modifier) {
    val claim = state.claim
    Column(modifier.fillMaxSize()) {
        state.error?.takeIf {
            claim?.syncState == SyncState.SENT
        }?.let { StaleDataNotice(it.asString(), callbacks.onRefresh) }
        when {
            claim != null -> ClaimDetail(claim, state.deadline, state.resolved, callbacks)
            state.isLoading -> LoadingState()
            else -> EmptyState(title = stringResource(R.string.feature_claims_not_found))
        }
    }
}

@Composable
private fun ClaimDetail(
    claim: Claim,
    deadline: DeadlineLight?,
    resolved: ResolvedUiState?,
    callbacks: ClaimDetailCallbacks,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.SpaceM),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
    ) {
        Text(
            claim.typeName,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics {
                heading()
            },
        )
        when (claim.syncState) {
            SyncState.PENDING -> Banner(stringResource(R.string.feature_claims_pending))
            SyncState.FAILED -> FailedBanner(claim.rejection, callbacks)
            SyncState.SENT -> SentSummary(claim, deadline)
        }
        SeverityBadge(claim.severity.toLevel())
        SeverityExplanation(claim)
        Text(claim.description, style = MaterialTheme.typography.bodyLarge)
        claim.address?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Text(
            text = claim.createdAt.toLocalText(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        resolved?.let { ResolvedSection(it, callbacks.resolved) }
        if (claim.timeline.isNotEmpty()) Timeline(claim.timeline)
    }
}

@Composable
private fun SentSummary(claim: Claim, deadline: DeadlineLight?) {
    Text(
        text = "${claim.code.orEmpty()} · ${stringResource(claim.status.labelRes())}",
        style = MaterialTheme.typography.titleMedium,
    )
    if (!claim.isMine) {
        Text(
            stringResource(R.string.feature_claims_following_badge),
            style = MaterialTheme.typography.labelLarge,
        )
    }
    claim.areaName?.let {
        Text(stringResource(R.string.feature_claims_area, it), style = MaterialTheme.typography.bodyMedium)
    }
    val due = claim.dueAt
    if (due != null && deadline != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(Dimens.SpaceS)
                    .background(deadline.color(), CircleShape),
            )
            Text(
                text = "${stringResource(
                    deadline.labelRes(),
                )} · ${stringResource(R.string.feature_claims_due, due.toLocalText())}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = Dimens.SpaceS),
            )
        }
    }
}

@Composable
private fun SeverityExplanation(claim: Claim) {
    if (!claim.severityAdjusted) return
    val reported = stringResource(severityName(claim.reportedSeverity))
    Text(
        stringResource(R.string.feature_claims_severity_reported, reported),
        style = MaterialTheme.typography.bodySmall,
    )
    claim.severityReason()?.let {
        Text(
            stringResource(R.string.feature_claims_severity_adjusted_reason, it),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun FailedBanner(rejection: SubmitRejection?, callbacks: ClaimDetailCallbacks) {
    Banner(stringResource(R.string.feature_claims_failed, stringResource(rejection.messageRes())), error = true)
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        Button(onClick = callbacks.onRetry) { Text(stringResource(R.string.feature_claims_retry)) }
        OutlinedButton(onClick = callbacks.onDiscard) { Text(stringResource(R.string.feature_claims_discard)) }
    }
}

@Composable
private fun Banner(text: String, error: Boolean = false) {
    Surface(
        color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (error) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(Dimens.SpaceM),
        )
    }
}

@Composable
private fun Timeline(events: List<ClaimEvent>) {
    HorizontalDivider(Modifier.padding(vertical = Dimens.SpaceS))
    Text(
        text = stringResource(R.string.feature_claims_history),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    events.asReversed().forEach { event ->
        Column(Modifier.padding(vertical = Dimens.SpaceXs)) {
            Text(eventTitle(event), style = MaterialTheme.typography.bodyLarge)
            event.publicNote?.let { Text("“$it”", style = MaterialTheme.typography.bodyMedium) }
            Text(
                text = event.createdAt.toLocalText(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun eventTitle(event: ClaimEvent): String = when (event.kind) {
    ClaimEvent.Kind.STATUS -> {
        val status = event.toStatus?.let { stringResource(it.labelRes()) }.orEmpty()
        event.areaName?.let { stringResource(R.string.feature_claims_event_status_area, status, it) } ?: status
    }

    ClaimEvent.Kind.SEVERITY -> stringResource(
        R.string.feature_claims_event_severity,
        event.fromSeverity?.let { stringResource(severityName(it)) }.orEmpty(),
        event.toSeverity?.let { stringResource(severityName(it)) }.orEmpty(),
    )

    ClaimEvent.Kind.MITIGATED -> stringResource(R.string.feature_claims_event_mitigated)

    ClaimEvent.Kind.NOTE -> stringResource(R.string.feature_claims_event_note)
}

internal fun severityName(severity: ClaimSeverity): Int = when (severity) {
    ClaimSeverity.BAJA -> ar.gob.santacruzdellago.vscl.core.designsystem.R.string.core_designsystem_severity_low
    ClaimSeverity.MEDIA -> ar.gob.santacruzdellago.vscl.core.designsystem.R.string.core_designsystem_severity_medium
    ClaimSeverity.ALTA -> ar.gob.santacruzdellago.vscl.core.designsystem.R.string.core_designsystem_severity_high
}

/** El color acompaña al texto (“En plazo”, “Por vencer”, “Vencido”), nunca lo reemplaza. */
@Composable
internal fun DeadlineLight.color(): Color = when (this) {
    DeadlineLight.GREEN -> SeverityLevel.Baja.accent
    DeadlineLight.YELLOW -> SeverityLevel.Media.accent
    DeadlineLight.RED -> SeverityLevel.Alta.accent
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun ResolvedClaimPreview() {
    val created = Instant.parse("2026-11-01T12:00:00Z")
    VsclTheme {
        ClaimDetailScreen(
            state = ClaimDetailUiState(
                isLoading = false,
                claim = Claim(
                    id = "1",
                    code = "R-2026-000123",
                    typeName = "Socavón",
                    status = ClaimStatus.RESUELTO,
                    severity = ClaimSeverity.ALTA,
                    reportedSeverity = ClaimSeverity.ALTA,
                    description = "Socavón que corta la calle",
                    areaName = "Obras Públicas",
                    createdAt = created,
                    resolvedAt = created.plusSeconds(172_800),
                ),
                resolved = ResolvedUiState(
                    canRate = true,
                    rating = RatingForm(stars = 4, comment = "Rápido y prolijo"),
                    reopenDaysLeft = 6,
                ),
            ),
            callbacks = ClaimDetailCallbacks(),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ClaimDetailPreview() {
    val created = Instant.parse("2026-12-15T12:00:00Z")
    VsclTheme {
        ClaimDetailScreen(
            state = ClaimDetailUiState(
                isLoading = false,
                deadline = DeadlineLight.GREEN,
                claim = Claim(
                    id = "1",
                    code = "R-2026-000123",
                    typeName = "Bache",
                    status = ClaimStatus.EN_CURSO,
                    severity = ClaimSeverity.MEDIA,
                    reportedSeverity = ClaimSeverity.ALTA,
                    description = "Pozo que obliga a esquivarlo",
                    areaName = "Obras Públicas",
                    createdAt = created,
                    dueAt = created.plusSeconds(864_000),
                    timeline = listOf(
                        ClaimEvent(
                            ClaimEvent.Kind.STATUS,
                            ClaimStatus.ASIGNADO,
                            areaName = "Obras Públicas",
                            createdAt = created,
                        ),
                        ClaimEvent(
                            ClaimEvent.Kind.SEVERITY,
                            fromSeverity = ClaimSeverity.ALTA,
                            toSeverity = ClaimSeverity.MEDIA,
                            publicNote = "El bache no impide circular",
                            createdAt = created,
                        ),
                    ),
                ),
            ),
            callbacks = ClaimDetailCallbacks(),
        )
    }
}
