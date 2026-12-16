package ar.gob.santacruzdellago.vscl.feature.digest.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestQuery
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestRepository
import ar.gob.santacruzdellago.vscl.feature.digest.domain.Ordinance
import ar.gob.santacruzdellago.vscl.feature.digest.domain.OrdinanceWarning
import ar.gob.santacruzdellago.vscl.feature.digest.domain.TitleCase
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DigestUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val years: List<Int> = emptyList(),
    /** null = “Todos”. */
    val selectedYear: Int? = null,
    val items: List<OrdinanceUi> = emptyList(),
    val updatedOn: LocalDate? = null,
    val error: UiText? = null,
)

data class OrdinanceUi(
    val id: String,
    val code: String,
    val title: String,
    /** null si el sitio no tiene un enlace válido: la fila no ofrece abrir el PDF. */
    val url: String?,
    val warnings: Set<OrdinanceWarning>,
    val labeledYear: Int?,
)

internal fun Ordinance.toUi() = OrdinanceUi(id, code, TitleCase.sentence(title), url, warnings, labeledYear)

@OptIn(ExperimentalCoroutinesApi::class)
class DigestViewModel(private val repository: DigestRepository) : ViewModel() {

    private data class Filters(val query: String = "", val year: Int? = null)

    private val filters = MutableStateFlow(Filters())
    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)

    /** Room FTS responde en milisegundos: no hace falta esperar a que el vecino deje de escribir. */
    private val results = filters.flatMapLatest { repository.observe(DigestQuery.parse(it.query), it.year) }

    val uiState: StateFlow<DigestUiState> = combine(
        results,
        repository.observeYears(),
        repository.observeUpdatedOn(),
        combine(filters, refreshing, error, ::Triple),
    ) { ordinances, years, updatedOn, (f, loading, err) ->
        DigestUiState(
            isLoading = loading && years.isEmpty(),
            query = f.query,
            years = years,
            selectedYear = f.year,
            items = ordinances.map { it.toUi() },
            updatedOn = updatedOn,
            error = err,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DigestUiState())

    init {
        refresh()
    }

    fun onQueryChange(query: String) = filters.update { it.copy(query = query) }

    /** null = “Todos”. */
    fun onYearSelect(year: Int?) = filters.update { it.copy(year = year) }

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
