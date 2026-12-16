package ar.gob.santacruzdellago.vscl.flows

import ar.gob.santacruzdellago.vscl.core.testing.backend.BackendResponse
import ar.gob.santacruzdellago.vscl.core.testing.backend.FakeBackend
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive

/** Reclamo guardado en el Supabase simulado. */
data class StoredClaim(
    val id: String,
    val code: String,
    val typeId: Int,
    val typeName: String,
    val status: String,
    val severity: String,
    val description: String,
    val areaName: String = "Obras Públicas",
    val createdAt: String = "2026-12-15T12:00:00+00:00",
    val resolvedAt: String? = null,
    val rating: Int? = null,
)

/**
 * Supabase del vecino, con estado: lo que se envía con `submit_claim` aparece después en `citizen_claims`
 * y en su historial, como en el servidor real (sin RLS ni plazos: eso lo prueban los tests pgTAP).
 */
class VecinoBackend(private val backend: FakeBackend) {
    val claims: MutableList<StoredClaim> = CopyOnWriteArrayList()

    /** Sin red para el envío: el reclamo queda en la cola del teléfono. */
    var offline = false

    /** El servidor rechaza el envío con este error de `submit_claim` (p. ej. `DAILY_LIMIT`). */
    var rejectWith: String? = null

    init {
        backend.on("POST /auth/v1/signup", backend.sessionJson(USER_ID))
        backend.on("GET /rest/v1/claim_types", CLAIM_TYPES)
        backend.on("POST /rest/v1/rpc/find_nearby_open_claim", "[]")
        backend.onNoContent("POST /rest/v1/rpc/register_device_token")
        backend.on("GET /rest/v1/claim_photos", "[]")
        backend.on("POST /rest/v1/rpc/submit_claim") { call ->
            if (offline) throw IOException("sin red")
            rejectWith?.let { error ->
                return@on BackendResponse(
                    """{"code":"P0001","message":"$error","details":null,"hint":null}""",
                    io.ktor.http.HttpStatusCode.BadRequest,
                )
            }
            val body = call.json
            val claim = StoredClaim(
                id = body.getValue("p_id").jsonPrimitive.content,
                code = "R-2026-%06d".format(CODE_BASE + claims.size),
                typeId = body.getValue("p_type_id").jsonPrimitive.int,
                typeName = "Bache",
                status = "ASIGNADO",
                severity = body.getValue("p_severity").jsonPrimitive.content,
                description = body.getValue("p_description").jsonPrimitive.content,
            )
            claims += claim
            BackendResponse(
                """[{"id":"${claim.id}","code":"${claim.code}","status":"ASIGNADO","area_name":"${claim.areaName}",
                   "due_at":"2027-01-05T12:00:00+00:00"}]""",
            )
        }
        backend.on("GET /rest/v1/citizen_claims") { BackendResponse(claims.joinToString(",", "[", "]") { it.json() }) }
        backend.on("GET /rest/v1/claim_timeline") {
            BackendResponse(claims.mapIndexed { i, c -> c.timelineJson(i + 1L) }.joinToString(",", "[", "]"))
        }
        backend.onNoContent("POST /rest/v1/rpc/rate_claim")
        backend.on("POST /rest/v1/rpc/delete_my_data") {
            claims.clear()
            BackendResponse("", io.ktor.http.HttpStatusCode.NoContent)
        }
    }

    fun calls(route: String) = backend.callsTo(route)

    private fun StoredClaim.json() = """
        {"id":"$id","code":"$code","type_id":$typeId,"type_name":"$typeName","area_name":"$areaName",
         "status":"$status","severity":"$severity","reported_severity":"$severity","description":"$description",
         "created_at":"$createdAt","due_at":"2027-01-05T12:00:00+00:00","is_mine":true,
         "resolved_at":${resolvedAt?.let { "\"$it\"" } ?: "null"},"rating":${rating ?: "null"}}
    """.trimIndent()

    private fun StoredClaim.timelineJson(eventId: Long) = """
        {"id":$eventId,"claim_id":"$id","kind":"STATUS","to_status":"$status","area_name":"$areaName",
         "created_at":"$createdAt"}
    """.trimIndent()

    companion object {
        const val USER_ID = "vecina-de-prueba"
        private const val CODE_BASE = 123

        const val CLAIM_TYPES = """[
          {"id":1,"code":"LUMINARIA","name":"Luminaria","allowed_severities":["BAJA","MEDIA","ALTA"],"sort_order":1},
          {"id":2,"code":"BACHE","name":"Bache","allowed_severities":["BAJA","MEDIA","ALTA"],"sort_order":2},
          {"id":7,"code":"RUIDOS","name":"Ruidos molestos","allowed_severities":["BAJA","MEDIA"],"sort_order":7}
        ]"""
    }
}
