package ar.gob.santacruzdellago.vscl.core.claims.data

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimDraft
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimType
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.PickedLocation
import ar.gob.santacruzdellago.vscl.core.claims.domain.SubmitRejection
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeClaimDao
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstClaimsRepositoryTest {

    private val supabase = FakeSupabase()
    private val dao = FakeClaimDao()
    private val files = FakeLocalFiles()
    private var scheduled = 0
    private val repository = repository(supabase.config)

    private fun repository(config: SupabaseConfig) =
        OfflineFirstClaimsRepository(dao, supabase.api, config, { scheduled++ }, files, supabase.clock)

    private val draft = ClaimDraft(
        localId = "c1",
        type = ClaimType(2, "BACHE", "Bache"),
        severity = ClaimSeverity.MEDIA,
        description = "  Pozo en la esquina  ",
        photos = listOf(LocalPhoto("/fotos/a.jpg"), LocalPhoto("/fotos/b.jpg")),
        location = PickedLocation(GeoPoint(-31.37, -64.52), 8f, "Av. Los Pinos 120"),
        reference = " ",
        contact = "vecina@example.org",
        consent = true,
    )

    @Test
    fun `encolar guarda el reclamo pendiente con sus fotos y agenda el envio`() = runTest {
        repository.observeClaims().test {
            assertEquals(emptyList<Any>(), awaitItem())
            assertEquals("c1", repository.enqueue(draft))
            val claim = awaitItem().single()
            assertEquals(SyncState.PENDING, claim.syncState)
            assertNull(claim.code)
            assertEquals("Pozo en la esquina", claim.description)
            assertEquals(Instant.parse("2026-12-15T12:00:00Z"), claim.createdAt)
        }
        assertEquals(listOf("/fotos/a.jpg", "/fotos/b.jpg"), dao.photos("c1").map { it.localPath })
        assertNull(dao.claims.value.getValue("c1").reference)
        assertEquals(1, scheduled)
    }

    @Test
    fun `refrescar trae propios y seguidos con su historial y conserva la ubicacion local`() = runTest {
        repository.enqueue(draft)
        dao.markSent("c1", "R-2026-000007", "ASIGNADO", null, null)
        supabase.on(
            "GET /rest/v1/citizen_claims",
            body = """[
              {"id":"c1","code":"R-2026-000007","type_id":2,"type_name":"Bache","area_name":"Obras Públicas",
               "status":"EN_CURSO","severity":"BAJA","reported_severity":"MEDIA","description":"Pozo en la esquina",
               "created_at":"2026-12-15T12:00:00.123456+00:00","due_at":"2026-12-30T12:00:00+00:00","is_mine":true},
              {"id":"c2","code":"R-2026-000003","type_id":1,"type_name":"Luminaria","status":"ASIGNADO",
               "severity":"MEDIA","reported_severity":"MEDIA","description":"Columna apagada",
               "created_at":"2026-12-10T09:00:00+00:00","is_mine":false}
            ]""",
        )
        supabase.on(
            "GET /rest/v1/claim_timeline",
            body = """[
              {"id":1,"claim_id":"c1","kind":"STATUS","to_status":"ASIGNADO","to_severity":"MEDIA",
               "area_name":"Obras Públicas","created_at":"2026-12-15T12:00:00+00:00"},
              {"id":5,"claim_id":"c1","kind":"SEVERITY","from_severity":"MEDIA","to_severity":"BAJA",
               "public_note":"No impide circular","created_at":"2026-12-15T15:00:00+00:00"}
            ]""",
        )

        assertTrue(repository.refresh().isSuccess)

        val call = supabase.callsTo("GET /rest/v1/claim_timeline").single()
        assertTrue(call.query, "claim_id=in.%28c1%2Cc2%29" in call.query || "claim_id=in.(c1,c2)" in call.query)
        val claim = repository.observeClaim("c1").first()!!
        assertEquals(ClaimStatus.EN_CURSO to ClaimSeverity.BAJA, claim.status to claim.severity)
        assertEquals("No impide circular", claim.timeline.last().publicNote)
        assertEquals(ClaimEvent.Kind.SEVERITY, claim.timeline.last().kind)
        assertEquals(-31.37, dao.claims.value.getValue("c1").lat!!, 0.0)
        assertEquals("vecina@example.org", dao.claims.value.getValue("c1").contact)
        assertEquals(listOf("c1", "c2"), repository.observeClaims().first().map { it.id })
        assertEquals(false, repository.observeClaims().first().last().isMine)
    }

    @Test
    fun `sin sesion no crea un usuario solo para refrescar`() = runTest {
        supabase.sessions.session = null
        assertTrue(repository.refresh().isSuccess)
        assertEquals(emptyList<Call>(), supabase.calls)
    }

    @Test
    fun `sin red el refresco falla con error de red y la cache sigue`() = runTest {
        repository.enqueue(draft)
        supabase.offline = true
        assertTrue(repository.refresh().exceptionOrNull() is AppError.Network)
        assertEquals(1, repository.observeClaims().first().size)
    }

    @Test
    fun `busca un reclamo abierto cercano y se suma`() = runTest {
        supabase.on(
            "POST /rest/v1/rpc/find_nearby_open_claim",
            body = """[{"id":"c9","code":"R-2026-000009","status":"ASIGNADO","severity":"ALTA","followers":2,
                "distance_m":23.4,"is_mine":false,"is_following":false}]""",
        )
        val nearby = repository.findNearby(2, GeoPoint(-31.37, -64.52)).getOrThrow()!!
        assertEquals("R-2026-000009" to 23.4, nearby.code to nearby.distanceMeters)

        supabase.on("POST /rest/v1/rpc/join_claim", body = "3")
        supabase.on("GET /rest/v1/citizen_claims", body = "[]")
        assertTrue(repository.join("c9", ClaimSeverity.ALTA).isSuccess)
        assertTrue(""""p_severity":"ALTA"""" in supabase.callsTo("POST /rest/v1/rpc/join_claim").single().body)

        supabase.on("POST /rest/v1/rpc/find_nearby_open_claim", body = "[]")
        assertNull(repository.findNearby(2, GeoPoint(-31.37, -64.52)).getOrThrow())
    }

    @Test
    fun `un reclamo rechazado se puede reintentar o descartar`() = runTest {
        repository.enqueue(draft)
        dao.markFailed("c1", "DAILY_LIMIT")
        assertEquals(SubmitRejection.DAILY_LIMIT, repository.observeClaim("c1").first()!!.rejection)

        repository.retry("c1")
        assertEquals(SyncState.PENDING, repository.observeClaim("c1").first()!!.syncState)
        assertEquals(2, scheduled)

        repository.discard("c1")
        assertNull(repository.observeClaim("c1").first())
        assertEquals(listOf("/fotos/a.jpg", "/fotos/b.jpg"), files.deleted)
    }

    @Test
    fun `sin proyecto configurado los reclamos quedan en la cola`() = runTest {
        val idle = repository(SupabaseConfig("", ""))
        idle.enqueue(draft)
        assertTrue(idle.refresh().isFailure)
        assertTrue(idle.join("c9", null).isFailure)
        assertNull(idle.findNearby(2, GeoPoint(0.0, 0.0)).getOrThrow())
        assertEquals(SyncState.PENDING, idle.observeClaims().first().single().syncState)
    }

    @Test
    fun `califica, reabre y trae el antes y despues`() = runTest {
        supabase.onNoContent("POST /rest/v1/rpc/rate_claim")
        supabase.on("GET /rest/v1/claim_timeline", body = "[]")
        supabase.on("POST /rest/v1/rpc/change_claim_status", body = "\"REABIERTO\"")
        supabase.on(
            "GET /rest/v1/citizen_claims",
            body = """[{"id":"c9","code":"R-2026-000009","type_id":2,"type_name":"Bache","status":"RESUELTO",
               "severity":"MEDIA","reported_severity":"MEDIA","description":"Pozo en la esquina",
               "created_at":"2026-12-01T12:00:00+00:00","resolved_at":"2026-12-14T10:00:00+00:00",
               "is_mine":true,"rating":4,"rating_comment":"Rápido"}]""",
        )

        assertTrue(repository.rate("c9", 4, "  Rápido  ").isSuccess)
        assertEquals(
            """{"p_claim_id":"c9","p_rating":4,"p_comment":"Rápido"}""",
            supabase.callsTo("POST /rest/v1/rpc/rate_claim").single().body,
        )
        val claim = repository.observeClaim("c9").first()!!
        assertEquals(4 to "Rápido", claim.rating to claim.ratingComment)
        assertEquals(Instant.parse("2026-12-14T10:00:00Z"), claim.resolvedAt)

        assertTrue(repository.reopen("c9", " ").isSuccess)
        assertEquals(
            """{"p_claim_id":"c9","p_to":"REABIERTO","p_public_note":null}""",
            supabase.callsTo("POST /rest/v1/rpc/change_claim_status").single().body,
        )

        supabase.on(
            "GET /rest/v1/claim_photos",
            body = """[{"path":"v/c9/1.jpg","kind":"VECINO"},{"path":"a/c9/fin.jpg","kind":"CIERRE"},
                {"path":"a/c9/valla.jpg","kind":"MITIGACION"}]""",
        )
        supabase.on(
            "POST /storage/v1/object/sign/claim-photos",
            body = """[{"path":"v/c9/1.jpg","signedURL":"/object/sign/claim-photos/v/c9/1.jpg?token=a"},
                {"path":"a/c9/fin.jpg","signedURL":"/object/sign/claim-photos/a/c9/fin.jpg?token=b"},
                {"path":"a/c9/valla.jpg","signedURL":"/object/sign/claim-photos/a/c9/valla.jpg?token=c"}]""",
        )
        val photos = repository.photos("c9").getOrThrow()
        assertEquals(
            listOf("https://demo.supabase.co/storage/v1/object/sign/claim-photos/v/c9/1.jpg?token=a"),
            photos.before,
        )
        assertEquals(1, photos.after.size)
        assertEquals("claim_id=eq.c9", supabase.callsTo("GET /rest/v1/claim_photos").single().query.split("&")[1])
    }
}
