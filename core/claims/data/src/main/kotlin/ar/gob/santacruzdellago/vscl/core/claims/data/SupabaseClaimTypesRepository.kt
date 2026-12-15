package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.ClaimTypeDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimType
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimTypesRepository
import ar.gob.santacruzdellago.vscl.core.database.dao.ClaimDao
import ar.gob.santacruzdellago.vscl.core.network.safeRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer

/** Tipos de reclamo configurados por la municipalidad, con caché en Room para usar el formulario sin conexión. */
class SupabaseClaimTypesRepository(
    private val dao: ClaimDao,
    private val api: SupabaseApi,
    private val config: SupabaseConfig,
) : ClaimTypesRepository {

    override fun observeTypes(): Flow<List<ClaimType>> = dao.observeTypes().map { list -> list.map { it.toDomain() } }

    override suspend fun refresh(): Result<Unit> {
        if (!config.isConfigured) return notConfigured()
        return safeRequest {
            val types = api.selectPublic(
                "claim_types",
                mapOf(
                    "select" to COLUMNS,
                    "active" to "eq.true",
                    "order" to "sort_order",
                ),
                ListSerializer(ClaimTypeDto.serializer()),
            )
            dao.replaceTypes(types.map { it.toEntity() })
        }
    }

    private companion object {
        const val COLUMNS = "id,code,name,icon,photo_required,allowed_severities," +
            "severity_help,description_hint,urgent_action,sort_order"
    }
}
