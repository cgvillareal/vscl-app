package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.photo.AndroidPhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeClaimDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseClaimTypesRepositoryTest {

    private val supabase = FakeSupabase()
    private val dao = FakeClaimDao()

    @Test
    fun `descarga los tipos activos sin sesion y los guarda en orden`() = runTest {
        supabase.sessions.session = null
        supabase.on(
            "GET /rest/v1/claim_types",
            body = """[
              {"id":7,"code":"RUIDOS","name":"Ruidos molestos","icon":"volume","photo_required":false,
               "allowed_severities":["BAJA","MEDIA"],"severity_help":{"BAJA":"Ocasional","MEDIA":"Todas las noches"},
               "description_hint":null,"urgent_action":null,"sort_order":7},
              {"id":1,"code":"LUMINARIA","name":"Luminaria","photo_required":true,
               "allowed_severities":["BAJA","MEDIA","ALTA"],"severity_help":{"ALTA":"Cable suelto"},
               "urgent_action":"Señalizar","sort_order":1}
            ]""",
        )
        val repository = SupabaseClaimTypesRepository(dao, supabase.api, supabase.config)

        assertTrue(repository.refresh().isSuccess)

        val call = supabase.calls.single()
        assertNull("las tablas públicas no necesitan sesión", call.auth)
        assertTrue("active=eq.true" in call.query)
        val types = repository.observeTypes().first()
        assertEquals(listOf("LUMINARIA", "RUIDOS"), types.map { it.code })
        assertEquals(setOf(ClaimSeverity.BAJA, ClaimSeverity.MEDIA), types.last().allowedSeverities)
        assertEquals("Cable suelto", types.first().severityHelp[ClaimSeverity.ALTA])
        assertEquals("Señalizar", types.first().urgentAction)
    }

    @Test
    fun `sin proyecto o sin red usa la cache`() = runTest {
        assertTrue(SupabaseClaimTypesRepository(dao, supabase.api, SupabaseConfig("", "")).refresh().isFailure)
        supabase.offline = true
        assertTrue(SupabaseClaimTypesRepository(dao, supabase.api, supabase.config).refresh().isFailure)
    }

    @Test
    fun `las fotos se reducen a 1600 px sin agrandar`() {
        assertEquals(1600 to 1200, AndroidPhotoStore.targetSize(4000, 3000))
        assertEquals(900 to 1600, AndroidPhotoStore.targetSize(2160, 3840))
        assertEquals(800 to 600, AndroidPhotoStore.targetSize(800, 600))
        assertEquals(2, AndroidPhotoStore.sampleSize(4000, 3000))
        assertEquals(1, AndroidPhotoStore.sampleSize(3000, 2000))
    }
}
