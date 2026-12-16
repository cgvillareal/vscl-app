package ar.gob.santacruzdellago.vscl.gestion

import ar.gob.santacruzdellago.vscl.core.testing.backend.BackendResponse
import ar.gob.santacruzdellago.vscl.core.testing.backend.FakeBackend
import io.ktor.http.HttpStatusCode
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.json.jsonPrimitive

/** Reclamo de la bandeja en el Supabase simulado. */
data class InboxRow(
    val id: String,
    val code: String,
    val typeName: String,
    val status: String,
    val severity: String,
    val confirmed: Boolean,
    val description: String,
    val createdAt: String,
)

/**
 * Supabase del personal, con estado: las acciones (`change_claim_status`, `set_claim_severity`) cambian la fila
 * que después devuelve `staff_claims`. Las reglas de rol y transición las prueban los tests pgTAP y el dominio.
 */
class GestionBackend(private val backend: FakeBackend) {
    val rows = ConcurrentHashMap<String, InboxRow>()

    init {
        backend.on("POST /auth/v1/token") { call ->
            val ok = call.body.contains(EMAIL) && call.body.contains(PASSWORD)
            if (ok) {
                BackendResponse(backend.sessionJson(STAFF_ID))
            } else {
                BackendResponse(
                    """{"error":"invalid_grant","error_description":"Invalid login credentials"}""",
                    HttpStatusCode.BadRequest,
                )
            }
        }
        backend.on(
            "POST /rest/v1/rpc/my_staff_profile",
            """[{"user_id":"$STAFF_ID","display_name":"Sergio","role":"SUPERVISOR","area_id":3,
                "area_name":"Obras Públicas"}]""",
        )
        backend.onNoContent("POST /rest/v1/rpc/register_device_token")
        backend.onNoContent("POST /rest/v1/rpc/unregister_device_token")
        backend.on("GET /rest/v1/staff_claim_events", "[]")
        backend.on("GET /rest/v1/claim_photos", "[]")
        backend.on("GET /rest/v1/areas", """[{"id":3,"name":"Obras Públicas"}]""")
        backend.on(
            "POST /rest/v1/rpc/area_staff",
            """[{"user_id":"$STAFF_ID","display_name":"Sergio","role":"SUPERVISOR"}]""",
        )
        backend.on("GET /rest/v1/staff_claims") { call ->
            val only = Regex("id=eq\\.([^&]+)").find(call.query)?.groupValues?.get(1)
            val list = rows.values.filter { only == null || it.id == only }
            BackendResponse(list.joinToString(",", "[", "]") { it.json() })
        }
        backend.on("POST /rest/v1/rpc/change_claim_status") { call ->
            val id = call.json.getValue("p_claim_id").jsonPrimitive.content
            rows.computeIfPresent(id) { _, row -> row.copy(status = call.json.getValue("p_to").jsonPrimitive.content) }
            BackendResponse("{}")
        }
        backend.on("POST /rest/v1/rpc/set_claim_severity") { call ->
            val id = call.json.getValue("p_claim_id").jsonPrimitive.content
            rows.computeIfPresent(id) { _, row ->
                row.copy(severity = call.json.getValue("p_severity").jsonPrimitive.content, confirmed = true)
            }
            BackendResponse("{}")
        }
    }

    fun add(row: InboxRow) {
        rows[row.id] = row
    }

    fun calls(route: String) = backend.callsTo(route)

    private fun InboxRow.json() = """
        {"id":"$id","code":"$code","type_id":2,"type_name":"$typeName","area_id":3,"area_name":"Obras Públicas",
         "status":"$status","severity":"$severity","reported_severity":"$severity","severity_confirmed":$confirmed,
         "description":"$description","contact":"351 555-1234","latitude":-31.3702,"longitude":-64.5175,
         "created_at":"$createdAt","due_at":"2027-01-05T12:00:00+00:00","followers":0}
    """.trimIndent()

    companion object {
        const val STAFF_ID = "supervisor-de-prueba"
        const val EMAIL = "sergio@example.org"
        const val PASSWORD = "clave-de-prueba"
    }
}
