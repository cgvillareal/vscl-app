package ar.gob.santacruzdellago.vscl.feature.claims.list

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.claims.FakeClaimsRepository
import ar.gob.santacruzdellago.vscl.feature.claims.claim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClaimsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeClaimsRepository()

    @Test
    fun `separa los propios de los seguidos`() = runTest {
        repository.claims.value = listOf(claim("a"), claim("b", isMine = false))
        val vm = ClaimsViewModel(repository)
        val state = vm.uiState.first { !it.isLoading }
        assertEquals(listOf("a"), state.mine.map { it.id })
        assertEquals(listOf("b"), state.following.map { it.id })
        assertNull(state.error)
    }

    @Test
    fun `si falla el refresco muestra lo guardado con aviso`() = runTest {
        repository.claims.value = listOf(claim("a"))
        repository.refreshResult = Result.failure(AppError.Network())
        val vm = ClaimsViewModel(repository)
        val state = vm.uiState.first { it.error != null }
        assertEquals(1, state.mine.size)

        repository.refreshResult = Result.success(Unit)
        vm.refresh()
        assertTrue(vm.uiState.first { it.error == null }.mine.isNotEmpty())
    }
}
