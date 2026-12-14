package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.database.VsclDatabase
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SyncMetadataDaoTest {

    private lateinit var db: VsclDatabase
    private lateinit var dao: SyncMetadataDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), VsclDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.syncMetadataDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `upsert inserta y despues reemplaza el etag`() = runTest {
        assertNull(dao.get("accommodations.json"))

        dao.upsert(SyncMetadataEntity("accommodations.json", "\"v1\"", "2026-12-13", 1L))
        dao.upsert(SyncMetadataEntity("accommodations.json", "\"v2\"", "2026-12-14", 2L))

        assertEquals(
            SyncMetadataEntity("accommodations.json", "\"v2\"", "2026-12-14", 2L),
            dao.get("accommodations.json"),
        )
    }

    @Test
    fun `observe emite cada cambio`() = runTest {
        dao.observe("ordinances.json").test {
            assertNull(awaitItem())
            dao.upsert(SyncMetadataEntity("ordinances.json", null, "2026-12-14", 3L))
            assertEquals("2026-12-14", awaitItem()?.version)
        }
    }
}
