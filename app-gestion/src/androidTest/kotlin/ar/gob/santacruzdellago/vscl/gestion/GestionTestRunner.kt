package ar.gob.santacruzdellago.vscl.gestion

import android.app.Application
import androidx.test.runner.AndroidJUnitRunner
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.testing.backend.FakeBackend
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

object GestionTestEnvironment {
    val backend = FakeBackend()
}

/** Como en la app del vecino: internet pasa por [FakeBackend] y Supabase queda configurado. */
class GestionTestRunner : AndroidJUnitRunner() {
    override fun callApplicationOnCreate(app: Application) {
        super.callApplicationOnCreate(app)
        loadKoinModules(
            module {
                single<HttpClientEngine> { GestionTestEnvironment.backend.engine }
                single { SupabaseConfig(FakeBackend.SUPABASE_URL, FakeBackend.SUPABASE_KEY) }
            },
        )
    }
}
