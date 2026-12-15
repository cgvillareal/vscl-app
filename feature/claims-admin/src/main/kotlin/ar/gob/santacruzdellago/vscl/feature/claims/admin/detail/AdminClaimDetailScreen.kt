package ar.gob.santacruzdellago.vscl.feature.claims.admin.detail

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.Rating
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffEvent
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityBadge
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.component.VsclAsyncImage
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.UrgencyText
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.previewClaim
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.urgency
import ar.gob.santacruzdellago.vscl.feature.claims.admin.labelRes
import ar.gob.santacruzdellago.vscl.feature.claims.admin.toLevel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.toLocalText
import ar.gob.santacruzdellago.vscl.feature.claims.admin.word
import java.io.File
import java.time.Instant
import java.util.UUID
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

data class AdminDetailCallbacks(
    val onAction: (StaffAction) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onCall: (String) -> Unit = {},
    val onDirections: (InboxClaim) -> Unit = {},
    val form: FormCallbacks = FormCallbacks(),
)

@Composable
fun AdminClaimDetailRoute(
    claimId: String,
    modifier: Modifier = Modifier,
    viewModel: AdminClaimDetailViewModel = koinViewModel { parametersOf(claimId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val external = rememberExternalActions()
    val snackbar = remember { SnackbarHostState() }
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        cameraUri?.takeIf { saved }?.let(viewModel::onPhotoTaken)
    }
    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is AdminDetailEvent.Message -> snackbar.showSnackbar(event.text.asString(resources))

                AdminDetailEvent.TakePhoto -> {
                    val uri = cameraOutput(context)
                    cameraUri = uri.toString()
                    camera.launch(uri)
                }
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        AdminClaimDetailScreen(
            state,
            AdminDetailCallbacks(
                onAction = viewModel::onAction,
                onRetry = viewModel::load,
                onCall = external::call,
                onDirections = { external.openLocation(it.location.latitude, it.location.longitude, it.code) },
                form = FormCallbacks(
                    onTextChange = viewModel::onTextChange,
                    onInternalChange = viewModel::onInternalChange,
                    onSeverityChange = viewModel::onSeverityChange,
                    onAreaChange = viewModel::onAreaChange,
                    onAssigneeChange = viewModel::onAssigneeChange,
                    onTakePhoto = viewModel::onTakePhoto,
                    onConfirm = viewModel::confirm,
                    onDismiss = viewModel::dismissForm,
                ),
            ),
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun AdminClaimDetailScreen(
    state: AdminClaimDetailUiState,
    callbacks: AdminDetailCallbacks,
    modifier: Modifier = Modifier,
) {
    val claim = state.claim
    when {
        claim == null && state.isLoading -> LoadingState(modifier)

        claim == null -> EmptyState(stringResource(R.string.feature_claims_admin_not_found), modifier)

        else -> Column(
            modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
        ) {
            state.error?.let { StaleDataNotice(it.asString(), callbacks.onRetry) }
            Header(claim, state)
            if (claim.needsSeverityReview) SeverityReview(claim)
            ActionButtons(claim, state.actions, enabled = !state.isBusy, onAction = callbacks.onAction)
            CitizenReport(claim, callbacks)
            CitizenRating(claim)
            Photos(state.photos)
            History(state.history)
        }
    }
    state.form?.let { ActionDialog(it, claim, state.isBusy, callbacks.form) }
}

@Composable
private fun Header(claim: InboxClaim, state: AdminClaimDetailUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                claim.code,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            SeverityBadge(claim.severity.toLevel())
        }
        Text(
            listOfNotNull(claim.typeName, claim.areaName).joinToString(" · "),
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
            Text(stringResource(claim.status.labelRes()), fontWeight = FontWeight.Bold)
            state.urgency?.let { UrgencyText(it) }
            if (claim.followers >
                0
            ) {
                Text(
                    pluralStringResource(R.plurals.feature_claims_admin_followers, claim.followers, claim.followers),
                )
            }
            claim.assigneeName?.let { Text(stringResource(R.string.feature_claims_admin_assignee, it)) }
        }
    }
}

@Composable
private fun SeverityReview(claim: InboxClaim) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            Text(
                stringResource(R.string.feature_claims_admin_reported_severity, claim.reportedSeverity.word()),
                fontWeight = FontWeight.Bold,
            )
            if (!claim.severityConfirmed) Text(stringResource(R.string.feature_claims_admin_review_severity))
            claim.followersMaxSeverity?.takeIf { it > claim.severity }?.let {
                Text(stringResource(R.string.feature_claims_admin_followers_higher, it.word()))
            }
        }
    }
}

@Composable
private fun ActionButtons(
    claim: InboxClaim,
    actions: List<StaffAction>,
    enabled: Boolean,
    onAction: (StaffAction) -> Unit,
) {
    if (actions.isEmpty()) return
    Text(stringResource(R.string.feature_claims_admin_actions), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        actions.forEach { action ->
            val label = if (action == StaffAction.CONFIRM_SEVERITY) {
                stringResource(action.labelRes(), claim.severity.word())
            } else {
                stringResource(action.labelRes())
            }
            val primary =
                action == StaffAction.CONFIRM_SEVERITY || action == StaffAction.MITIGATE || action == StaffAction.TAKE
            if (primary) {
                Button(onClick = {
                    onAction(action)
                }, enabled = enabled, modifier = Modifier.heightIn(min = Dimens.MinTouchTarget)) {
                    Text(label)
                }
            } else {
                OutlinedButton(
                    onClick = { onAction(action) },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
                ) { Text(label) }
            }
        }
    }
}

