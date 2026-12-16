package ar.gob.santacruzdellago.vscl

import android.app.Application
import androidx.test.runner.AndroidJUnitRunner
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.location.DeviceLocation
import ar.gob.santacruzdellago.vscl.core.location.LocationProvider
import ar.gob.santacruzdellago.vscl.core.testing.backend.FakeBackend
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

/** Backend y ubicación de todos los tests de UI del proceso. */
object TestEnvironment {
    val backend = FakeBackend()

    /** Plaza central de Villa Santa Cruz del Lago, con buena precisión. */
    val location = DeviceLocation(-31.3702, -64.5175, 8f)
}

/**
 * La app arranca con sus módulos de siempre; antes de que se cree ningún cliente se reemplaza lo que sale
 * del teléfono: internet (todo pasa por [FakeBackend]), la configuración de Supabase y el GPS.
 */
class VsclTestRunner : AndroidJUnitRunner() {
    override fun callApplicationOnCreate(app: Application) {
        super.callApplicationOnCreate(app)
        loadKoinModules(
            module {
                single<HttpClientEngine> { TestEnvironment.backend.engine }
                single { SupabaseConfig(FakeBackend.SUPABASE_URL, FakeBackend.SUPABASE_KEY) }
                single<LocationProvider> {
                    object : LocationProvider {
                        override suspend fun current() = Result.success(TestEnvironment.location)
                    }
                }
            },
        )
    }
}
