package ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AreaPerformance
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardPeriod
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardTotals
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffProfile
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import java.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val period: DashboardPeriod,
    val profile: StaffProfile? = null,
    val isLoading: Boolean = true,
    val rows: List<AreaPerformance> = emptyList(),
    val totals: DashboardTotals = DashboardTotals.of(emptyList()),
    val error: UiText? = null,
    val canGoNext: Boolean = false,
) {
    /** Más lento primero: es lo que hay que mirar (boceto 13). */
    val byResolution: List<AreaPerformance> get() = rows.sortedBy { it.avgResolutionDays ?: Double.MAX_VALUE }
}

/** Tablero (boceto 13): totales del mes y tiempos por área, de la función `area_performance`. */
class DashboardViewModel(
    private val repository: DashboardRepository,
    auth: StaffAuthRepository,
    private val clock: Clock,
) : ViewModel() {
    private val current = DashboardPeriod.current(clock.instant().atZone(DashboardPeriod.ZONE).toLocalDate())
    private val state = MutableStateFlow(DashboardUiState(period = current))
    val uiState: StateFlow<DashboardUiState> = state.asStateFlow()
    private var loading: Job? = null

    init {
        viewModelScope.launch { auth.profile.collect { profile -> state.update { it.copy(profile = profile) } } }
        load(current)
    }

    fun previous() = load(state.value.period.previous())

    fun next() {
        if (state.value.canGoNext) load(state.value.period.next())
    }

    fun retry() = load(state.value.period)

    private fun load(period: DashboardPeriod) {
        loading?.cancel()
        state.update {
            it.copy(period = period, isLoading = true, error = null, canGoNext = period.month < current.month)
        }
        loading = viewModelScope.launch {
            repository.performance(period.from, period.to)
                .onSuccess { rows ->
                    state.update { it.copy(isLoading = false, rows = rows, totals = DashboardTotals.of(rows)) }
                }
                .onFailure { error -> state.update { it.copy(isLoading = false, error = error.toUiText()) } }
        }
    }
}
