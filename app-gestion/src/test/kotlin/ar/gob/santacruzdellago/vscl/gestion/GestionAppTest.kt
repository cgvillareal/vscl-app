package ar.gob.santacruzdellago.vscl.gestion

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.gestion.ui.GestionApp
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

/** Con el grafo real de Koin (GestionApplication en Robolectric) y sin sesión, abre el login. */
@RunWith(AndroidJUnit4::class)
class GestionAppTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun offline() {
        loadKoinModules(
            module {
                single<HttpClientEngine> { MockEngine { respondError(HttpStatusCode.ServiceUnavailable) } }
            },
        )
    }

    @Test
    fun `sin sesión muestra el login`() {
        compose.setContent { VsclTheme(brand = VsclBrand.Gestion) { GestionApp() } }
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasText("Ingresar")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Ingresá con el e-mail que te dio la municipalidad.").assertIsDisplayed()
    }
}
