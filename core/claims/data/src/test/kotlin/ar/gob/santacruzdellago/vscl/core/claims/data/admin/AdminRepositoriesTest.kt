package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.claims.data.FakeLocalFiles
import ar.gob.santacruzdellago.vscl.core.claims.data.FakeSupabase
import ar.gob.santacruzdellago.vscl.core.claims.data.push.DeviceTokens
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.Session
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseAuth
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseException
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionError
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionRejected
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.PhotoKind
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffRole
import io.ktor.http.HttpStatusCode
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryStaffProfileStore(var profile: StaffProfileDto? = null) : StaffProfileStore {
    override suspend fun load() = profile
    override suspend fun save(profile: StaffProfileDto?) {
        this.profile = profile
    }
}

class RecordingDeviceTokens : DeviceTokens {
    var unregistered = 0
    override suspend fun register() = Unit
    override suspend fun unregister() {
        unregistered++
    }
}

class AdminRepositoriesTest {
    private val supabase = FakeSupabase()
    private val auth =
        SupabaseAuth(supabase.client, supabase.config, supabase.sessions, supabase.clock, anonymous = false)
    private val api = SupabaseApi(supabase.client, supabase.config, auth)
    private val profiles = InMemoryStaffProfileStore()
    private val devices = RecordingDeviceTokens()
    private var tokenSchedules = 0
    private val staffAuth = SupabaseStaffAuthRepository(auth, api, profiles, devices) { tokenSchedules++ }
    private val files = FakeLocalFiles(mutableMapOf("/cache/valla.jpg" to byteArrayOf(1, 2)))
    private val inbox = SupabaseAdminClaimsRepository(api, supabase.clock)
    private val actions = SupabaseClaimActionsRepository(api, files, inbox, newId = { "foto-1" })
    private val directory = SupabaseGestionDirectory(api)

    private val profileJson =
        """[{"user_id":"vecino-1","display_name":"Ana Agente","role":"AGENTE","area_id":3,
           "area_name":"Obras Públicas"}]"""
    private val sessionJson =
        """{"access_token":"t","refresh_token":"r","expires_in":3600,"user":{"id":"vecino-1"}}"""
    private val claimJson = """
        [{"id":"c1","code":"R-2026-000123","type_id":3,"type_name":"Socavón","area_id":3,"area_name":"Obras Públicas",
          "status":"ASIGNADO","severity":"ALTA","reported_severity":"ALTA","severity_confirmed":false,
          "description":"Socavón que corta la calle","contact":"3541 610200","latitude":-31.37,"longitude":-64.51,
          "created_at":"2026-12-15T10:00:00+00:00","due_at":"2026-12-22T10:00:00.5+00:00",
          "mitigation_due_at":"2026-12-16T10:00:00+00:00","followers":3,"followers_max_severity":"MEDIA",
          "rating":4,"rating_comment":"Rápido"}]
    """.trimIndent()

    @Test
    fun `login del personal con e-mail guarda el perfil`() = runTest {
        supabase.sessions.session = null
        supabase.on("POST /auth/v1/token", body = sessionJson)
        supabase.on("POST /rest/v1/rpc/my_staff_profile", body = profileJson)

        val profile = staffAuth.signIn(" ana@vscl.gob.ar ", "secreta").getOrThrow()

        assertEquals(StaffRole.AGENTE, profile.role)
        assertEquals("grant_type=password", supabase.callsTo("POST /auth/v1/token").single().query)
        assertTrue("\"email\":\"ana@vscl.gob.ar\"" in supabase.callsTo("POST /auth/v1/token").single().body)
        assertEquals("Ana Agente", profiles.profile?.displayName)
        assertEquals(profile, staffAuth.profile.first())
        assertEquals("registra el teléfono para los avisos", 1, tokenSchedules)
    }

