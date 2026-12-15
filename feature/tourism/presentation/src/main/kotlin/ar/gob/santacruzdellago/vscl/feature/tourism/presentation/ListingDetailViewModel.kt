package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.TourismRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ListingDetailViewModel(listingId: String, repository: TourismRepository) : ViewModel() {

    val uiState: StateFlow<ListingDetailUiState> = repository.observeListing(listingId)
        .map { ListingDetailUiState(isLoading = false, listing = it?.toDetailUi(), notFound = it == null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ListingDetailUiState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
