package ar.gob.santacruzdellago.vscl.feature.claims.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimDraft
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormError
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormStep
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimRules
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimType
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimTypesRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ConsentStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.MunicipalArea
import ar.gob.santacruzdellago.vscl.core.claims.domain.NearbyClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.PhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.PickedLocation
import ar.gob.santacruzdellago.vscl.core.claims.domain.validate
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.core.location.LocationProvider
import ar.gob.santacruzdellago.vscl.core.location.ReverseGeocoder
import ar.gob.santacruzdellago.vscl.feature.claims.R
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClaimFormUiState(
    val step: ClaimFormStep = ClaimFormStep.TYPE_AND_SEVERITY,
    val types: List<ClaimType> = emptyList(),
    val typesLoading: Boolean = true,
    val typesError: UiText? = null,
    val type: ClaimType? = null,
    /** Sin valor por defecto: el vecino tiene que elegirla. */
    val severity: ClaimSeverity? = null,
    val description: String = "",
    val photos: List<LocalPhoto> = emptyList(),
    val photoBusy: Boolean = false,
    val contact: String = "",
    val location: PickedLocation? = null,
    val locating: Boolean = false,
    val reference: String = "",
    val consent: Boolean = false,

    /** Ya lo aceptó en un reclamo anterior: no se vuelve a pedir. */
    val consentRemembered: Boolean = false,
    val errors: Set<ClaimFormError> = emptySet(),
    val showEmergencyNotice: Boolean = false,
    val nearby: NearbyClaim? = null,
    val submitting: Boolean = false,
) {
    val photoRequired: Boolean get() = type?.photoRequired == true || severity == ClaimSeverity.ALTA
    val canAddPhoto: Boolean get() = photos.size < ClaimRules.MAX_PHOTOS && !photoBusy

    /** Fuera de la zona se avisa, pero se puede enviar igual (el ejido real no está publicado). */
    val outsideArea: Boolean get() = location?.let { !MunicipalArea.contains(it.point) } == true
}

sealed interface ClaimFormEvent {
    /** Reclamo guardado en la cola: se abre su seguimiento. */
    data class Submitted(val id: String) : ClaimFormEvent

    /** El vecino se sumó a un reclamo existente (o ya era suyo): se abre ese. */
    data class OpenExisting(val id: String) : ClaimFormEvent

    data class Message(val text: UiText) : ClaimFormEvent
}

