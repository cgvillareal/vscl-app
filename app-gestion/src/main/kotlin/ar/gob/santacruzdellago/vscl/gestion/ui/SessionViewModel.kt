package ar.gob.santacruzdellago.vscl.gestion.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.SupabaseStaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffProfile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState

    data object SignedOut : SessionState

    data class SignedIn(val profile: StaffProfile) : SessionState
}

/**
 * Decide entre login y bandeja. Al abrir usa el perfil guardado (funciona sin conexión) y después
 * lo confirma con el servidor: si le sacaron el acceso, vuelve al login.
 */
class SessionViewModel(private val auth: SupabaseStaffAuthRepository) : ViewModel() {
    val state: StateFlow<SessionState> = auth.profile
        .map { profile -> profile?.let(SessionState::SignedIn) ?: SessionState.SignedOut }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    init {
        viewModelScope.launch {
            auth.restore()
            if (state.value !is SessionState.SignedOut) auth.refreshProfile()
        }
    }
}
