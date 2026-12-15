package ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AdminClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxFilter
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxSummary
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffProfile
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import java.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InboxItem(val claim: InboxClaim, val urgency: Urgency)

data class InboxUiState(
    val profile: StaffProfile? = null,
    val isLoading: Boolean = true,
    val items: List<InboxItem> = emptyList(),
    val summary: InboxSummary = InboxSummary(0, 0, 0),
    val filter: InboxFilter = InboxFilter(),
    val error: UiText? = null,
)

/** Bandeja (boceto 11): orden por severidad, vencimiento y vecinos sumados, con filtros. */
class InboxViewModel(
    private val claims: AdminClaimsRepository,
    private val auth: StaffAuthRepository,
    private val clock: Clock,
) : ViewModel() {
    private val filter = MutableStateFlow(InboxFilter())
    private val refreshing = MutableStateFlow(true)
    private val error = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<InboxUiState> = combine(
        claims.observeInbox(),
        auth.profile,
        filter,
        refreshing,
        error,
    ) { all, profile, currentFilter, loading, err ->
        val now = clock.instant()
        InboxUiState(
            profile = profile,
            isLoading = loading && all.isEmpty(),
            items = currentFilter.apply(all, now).map { InboxItem(it, it.urgency(now)) },
            summary = InboxSummary.of(all, now),
            filter = currentFilter,
            error = err,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InboxUiState())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            error.value = claims.refreshInbox().exceptionOrNull()?.toUiText()
            refreshing.value = false
        }
    }

    fun toggleSeverity(severity: ClaimSeverity) = filter.update {
        it.copy(severities = it.severities.toggle(severity))
    }

    fun toggleOverdue() = filter.update { it.copy(onlyOverdue = !it.onlyOverdue) }

    fun toggleUnassigned() = filter.update { it.copy(onlyUnassigned = !it.onlyUnassigned) }

    fun toggleUnconfirmed() = filter.update { it.copy(onlyUnconfirmed = !it.onlyUnconfirmed) }

    fun toggleClosed() = filter.update { it.copy(includeClosed = !it.includeClosed) }

    fun clearFilters() {
        filter.value = InboxFilter()
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