    @Test
    fun `credenciales inválidas, usuario que no es personal y sin red`() = runTest {
        supabase.sessions.session = null
        supabase.on("POST /auth/v1/token", HttpStatusCode.BadRequest, """{"error_code":"invalid_credentials"}""")
        assertEquals(
            StaffSignInException.Reason.INVALID_CREDENTIALS,
            (staffAuth.signIn("a@b.c", "x").exceptionOrNull() as StaffSignInException).reason,
        )

        supabase.on("POST /auth/v1/token", body = sessionJson)
        supabase.on("POST /rest/v1/rpc/my_staff_profile", body = "[]")
        assertEquals(
            StaffSignInException.Reason.NOT_STAFF,
            (staffAuth.signIn("vecino@b.c", "x").exceptionOrNull() as StaffSignInException).reason,
        )
        assertNull("no queda sesión", supabase.sessions.session)

        supabase.offline = true
        assertEquals(
            StaffSignInException.Reason.NETWORK,
            (staffAuth.signIn("a@b.c", "x").exceptionOrNull() as StaffSignInException).reason,
        )
        supabase.on("POST /auth/v1/token", HttpStatusCode.ServiceUnavailable, "{}")
        supabase.offline = false
        assertEquals(
            StaffSignInException.Reason.NETWORK,
            (staffAuth.signIn("a@b.c", "x").exceptionOrNull() as StaffSignInException).reason,
        )
    }

    @Test
    fun `al arrancar usa el perfil guardado y, sin sesión, pide login`() = runTest {
        profiles.profile = StaffProfileDto("vecino-1", "Ana", "SUPERVISOR", 3, "Obras Públicas")
        staffAuth.restore()
        assertEquals(StaffRole.SUPERVISOR, staffAuth.profile.first()?.role)

        supabase.sessions.session = null
        staffAuth.restore()
        assertNull(staffAuth.profile.first())
    }

    @Test
    fun `sin sesión el personal no crea usuarios anónimos y refrescar el perfil cierra la sesión`() = runTest {
        supabase.sessions.session = null
        profiles.profile = StaffProfileDto("vecino-1", "Ana", "AGENTE", 3, null)

        val error = staffAuth.refreshProfile().exceptionOrNull()

        assertTrue(error is SupabaseException && error.isNotSignedIn)
        assertTrue(supabase.callsTo("POST /auth/v1/signup").isEmpty())
        assertNull(profiles.profile)
        assertNull(staffAuth.profile.first())
    }

    @Test
    fun `si le sacaron el acceso, refrescar cierra la sesión`() = runTest {
        supabase.on("POST /rest/v1/rpc/my_staff_profile", body = "[]")
        assertNull(staffAuth.refreshProfile().getOrThrow())
        assertNull(supabase.sessions.session)

        supabase.sessions.session = Session("t", "r", Long.MAX_VALUE / 2, "vecino-1")
        supabase.on("POST /rest/v1/rpc/my_staff_profile", body = profileJson)
        assertEquals("Ana Agente", staffAuth.refreshProfile().getOrThrow()?.name)
        staffAuth.signOut()
        assertNull(supabase.sessions.session)
        assertEquals("cada cierre de sesión da de baja el teléfono", 2, devices.unregistered)
    }

    @Test
    fun `la bandeja trae abiertos y cerrados del último mes`() = runTest {
        supabase.on("GET /rest/v1/staff_claims", body = claimJson)

        inbox.observeInbox().test {
            assertEquals(emptyList<Any>(), awaitItem())
            inbox.refreshInbox().getOrThrow()
            val claim = awaitItem().single()
            assertEquals(ClaimSeverity.ALTA, claim.severity)
            assertEquals("3541 610200", claim.contact)
            assertEquals(Instant.parse("2026-12-22T10:00:00.5Z"), claim.dueAt)
            assertEquals(ClaimSeverity.MEDIA, claim.followersMaxSeverity)
            assertTrue(claim.mitigationPending)
            assertEquals(4 to "Rápido", claim.rating to claim.ratingComment)
        }
        val query = supabase.callsTo("GET /rest/v1/staff_claims").single().query
        assertTrue(
            query,
            "status.not.in.%28RESUELTO%2CRECHAZADO%29" in query || "status.not.in.(RESUELTO,RECHAZADO)" in query,
        )
        assertTrue(query, "2026-11-15T12:00:00Z" in query || "2026-11-15T12%3A00%3A00Z" in query)
        assertEquals("c1", inbox.observeClaim("c1").first()?.id)
    }

