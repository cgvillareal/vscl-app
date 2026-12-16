package ar.gob.santacruzdellago.vscl.feature.claims.admin.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.PhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AdminClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimActionsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffDirectoryRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.availableActions
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.Urgency
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.urgency
import ar.gob.santacruzdellago.vscl.feature.claims.admin.toActionText
import java.time.Clock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminClaimDetailUiState(
    val isLoading: Boolean = true,
    val claim: InboxClaim? = null,
    val urgency: Urgency? = null,
    val actions: List<StaffAction> = emptyList(),
    val history: List<StaffEvent> = emptyList(),
    val photos: List<ClaimPhoto> = emptyList(),
    val form: ActionForm? = null,
    val isBusy: Boolean = false,
    val error: UiText? = null,
)

sealed interface AdminDetailEvent {
    data class Message(val text: UiText) : AdminDetailEvent

    /** La pantalla abre la cámara; el resultado vuelve por [AdminClaimDetailViewModel.onPhotoTaken]. */
    data object TakePhoto : AdminDetailEvent
}

/** Detalle y acciones (boceto 12). */
@Suppress("TooManyFunctions", "LongParameterList") // un gesto por función; repositorios por responsabilidad
class AdminClaimDetailViewModel(
    private val claimId: String,
    private val claims: AdminClaimsRepository,
    private val actions: ClaimActionsRepository,
    private val directory: StaffDirectoryRepository,
    private val photoStore: PhotoStore,
    auth: StaffAuthRepository,
    private val clock: Clock,
) : ViewModel() {
    private val details = MutableStateFlow(Details())
    private val form = MutableStateFlow<ActionForm?>(null)
    private val busy = MutableStateFlow(false)
    private val events = Channel<AdminDetailEvent>(Channel.BUFFERED)
    val uiEvents: Flow<AdminDetailEvent> = events.receiveAsFlow()

    val uiState: StateFlow<AdminClaimDetailUiState> = combine(
        claims.observeClaim(claimId),
        auth.profile,
        details,
        form,
        busy,
    ) { claim, profile, loaded, openForm, isBusy ->
        AdminClaimDetailUiState(
            isLoading = claim == null && loaded.isLoading,
            claim = claim,
            urgency = claim?.urgency(clock.instant()),
            actions = if (claim != null && profile != null) claim.availableActions(profile.role) else emptyList(),
            history = loaded.history,
            photos = loaded.photos,
            form = openForm,
            isBusy = isBusy,
            error = loaded.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AdminClaimDetailUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            details.update { it.copy(isLoading = true) }
            // Si se abrió desde una notificación, el reclamo puede no estar en la bandeja cargada.
            if (claims.observeClaim(claimId).first() == null) claims.refreshInbox()
            val history = claims.history(claimId)
            val photos = claims.photos(claimId)
            details.value = Details(
                isLoading = false,
                history = history.getOrDefault(emptyList()),
                photos = photos.getOrDefault(emptyList()),
                error = (history.exceptionOrNull() ?: photos.exceptionOrNull())?.toUiText(),
            )
        }
    }

    fun onAction(action: StaffAction) {
        val claim = uiState.value.claim ?: return
        when (action) {
            StaffAction.CONFIRM_SEVERITY -> run {
                actions.setSeverity(claimId, claim.severity, null)
            }

            StaffAction.TAKE, StaffAction.RESUME -> run {
                actions.changeStatus(claimId, action.target!!, null, null)
            }

            else -> open(action, claim)
        }
    }

    fun onTextChange(value: String) = form.update { it?.copy(text = value) }

    fun onInternalChange(value: Boolean) = form.update { it?.copy(internal = value) }

    fun onSeverityChange(value: ClaimSeverity) = form.update { it?.copy(severity = value) }

    fun onAreaChange(value: Int) = form.update { it?.copy(areaId = value) }

    fun onAssigneeChange(value: String) = form.update { it?.copy(assigneeId = value) }

    fun onTakePhoto() {
        viewModelScope.launch { events.send(AdminDetailEvent.TakePhoto) }
    }

    fun onPhotoTaken(uri: String) {
        val previous = form.value?.photo
        form.update { it?.copy(importingPhoto = true) }
        viewModelScope.launch {
            photoStore.import(uri)
                .onSuccess { photo ->
                    previous?.let { photoStore.delete(it) }
                    form.update { it?.copy(photo = photo, importingPhoto = false) }
                }
                .onFailure {
                    form.update { it?.copy(importingPhoto = false) }
                    events.send(AdminDetailEvent.Message(UiText.Resource(R.string.feature_claims_admin_photo_error)))
                }
        }
    }

    fun dismissForm() {
        form.value?.photo?.let { photo -> viewModelScope.launch { photoStore.delete(photo) } }
        form.value = null
    }

    fun confirm() {
        val current = form.value?.takeIf { it.canConfirm } ?: return
        run(closeForm = true) { submit(current) }
    }

    private suspend fun submit(form: ActionForm): Result<Unit> {
        val text = form.text.trim().ifEmpty { null }
        return when (form.action) {
            StaffAction.ADJUST_SEVERITY -> actions.setSeverity(claimId, form.severity!!, text)

            StaffAction.ASSIGN -> actions.assign(claimId, form.assigneeId!!)

            StaffAction.MITIGATE -> actions.markMitigated(claimId, form.photo!!, text)

            StaffAction.RESOLVE -> actions.resolve(claimId, text.orEmpty(), form.photo)

            StaffAction.NOTE -> if (form.internal) {
                actions.addNote(claimId, null, text)
            } else {
                actions.addNote(claimId, text, null)
            }

            else -> actions.changeStatus(claimId, form.action.target!!, text, null, form.areaId)
        }
    }

    private fun open(action: StaffAction, claim: InboxClaim) {
        val fields = action.fields()
        form.value = ActionForm(action, areaId = claim.areaId.takeIf { action == StaffAction.ACCEPT })
        viewModelScope.launch {
            if (FormField.AREA in fields) {
                val areas = directory.areas().getOrDefault(emptyList())
                    .filter { action != StaffAction.DERIVE || it.id != claim.areaId }
                form.update { it?.copy(areas = areas) }
            }
            if (FormField.AGENT in fields) {
                val staff = claim.areaId?.let { directory.areaStaff(it).getOrDefault(emptyList()) }.orEmpty()
                form.update { it?.copy(staff = staff) }
            }
        }
    }

    private fun run(closeForm: Boolean = false, block: suspend () -> Result<Unit>) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            val result = block()
            busy.value = false
            result
                .onSuccess {
                    if (closeForm) form.value = null
                    events.send(AdminDetailEvent.Message(UiText.Resource(R.string.feature_claims_admin_done)))
                    reloadDetails()
                }
                .onFailure { events.send(AdminDetailEvent.Message(it.toActionText())) }
        }
    }

    private suspend fun reloadDetails() {
        val history = claims.history(claimId).getOrNull()
        val photos = claims.photos(claimId).getOrNull()
        details.update { it.copy(history = history ?: it.history, photos = photos ?: it.photos) }
    }

    private data class Details(
        val isLoading: Boolean = true,
        val history: List<StaffEvent> = emptyList(),
        val photos: List<ClaimPhoto> = emptyList(),
        val error: UiText? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
