package ar.gob.santacruzdellago.vscl.feature.claims.detail

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimPhotos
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
        val vm = ClaimDetailViewModel("c1", repository, repository, clock)
        val state = vm.uiState.first { it.claim != null }
        assertEquals(DeadlineLight.GREEN, state.deadline)
        assertEquals(ClaimStatus.ASIGNADO, state.claim?.status)
    }

    @Test
    fun `un reclamo en la cola no tiene semaforo y se puede reintentar o descartar`() = runTest {
        repository.claims.value = listOf(claim("c1", syncState = SyncState.FAILED))
        repository.refreshResult = Result.failure(AppError.Network())
        val vm = ClaimDetailViewModel("c1", repository, repository, clock)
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

    private fun resolved(isMine: Boolean = true) =
        claim("c1", status = ClaimStatus.RESUELTO, isMine = isMine).copy(resolvedAt = CREATED)

    @Test
    fun `un reclamo resuelto trae el antes y despues, se califica y se puede reabrir`() = runTest {
        repository.claims.value = listOf(resolved())
        repository.photos = Result.success(ClaimPhotos(listOf("https://x/antes.jpg"), listOf("https://x/despues.jpg")))
        val vm = ClaimDetailViewModel("c1", repository, repository, clock)

        val state = vm.uiState.first { it.resolved?.photos != null }.resolved!!
        assertEquals(listOf("https://x/despues.jpg"), state.photos?.after)
        assertTrue(state.canRate)
        assertEquals(6, state.reopenDaysLeft)
        assertNull(state.rating.stars)

        vm.onStars(4)
        vm.onRatingComment("x".repeat(600))
        vm.onSendRating()
        assertEquals(Triple("c1", 4, "x".repeat(500)), repository.rated.single())
        assertTrue(vm.uiState.first { it.resolved?.rating?.isSaved == true }.resolved!!.rating.stars == 4)

        vm.onReopen("Se volvió a hundir")
        assertEquals("c1" to "Se volvió a hundir", repository.reopened.single())
    }

    @Test
    fun `sin estrellas no se envia y un error se muestra`() = runTest {
        repository.claims.value = listOf(resolved())
        val vm = ClaimDetailViewModel("c1", repository, repository, clock)
        vm.uiState.first { it.resolved != null }

        vm.onSendRating()
        assertTrue(repository.rated.isEmpty())

        repository.actionResult = Result.failure(AppError.Network())
        vm.onStars(9)
        assertNull(vm.uiState.value.resolved?.rating?.stars)
        vm.onStars(2)
        vm.onSendRating()
        val rating = vm.uiState.first { it.resolved?.error != null }.resolved!!.rating
        assertEquals(false, rating.isSaved)
    }

    @Test
    fun `quien se sumo ve el antes y despues pero no califica ni reabre`() = runTest {
        repository.claims.value = listOf(resolved(isMine = false))
        val vm = ClaimDetailViewModel("c1", repository, repository, clock)
        val state = vm.uiState.first { it.resolved != null }.resolved!!
        assertEquals(false, state.canRate)
        assertNull(state.reopenDaysLeft)
    }

    @Test
    fun `un reclamo abierto no tiene seccion de resuelto`() = runTest {
        repository.claims.value = listOf(claim("c1"))
        val vm = ClaimDetailViewModel("c1", repository, repository, clock)
        assertNull(vm.uiState.first { it.claim != null }.resolved)
    }
}