@Suppress("TooManyFunctions") // una acción por control del formulario
class ClaimFormViewModel(
    private val types: ClaimTypesRepository,
    private val claims: ClaimsRepository,
    private val photoStore: PhotoStore,
    private val locationProvider: LocationProvider,
    private val geocoder: ReverseGeocoder,
    private val consentStore: ConsentStore,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {

    private val state = MutableStateFlow(ClaimFormUiState())
    val uiState: StateFlow<ClaimFormUiState> = state.asStateFlow()

    private val events = Channel<ClaimFormEvent>(Channel.BUFFERED)
    val uiEvents = events.receiveAsFlow()

    private val draftId = newId()
    private var geocoding: Job? = null

    /** Se consulta una sola vez: si el vecino elige “crear igual”, no se vuelve a preguntar. */
    private var nearbyChecked = false

    init {
        viewModelScope.launch { types.observeTypes().collect { list -> state.update { it.copy(types = list) } } }
        viewModelScope.launch {
            consentStore.accepted.collect { remembered ->
                state.update {
                    val errors = if (remembered) it.errors - ClaimFormError.CONSENT_REQUIRED else it.errors
                    it.copy(consentRemembered = remembered, consent = it.consent || remembered, errors = errors)
                }
            }
        }
        refreshTypes()
    }

    fun refreshTypes() {
        viewModelScope.launch {
            state.update { it.copy(typesLoading = true) }
            val error = types.refresh().exceptionOrNull()?.toUiText()
            state.update { it.copy(typesLoading = false, typesError = error) }
        }
    }

    fun onTypeSelected(type: ClaimType) = state.update {
        // Si la severidad elegida no existe para el nuevo tipo (ruidos no ofrece Alta), se borra.
        val severity = it.severity?.takeIf { severity -> severity in type.allowedSeverities }
        it.copy(type = type, severity = severity, errors = emptySet())
    }.also { nearbyChecked = false }

    fun onSeveritySelected(severity: ClaimSeverity) = state.update {
        it.copy(severity = severity, showEmergencyNotice = severity == ClaimSeverity.ALTA, errors = emptySet())
    }

    fun onEmergencyNoticeDismissed() = state.update { it.copy(showEmergencyNotice = false) }

    fun onDescriptionChange(text: String) = state.update {
        it.copy(
            description = text.take(ClaimRules.DESCRIPTION_MAX),
            errors =
                it.errors - ClaimFormError.DESCRIPTION_LENGTH,
        )
    }

    fun onContactChange(text: String) = state.update {
        it.copy(contact = text.take(ClaimRules.CONTACT_MAX), errors = it.errors - ClaimFormError.CONTACT_INVALID)
    }

    fun onReferenceChange(text: String) = state.update { it.copy(reference = text.take(ClaimRules.REFERENCE_MAX)) }

    fun onConsentChange(accepted: Boolean) = state.update {
        it.copy(consent = accepted, errors = it.errors - ClaimFormError.CONSENT_REQUIRED)
    }

    /** [source] es la URI del Photo Picker o de la cámara. */
    fun onPhotoPicked(source: String) {
        if (!state.value.canAddPhoto) return
        viewModelScope.launch {
            state.update { it.copy(photoBusy = true) }
            photoStore.import(source)
                .onSuccess { photo ->
                    state.update {
                        it.copy(
                            photos = it.photos + photo,
                            errors =
                                it.errors - ClaimFormError.PHOTO_REQUIRED,
                        )
                    }
                }
                .onFailure { events.send(ClaimFormEvent.Message(it.toUiText())) }
            state.update { it.copy(photoBusy = false) }
        }
    }

    fun onPhotoRemoved(photo: LocalPhoto) {
        state.update { it.copy(photos = it.photos - photo) }
        viewModelScope.launch { photoStore.delete(photo) }
    }

    /** Avanza si el paso actual está completo; si no, muestra sus errores. */
    fun onNext() {
        val current = state.value
        val errors = current.toDraft().validate(current.step)
        if (errors.isNotEmpty()) {
            state.update { it.copy(errors = errors) }
            return
        }
        val next = ClaimFormStep.entries.getOrNull(current.step.ordinal + 1) ?: return onSubmit()
        state.update { it.copy(step = next, errors = emptySet()) }
    }

    /** Devuelve false en el primer paso: la pantalla cierra el formulario. */
    fun onBack(): Boolean {
        val previous = ClaimFormStep.entries.getOrNull(state.value.step.ordinal - 1) ?: return false
        state.update { it.copy(step = previous, errors = emptySet()) }
        return true
    }

    /** Lee el GPS (con el permiso ya concedido) y busca la dirección. */
    fun onLocate() {
        viewModelScope.launch {
            state.update { it.copy(locating = true) }
            locationProvider.current()
                .onSuccess { setLocation(GeoPoint(it.latitude, it.longitude), it.accuracyMeters) }
                .onFailure {
                    events.send(ClaimFormEvent.Message(UiText.Resource(R.string.feature_claims_location_failed)))
                }
            state.update { it.copy(locating = false) }
        }
    }

    /** El vecino movió el pin: la precisión del GPS ya no aplica. */
    fun onPinMoved(latitude: Double, longitude: Double) = setLocation(GeoPoint(latitude, longitude), accuracy = null)

    fun onSubmit() {
        val current = state.value
        val errors = current.toDraft().validate()
        if (errors.isNotEmpty()) {
            val firstStep = ClaimFormStep.entries.first { step -> current.toDraft().validate(step).isNotEmpty() }
            state.update { it.copy(errors = errors, step = firstStep) }
            return
        }
        viewModelScope.launch {
            state.update { it.copy(submitting = true) }
            val nearby = if (nearbyChecked) null else findNearby(current)
            if (nearby != null) {
                state.update { it.copy(nearby = nearby, submitting = false) }
            } else {
                enqueue()
            }
        }
    }

    fun onJoinNearby() {
        val nearby = state.value.nearby ?: return
        if (nearby.isMine || nearby.isFollowing) {
            state.update { it.copy(nearby = null) }
            viewModelScope.launch { events.send(ClaimFormEvent.OpenExisting(nearby.id)) }
            return
        }
        viewModelScope.launch {
            state.update { it.copy(submitting = true) }
            claims.join(nearby.id, state.value.severity)
                .onSuccess {
                    discardPhotos()
                    events.send(ClaimFormEvent.OpenExisting(nearby.id))
                }
                .onFailure { events.send(ClaimFormEvent.Message(it.toUiText())) }
            state.update { it.copy(submitting = false, nearby = null) }
        }
    }

    /** “Crear igual”: el vecino considera que es otro problema. */
    fun onIgnoreNearby() {
        state.update { it.copy(nearby = null) }
        viewModelScope.launch { enqueue() }
    }

    private suspend fun findNearby(current: ClaimFormUiState): NearbyClaim? {
        nearbyChecked = true
        val type = current.type
        val point = current.location?.point
        // Sin conexión no se puede consultar: el reclamo se encola igual y el área lo unifica si hace falta.
        return if (type != null && point != null) claims.findNearby(type.id, point).getOrNull() else null
    }

    private suspend fun enqueue() {
        state.update { it.copy(submitting = true) }
        val id = claims.enqueue(state.value.toDraft())
        // Se recuerda recién cuando el reclamo quedó guardado con el consentimiento dado.
        if (!state.value.consentRemembered) consentStore.accept()
        state.update { it.copy(submitting = false) }
        events.send(ClaimFormEvent.Submitted(id))
    }

    private suspend fun discardPhotos() {
        state.value.photos.forEach { photoStore.delete(it) }
        state.update { it.copy(photos = emptyList()) }
    }

    private fun setLocation(point: GeoPoint, accuracy: Float?) {
        state.update {
            val errors = it.errors - ClaimFormError.LOCATION_REQUIRED - ClaimFormError.LOCATION_INACCURATE
            it.copy(location = PickedLocation(point, accuracy, address = null), errors = errors)
        }
        nearbyChecked = false
        geocoding?.cancel()
        geocoding = viewModelScope.launch {
            val address = geocoder.address(point.latitude, point.longitude)
            state.update { current ->
                val location = current.location?.takeIf { it.point == point } ?: return@update current
                current.copy(location = location.copy(address = address))
            }
        }
    }

    private fun ClaimFormUiState.toDraft() = ClaimDraft(
        localId = draftId,
        type = type,
        severity = severity,
        description = description,
        photos = photos,
        location = location,
        reference = reference,
        contact = contact,
        consent = consent,
    )
}
