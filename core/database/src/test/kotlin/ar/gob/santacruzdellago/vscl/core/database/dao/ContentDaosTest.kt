package ar.gob.santacruzdellago.vscl.core.database.dao

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ar.gob.santacruzdellago.vscl.core.database.VsclDatabase
import ar.gob.santacruzdellago.vscl.core.database.entity.HolidayEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ListingEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.NoticeEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ServiceEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.WeatherEntity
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
class ContentDaosTest {

    @get:Rule
    val migrations = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), VsclDatabase::class.java)

    private lateinit var db: VsclDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), VsclDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    private fun service(id: String, position: Int) =
        ServiceEntity(id, id, "MUNICIPAL", null, null, null, null, null, pending = true, position = position)

    @Test
    fun `servicios se reemplazan completos y respetan el orden curado`() = runTest {
        val dao = db.serviceDao()
        dao.replaceAll(listOf(service("b", 1), service("a", 0)))
        dao.replaceAll(listOf(service("c", 1), service("a", 0)))
        assertEquals(listOf("a", "c"), dao.observeAll().first().map { it.id })
    }

    @Test
    fun `avisos por id`() = runTest {
        val dao = db.noticeDao()
        dao.replaceAll(listOf(NoticeEntity("aviso", "Aviso", "Texto", "[]", "2026-06", 0)))
        assertEquals("Aviso", dao.observeById("aviso").first()?.title)
        assertNull(dao.observeById("otro").first())
    }

    @Test
    fun `el clima es una sola fila`() = runTest {
        val dao = db.weatherDao()
        dao.upsert(WeatherEntity(temperatureC = 10.0, weatherCode = 0, isDay = true, observedAt = "2026-12-14T08:00"))
        dao.upsert(WeatherEntity(temperatureC = 24.0, weatherCode = 3, isDay = true, observedAt = "2026-12-14T15:00"))
        assertEquals(24.0, dao.observe().first()!!.temperatureC, 0.0)
    }

    @Test
    fun `feriados desde una fecha y por anio`() = runTest {
        val dao = db.holidayDao()
        dao.replaceYear(
            2026,
            listOf(
                HolidayEntity("2026-11-20", 2026, "Soberanía Nacional", "trasladable"),
                HolidayEntity("2026-12-08", 2026, "Inmaculada Concepción", "inamovible"),
                HolidayEntity("2026-07-09", 2026, "Independencia", "inamovible"),
            ),
        )
        assertEquals(3, dao.countByYear(2026))
        assertEquals(listOf("2026-11-20", "2026-12-08"), dao.observeFrom("2026-11-20").first().map { it.date })
    }

    @Test
    fun `migra de la version 1 a la 2`() {
        migrations.createDatabase("migracion.db", 1).close()
        migrations.runMigrationsAndValidate("migracion.db", 2, true)
    }

    @Test
    fun `migra de la version 2 a la 3`() {
        migrations.createDatabase("migracion3.db", 2).close()
        migrations.runMigrationsAndValidate("migracion3.db", 3, true)
    }

    private fun listing(id: String, type: String, position: Int, lat: Double? = null) = ListingEntity(
        id = id, type = type, name = id, license = "1", categories = "", imageUrl = null, phone = null,
        whatsapp = null, mapsUrl = null, instagram = null, facebook = null, website = null, email = null,
        lat = lat, lng = lat?.let { -64.5 }, warnings = "", position = position,
    )

    @Test
    fun `fichas por tipo, por id y solo las ubicadas para el mapa`() = runTest {
        val dao = db.listingDao()
        dao.replaceType(
            "ACCOMMODATION",
            listOf(listing("a2", "ACCOMMODATION", 1, -31.37), listing("a1", "ACCOMMODATION", 0)),
        )
        dao.replaceType("GASTRONOMY", listOf(listing("g1", "GASTRONOMY", 0, -31.36)))

        assertEquals(listOf("a1", "a2"), dao.observeByType("ACCOMMODATION").first().map { it.id })
        assertEquals("g1", dao.observeById("g1").first()?.id)
        assertEquals(listOf("a2", "g1"), dao.observeLocated().first().map { it.id })

        dao.replaceType("GASTRONOMY", emptyList())
        assertEquals(listOf("a1", "a2"), dao.observeByType("ACCOMMODATION").first().map { it.id })
        assertEquals(emptyList<String>(), dao.observeByType("GASTRONOMY").first().map { it.id })
    }
}
