package ar.gob.santacruzdellago.vscl.core.claims.data.push

import ar.gob.santacruzdellago.vscl.core.claims.data.FakeSupabase
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.notifications.PushApp
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseDeviceTokensTest {
    private val supabase = FakeSupabase().apply {
        routes["POST /rest/v1/rpc/register_device_token"] = { respond("", HttpStatusCode.NoContent) }
        routes["POST /rest/v1/rpc/unregister_device_token"] = { respond("", HttpStatusCode.NoContent) }
    }

    private fun tokens(token: String? = "fcm-1", app: PushApp = PushApp.VECINO, api: SupabaseApi = supabase.api) =
        SupabaseDeviceTokens(api, supabase.config, { token }, app)

    @Test
    fun `registra el token con la app`() = runTest {
        tokens(app = PushApp.GESTION).register()

        val call = supabase.callsTo("POST /rest/v1/rpc/register_device_token").single()
        assertEquals("""{"p_token":"fcm-1","p_app":"GESTION"}""", call.body)
        assertEquals("Bearer token", call.auth)
    }

    @Test
    fun `sin sesión no crea un usuario anónimo solo para registrar el teléfono`() = runTest {
        supabase.sessions.session = null
        tokens().register()
        assertTrue(supabase.calls.isEmpty())
    }

    @Test
    fun `sin Firebase configurado no hace nada`() = runTest {
        tokens(token = null).register()
        tokens(token = null).unregister()
        assertTrue(supabase.calls.isEmpty())
    }

    @Test
    fun `da de baja el token`() = runTest {
        tokens().unregister()
        assertEquals(
            """{"p_token":"fcm-1"}""",
            supabase.callsTo("POST /rest/v1/rpc/unregister_device_token").single().body,
        )
    }
}
