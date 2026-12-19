package ar.gob.santacruzdellago.vscl.core.claims.domain

import kotlinx.coroutines.flow.Flow

/**
 * Consentimiento del vecino para que la municipalidad use la foto y la ubicación de sus reclamos
 * (Ley 25.326). Se pide expresamente la primera vez y se recuerda; al borrar los datos se olvida.
 */
interface ConsentStore {
    val accepted: Flow<Boolean>

    suspend fun accept()

    suspend fun clear()
}
