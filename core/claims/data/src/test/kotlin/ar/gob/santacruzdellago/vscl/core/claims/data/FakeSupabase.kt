package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.Session
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SessionStore
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseAuth
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class InMemorySessionStore(var session: Session? = null) : SessionStore {
    override suspend fun load() = session
    override suspend fun save(session: Session?) {
        this.session = session
    }
}

class FakeLocalFiles(val contents: MutableMap<String, ByteArray> = mutableMapOf()) : LocalFiles {
    val deleted = mutableListOf<String>()
    override fun read(path: String): ByteArray = contents[path] ?: throw java.io.FileNotFoundException(path)
    override fun delete(path: String) {
        deleted += path
    }
}

/** Petición recibida, con el cuerpo ya leído. */
data class Call(val method: String, val path: String, val query: String, val body: String, val auth: String?)

/**
 * Supabase en memoria: cada ruta (`POST /rest/v1/rpc/submit_claim`) responde con lo que diga
 * [routes]; lo no configurado da 404. [offline] simula que no hay red.
 */
class FakeSupabase(now: Instant = Instant.parse("2026-12-15T12:00:00Z")) {
    val calls = mutableListOf<Call>()
    val routes = mutableMapOf<String, MockRequestHandleScope.(HttpRequestData) -> HttpResponseData>()
    var offline = false
    val config = SupabaseConfig("https://demo.supabase.co/", "sb_publishable_demo")
    val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)
    val sessions = InMemorySessionStore(Session("token", "refresh", now.epochSecond + 3_600, "vecino-1"))

    private val engine = MockEngine { request ->
        if (offline) throw IOException("sin red")
        val body = (request.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
        val path = request.url.encodedPath
        calls +=
            Call(request.method.value, path, request.url.encodedQuery, body, request.headers[HttpHeaders.Authorization])
        val route = routes["${request.method.value} $path"] ?: return@MockEngine respond("{}", HttpStatusCode.NotFound)
        route(request)
    }

    val client = HttpClientFactory.create(engine, NetworkConfig())
    val auth = SupabaseAuth(client, config, sessions, clock)
    val api = SupabaseApi(client, config, auth)

    fun on(route: String, status: HttpStatusCode = HttpStatusCode.OK, body: String) {
        routes[route] = { respond(body, status, headersOf(HttpHeaders.ContentType, "application/json")) }
    }

    /** RPC `returns void`: PostgREST responde 204 sin cuerpo. */
    fun onNoContent(route: String) {
        routes[route] = { respond("", HttpStatusCode.NoContent) }
    }

    fun callsTo(route: String) = calls.filter { "${it.method} ${it.path}" == route }
}
