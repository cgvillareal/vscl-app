package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimDraft
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimType
import ar.gob.santacruzdellago.vscl.core.claims.domain.ConsentStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.PickedLocation
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeClaimDao
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabasePrivacyRepositoryTest {

    private val supabase = FakeSupabase()
    private val dao = FakeClaimDao()
    private val files = FakeLocalFiles()
    private val consent = object : ConsentStore {
        val state = MutableStateFlow(true)
        override val accepted = state

        override suspend fun accept() {
            state.value = true
        }

        override suspend fun clear() {
            state.value = false
        }
    }
    private val privacy = privacy(supabase.config)

    private fun privacy(config: SupabaseConfig) =
        SupabasePrivacyRepository(config, supabase.api, supabase.auth, dao, files, consent)

    private suspend fun enqueueClaim() {
        OfflineFirstClaimsRepository(dao, supabase.api, supabase.config, {}, files, supabase.clock).enqueue(
            ClaimDraft(
                localId = "c1",
                type = ClaimType(2, "BACHE", "Bache"),
                severity = ClaimSeverity.MEDIA,
                description = "Pozo en la esquina",
                photos = listOf(LocalPhoto("/fotos/a.jpg")),
                location = PickedLocation(GeoPoint(-31.37, -64.52), 8f, null),
                reference = "",
                contact = "351 555-1234",
                consent = true,
            ),
        )
    }

    @Test
    fun `borra en el servidor y despues el telefono, fotos de la cola y sesion`() = runTest {
        enqueueClaim()
        supabase.onNoContent("POST /rest/v1/rpc/delete_my_data")

        assertTrue(privacy.deleteMyData().isSuccess)

        assertEquals(1, supabase.callsTo("POST /rest/v1/rpc/delete_my_data").size)
        assertEquals(emptyMap<String, Any>(), dao.claims.value)
        assertEquals(emptyList<Any>(), dao.photos.value)
        assertEquals(listOf("/fotos/a.jpg"), files.deleted)
        assertNull(supabase.sessions.session)
        assertFalse(consent.state.value)
    }

    @Test
    fun `si el servidor falla no toca nada del telefono`() = runTest {
        enqueueClaim()
        supabase.offline = true

        val result = privacy.deleteMyData()

        assertTrue(result.exceptionOrNull() is AppError.Network)
        assertEquals(setOf("c1"), dao.claims.value.keys)
        assertEquals(emptyList<String>(), files.deleted)
        assertNotNull(supabase.sessions.session)
    }

    @Test
    fun `un error del servidor tambien frena el borrado local`() = runTest {
        enqueueClaim()
        supabase.on("POST /rest/v1/rpc/delete_my_data", HttpStatusCode.BadRequest, """{"message":"STAFF_ACCOUNT"}""")

        assertTrue(privacy.deleteMyData().isFailure)
        assertEquals(setOf("c1"), dao.claims.value.keys)
    }

    @Test
    fun `sin cuenta creada solo limpia el telefono`() = runTest {
        enqueueClaim()
        supabase.sessions.session = null

        assertTrue(privacy.deleteMyData().isSuccess)

        assertEquals(emptyList<Any>(), supabase.calls)
        assertEquals(emptyMap<String, Any>(), dao.claims.value)
    }

    @Test
    fun `sin supabase configurado limpia el telefono`() = runTest {
        enqueueClaim()

        assertTrue(privacy(SupabaseConfig("", "")).deleteMyData().isSuccess)

        assertEquals(emptyList<Any>(), supabase.calls)
        assertNull(supabase.sessions.session)
    }
}
