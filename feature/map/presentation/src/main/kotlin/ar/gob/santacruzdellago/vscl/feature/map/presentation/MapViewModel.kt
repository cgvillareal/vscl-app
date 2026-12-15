package ar.gob.santacruzdellago.vscl.feature.map.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapRepository
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class MapUiState(
    val isLoading: Boolean = true,
    /** Puntos visibles según los filtros. */
    val points: List<MapPoint> = emptyList(),
    val visibleKinds: Set<PlaceKind> = PlaceKind.entries.toSet(),
    val selected: MapPoint? = null,
)

/** [focusId]: lugar a destacar al abrir (desde “Ver en el mapa” de una ficha). */
class MapViewModel(focusId: String?, repository: MapRepository) : ViewModel() {

    private val visibleKinds = MutableStateFlow(PlaceKind.entries.toSet())
    private val selectedId = MutableStateFlow(focusId)

    val uiState: StateFlow<MapUiState> = combine(repository.observePoints(), visibleKinds, selectedId) {
            all,
            kinds,
            id,
        ->
        val points = all.filter { it.kind in kinds }
        MapUiState(
            isLoading = false,
            points = points,
            visibleKinds = kinds,
            selected = points.find { it.id == id },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MapUiState())

    /** Siempre queda al menos un tipo visible: ocultar todo dejaría un mapa vacío sin explicación. */
    fun onToggleKind(kind: PlaceKind) = visibleKinds.update { kinds ->
        when {
            kind !in kinds -> kinds + kind
            kinds.size > 1 -> kinds - kind
            else -> kinds
        }
    }

    fun onSelect(id: String) {
        selectedId.value = id
    }

    fun onDismiss() {
        selectedId.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
