package ar.gob.santacruzdellago.vscl.feature.news.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.feature.news.domain.NewsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class NoticeDetailViewModel(noticeId: String, repository: NewsRepository) : ViewModel() {

    val uiState: StateFlow<NoticeDetailUiState> = repository.observeNotice(noticeId)
        .map { notice ->
            NoticeDetailUiState(isLoading = false, notice = notice?.toDetailUi(), notFound = notice == null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NoticeDetailUiState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
