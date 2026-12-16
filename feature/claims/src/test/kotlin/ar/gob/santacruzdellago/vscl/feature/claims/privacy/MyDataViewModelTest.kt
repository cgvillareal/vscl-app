package ar.gob.santacruzdellago.vscl.feature.claims.privacy

import ar.gob.santacruzdellago.vscl.core.claims.domain.PrivacyRepository
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MyDataViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakePrivacy : PrivacyRepository {
        var calls = 0
        var result: Result<Unit> = Result.success(Unit)
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun deleteMyData(): Result<Unit> {
            calls++
            gate?.await()
            return result
        }
    }

    private val privacy = FakePrivacy()
    private val viewModel = MyDataViewModel(privacy)

    @Test
    fun `pide confirmacion antes de borrar`() {
        viewModel.askToDelete()
        assertTrue(viewModel.uiState.value.confirming)
        assertEquals(0, privacy.calls)

        viewModel.dismissConfirmation()
        assertFalse(viewModel.uiState.value.confirming)
        assertEquals(0, privacy.calls)
    }

    @Test
    fun `al confirmar borra y queda en listo`() {
        viewModel.askToDelete()
        viewModel.delete()

        val state = viewModel.uiState.value
        assertTrue(state.deleted)
        assertFalse(state.confirming)
        assertFalse(state.isDeleting)
        assertEquals(1, privacy.calls)
    }

    @Test
    fun `sin conexion muestra el error y se puede reintentar`() {
        privacy.result = Result.failure(AppError.Network(java.io.IOException()))
        viewModel.delete()
        assertEquals(AppError.Network(java.io.IOException()).toUiText(), viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.deleted)

        privacy.result = Result.success(Unit)
        viewModel.askToDelete()
        assertEquals(null, viewModel.uiState.value.error)
        viewModel.delete()
        assertTrue(viewModel.uiState.value.deleted)
        assertEquals(2, privacy.calls)
    }

    @Test
    fun `un segundo toque mientras borra no repite el pedido`() {
        privacy.gate = CompletableDeferred()
        viewModel.delete()
        assertTrue(viewModel.uiState.value.isDeleting)
        viewModel.delete()
        privacy.gate?.complete(Unit)
        assertEquals(1, privacy.calls)
        assertTrue(viewModel.uiState.value.deleted)
    }
}
