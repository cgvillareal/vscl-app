package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.Area
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AreaPerformance
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffDirectoryRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffMember
import java.time.Instant
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Personal, áreas y métricas: lecturas sin caché (cambian poco y se piden al abrir cada diálogo). */
class SupabaseGestionDirectory(private val api: SupabaseApi) :
    StaffDirectoryRepository,
    DashboardRepository {

    override suspend fun areaStaff(areaId: Int): Result<List<StaffMember>> = runCatchingSupabase {
        api.rpc("area_staff", buildJsonObject { put("p_area_id", areaId) }, ListSerializer(StaffMemberDto.serializer()))
            .map { it.toDomain() }
    }

    override suspend fun areas(): Result<List<Area>> = runCatchingSupabase {
        api.selectPublic(
            "areas",
            mapOf("select" to "id,name", "active" to "eq.true", "order" to "name.asc"),
            ListSerializer(AreaDto.serializer()),
        ).map { it.toDomain() }
    }

    override suspend fun performance(from: Instant, to: Instant): Result<List<AreaPerformance>> = runCatchingSupabase {
        val body = buildJsonObject {
            put("p_from", from.toString())
            put("p_to", to.toString())
        }
        api.rpc("area_performance", body, ListSerializer(AreaPerformanceDto.serializer())).map { it.toDomain() }
    }
}
