package ar.gob.santacruzdellago.vscl.feature.claims.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.Claim
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClaimsUiState(
    val isLoading: Boolean = true,
    val mine: List<Claim> = emptyList(),
    val following: List<Claim> = emptyList(),
    val error: UiText? = null,
)

class ClaimsViewModel(private val repository: ClaimsRepository) : ViewModel() {

    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<ClaimsUiState> = combine(repository.observeClaims(), refreshing, error) {
            claims,
            loading,
            err,
        ->
        val (mine, following) = claims.partition { it.isMine }
        ClaimsUiState(isLoading = loading && claims.isEmpty(), mine = mine, following = following, error = err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ClaimsUiState())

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

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
