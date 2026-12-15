package ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxSummary
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffProfile
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffRole
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityBadge
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import ar.gob.santacruzdellago.vscl.feature.claims.admin.labelRes
import ar.gob.santacruzdellago.vscl.feature.claims.admin.toLevel
import java.time.Instant
import org.koin.compose.viewmodel.koinViewModel

data class InboxCallbacks(
    val onOpenClaim: (String) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onToggleSeverity: (ClaimSeverity) -> Unit = {},
    val onToggleOverdue: () -> Unit = {},
    val onToggleUnassigned: () -> Unit = {},
    val onToggleUnconfirmed: () -> Unit = {},
    val onToggleClosed: () -> Unit = {},
    val onClearFilters: () -> Unit = {},
)

@Composable
fun InboxRoute(
    onOpenClaim: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InboxViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    InboxScreen(
        state,
        InboxCallbacks(
            onOpenClaim = onOpenClaim,
            onRefresh = viewModel::refresh,
            onSignOut = viewModel::signOut,
            onToggleSeverity = viewModel::toggleSeverity,
            onToggleOverdue = viewModel::toggleOverdue,
            onToggleUnassigned = viewModel::toggleUnassigned,
            onToggleUnconfirmed = viewModel::toggleUnconfirmed,
            onToggleClosed = viewModel::toggleClosed,
            onClearFilters = viewModel::clearFilters,
        ),
        modifier,
    )
}

@Composable
fun InboxScreen(state: InboxUiState, callbacks: InboxCallbacks, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        InboxHeader(state.profile, state.summary, callbacks)
        Filters(state, callbacks)
        state.error?.let { StaleDataNotice(it.asString(), callbacks.onRefresh) }
        when {
            state.isLoading -> LoadingState()

            state.items.isEmpty() && state.filter.isActive -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyState(
                    title = stringResource(R.string.feature_claims_admin_inbox_empty_filtered),
                    Modifier.weight(1f),
                )
            }

            state.items.isEmpty() -> EmptyState(
                title = stringResource(R.string.feature_claims_admin_inbox_empty),
                body = stringResource(R.string.feature_claims_admin_inbox_empty_hint),
            )

            else -> LazyColumn(
                contentPadding = PaddingValues(Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            ) {
                items(state.items, key = { it.claim.id }) { item -> InboxCard(item, callbacks.onOpenClaim) }
            }
        }
    }
}

@Composable
private fun InboxHeader(profile: StaffProfile?, summary: InboxSummary, callbacks: InboxCallbacks) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = Dimens.SpaceM, top = Dimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                profile?.areaName ?: stringResource(R.string.feature_claims_admin_all_areas),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            profile?.let {
                Text(
                    stringResource(R.string.feature_claims_admin_profile, it.name, stringResource(it.role.labelRes())),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        IconButton(onClick = callbacks.onRefresh) {
            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.feature_claims_admin_refresh))
        }
        IconButton(onClick = callbacks.onSignOut) {
            Icon(
                Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = stringResource(R.string.feature_claims_admin_sign_out),
            )
        }
    }
    FlowRow(
        modifier = Modifier.padding(horizontal = Dimens.SpaceM),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
    ) {
        Text(
            pluralStringResource(R.plurals.feature_claims_admin_summary_open, summary.open, summary.open),
            fontWeight = FontWeight.Bold,
        )
        Text(stringResource(R.string.feature_claims_admin_summary_high, summary.high))
        Text(
            stringResource(R.string.feature_claims_admin_summary_overdue, summary.overdue),
            color = if (summary.overdue > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun Filters(state: InboxUiState, callbacks: InboxCallbacks) {
    val filter = state.filter
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Dimens.SpaceM),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ClaimSeverity.entries.reversed().forEach { severity ->
            FilterChip(
                selected = severity in filter.severities,
                onClick = { callbacks.onToggleSeverity(severity) },
                label = { SeverityBadge(severity.toLevel()) },
            )
        }
        Chip(R.string.feature_claims_admin_filter_overdue, filter.onlyOverdue, callbacks.onToggleOverdue)
        Chip(R.string.feature_claims_admin_filter_unassigned, filter.onlyUnassigned, callbacks.onToggleUnassigned)
        Chip(R.string.feature_claims_admin_filter_unconfirmed, filter.onlyUnconfirmed, callbacks.onToggleUnconfirmed)
        Chip(R.string.feature_claims_admin_filter_closed, filter.includeClosed, callbacks.onToggleClosed)
        if (filter.isActive) {
            TextButton(onClick = callbacks.onClearFilters) {
                Text(stringResource(R.string.feature_claims_admin_filter_clear))
            }
        }
    }
}

@Composable
private fun Chip(label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(stringResource(label)) })
}

