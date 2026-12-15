package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ar.gob.santacruzdellago.vscl.core.database.VsclDatabase
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEventEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimPhotoEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimTypeEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ClaimDaoTest {

    @get:Rule
    val migrations = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), VsclDatabase::class.java)

    private lateinit var db: VsclDatabase
    private lateinit var dao: ClaimDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), VsclDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.claimDao()
    }

    @After
    fun tearDown() = db.close()

    private fun claim(
        id: String,
        syncState: String = "PENDING",
        createdAt: Long = 0,
        reference: String? = null,
        isMine: Boolean = true,
    ) =
        ClaimEntity(
            id = id, code = null, typeId = 2, typeName = "Bache", status = "RECIBIDO", severity = "MEDIA",
            reportedSeverity = "MEDIA", description = "Pozo en la esquina", lat = -31.37, lng = -64.52, address = null,
            reference = reference, contact = null, areaName = null, createdAt = createdAt, dueAt = null, isMine = isMine,
            syncState = syncState, rejection = null,
        )

    private fun event(id: Long, claimId: String) =
        ClaimEventEntity(id, claimId, "STATUS", "ASIGNADO", null, "MEDIA", "Obras Públicas", null, id)

    @Test
    fun `la cola guarda el reclamo con sus fotos y lo marca enviado sin cambiar el id`() = runTest {
        dao.enqueue(
            claim("a"),
            listOf(ClaimPhotoEntity(claimId = "a", localPath = "/f/1.jpg", remotePath = null, position = 0)),
        )
        assertEquals(listOf("a"), dao.pending().map { it.id })

        val photo = dao.photos("a").single()
        dao.setRemotePath(photo.id, "u/a/1.jpg")
        assertEquals("u/a/1.jpg", dao.photos("a").single().remotePath)
        dao.clearRemotePaths("a")
        assertNull(dao.photos("a").single().remotePath)

        dao.markSent("a", "R-2026-000001", "ASIGNADO", "Obras Públicas", 1_000)
        val sent = dao.observeClaim("a").first()!!
        assertEquals("SENT" to "R-2026-000001", sent.syncState to sent.code)
        assertEquals(emptyList<ClaimEntity>(), dao.pending())
    }

    @Test
    fun `un rechazo del servidor deja el reclamo fallido con el motivo`() = runTest {
        dao.enqueue(claim("a"), emptyList())
        dao.markFailed("a", "DAILY_LIMIT")
        assertEquals("FAILED", dao.observeClaim("a").first()!!.syncState)
        dao.markPending("a")
        assertEquals(listOf("a"), dao.pending().map { it.id })
        dao.markFailed("a", "DAILY_LIMIT")
        assertEquals("FAILED" to "DAILY_LIMIT", dao.observeClaim("a").first()!!.let { it.syncState to it.rejection })
        dao.delete("a")
        assertNull(dao.observeClaim("a").first())
    }

    @Test
    fun `reemplazar lo enviado no toca la cola y renueva el historial`() = runTest {
        dao.enqueue(claim("cola", createdAt = 3), emptyList())
        dao.replaceSent(
            listOf(claim("seguido", "SENT", 1, isMine = false), claim("propio", "SENT", 0), claim("b", "SENT", 2)),
            listOf(event(1, "seguido"), event(2, "b")),
        )
        dao.replaceSent(listOf(claim("b", "SENT", 2, reference = "frente a la plaza")), listOf(event(3, "b")))

        assertEquals(listOf("cola", "b", "propio"), dao.observeClaims().first().map { it.id })
        assertEquals("frente a la plaza", dao.sent().single { it.id == "b" }.reference)
        assertEquals(listOf(3L), dao.observeEvents("b").first().map { it.id })
    }

    @Test
    fun `los tipos se reemplazan y respetan el orden`() = runTest {
        fun type(id: Int, order: Int) =
            ClaimTypeEntity(id, "T$id", "Tipo $id", null, false, "BAJA,MEDIA", null, null, null, null, null, order)
        dao.replaceTypes(listOf(type(1, 2), type(2, 1)))
        assertEquals(listOf(2, 1), dao.observeTypes().first().map { it.id })
        dao.replaceTypes(listOf(type(3, 1)))
        assertEquals(listOf(3), dao.observeTypes().first().map { it.id })
    }

    @Test
    fun `las fotos se observan en orden`() = runTest {
        dao.enqueue(
            claim("a"),
            listOf(
                ClaimPhotoEntity(claimId = "a", localPath = "/f/2.jpg", remotePath = null, position = 1),
                ClaimPhotoEntity(claimId = "a", localPath = "/f/1.jpg", remotePath = null, position = 0),
            ),
        )
        assertEquals(listOf("/f/1.jpg", "/f/2.jpg"), dao.observePhotos("a").first().map { it.localPath })
    }

    @Test
    fun `migracion de la version 4 a la 5`() {
        migrations.createDatabase("migracion5.db", 4).close()
        migrations.runMigrationsAndValidate("migracion5.db", 5, true)
    }
}
