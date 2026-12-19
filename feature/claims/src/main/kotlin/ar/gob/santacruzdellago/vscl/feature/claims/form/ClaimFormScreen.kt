package ar.gob.santacruzdellago.vscl.feature.claims.form

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormError
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormStep
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimType
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.NearbyClaim
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityBadge
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.component.VsclAsyncImage
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.R
import ar.gob.santacruzdellago.vscl.feature.claims.helpRes
import ar.gob.santacruzdellago.vscl.feature.claims.labelRes
import ar.gob.santacruzdellago.vscl.feature.claims.messageRes
import ar.gob.santacruzdellago.vscl.feature.claims.toLevel
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** Mapa para elegir el punto: en la app es [LocationPicker]; en los tests, un reemplazo liviano. */
typealias PickerMap = @Composable (point: GeoPoint?, onMoved: (Double, Double) -> Unit, modifier: Modifier) -> Unit

data class ClaimFormCallbacks(
    val onBack: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onRetryTypes: () -> Unit = {},
    val onTypeSelected: (ClaimType) -> Unit = {},
    val onSeveritySelected: (ClaimSeverity) -> Unit = {},
    val onEmergencyDismissed: () -> Unit = {},
    val onCall: (String) -> Unit = {},
    val onDescriptionChange: (String) -> Unit = {},
    val onContactChange: (String) -> Unit = {},
    val onPickFromGallery: () -> Unit = {},
    val onTakePhoto: () -> Unit = {},
    val onRemovePhoto: (LocalPhoto) -> Unit = {},
    val onLocate: () -> Unit = {},
    val onPinMoved: (Double, Double) -> Unit = { _, _ -> },
    val onReferenceChange: (String) -> Unit = {},
    val onConsentChange: (Boolean) -> Unit = {},
    val onJoinNearby: () -> Unit = {},
    val onIgnoreNearby: () -> Unit = {},
)

/**
 * Formulario del vecino (bocetos 4 a 7). Los permisos, el Photo Picker y la cámara viven acá:
 * el ViewModel solo recibe URIs y coordenadas.
 */
@Composable
fun ClaimFormRoute(
    onClose: () -> Unit,
    onSubmitted: (String) -> Unit,
    onOpenClaim: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClaimFormViewModel = koinViewModel(),
    map: PickerMap = { point, onMoved, mapModifier -> LocationPicker(point, onMoved, mapModifier) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val external = rememberExternalActions()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val deniedMessage = stringResource(R.string.feature_claims_location_denied)
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.onPhotoPicked(it.toString()) }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        cameraUri?.takeIf { saved }?.let(viewModel::onPhotoPicked)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) {
            viewModel.onLocate()
        } else {
            scope.launch { snackbar.showSnackbar(deniedMessage) }
        }
    }
    val requestLocation = { permission.launch(LOCATION_PERMISSIONS) }

    BackHandler { if (!viewModel.onBack()) onClose() }

    LaunchedEffect(state.step) {
        if (state.step == ClaimFormStep.LOCATION && state.location == null) requestLocation()
    }
    val afterNotificationPermission = rememberAfterNotificationPermission()
    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is ClaimFormEvent.Submitted -> afterNotificationPermission { onSubmitted(event.id) }
                is ClaimFormEvent.OpenExisting -> afterNotificationPermission { onOpenClaim(event.id) }
                is ClaimFormEvent.Message -> snackbar.showSnackbar(event.text.asString(context.resources))
            }
        }
    }

    ClaimFormScreen(
        state = state,
        callbacks = ClaimFormCallbacks(
            onBack = { if (!viewModel.onBack()) onClose() },
            onNext = viewModel::onNext,
            onRetryTypes = viewModel::refreshTypes,
            onTypeSelected = viewModel::onTypeSelected,
            onSeveritySelected = viewModel::onSeveritySelected,
            onEmergencyDismissed = viewModel::onEmergencyNoticeDismissed,
            onCall = external::call,
            onDescriptionChange = viewModel::onDescriptionChange,
            onContactChange = viewModel::onContactChange,
            onPickFromGallery = {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onTakePhoto = {
                val uri = cameraOutput(context)
                cameraUri = uri.toString()
                camera.launch(uri)
            },
            onRemovePhoto = viewModel::onPhotoRemoved,
            onLocate = requestLocation,
            onPinMoved = viewModel::onPinMoved,
            onReferenceChange = viewModel::onReferenceChange,
            onConsentChange = viewModel::onConsentChange,
            onJoinNearby = viewModel::onJoinNearby,
            onIgnoreNearby = viewModel::onIgnoreNearby,
        ),
        modifier = modifier,
        snackbar = snackbar,
        map = map,
    )
}

