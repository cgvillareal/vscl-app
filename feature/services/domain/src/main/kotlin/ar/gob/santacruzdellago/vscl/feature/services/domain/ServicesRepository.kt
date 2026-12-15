package ar.gob.santacruzdellago.vscl.feature.services.domain

import kotlinx.coroutines.flow.Flow

interface ServicesRepository {
    /** Siempre desde la base local (fuente única de verdad). */
    fun observeServices(): Flow<List<MunicipalService>>

    /** Trae `services.json` si cambió. Si falla, lo guardado sigue disponible. */
    suspend fun refresh(): Result<Unit>
}