@Composable
private fun CitizenReport(claim: InboxClaim, callbacks: AdminDetailCallbacks) {
    HorizontalDivider()
    Text(stringResource(R.string.feature_claims_admin_from_citizen), style = MaterialTheme.typography.titleMedium)
    Text("“${claim.description}”")
    claim.address?.let { Text(it) }
    claim.reference?.let { Text(stringResource(R.string.feature_claims_admin_reference, it)) }
    Text(claim.createdAt.toLocalText(), style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), verticalArrangement = Arrangement.Center) {
        OutlinedButton(
            onClick = { callbacks.onDirections(claim) },
            modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
        ) { Text(stringResource(R.string.feature_claims_admin_directions)) }
        claim.contact?.let { contact ->
            val phone = contact.filter { it.isDigit() || it == '+' }
            if (phone.length >= MIN_PHONE_DIGITS) {
                OutlinedButton(
                    onClick = { callbacks.onCall(phone) },
                    modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
                ) { Text(stringResource(R.string.feature_claims_admin_call)) }
            }
        }
    }
    claim.contact?.let { Text(stringResource(R.string.feature_claims_admin_contact, it)) }
}

/** Calificación del vecino: el puntaje va en texto (“4 de 5”), no solo en estrellas. */
@Composable
private fun CitizenRating(claim: InboxClaim) {
    val rating = claim.rating ?: return
    HorizontalDivider()
    Text(
        stringResource(R.string.feature_claims_admin_rating_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.feature_claims_admin_rating_value, rating, Rating.range.last))
    Text(
        claim.ratingComment?.let { "“$it”" } ?: stringResource(R.string.feature_claims_admin_rating_no_comment),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun Photos(photos: List<ClaimPhoto>) {
    if (photos.isEmpty()) return
    Text(stringResource(R.string.feature_claims_admin_photos), style = MaterialTheme.typography.titleMedium)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        photos.forEach { photo ->
            Column {
                VsclAsyncImage(photo.url, stringResource(photo.kind.labelRes()), Modifier.size(PHOTO_SIZE))
                Text(stringResource(photo.kind.labelRes()), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun History(history: List<StaffEvent>) {
    HorizontalDivider()
    Text(stringResource(R.string.feature_claims_admin_history), style = MaterialTheme.typography.titleMedium)
    if (history.isEmpty()) Text(stringResource(R.string.feature_claims_admin_history_empty))
    history.asReversed().forEach { item ->
        Column(Modifier.fillMaxWidth().padding(vertical = Dimens.SpaceXs)) {
            Text(eventTitle(item.event), fontWeight = FontWeight.Bold)
            val time = item.event.createdAt.toLocalText()
            Text(
                item.actorName?.let { stringResource(R.string.feature_claims_admin_event_actor, time, it) } ?: time,
                style = MaterialTheme.typography.bodySmall,
            )
            item.event.publicNote?.let { Text(it) }
            item.internalNote?.let {
                Text(
                    stringResource(R.string.feature_claims_admin_internal_note, it),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun eventTitle(event: ClaimEvent): String = when (event.kind) {
    ClaimEvent.Kind.STATUS -> {
        val status = event.toStatus?.let { stringResource(it.labelRes()) }.orEmpty()
        event.areaName?.let { stringResource(R.string.feature_claims_admin_event_status_area, status, it) } ?: status
    }

    ClaimEvent.Kind.SEVERITY -> stringResource(
        R.string.feature_claims_admin_event_severity,
        event.fromSeverity?.word().orEmpty(),
        event.toSeverity?.word().orEmpty(),
    )

    ClaimEvent.Kind.MITIGATED -> stringResource(R.string.feature_claims_admin_event_mitigated)

    ClaimEvent.Kind.NOTE -> stringResource(R.string.feature_claims_admin_event_note)
}

/** Archivo temporal para la cámara; `AndroidPhotoStore` lo copia reducido y sin EXIF. */
internal fun cameraOutput(context: Context): Uri {
    val directory = File(context.cacheDir, "staff-camera").apply { mkdirs() }
    val file = File(directory, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.claimsadmin.files", file)
}

private const val MIN_PHONE_DIGITS = 6
private val PHOTO_SIZE = 120.dp

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun AdminClaimDetailPreview() {
    val now = Instant.parse("2026-10-14T12:00:00Z")
    val claim = previewClaim("000131", ClaimSeverity.ALTA, "Bache", "Los Ceibos 80", now, 30, confirmed = false)
        .copy(status = ClaimStatus.ASIGNADO, mitigationDueAt = now.plusSeconds(3_000))
    VsclTheme(brand = VsclBrand.Gestion) {
        AdminClaimDetailScreen(
            AdminClaimDetailUiState(
                isLoading = false,
                claim = claim,
                urgency = claim.urgency(now),
                actions = listOf(
                    StaffAction.CONFIRM_SEVERITY,
                    StaffAction.ADJUST_SEVERITY,
                    StaffAction.TAKE,
                    StaffAction.MITIGATE,
                ),
                history = listOf(
                    StaffEvent(
                        ClaimEvent(
                            ClaimEvent.Kind.STATUS,
                            ClaimStatus.ASIGNADO,
                            areaName = "Obras Públicas",
                            createdAt = now,
                        ),
                        null,
                        null,
                    ),
                ),
            ),
            AdminDetailCallbacks(),
        )
    }
}
