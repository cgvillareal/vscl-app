package ar.gob.santacruzdellago.vscl.feature.claims.detail

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.claims.CREATED
import ar.gob.santacruzdellago.vscl.feature.claims.FakeClaimsRepository
import ar.gob.santacruzdellago.vscl.feature.claims.claim
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClaimDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeClaimsRepository()
    private val clock = Clock.fixed(CREATED.plusSeconds(86_400), ZoneOffset.UTC)

    @Test
    fun `muestra el reclamo con el semaforo del plazo`() = runTest {
        repository.claims.value = listOf(claim("c1"))
        val vm = ClaimDetailViewModel("c1", repository, clock)
        val state = vm.uiState.first { it.claim != null }
        assertEquals(DeadlineLight.GREEN, state.deadline)
        assertEquals(ClaimStatus.ASIGNADO, state.claim?.status)
    }

    @Test
    fun `un reclamo en la cola no tiene semaforo y se puede reintentar o descartar`() = runTest {
        repository.claims.value = listOf(claim("c1", syncState = SyncState.FAILED))
        repository.refreshResult = Result.failure(AppError.Network())
        val vm = ClaimDetailViewModel("c1", repository, clock)
        val state = vm.uiState.first { it.claim != null }
        assertNull(state.deadline)
        assertTrue(state.error != null)

        vm.onRetry()
        assertEquals(listOf("c1"), repository.retried)
        vm.onClosed.test {
            vm.onDiscard()
            awaitItem()
        }
        assertEquals(listOf("c1"), repository.discarded)
        assertNull(vm.uiState.first { !it.isLoading }.claim)
    }
}
