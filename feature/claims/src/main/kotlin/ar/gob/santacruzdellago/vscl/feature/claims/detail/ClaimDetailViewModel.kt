package ar.gob.santacruzdellago.vscl.feature.claims.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.deadlineLight
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import java.time.Clock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClaimDetailUiState(
    val isLoading: Boolean = true,
    val claim: Claim? = null,
    val deadline: DeadlineLight? = null,
    val error: UiText? = null,
)

class ClaimDetailViewModel(
    private val claimId: String,
    private val repository: ClaimsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)
    private val closed = Channel<Unit>(Channel.BUFFERED)

    /** Emite cuando el reclamo se descartó: la pantalla vuelve atrás. */
    val onClosed = closed.receiveAsFlow()

    val uiState: StateFlow<ClaimDetailUiState> =
        combine(repository.observeClaim(claimId), refreshing, error) { claim, loading, err ->
            ClaimDetailUiState(
                isLoading = loading && claim == null,
                claim = claim,
                deadline = claim?.deadlineLight(clock.instant()),
                error = err,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ClaimDetailUiState())

    init {
        refresh()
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

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