    @Test
    fun `historial y fotos con URL firmada`() = runTest {
        supabase.on(
            "GET /rest/v1/staff_claim_events",
            body = """[{"id":1,"kind":"NOTE","actor_name":"Ana","internal_note":"Llevar retro",
                "created_at":"2026-12-15T10:00:00+00:00"}]""",
        )
        supabase.on(
            "GET /rest/v1/claim_photos",
            body = """[{"path":"v/c1/1.jpg","kind":"VECINO"},{"path":"a/c1/x.jpg","kind":"CIERRE"}]""",
        )
        supabase.on(
            "POST /storage/v1/object/sign/claim-photos",
            body = """[{"path":"v/c1/1.jpg","signedURL":"/object/sign/claim-photos/v/c1/1.jpg?token=t"},
                       {"path":"a/c1/x.jpg","error":"not found","signedURL":null}]""",
        )

        val event = inbox.history("c1").getOrThrow().single()
        assertEquals("Llevar retro", event.internalNote)
        assertEquals("Ana", event.actorName)

        val photo = inbox.photos("c1").getOrThrow().single()
        assertEquals("https://demo.supabase.co/storage/v1/object/sign/claim-photos/v/c1/1.jpg?token=t", photo.url)
        assertEquals(PhotoKind.VECINO, photo.kind)
        assertTrue("\"expiresIn\":600" in supabase.callsTo("POST /storage/v1/object/sign/claim-photos").single().body)
    }

    @Test
    fun `cambiar estado manda el motivo y vuelve a leer el reclamo`() = runTest {
        supabase.on("POST /rest/v1/rpc/change_claim_status", body = "\"EN_ESPERA\"")
        supabase.on("GET /rest/v1/staff_claims", body = claimJson)

        actions.changeStatus("c1", ClaimStatus.EN_ESPERA, "  Faltan materiales ", " ", areaId = null).getOrThrow()

        assertEquals(
            """{"p_claim_id":"c1","p_to":"EN_ESPERA","p_public_note":"Faltan materiales"}""",
            supabase.callsTo("POST /rest/v1/rpc/change_claim_status").single().body,
        )
        assertTrue("id=eq.c1" in supabase.callsTo("GET /rest/v1/staff_claims").single().query)
        assertEquals("c1", inbox.observeClaim("c1").first()?.id)
    }

    @Test
    fun `los rechazos del servidor llegan como error de negocio`() = runTest {
        supabase.on(
            "POST /rest/v1/rpc/change_claim_status",
            HttpStatusCode.BadRequest,
            """{"code":"P0001","message":"REASON_REQUIRED"}""",
        )
        val error = actions.changeStatus("c1", ClaimStatus.RECHAZADO, null, null, areaId = null).exceptionOrNull()
        assertEquals(ActionError.REASON_REQUIRED, (error as ActionRejected).error)
        assertTrue(supabase.callsTo("GET /rest/v1/staff_claims").isEmpty())
    }

