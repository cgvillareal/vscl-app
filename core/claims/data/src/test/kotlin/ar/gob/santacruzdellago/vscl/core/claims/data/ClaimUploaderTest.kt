package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimPhotoEntity
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeClaimDao
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClaimUploaderTest {

    private val supabase = FakeSupabase()
    private val dao = FakeClaimDao()
    private val files = FakeLocalFiles(mutableMapOf("/fotos/a.jpg" to byteArrayOf(1, 2, 3)))
    private val uploader = ClaimUploader(dao, supabase.api, supabase.config, files)

    private val submitOk = """[{"id":"c1","code":"R-2026-000007","status":"ASIGNADO",
        |"area_name":"Obras Públicas","due_at":"2026-12-22T12:00:00+00:00"}]
    """.trimMargin()

    private suspend fun enqueue(withPhoto: Boolean = true) {
        val claim = ClaimEntity(
            id = "c1", code = null, typeId = 2, typeName = "Bache", status = "RECIBIDO", severity = "ALTA",
            reportedSeverity = "ALTA", description = "Pozo que corta la calle", lat = -31.37, lng = -64.52,
            address = "Av. Los Pinos 120", reference = "frente a la escuela", contact = null, areaName = null,
            createdAt = 0, dueAt = null, isMine = true, syncState = "PENDING", rejection = null,
        )
        val photos = if (withPhoto) {
            listOf(
                ClaimPhotoEntity(claimId = "c1", localPath = "/fotos/a.jpg", remotePath = null, position = 0),
            )
        } else {
            emptyList()
        }
        dao.enqueue(claim, photos)
    }

    @Test
    fun `sube primero las fotos y despues el reclamo, y lo marca enviado`() = runTest {
        enqueue()
        supabase.on(
            "POST /storage/v1/object/claim-photos/vecino-1/c1/1.jpg",
            body = """{"Key":"claim-photos/vecino-1/c1/1.jpg"}""",
        )
        supabase.on("POST /rest/v1/rpc/submit_claim", body = submitOk)

        assertEquals(ClaimUploader.Outcome.DONE, uploader.uploadPending())

        assertEquals(
            listOf("POST /storage/v1/object/claim-photos/vecino-1/c1/1.jpg", "POST /rest/v1/rpc/submit_claim"),
            supabase.calls.map { "${it.method} ${it.path}" },
        )
        val body = Json.parseToJsonElement(supabase.callsTo("POST /rest/v1/rpc/submit_claim").single().body).jsonObject
        assertEquals("c1", body.getValue("p_id").jsonPrimitive.content)
        assertEquals("ALTA", body.getValue("p_severity").jsonPrimitive.content)
        assertEquals("vecino-1/c1/1.jpg", body.getValue("p_photo_paths").jsonArray.single().jsonPrimitive.content)
        val sent = dao.claims.value.getValue("c1")
        assertEquals(
            listOf("SENT", "R-2026-000007", "Obras Públicas"),
            listOf(sent.syncState, sent.code, sent.areaName),
        )
        assertEquals(java.time.Instant.parse("2026-12-22T12:00:00Z").toEpochMilli(), sent.dueAt)
    }

    @Test
    fun `sin red reintenta mas tarde y no vuelve a subir la foto ya subida`() = runTest {
        enqueue()
        supabase.on("POST /storage/v1/object/claim-photos/vecino-1/c1/1.jpg", body = "{}")
        supabase.routes["POST /rest/v1/rpc/submit_claim"] = { throw java.io.IOException("se cortó") }

        assertEquals(ClaimUploader.Outcome.RETRY, uploader.uploadPending())
        assertEquals("PENDING", dao.claims.value.getValue("c1").syncState)

        supabase.on("POST /rest/v1/rpc/submit_claim", body = submitOk)
        assertEquals(ClaimUploader.Outcome.DONE, uploader.uploadPending())
        assertEquals(1, supabase.callsTo("POST /storage/v1/object/claim-photos/vecino-1/c1/1.jpg").size)
    }

    @Test
    fun `una foto que ya estaba en el bucket se da por subida`() = runTest {
        enqueue()
        supabase.on(
            "POST /storage/v1/object/claim-photos/vecino-1/c1/1.jpg",
            HttpStatusCode.BadRequest,
            """{"statusCode":"409","error":"Duplicate","message":"The resource already exists"}""",
        )
        supabase.on("POST /rest/v1/rpc/submit_claim", body = submitOk)
        assertEquals(ClaimUploader.Outcome.DONE, uploader.uploadPending())
    }

    @Test
    fun `un rechazo de negocio deja el reclamo fallido con el motivo`() = runTest {
        enqueue(withPhoto = false)
        supabase.on(
            "POST /rest/v1/rpc/submit_claim",
            HttpStatusCode.BadRequest,
            """{"code":"P0001","message":"DAILY_LIMIT"}""",
        )

        assertEquals(ClaimUploader.Outcome.DONE, uploader.uploadPending())
        assertEquals("FAILED" to "DAILY_LIMIT", dao.claims.value.getValue("c1").let { it.syncState to it.rejection })
    }

    @Test
    fun `si el servidor no encuentra la foto se vuelve a subir`() = runTest {
        enqueue()
        supabase.on("POST /storage/v1/object/claim-photos/vecino-1/c1/1.jpg", body = "{}")
        supabase.on(
            "POST /rest/v1/rpc/submit_claim",
            HttpStatusCode.BadRequest,
            """{"code":"P0001","message":"PHOTO_NOT_UPLOADED"}""",
        )

        assertEquals(ClaimUploader.Outcome.RETRY, uploader.uploadPending())
        assertNull(dao.photos.value.single().remotePath)
    }

    @Test
    fun `errores del servidor reintentan y los desconocidos fallan`() = runTest {
        enqueue(withPhoto = false)
        supabase.on("POST /rest/v1/rpc/submit_claim", HttpStatusCode.ServiceUnavailable, "")
        assertEquals(ClaimUploader.Outcome.RETRY, uploader.uploadPending())

        supabase.on(
            "POST /rest/v1/rpc/submit_claim",
            HttpStatusCode.Forbidden,
            """{"code":"42501","message":"permission denied"}""",
        )
        assertEquals(ClaimUploader.Outcome.DONE, uploader.uploadPending())
        assertEquals("UNKNOWN", dao.claims.value.getValue("c1").rejection)
    }

    @Test
    fun `si la foto ya no esta en el telefono el reclamo falla`() = runTest {
        enqueue()
        files.contents.clear()
        assertEquals(ClaimUploader.Outcome.DONE, uploader.uploadPending())
        assertEquals("PHOTO_REQUIRED", dao.claims.value.getValue("c1").rejection)
    }

    @Test
    fun `sin proyecto configurado no envia nada`() = runTest {
        enqueue()
        val idle = ClaimUploader(dao, supabase.api, SupabaseConfig("", ""), files)
        assertEquals(ClaimUploader.Outcome.DONE, idle.uploadPending())
        assertEquals(emptyList<Call>(), supabase.calls)
    }
}