@Composable
fun ClaimFormScreen(
    state: ClaimFormUiState,
    callbacks: ClaimFormCallbacks,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    map: PickerMap = { _, _, _ -> },
) {
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            StepHeader(state.step)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
            ) {
                when (state.step) {
                    ClaimFormStep.TYPE_AND_SEVERITY -> TypeAndSeverityStep(state, callbacks)
                    ClaimFormStep.PHOTOS_AND_DESCRIPTION -> PhotosAndDescriptionStep(state, callbacks)
                    ClaimFormStep.LOCATION -> LocationStep(state, callbacks, map)
                }
                ErrorList(state)
            }
            NavigationButtons(state, callbacks)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    if (state.showEmergencyNotice) EmergencyNotice(callbacks)
    state.nearby?.let { NearbyDialog(it, state.submitting, callbacks) }
}

@Composable
private fun StepHeader(step: ClaimFormStep) {
    val title = when (step) {
        ClaimFormStep.TYPE_AND_SEVERITY -> R.string.feature_claims_step_type
        ClaimFormStep.PHOTOS_AND_DESCRIPTION -> R.string.feature_claims_step_photos
        ClaimFormStep.LOCATION -> R.string.feature_claims_step_location
    }
    Column(Modifier.padding(horizontal = Dimens.SpaceM, vertical = Dimens.SpaceS)) {
        Text(
            text = stringResource(R.string.feature_claims_step, step.ordinal + 1),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        LinearProgressIndicator(
            progress = { (step.ordinal + 1) / ClaimFormStep.entries.size.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Dimens.SpaceS),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypeAndSeverityStep(state: ClaimFormUiState, callbacks: ClaimFormCallbacks) {
    if (state.types.isEmpty()) {
        if (state.typesLoading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        } else {
            StaleDataNotice(stringResource(R.string.feature_claims_types_empty), callbacks.onRetryTypes)
        }
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        state.types.forEach { type ->
            FilterChip(
                selected = type.id == state.type?.id,
                onClick = { callbacks.onTypeSelected(type) },
                label = { Text(type.name) },
                modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
            )
        }
    }
    val type = state.type ?: return
    Text(
        text = stringResource(R.string.feature_claims_severity_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        ClaimSeverity.entries.filter { it in type.allowedSeverities }.forEach { severity ->
            SeverityOption(
                severity = severity,
                help = type.severityHelp[severity] ?: stringResource(severity.helpRes()),
                selected = severity == state.severity,
                onSelect = { callbacks.onSeveritySelected(severity) },
            )
        }
    }
    if (ClaimSeverity.ALTA !in type.allowedSeverities) {
        Text(stringResource(R.string.feature_claims_severity_not_offered), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SeverityOption(severity: ClaimSeverity, help: String, selected: Boolean, onSelect: () -> Unit) {
    val colors = if (selected) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
    ) {
        Row(Modifier.padding(Dimens.SpaceS), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null)
            Column(
                Modifier
                    .padding(start = Dimens.SpaceS)
                    .weight(1f),
            ) {
                SeverityBadge(severity.toLevel())
                Text(
                    help,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = Dimens.SpaceXs),
                )
            }
        }
    }
}

@Composable
private fun PhotosAndDescriptionStep(state: ClaimFormUiState, callbacks: ClaimFormCallbacks) {
    Text(stringResource(R.string.feature_claims_photos), style = MaterialTheme.typography.titleMedium)
    val photoNote = if (state.photoRequired) {
        R.string.feature_claims_photos_required
    } else {
        R.string.feature_claims_photos_optional
    }
    Text(stringResource(photoNote), style = MaterialTheme.typography.bodySmall)
    if (state.severity == ClaimSeverity.ALTA) {
        Text(stringResource(R.string.feature_claims_emergency_photo), style = MaterialTheme.typography.bodySmall)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        state.photos.forEachIndexed { index, photo ->
            Box {
                VsclAsyncImage(url = photo.path, contentDescription = null, modifier = Modifier.size(PHOTO_SIZE))
                IconButton(
                    onClick = { callbacks.onRemovePhoto(photo) },
                    modifier = Modifier.align(Alignment.TopEnd).size(Dimens.MinTouchTarget),
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(
                            R.string.feature_claims_remove_photo,
                            index + 1,
                        ),
                    )
                }
            }
        }
    }
    if (state.photoBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        OutlinedButton(
            onClick = callbacks.onPickFromGallery,
            enabled = state.canAddPhoto,
            modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
        ) {
            Text(stringResource(R.string.feature_claims_gallery))
        }
        OutlinedButton(
            onClick = callbacks.onTakePhoto,
            enabled = state.canAddPhoto,
            modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
        ) {
            Text(stringResource(R.string.feature_claims_camera))
        }
    }
    OutlinedTextField(
        value = state.description,
        onValueChange = callbacks.onDescriptionChange,
        label = { Text(stringResource(R.string.feature_claims_description)) },
        placeholder = state.type?.descriptionHint?.let { hint -> { Text(hint) } },
        supportingText = {
            Text(stringResource(R.string.feature_claims_description_counter, state.description.length))
        },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = state.contact,
        onValueChange = callbacks.onContactChange,
        label = { Text(stringResource(R.string.feature_claims_contact)) },
        supportingText = { Text(stringResource(R.string.feature_claims_contact_help)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LocationStep(state: ClaimFormUiState, callbacks: ClaimFormCallbacks, map: PickerMap) {
    OutlinedButton(onClick = callbacks.onLocate, enabled = !state.locating) {
        Text(stringResource(if (state.locating) R.string.feature_claims_locating else R.string.feature_claims_locate))
    }
    Text(stringResource(R.string.feature_claims_pin_help), style = MaterialTheme.typography.bodySmall)
    map(
        state.location?.point,
        callbacks.onPinMoved,
        Modifier
            .fillMaxWidth()
            .height(MAP_HEIGHT),
    )
    state.location?.let { location ->
        location.address?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        val accuracy = location.accuracyMeters
        Text(
            text = if (accuracy == null) {
                stringResource(R.string.feature_claims_pin_manual)
            } else {
                stringResource(R.string.feature_claims_accuracy, accuracy.roundToInt())
            },
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (state.outsideArea) {
        Text(
            text = stringResource(R.string.feature_claims_outside_area),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    OutlinedTextField(
        value = state.reference,
        onValueChange = callbacks.onReferenceChange,
        label = { Text(stringResource(R.string.feature_claims_reference)) },
        placeholder = { Text(stringResource(R.string.feature_claims_reference_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.feature_claims_offline_queue), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ErrorList(state: ClaimFormUiState) {
    if (state.errors.none { it != ClaimFormError.CONSENT_REQUIRED }) return
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        // El de consentimiento se muestra junto a la casilla, al lado del botón de enviar.
        state.errors.filter { it != ClaimFormError.CONSENT_REQUIRED }.sortedBy { it.ordinal }.forEach { error ->
            Text(
                text = stringResource(error.messageRes()),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun NavigationButtons(state: ClaimFormUiState, callbacks: ClaimFormCallbacks) {
    val first = state.step == ClaimFormStep.TYPE_AND_SEVERITY
    val last = state.step == ClaimFormStep.LOCATION
    Column(Modifier.fillMaxWidth()) {
        if (last) {
            HorizontalDivider()
            ConsentBar(state, callbacks)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.SpaceM),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        ) {
            OutlinedButton(
                onClick = callbacks.onBack,
                enabled = !state.submitting,
                modifier = Modifier.weight(1f).heightIn(min = Dimens.MinTouchTarget),
            ) {
                Text(stringResource(if (first) R.string.feature_claims_close else R.string.feature_claims_back))
            }
            Button(
                onClick = callbacks.onNext,
                enabled = !state.submitting,
                modifier = Modifier.weight(1f).heightIn(min = Dimens.MinTouchTarget),
            ) {
                if (last && state.submitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(
                        stringResource(R.string.feature_claims_sending),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                } else {
                    Text(stringResource(if (last) R.string.feature_claims_send else R.string.feature_claims_next))
                }
            }
        }
    }
}

/**
 * Consentimiento (Ley 25.326) fijo arriba del botón de enviar, para que no quede escondido al final
 * del paso 3. Se pide la primera vez; después solo se recuerda que ya se dio.
 */
@Composable
private fun ConsentBar(state: ClaimFormUiState, callbacks: ClaimFormCallbacks) {
    if (state.consentRemembered) {
        Text(
            text = stringResource(R.string.feature_claims_consent_remembered),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Dimens.SpaceM, end = Dimens.SpaceM, top = Dimens.SpaceS),
        )
        return
    }
    val missing = ClaimFormError.CONSENT_REQUIRED in state.errors
    Column(Modifier.padding(start = Dimens.SpaceS, end = Dimens.SpaceM, top = Dimens.SpaceXs)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .toggleable(
                    value = state.consent,
                    enabled = !state.submitting,
                    onValueChange = callbacks.onConsentChange,
                    role = Role.Checkbox,
                ),
        ) {
            Checkbox(checked = state.consent, onCheckedChange = null)
            Text(
                text = stringResource(R.string.feature_claims_consent),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = Dimens.SpaceS),
            )
        }
        if (missing) {
            Text(
                text = stringResource(R.string.feature_claims_error_consent),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(start = Dimens.SpaceS)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** Boceto 5: al elegir Alta se ofrece llamar a emergencias antes de seguir con el reclamo. */
@Composable
private fun EmergencyNotice(callbacks: ClaimFormCallbacks) {
    AlertDialog(
        onDismissRequest = callbacks.onEmergencyDismissed,
        title = { Text(stringResource(R.string.feature_claims_emergency_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                Text(stringResource(R.string.feature_claims_emergency_body))
                Button(onClick = { callbacks.onCall(EMERGENCIAS) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.feature_claims_emergency_911))
                }
                OutlinedButton(onClick = { callbacks.onCall(BOMBEROS) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.feature_claims_emergency_firefighters))
                }
                Text(
                    stringResource(R.string.feature_claims_emergency_guard),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = callbacks.onEmergencyDismissed) {
                Text(stringResource(R.string.feature_claims_emergency_continue))
            }
        },
    )
}

@Composable
private fun NearbyDialog(nearby: NearbyClaim, busy: Boolean, callbacks: ClaimFormCallbacks) {
    val known = nearby.isMine || nearby.isFollowing
    val message = if (known) {
        stringResource(R.string.feature_claims_nearby_mine, nearby.code)
    } else {
        stringResource(
            R.string.feature_claims_nearby_body,
            "${nearby.code} · ${stringResource(nearby.status.labelRes())}",
            nearby.distanceMeters.roundToInt(),
            pluralStringResource(R.plurals.feature_claims_nearby_followers, nearby.followers, nearby.followers),
        )
    }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.feature_claims_nearby_title)) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = callbacks.onJoinNearby, enabled = !busy) {
                Text(stringResource(if (known) R.string.feature_claims_open_existing else R.string.feature_claims_join))
            }
        },
        dismissButton = {
            TextButton(onClick = callbacks.onIgnoreNearby, enabled = !busy) {
                Text(stringResource(R.string.feature_claims_create_anyway))
            }
        },
    )
}

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
private const val EMERGENCIAS = "911"
private const val BOMBEROS = "100"
private val PHOTO_SIZE = 96.dp
private val MAP_HEIGHT = 280.dp

/** Archivo temporal para la cámara; `AndroidPhotoStore` lo copia reducido y sin EXIF. */
internal fun cameraOutput(context: Context): Uri {
    val directory = File(context.cacheDir, "claim-camera").apply { mkdirs() }
    val file = File(directory, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.claims.files", file)
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun ClaimFormPreview() {
    val bache = ClaimType(2, "BACHE", "Bache")
    VsclTheme {
        ClaimFormScreen(
            state = ClaimFormUiState(
                typesLoading = false,
                types = listOf(ClaimType(1, "LUMINARIA", "Luminaria", photoRequired = true), bache),
                type = bache,
                severity = ClaimSeverity.MEDIA,
            ),
            callbacks = ClaimFormCallbacks(),
        )
    }
}
