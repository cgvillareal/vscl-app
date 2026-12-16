package ar.gob.santacruzdellago.vscl.feature.services.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetServicesUseCaseTest {

    private fun repository(services: List<MunicipalService>) = object : ServicesRepository {
        override fun observeServices(): Flow<List<MunicipalService>> = flowOf(services)
        override suspend fun refresh(): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun `agrupa en el orden emergencias, pagos y municipalidad sin grupos vacios`() = runTest {
        val services = listOf(
            MunicipalService("guardia", "Guardia Urbana", ServiceCategory.MUNICIPAL),
            MunicipalService("911", "Emergencias", ServiceCategory.EMERGENCY, phone = "911"),
            MunicipalService("registro", "Registro Civil", ServiceCategory.MUNICIPAL),
        )

        val grouped = GetServicesUseCase(repository(services))().first()

        assertEquals(listOf(ServiceCategory.EMERGENCY, ServiceCategory.MUNICIPAL), grouped.keys.toList())
        assertEquals(listOf("guardia", "registro"), grouped.getValue(ServiceCategory.MUNICIPAL).map { it.id })
    }
}
