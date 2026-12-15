package ar.gob.santacruzdellago.vscl.feature.digest.presentation

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestQuery
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestRepository
import ar.gob.santacruzdellago.vscl.feature.digest.domain.Ordinance
import ar.gob.santacruzdellago.vscl.feature.digest.domain.OrdinanceWarning
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class DigestViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Fake simple: recuerda la última consulta y filtra por año. */
    private class FakeDigestRepository : DigestRepository {
        val ordinances = MutableStateFlow(
            listOf(
                Ordinance(
                    "ord-490-2026",
                    490,
                    year = 2026,
                    title = "AUTORIZACIÓN AL D.E.M. A INSTALAR REDUCTORES",
                    url = "https://d/1",
                ),
                Ordinance(
                    id = "ord-470-2026",
                    number = 470,
                    year = 2026,
                    title = "VENTA DE BIENES",
                    url = "https://d/2",
                    labeledYear = 2020,
                    warnings = setOf(OrdinanceWarning.YEAR_MISMATCH),
                ),
                Ordinance(
                    "ord-192bis-2018",
                    192,
                    "BIS",
                    2018,
                    "COMODATO",
                    null,
                    warnings = setOf(OrdinanceWarning.BROKEN_LINK),
                ),
            ),
        )
        val queries = mutableListOf<DigestQuery>()
        var failNextRefresh = false

        override fun observe(query: DigestQuery, year: Int?): Flow<List<Ordinance>> {
            queries += query
            return ordinances.map { list ->
                list.filter { year == null || it.year == year }
                    .filter { query !is DigestQuery.ByNumber || it.number == query.number }
            }
        }
        override fun observeYears(): Flow<List<Int>> = flowOf(listOf(2026, 2018))
        override fun observeUpdatedOn(): Flow<LocalDate?> = flowOf(LocalDate.of(2026, 12, 14))
        override suspend fun refresh(): Result<Unit> = if (failNextRefresh) {
            failNextRefresh = false
            Result.failure(AppError.Network())
        } else {
            Result.success(Unit)
        }
    }

    private val repository = FakeDigestRepository()

    @Test
    fun `muestra todo con titulos en oracion, anios y fecha de actualizacion`() = runTest {
        DigestViewModel(repository).uiState.test {
            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(listOf(2026, 2018), state.years)
            assertEquals(LocalDate.of(2026, 12, 14), state.updatedOn)
            assertEquals("Autorización al D.E.M. a instalar reductores", state.items.first().title)
            assertEquals("ORD 192 BIS-2018", state.items.last().code)
            assertNull(state.items.last().url)
        }
    }

    @Test
    fun `el buscador interpreta la consulta y el anio filtra`() = runTest {
        val vm = DigestViewModel(repository)
        vm.uiState.test {
            vm.onQueryChange("470")
            assertEquals(listOf("ord-470-2026"), expectMostRecentItem().items.map { it.id })
            assertEquals(DigestQuery.ByNumber(470), repository.queries.last())

            vm.onQueryChange("poda arboles")
            expectMostRecentItem()
            assertEquals(DigestQuery.ByWords(listOf("poda", "arboles")), repository.queries.last())

            vm.onQueryChange("")
            vm.onYearSelect(2018)
            val byYear = expectMostRecentItem()
            assertEquals(2018, byYear.selectedYear)
            assertEquals(listOf("ord-192bis-2018"), byYear.items.map { it.id })

            vm.onYearSelect(null)
            assertEquals(3, expectMostRecentItem().items.size)
        }
    }

    @Test
    fun `sin red conserva lo guardado y avisa`() = runTest {
        repository.failNextRefresh = true
        val vm = DigestViewModel(repository)
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertNotNull(state.error)
            assertEquals(3, state.items.size)
            vm.refresh()
            assertNull(expectMostRecentItem().error)
        }
    }
}
