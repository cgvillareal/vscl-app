package ar.gob.santacruzdellago.vscl.core.testing.backend

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Petición que recibió el backend, con el cuerpo ya leído. */
data class BackendCall(val method: String, val host: String, val path: String, val query: String, val body: String) {
    /** Cuerpo JSON de un RPC (`{"p_claim_id": …}`). */
    val json: JsonObject get() = Json.parseToJsonElement(body.ifBlank { "{}" }).jsonObject
}

/** Respuesta de una ruta: estado y cuerpo JSON. */
data class BackendResponse(val body: String = "", val status: HttpStatusCode = HttpStatusCode.OK)

/**
 * Internet simulado para los tests de UI en dispositivo: reemplaza el `HttpClientEngine` de Koin, así que
 * todo lo que usa el `HttpClient` de la app (Supabase, GitHub Pages, clima, Nominatim) pasa por acá. Cada
 * ruta (`POST /rest/v1/rpc/submit_claim`) responde lo que diga [on]; lo no configurado da 404, que la app ya
 * sabe mostrar. Los mapas (osmdroid) y las imágenes (Coil) usan su propio cliente y no pasan por acá.
 */
class FakeBackend {
    val calls: MutableList<BackendCall> = CopyOnWriteArrayList()
    private val routes = ConcurrentHashMap<String, (BackendCall) -> BackendResponse>()

    val engine = MockEngine { request ->
        val body = (request.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
        val call = BackendCall(
            method = request.method.value,
            host = request.url.host,
            path = request.url.encodedPath,
            query = request.url.encodedQuery,
            body = body,
        )
        calls += call
        val response =
            routes["${call.method} ${call.path}"]?.invoke(call) ?: BackendResponse("{}", HttpStatusCode.NotFound)
        respond(response.body, response.status, headersOf(HttpHeaders.ContentType, "application/json"))
    }

    fun on(route: String, handler: (BackendCall) -> BackendResponse) {
        routes[route] = handler
    }

    fun on(route: String, body: String) = on(route) { BackendResponse(body) }

    /** RPC `returns void`: PostgREST responde 204 sin cuerpo. */
    fun onNoContent(route: String) = on(route) { BackendResponse("", HttpStatusCode.NoContent) }

    fun callsTo(route: String): List<BackendCall> = calls.filter { "${it.method} ${it.path}" == route }

    fun reset() {
        calls.clear()
        routes.clear()
    }

    /** Sesión de GoTrue, para `signup` (vecino anónimo) o `token` (login del personal). */
    fun sessionJson(userId: String) = """
        {"access_token":"token-$userId","refresh_token":"refresh-$userId","expires_in":3600,
         "user":{"id":"$userId"}}
    """.trimIndent()

    companion object {
        /** URL de Supabase que usan los tests (nunca se resuelve: no sale de la app). */
        const val SUPABASE_URL = "https://vscl-test.supabase.co"
        const val SUPABASE_KEY = "sb_publishable_test"
    }
}
