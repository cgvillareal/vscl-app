package ar.gob.santacruzdellago.vscl.flows

import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import ar.gob.santacruzdellago.vscl.TestEnvironment
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.Session
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SessionStore
import ar.gob.santacruzdellago.vscl.core.database.VsclDatabase
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext

/**
 * Cada test empieza como un teléfono recién instalado: sin reclamos ni sesión, sin trabajos pendientes y con
 * el backend vacío. [scenario] carga las rutas del backend antes de abrir la app.
 */
class CleanAppState(private val signedIn: Boolean = false, private val scenario: (VecinoBackend) -> Unit = {}) :
    ExternalResource() {
    lateinit var backend: VecinoBackend
        private set

    override fun before() {
        val koin = GlobalContext.get()
        WorkManager.getInstance(InstrumentationRegistry.getInstrumentation().targetContext).cancelAllWork().result.get()
        runBlocking {
            koin.get<VsclDatabase>().clearAllTables()
            // Con [signedIn], el teléfono ya tiene la cuenta anónima de un vecino que hizo reclamos antes.
            val session = Session("token", "refresh", Long.MAX_VALUE / 2, VecinoBackend.USER_ID)
            koin.get<SessionStore>().save(session.takeIf { signedIn })
        }
        TestEnvironment.backend.reset()
        backend = VecinoBackend(TestEnvironment.backend).also(scenario)
    }
}
