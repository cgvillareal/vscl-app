package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingFilter
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.TourismRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TourismViewModel(private val repository: TourismRepository) : ViewModel() {

    private data class Filters(
        val tab: ListingType = ListingType.ACCOMMODATION,
        val query: String = "",
        val category: String? = null,
    )

    private val filters = MutableStateFlow(Filters())
    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<TourismUiState> = combine(
        repository.observeListings(ListingType.ACCOMMODATION),
        repository.observeListings(ListingType.GASTRONOMY),
        filters,
        refreshing,
        error,
    ) { accommodations, gastronomy, f, loading, err ->
        val source = if (f.tab == ListingType.ACCOMMODATION) accommodations else gastronomy
        TourismUiState(
            isLoading = loading && accommodations.isEmpty() && gastronomy.isEmpty(),
            tab = f.tab,
            query = f.query,
            accommodationCount = accommodations.size,
            gastronomyCount = gastronomy.size,
            categories = ListingFilter.categories(source),
            selectedCategory = f.category,
            items = ListingFilter.apply(source, f.query, f.category).map { it.toUi() },
            error = err,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TourismUiState())

    init {
        refresh()
    }

    /** Cambiar de pestaña limpia el rubro: los de gastronomía no aplican a alojamientos. */
    fun onTabChange(tab: ListingType) = filters.update {
        if (it.tab ==
            tab
        ) {
            it
        } else {
            it.copy(tab = tab, category = null)
        }
    }

    fun onQueryChange(query: String) = filters.update { it.copy(query = query) }

    /** Tocar el rubro elegido lo quita. */
    fun onCategoryToggle(category: String) =
        filters.update { it.copy(category = if (it.category == category) null else category) }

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
