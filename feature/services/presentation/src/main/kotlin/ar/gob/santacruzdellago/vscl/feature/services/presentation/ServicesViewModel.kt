package ar.gob.santacruzdellago.vscl.feature.services.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.feature.services.domain.GetServicesUseCase
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServicesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ServicesViewModel(getServices: GetServicesUseCase, private val repository: ServicesRepository) : ViewModel() {

    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<ServicesUiState> = combine(getServices(), refreshing, error) { grouped, loading, err ->
        val sections = grouped.map { (category, items) -> ServiceSectionUi(category, items.map { it.toUi() }) }
        ServicesUiState(
            // Solo se muestra “cargando” si todavía no hay nada guardado.
            isLoading = loading && sections.isEmpty(),
            sections = sections,
            error = err,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ServicesUiState())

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
