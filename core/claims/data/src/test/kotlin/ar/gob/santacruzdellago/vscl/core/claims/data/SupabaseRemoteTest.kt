package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.Session
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseException
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseRemoteTest {

    private val supabase = FakeSupabase()
    private val sessionJson =
        """{"access_token":"nuevo","refresh_token":"r2","expires_in":3600,"user":{"id":"anon-9"}}"""

    @Test
    fun `sin sesion crea un usuario anonimo una sola vez`() = runTest {
        supabase.sessions.session = null
        supabase.on("POST /auth/v1/signup", body = sessionJson)

        assertEquals("anon-9", supabase.api.userId())
        assertEquals("anon-9", supabase.api.userId())
        assertEquals(1, supabase.callsTo("POST /auth/v1/signup").size)
        assertEquals("{}", supabase.calls.single().body)
    }

    @Test
    fun `renueva el token vencido y, si ya no sirve, crea otro usuario`() = runTest {
        supabase.sessions.session = Session("viejo", "r1", 0, "vecino-1")
        supabase.on("POST /auth/v1/token", body = sessionJson)
        assertEquals("nuevo", supabase.auth.session().accessToken)
        assertEquals("grant_type=refresh_token", supabase.calls.single().query)

        supabase.sessions.session = Session("viejo", "r1", 0, "vecino-1")
        supabase.on(
            "POST /auth/v1/token",
            HttpStatusCode.BadRequest,
            """{"error_code":"refresh_token_not_found","msg":"Invalid"}""",
        )
        supabase.on("POST /auth/v1/signup", body = sessionJson)
        assertEquals("anon-9", supabase.auth.session().userId)
    }

    @Test
    fun `un 401 renueva la sesion y reintenta una vez`() = runTest {
        var first = true
        supabase.routes["POST /rest/v1/rpc/join_claim"] = {
            if (first) {
                first = false
                respond("""{"message":"JWT expired"}""", HttpStatusCode.Unauthorized)
            } else {
                respond("2", HttpStatusCode.OK)
            }
        }
        supabase.on("POST /auth/v1/token", body = sessionJson)

        val followers = supabase.api.rpc("join_claim", JsonObject(emptyMap()), Int.serializer())

        assertEquals(2, followers)
        assertEquals(
            listOf("Bearer token", "Bearer nuevo"),
            supabase.callsTo("POST /rest/v1/rpc/join_claim").map {
                it.auth
            },
        )
    }

    @Test
    fun `interpreta errores de PostgREST, Storage y Auth`() {
        val rpc = SupabaseException.parse(
            400,
            """{"code":"P0001","details":null,"hint":null,"message":"DAILY_LIMIT"}""",
        )
        assertTrue(rpc.isBusinessRule)
        assertEquals("DAILY_LIMIT", rpc.message)

        val storage = SupabaseException.parse(
            400,
            """{"statusCode":"409","error":"Duplicate","message":"The resource already exists"}""",
        )
        assertTrue(storage.isDuplicate)
        assertFalse(storage.isBusinessRule)

        val html = SupabaseException.parse(502, "<html>Bad gateway</html>")
        assertTrue(html.isServerError)
        assertEquals("HTTP 502", html.message)
    }

    @Test
    fun `la configuracion vacia no se usa`() {
        assertFalse(SupabaseConfig("", "").isConfigured)
        assertTrue(supabase.config.isConfigured)
    }
}