    @Test
    fun `zona asegurada sube la foto a la carpeta del agente y después llama al RPC`() = runTest {
        supabase.on("POST /storage/v1/object/claim-photos/vecino-1/c1/foto-1.jpg", body = "{}")
        supabase.onNoContent("POST /rest/v1/rpc/mark_mitigated") // returns void: 204 sin cuerpo
        supabase.on("GET /rest/v1/staff_claims", body = "[]")

        actions.markMitigated("c1", LocalPhoto("/cache/valla.jpg"), "Vallado").getOrThrow()

        assertEquals(
            listOf("POST /storage/v1/object/claim-photos/vecino-1/c1/foto-1.jpg", "POST /rest/v1/rpc/mark_mitigated"),
            supabase.calls.take(2).map { "${it.method} ${it.path}" },
        )
        assertTrue("\"p_photo_path\":\"vecino-1/c1/foto-1.jpg\"" in supabase.calls[1].body)
        assertEquals(listOf("/cache/valla.jpg"), files.deleted)
    }

    @Test
    fun `resolver sin foto, si la foto falla no se resuelve, y el resto de las acciones`() = runTest {
        supabase.on("POST /rest/v1/rpc/resolve_claim", body = "\"RESUELTO\"")
        supabase.on("POST /rest/v1/rpc/set_claim_severity", body = "\"MEDIA\"")
        supabase.onNoContent("POST /rest/v1/rpc/assign_claim") // returns void: 204 sin cuerpo
        supabase.onNoContent("POST /rest/v1/rpc/add_claim_note") // returns void: 204 sin cuerpo
        supabase.on("GET /rest/v1/staff_claims", body = "[]")

        actions.resolve("c1", "Se rellenó", photo = null).getOrThrow()
        assertEquals("""{"p_claim_id":"c1","p_note":"Se rellenó"}""", supabase.calls.first().body)

        assertTrue(actions.resolve("c1", "Listo", LocalPhoto("/no/existe.jpg")).isFailure)
        assertEquals(1, supabase.callsTo("POST /rest/v1/rpc/resolve_claim").size)

        actions.setSeverity("c1", ClaimSeverity.MEDIA, "No impide circular").getOrThrow()
        actions.assign("c1", "agente-2").getOrThrow()
        actions.addNote("c1", null, "Interna").getOrThrow()
        assertTrue("\"p_severity\":\"MEDIA\"" in supabase.callsTo("POST /rest/v1/rpc/set_claim_severity").single().body)
        assertTrue("\"p_assignee\":\"agente-2\"" in supabase.callsTo("POST /rest/v1/rpc/assign_claim").single().body)
        assertFalse("p_public_note" in supabase.callsTo("POST /rest/v1/rpc/add_claim_note").single().body)
    }

    @Test
    fun `personal del área, áreas y tablero`() = runTest {
        supabase.on(
            "POST /rest/v1/rpc/area_staff",
            body = """[{"user_id":"a1","display_name":"Ana","role":"AGENTE"}]""",
        )
        supabase.on("GET /rest/v1/areas", body = """[{"id":3,"name":"Obras Públicas"}]""")
        supabase.on(
            "POST /rest/v1/rpc/area_performance",
            body = """[{"area_id":3,"area_name":"Obras Públicas","open_count":24,"overdue_count":3,
                "high_open_count":2,"created_count":40,"resolved_count":30,"avg_resolution_days":9.4,
                "within_deadline_pct":87,"avg_rating":4.4}]""",
        )

        assertEquals("Ana", directory.areaStaff(3).getOrThrow().single().name)
        assertEquals("Obras Públicas", directory.areas().getOrThrow().single().name)
        val row = directory.performance(Instant.parse("2026-10-01T03:00:00Z"), Instant.parse("2026-11-01T03:00:00Z"))
            .getOrThrow().single()
        assertEquals(24, row.open)
        assertEquals(87.0, row.withinDeadlinePct!!, 0.0)
        assertNull(row.avgFirstResponseHours)
        assertEquals(
            """{"p_from":"2026-10-01T03:00:00Z","p_to":"2026-11-01T03:00:00Z"}""",
            supabase.callsTo("POST /rest/v1/rpc/area_performance").single().body,
        )
    }
}
