package ar.gob.santacruzdellago.vscl.feature.claims.admin.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.StaffSignInException
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: UiText? = null,
    /** La app no tiene URL ni clave de Supabase: el login no puede funcionar. */
    val notConfigured: Boolean = false,
) {
    val canSubmit: Boolean get() = !isLoading && !notConfigured && '@' in email && password.isNotEmpty()
}

/** Login del personal. Al entrar, el perfil cambia en el repositorio y la app muestra la bandeja. */
class LoginViewModel(private val auth: StaffAuthRepository, configured: Boolean) : ViewModel() {
    private val state = MutableStateFlow(LoginUiState(notConfigured = !configured))
    val uiState: StateFlow<LoginUiState> = state.asStateFlow()

    fun onEmailChange(value: String) = state.update { it.copy(email = value.trim(), error = null) }

    fun onPasswordChange(value: String) = state.update { it.copy(password = value, error = null) }

    fun signIn() {
        val current = state.value
        if (!current.canSubmit) return
        state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val error = auth.signIn(current.email, current.password).exceptionOrNull()
            // Si entró, la pantalla se va; la contraseña no queda en memoria.
            state.update { it.copy(isLoading = false, password = "", error = error?.toLoginText()) }
        }
    }

    private fun Throwable.toLoginText(): UiText = when ((this as? StaffSignInException)?.reason) {
        StaffSignInException.Reason.INVALID_CREDENTIALS -> UiText.Resource(R.string.feature_claims_admin_login_invalid)
        StaffSignInException.Reason.NOT_STAFF -> UiText.Resource(R.string.feature_claims_admin_login_not_staff)
        StaffSignInException.Reason.NETWORK -> UiText.Resource(R.string.feature_claims_admin_login_network)
        null -> toUiText()
    }
}
