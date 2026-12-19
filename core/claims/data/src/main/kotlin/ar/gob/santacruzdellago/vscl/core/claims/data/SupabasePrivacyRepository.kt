package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseAuth
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.domain.ConsentStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.PrivacyRepository
import ar.gob.santacruzdellago.vscl.core.database.dao.ClaimDao
import ar.gob.santacruzdellago.vscl.core.network.safeRequest
import kotlinx.serialization.json.buildJsonObject

/**
 * Primero el servidor (`delete_my_data`): si falla, no se toca nada del teléfono y el vecino puede
 * reintentar. Después se borran los reclamos guardados, las fotos de la cola, la sesión y el consentimiento. Sin cuenta
 * creada (nunca envió un reclamo ni registró avisos) solo hay que limpiar el teléfono.
 */
internal class SupabasePrivacyRepository(
    private val config: SupabaseConfig,
    private val api: SupabaseApi,
    private val auth: SupabaseAuth,
    private val dao: ClaimDao,
    private val files: LocalFiles,
    private val consent: ConsentStore,
) : PrivacyRepository {

    override suspend fun deleteMyData(): Result<Unit> {
        if (config.isConfigured && auth.currentUserId() != null) {
            safeRequest { api.rpcUnit("delete_my_data", buildJsonObject {}) }.onFailure { return Result.failure(it) }
        }
        dao.allPhotos().forEach { files.delete(it.localPath) }
        dao.deleteAllClaims()
        auth.signOut()
        consent.clear()
        return Result.success(Unit)
    }
}
