package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Sesión del personal: e-mail y contraseña (Supabase Auth). */
interface StaffAuthRepository {
    /** Perfil del personal con sesión; null sin sesión o si el usuario no es personal activo. */
    val profile: Flow<StaffProfile?>

    suspend fun signIn(email: String, password: String): Result<StaffProfile>

    suspend fun signOut()

    /** Vuelve a leer el perfil (rol o área pudieron cambiar). */
    suspend fun refreshProfile(): Result<StaffProfile?>
}

/** Evento del historial con lo que solo ve el personal. */
data class StaffEvent(val event: ClaimEvent, val actorName: String?, val internalNote: String?)

enum class PhotoKind { VECINO, CIERRE, MITIGACION }

/** Foto con URL firmada de corta duración (el bucket es privado). */
data class ClaimPhoto(val url: String, val kind: PhotoKind)

/** Bandeja y detalle del personal. */
interface AdminClaimsRepository {
    /** Bandeja del área (o de todas, según el rol), ya cargada. */
    fun observeInbox(): Flow<List<InboxClaim>>

    suspend fun refreshInbox(): Result<Unit>

    fun observeClaim(id: String): Flow<InboxClaim?>

    suspend fun history(id: String): Result<List<StaffEvent>>

    suspend fun photos(id: String): Result<List<ClaimPhoto>>
}

/** Acciones del personal: cada una es un RPC que valida rol y transición en el servidor. */
interface ClaimActionsRepository {
    suspend fun changeStatus(
        id: String,
        target: ClaimStatus,
        publicNote: String?,
        internalNote: String?,
        areaId: Int? = null,
    ): Result<Unit>

    suspend fun setSeverity(id: String, severity: ClaimSeverity, reason: String?): Result<Unit>

    suspend fun assign(id: String, userId: String): Result<Unit>

    suspend fun addNote(id: String, publicNote: String?, internalNote: String?): Result<Unit>

    suspend fun markMitigated(id: String, photo: LocalPhoto, note: String?): Result<Unit>

    suspend fun resolve(id: String, note: String, photo: LocalPhoto?): Result<Unit>
}

/** Personal y áreas, para asignar y derivar. */
interface StaffDirectoryRepository {
    suspend fun areaStaff(areaId: Int): Result<List<StaffMember>>

    suspend fun areas(): Result<List<Area>>
}

/** Métricas del tablero. */
interface DashboardRepository {
    suspend fun performance(from: Instant, to: Instant): Result<List<AreaPerformance>>
}
