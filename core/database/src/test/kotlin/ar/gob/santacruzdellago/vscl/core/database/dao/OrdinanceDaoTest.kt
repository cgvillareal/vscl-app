package ar.gob.santacruzdellago.vscl.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ar.gob.santacruzdellago.vscl.core.database.VsclDatabase
import ar.gob.santacruzdellago.vscl.core.database.entity.OrdinanceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OrdinanceDaoTest {

    @get:Rule
    val migrations = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), VsclDatabase::class.java)

    private lateinit var db: VsclDatabase
    private lateinit var dao: OrdinanceDao

    @Before
    fun setUp() {
        db =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), VsclDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        dao = db.ordinanceDao()
    }

    @After
    fun tearDown() = db.close()

    private fun ord(number: Int, year: Int, title: String, suffix: String? = null) = OrdinanceEntity(
        id = "ord-$number${suffix.orEmpty().lowercase()}-$year",
        number = number,
        suffix = suffix,
        year = year,
        title = title,
        url = null,
        labeledYear = null,
        warnings = "",
    )

    private val digest = listOf(
        ord(490, 2026, "AUTORIZACIÓN AL D.E.M. A INSTALAR REDUCTORES DE VELOCIDAD"),
        ord(470, 2026, "AUTORIZACION AL D.E.M PARA LA VENTA DE BIENES DE USO"),
        ord(192, 2018, "ENTREGASE EN COMODATO A LA POLICIA RODADOS VARIOS.", suffix = "BIS"),
        ord(192, 2018, "REGIMEN DE PODA DE ARBOLES"),
        ord(301, 2021, "PODA Y ERRADICACION DE ESPECIES"),
    )

    @Test
    fun `lista por anio, mas nuevas primero, y los anios disponibles`() = runTest {
        dao.replaceAll(digest)

        assertEquals(listOf(490, 470, 301, 192, 192), dao.observe(null).first().map { it.number })
        assertEquals(listOf(null, "BIS"), dao.observe(2018).first().map { it.suffix })
        assertEquals(listOf(2026, 2021, 2018), dao.observeYears().first())
    }

    @Test
    fun `busca por prefijo sin tildes ni mayusculas y combina con el anio`() = runTest {
        dao.replaceAll(digest)

        assertEquals(listOf(490, 470), dao.search("autorizacion*", null).first().map { it.number })
        assertEquals(listOf(301, 192), dao.search("pod*", null).first().map { it.number })
        assertEquals(listOf(192), dao.search("pod* arbol*", null).first().map { it.number })
        // Formato que arma el repositorio: cada prefijo entre comillas (así “or” no es un operador).
        assertEquals(listOf(192), dao.search("\"pod*\" \"arbol*\"", null).first().map { it.number })
        assertTrue(dao.search("\"or*\"", null).first().isEmpty())
        assertEquals(listOf(301), dao.search("pod*", 2021).first().map { it.number })
        assertTrue(dao.search("taxis*", null).first().isEmpty())
    }

    @Test
    fun `busca por numero y el indice sigue a los reemplazos`() = runTest {
        dao.replaceAll(digest)
        assertEquals(listOf(null, "BIS"), dao.observeByNumber(192, null).first().map { it.suffix })

        dao.replaceAll(listOf(ord(1, 2012, "TASAS VIALES")))
        assertTrue(dao.search("pod*", null).first().isEmpty())
        assertEquals(1, dao.search("tasas*", null).first().size)
    }

    /** Criterio de la Fase 4: búsqueda en menos de 200 ms sobre todo el digesto (hoy 483; se prueba con 2000). */
    @Test
    fun `busca en menos de 200 ms sobre un digesto grande`() = runTest {
        val words =
            listOf("poda", "taxis", "ruidos", "tasas", "convenio", "autorizacion", "venta", "obra", "red", "agua")
        dao.replaceAll(
            (1..2000).map { n ->
                ord(
                    n,
                    2012 + n % 15,
                    "ORDENANZA ${words[n % words.size].uppercase()} ${words[(n * 7) % words.size].uppercase()} $n",
                )
            },
        )
        dao.search("\"tax*\"", null).first() // calienta el índice

        val start = System.nanoTime()
        val found = dao.search("\"tax*\" \"obr*\"", 2018).first() // ej.: ORD 51 (“TAXIS OBRA”, 2018)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000

        assertTrue(found.isNotEmpty())
        assertTrue("tardó $elapsedMs ms", elapsedMs < 200)
    }

    @Test
    fun `migra de la version 3 a la 4`() {
        migrations.createDatabase("migracion4.db", 3).close()
        migrations.runMigrationsAndValidate("migracion4.db", 4, true)
    }
}
