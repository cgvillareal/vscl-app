package ar.gob.santacruzdellago.vscl.feature.news.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.feature.news.domain.GetLatestNoticesUseCase
import ar.gob.santacruzdellago.vscl.feature.news.domain.NewsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lista de avisos; Inicio usa el mismo ViewModel con `limit = 2`. */
class NewsViewModel(
    getLatestNotices: GetLatestNoticesUseCase,
    private val repository: NewsRepository,
    limit: Int? = null,
) : ViewModel() {

    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<NewsUiState> = combine(getLatestNotices(limit), refreshing, error) { notices, loading, err ->
        NewsUiState(isLoading = loading && notices.isEmpty(), notices = notices.map { it.toUi() }, error = err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NewsUiState())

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