@Composable
private fun InboxCard(item: InboxItem, onOpen: (String) -> Unit) {
    val claim = item.claim
    Card(onClick = { onOpen(claim.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(claim.code, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                SeverityBadge(claim.severity.toLevel())
            }
            Text(
                stringResource(
                    R.string.feature_claims_admin_claim_title,
                    claim.typeName,
                    claim.address ?: claim.description,
                ),
                maxLines = 2,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
                UrgencyText(item.urgency)
                Text(stringResource(claim.status.labelRes()))
                if (claim.followers >
                    0
                ) {
                    Text(
                        pluralStringResource(
                            R.plurals.feature_claims_admin_followers,
                            claim.followers,
                            claim.followers,
                        ),
                    )
                }
                if (claim.needsSeverityReview) {
                    Text(stringResource(R.string.feature_claims_admin_unconfirmed), fontWeight = FontWeight.Bold)
                }
                claim.assigneeName?.let { Text(stringResource(R.string.feature_claims_admin_assignee, it)) }
            }
        }
    }
}

@Composable
internal fun UrgencyText(urgency: Urgency, modifier: Modifier = Modifier) {
    val text = urgency.span?.let { stringResource(urgency.text, stringResource(it.unit, it.amount)) }
        ?: stringResource(urgency.text)
    Text(
        text,
        modifier = modifier,
        color = if (urgency.isLate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        fontWeight = if (urgency.isLate) FontWeight.Bold else FontWeight.Normal,
    )
}

/** Datos de ejemplo para las previews. */
@Suppress("MagicNumber")
internal fun previewClaim(
    id: String,
    severity: ClaimSeverity,
    type: String,
    address: String,
    now: Instant,
    dueInHours: Long,
    followers: Int = 0,
    confirmed: Boolean = true,
) = InboxClaim(
    id = id, code = "R-2026-$id", typeId = 1, typeName = type, areaId = 3, areaName = "Obras Públicas",
    status = ClaimStatus.ASIGNADO, severity = severity, reportedSeverity = severity, severityConfirmed = confirmed,
    description = "Bache grande en la mano que va al centro.", address = address, reference = null,
    contact = "3541 610200", location = GeoPoint(-31.37, -64.52), assigneeId = null, assigneeName = null,
    createdAt = now.minusSeconds(
        86_400,
    ),
    firstResponseDueAt = null, firstResponseAt = now, dueAt = now.plusSeconds(dueInHours * 3_600),
    mitigationDueAt = null, mitigatedAt = null, resolvedAt = null, followers = followers, followersMaxSeverity = null,
)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun InboxPreview() {
    val now = Instant.parse("2026-10-14T12:00:00Z")
    val claims = listOf(
        previewClaim("000123", ClaimSeverity.ALTA, "Socavón", "Av. Argentina 1250", now, 18, followers = 3),
        previewClaim("000131", ClaimSeverity.MEDIA, "Bache", "Los Ceibos 80", now, 1, confirmed = false),
        previewClaim("000098", ClaimSeverity.MEDIA, "Bache", "Pasaje Las Rosas", now, -48, followers = 1),
    )
    VsclTheme(brand = VsclBrand.Gestion) {
        InboxScreen(
            InboxUiState(
                profile = StaffProfile("u", "Sergio", StaffRole.SUPERVISOR, 3, "Obras Públicas"),
                isLoading = false,
                items = claims.map { InboxItem(it, it.urgency(now)) },
                summary = InboxSummary.of(claims, now),
            ),
            InboxCallbacks(),
        )
    }
}
