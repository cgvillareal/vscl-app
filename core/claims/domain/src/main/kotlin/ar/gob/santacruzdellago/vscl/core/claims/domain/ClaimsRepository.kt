package ar.gob.santacruzdellago.vscl.core.claims.domain

import kotlinx.coroutines.flow.Flow

interface ClaimTypesRepository {
    fun observeTypes(): Flow<List<ClaimType>>

    suspend fun refresh(): Result<Unit>
}

interface ClaimsRepository {
    /** Propios y seguidos, incluidos los que esperan en la cola local. */
    fun observeClaims(): Flow<List<Claim>>

    fun observeClaim(id: String): Flow<Claim?>

    suspend fun refresh(): Result<Unit>

    /** Guarda en la cola local y agenda el envío (funciona sin conexión). Devuelve el id del reclamo. */
    suspend fun enqueue(draft: ClaimDraft): String

    suspend fun findNearby(typeId: Int, point: GeoPoint): Result<NearbyClaim?>

    suspend fun join(claimId: String, severity: ClaimSeverity?): Result<Unit>
}
