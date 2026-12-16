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

    /** Vuelve a poner en la cola un reclamo que el servidor rechazó (por ejemplo, por el tope diario). */
    suspend fun retry(id: String)

    /** Borra del teléfono un reclamo que no se llegó a enviar. */
    suspend fun discard(id: String)
}

/** Reclamo resuelto (boceto 10): calificación, reapertura y antes y después. */
interface ResolvedClaimRepository {
    /** Califica un reclamo propio resuelto (1 a 5) con un comentario opcional. */
    suspend fun rate(id: String, rating: Int, comment: String?): Result<Unit>

    /** Reabre un reclamo propio resuelto hace menos de 7 días; [reason] es visible para el área. */
    suspend fun reopen(id: String, reason: String?): Result<Unit>

    /** Fotos del vecino (antes) y del cierre (después), con URLs firmadas de corta duración. */
    suspend fun photos(id: String): Result<ClaimPhotos>
}

/**
 * Derecho de supresión (Ley 25.326, art. 16). Borra la cuenta anónima del vecino, el contacto de sus
 * reclamos y todo lo guardado en el teléfono. Los reclamos siguen como registro municipal, sin vínculo
 * con la persona.
 */
interface PrivacyRepository {
    suspend fun deleteMyData(): Result<Unit>
}

/** URLs de las fotos de un reclamo para el antes y después (boceto 10). */
data class ClaimPhotos(val before: List<String>, val after: List<String>)

/**
 * Fotos del formulario: se reducen a 1600 px, se recomprimen en JPEG 80 % (sin EXIF ni ubicación)
 * y se guardan en el almacenamiento privado de la app hasta que se envía el reclamo.
 */
interface PhotoStore {
    /** [source] es la URI que devuelve el Photo Picker o la cámara. */
    suspend fun import(source: String): Result<LocalPhoto>

    suspend fun delete(photo: LocalPhoto)
}
