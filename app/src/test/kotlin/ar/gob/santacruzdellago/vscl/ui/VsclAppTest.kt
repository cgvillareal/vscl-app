package ar.gob.santacruzdellago.vscl.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/**
 * Navegación entre pestañas con el grafo real de Koin (VsclApplication en Robolectric).
 */
@RunWith(AndroidJUnit4::class)
class VsclAppTest {

    /**
     * Robolectric crea la Application en cada test: Koin se detiene para que pueda volver a arrancar.
     * Es la regla de afuera para correr al final de todo: un `@After` corre antes que el chequeo de
     * [AccessibilityChecks], que todavía recompone pantallas que leen Koin.
     */
    @get:Rule(order = -1)
    val koin = object : ExternalResource() {
        override fun after() = stopKoin()
    }

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    /** Sin red real en los tests: toda request responde 503 y las pantallas muestran su estado offline. */
    @Before
    fun offline() {
        loadKoinModules(
            module {
                single<HttpClientEngine> { MockEngine { respondError(HttpStatusCode.ServiceUnavailable) } }
            },
        )
    }

    @Test
    fun `navega por las pestanas, turismo y el mapa`() {
        compose.setContent { VsclTheme { VsclApp() } }

        compose.onNodeWithText("Accesos rápidos").assertIsDisplayed()

        compose.onAllNodesWithText("Digesto")[0].performClick()
        compose.onNodeWithText("Digesto municipal").assertIsDisplayed()
        compose.onNodeWithText("Buscar: poda", substring = true).assertIsDisplayed()

        compose.onAllNodesWithText("Reclamos")[0].performClick()
        // La pestaña muestra “cargando” hasta que falla el refresco simulado: se espera al estado vacío.
        compose.waitUntil(WAIT_MS) {
            compose.onAllNodesWithText("Todavía no hiciste reclamos").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Todavía no hiciste reclamos").assertIsDisplayed()
        compose.onNodeWithText("Nuevo reclamo", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Paso 1 de 3").assertIsDisplayed()
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithText("Todavía no hiciste reclamos").assertIsDisplayed()

        compose.onAllNodesWithText("Turismo")[0].performClick()
        compose.onNodeWithText("Buscar alojamiento o comida").assertIsDisplayed()
        compose.onNodeWithText("Mapa").performClick()
        compose.onNodeWithText("© colaboradores de OpenStreetMap").assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithText("Buscar alojamiento o comida").assertIsDisplayed()

        compose.onNodeWithText("Más").performClick()
        compose.onNodeWithText("Servicios y contacto").assertIsDisplayed()
    }

    @Test
    fun `un acceso rapido abre Mas y la pestana Inicio vuelve al inicio`() {
        compose.setContent { VsclTheme { VsclApp() } }

        compose.onNodeWithText("Guardia Urbana", substring = true).performClick()
        compose.onNodeWithText("Servicios y contacto").assertIsDisplayed()
        compose.onNodeWithText("Más").assertIsSelected()

        compose.onNodeWithText("Inicio").performClick()
        compose.onNodeWithText("Accesos rápidos").assertIsDisplayed()

        // Una pantalla abierta desde Inicio (todos los avisos) tampoco deja trabada la pestaña.
        compose.onNodeWithText("Ver todos").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Volver").assertIsDisplayed() // la lista de avisos, con barra
        compose.onNodeWithText("Inicio").performClick()
        compose.onNodeWithContentDescription("Volver").assertDoesNotExist() // Inicio no lleva barra
        compose.onNodeWithText("Accesos rápidos").assertExists() // con el scroll donde estaba
    }

    private companion object {
        const val WAIT_MS = 5_000L
    }
}
