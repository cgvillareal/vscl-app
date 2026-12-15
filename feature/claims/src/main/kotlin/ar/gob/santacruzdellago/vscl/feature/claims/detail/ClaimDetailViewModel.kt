package ar.gob.santacruzdellago.vscl.feature.claims.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimPhotos
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.Rating
import ar.gob.santacruzdellago.vscl.core.claims.domain.ResolvedClaimRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.claims.domain.canRate
import ar.gob.santacruzdellago.vscl.core.claims.domain.deadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.reopenDaysLeft
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import java.time.Clock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Calificación que el vecino está editando; arranca con la que ya cargó, si hay. */
data class RatingForm(
    val stars: Int? = null,
    val comment: String = "",
    val isSending: Boolean = false,
    /** Lo enviado coincide con lo que se ve: se muestra el agradecimiento. */
    val isSaved: Boolean = false,
)

/** Boceto 10: antes y después, calificación y reapertura. Null si el reclamo no está resuelto. */
data class ResolvedUiState(
    val photos: ClaimPhotos? = null,
    val canRate: Boolean = false,
    val rating: RatingForm = RatingForm(),
    val reopenDaysLeft: Int? = null,
    val isReopening: Boolean = false,
    val error: UiText? = null,
)

data class ClaimDetailUiState(
    val isLoading: Boolean = true,
    val claim: Claim? = null,
    val deadline: DeadlineLight? = null,
    val error: UiText? = null,
    val resolved: ResolvedUiState? = null,
)

class ClaimDetailViewModel(
    private val claimId: String,
    private val repository: ClaimsRepository,
    private val resolvedRepository: ResolvedClaimRepository,
    private val clock: Clock,
) : ViewModel() {

    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)
    private val resolved = MutableStateFlow(ResolvedUiState())

    /** null = el vecino no tocó la calificación: se muestra la guardada. */
    private val ratingDraft = MutableStateFlow<RatingForm?>(null)
    private val closed = Channel<Unit>(Channel.BUFFERED)

    /** Emite cuando el reclamo se descartó: la pantalla vuelve atrás. */
    val onClosed = closed.receiveAsFlow()

    val uiState: StateFlow<ClaimDetailUiState> =
        combine(repository.observeClaim(claimId), refreshing, error, resolved, ratingDraft) {
                claim,
                loading,
                err,
                res,
                draft,
            ->
            ClaimDetailUiState(
                isLoading = loading && claim == null,
                claim = claim,
                deadline = claim?.deadlineLight(clock.instant()),
                error = err,
                resolved = claim?.takeIf { it.isResolved }?.let { resolvedState(it, res, draft) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ClaimDetailUiState())

    init {
        refresh()
        // El antes y después se pide al resolverse (o al abrir uno ya resuelto); no se guarda en el teléfono.
        repository.observeClaim(claimId)
            .map { it?.isResolved == true }
            .distinctUntilChanged()
            .filter { it }
            .onEach { loadPhotos() }
            .launchIn(viewModelScope)
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            error.value = repository.refresh().exceptionOrNull()?.toUiText()
            refreshing.value = false
        }
    }

    fun onRetry() {
        viewModelScope.launch { repository.retry(claimId) }
    }

    fun onDiscard() {
        viewModelScope.launch {
            repository.discard(claimId)
            closed.send(Unit)
        }
    }

    fun onStars(stars: Int) {
        if (stars in Rating.range) editRating { it.copy(stars = stars) }
    }

    fun onRatingComment(comment: String) {
        editRating { it.copy(comment = comment.take(Rating.COMMENT_MAX_LENGTH)) }
    }

    fun onSendRating() {
        val form = uiState.value.resolved?.rating?.takeIf { !it.isSending } ?: return
        val stars = form.stars ?: return
        ratingDraft.value = form.copy(isSending = true)
        viewModelScope.launch {
            val result = resolvedRepository.rate(claimId, stars, form.comment)
            ratingDraft.value = form.copy(isSending = false, isSaved = result.isSuccess)
            resolved.update { it.copy(error = result.exceptionOrNull()?.toUiText()) }
        }
    }

    fun onReopen(reason: String) {
        if (resolved.value.isReopening) return
        resolved.update { it.copy(isReopening = true, error = null) }
        viewModelScope.launch {
            val result = resolvedRepository.reopen(claimId, reason)
            resolved.update { it.copy(isReopening = false, error = result.exceptionOrNull()?.toUiText()) }
            if (result.isSuccess) ratingDraft.value = null
        }
    }

    private fun editRating(change: (RatingForm) -> RatingForm) {
        val current = uiState.value.resolved?.rating ?: return
        ratingDraft.value = change(current).copy(isSaved = false)
    }

    private suspend fun loadPhotos() {
        resolvedRepository.photos(claimId).onSuccess { photos -> resolved.update { it.copy(photos = photos) } }
    }

    private fun resolvedState(claim: Claim, state: ResolvedUiState, draft: RatingForm?) = state.copy(
        canRate = claim.canRate,
        rating = draft ?: RatingForm(claim.rating, claim.ratingComment.orEmpty(), isSaved = claim.rating != null),
        reopenDaysLeft = claim.reopenDaysLeft(clock.instant()),
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private val Claim.isResolved: Boolean
    get() = status == ClaimStatus.RESUELTO && syncState == SyncState.SENT
