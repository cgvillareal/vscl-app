package ar.gob.santacruzdellago.vscl.feature.claims.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.claims.domain.PrivacyRepository
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyDataUiState(
    val confirming: Boolean = false,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false,
    val error: UiText? = null,
)

/** “Tus datos”: qué se guarda y el borrado (Ley 25.326). Borrar pide confirmación y no se deshace. */
class MyDataViewModel(private val privacy: PrivacyRepository) : ViewModel() {

    private val state = MutableStateFlow(MyDataUiState())
    val uiState: StateFlow<MyDataUiState> = state.asStateFlow()

    fun askToDelete() = state.update { it.copy(confirming = true, error = null) }

    fun dismissConfirmation() = state.update { it.copy(confirming = false) }

    fun delete() {
        if (state.value.isDeleting || state.value.deleted) return
        state.update { it.copy(confirming = false, isDeleting = true, error = null) }
        viewModelScope.launch {
            val result = privacy.deleteMyData()
            state.update {
                it.copy(isDeleting = false, deleted = result.isSuccess, error = result.exceptionOrNull()?.toUiText())
            }
        }
    }
}
