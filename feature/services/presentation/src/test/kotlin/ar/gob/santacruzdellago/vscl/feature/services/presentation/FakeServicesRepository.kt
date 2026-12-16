package ar.gob.santacruzdellago.vscl.feature.services.presentation

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.feature.services.domain.MunicipalService
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServicesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeServicesRepository : ServicesRepository {
    val services = MutableStateFlow<List<MunicipalService>>(emptyList())
    var failNextRefresh = false
    var refreshCalls = 0

    override fun observeServices(): Flow<List<MunicipalService>> = services

    override suspend fun refresh(): Result<Unit> {
        refreshCalls++
        return if (failNextRefresh) {
            failNextRefresh = false
            Result.failure(AppError.Network())
        } else {
            Result.success(Unit)
        }
    }
}
