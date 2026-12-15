package ar.gob.santacruzdellago.vscl.feature.services.presentation

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.common.R as CommonR
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.services.domain.GetServicesUseCase
import ar.gob.santacruzdellago.vscl.feature.services.domain.MunicipalService
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServiceCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ServicesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeServicesRepository()
    private fun viewModel() = ServicesViewModel(GetServicesUseCase(repository), repository)

    private val municipalidad = MunicipalService(
        id = "municipalidad",
        name = "Municipalidad",
        category = ServiceCategory.MUNICIPAL,
        phone = "+543541684159",
        whatsapp = "+5493541684159",
    )
    private val guardia = MunicipalService(
        id = "guardia-urbana",
        name = "Guardia Urbana",
        category = ServiceCategory.MUNICIPAL,
        phone = "+540000000000",
        pending = true,
    )

    @Test
    fun `muestra los servicios guardados agrupados y refresca al abrir`() = runTest {
        repository.services.value =
            listOf(municipalidad, MunicipalService("911", "Emergencias", ServiceCategory.EMERGENCY, phone = "911"))
        val vm = viewModel()
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(
                listOf(ServiceCategory.EMERGENCY, ServiceCategory.MUNICIPAL),
                state.sections.map {
                    it.category
                },
            )
            assertNull(state.error)
        }
        assertEquals(1, repository.refreshCalls)
    }

    @Test
    fun `un servicio pendiente no ofrece acciones`() = runTest {
        repository.services.value = listOf(guardia)
        viewModel().uiState.test {
            val item = expectMostRecentItem().sections.single().items.single()
            assertNull(item.phone)
            assertEquals(true, item.pending)
        }
    }

    @Test
    fun `si falla el refresco muestra el aviso y conserva los datos`() = runTest {
        repository.services.value = listOf(municipalidad)
        repository.failNextRefresh = true
        val vm = viewModel()
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(UiText.Resource(CommonR.string.core_common_error_network), state.error)
            assertEquals(1, state.sections.single().items.size)

            vm.refresh()
            assertNull(expectMostRecentItem().error)
        }
    }

    @Test
    fun `sin datos guardados y sin red no queda cargando para siempre`() = runTest {
        repository.failNextRefresh = true
        viewModel().uiState.test {
            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(emptyList<ServiceSectionUi>(), state.sections)
        }
    }
}
