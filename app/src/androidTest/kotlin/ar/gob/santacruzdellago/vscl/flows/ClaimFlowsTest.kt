package ar.gob.santacruzdellago.vscl.flows

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import ar.gob.santacruzdellago.vscl.MainActivity
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.core.testing.rules.ScreenshotOnFailure
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/**
 * Flujos críticos del vecino sobre la app real (pantallas, ViewModels, Room y WorkManager); solo internet y el
 * GPS están simulados. Corren en un emulador o teléfono: `./gradlew :app:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class ClaimFlowsTest {

    private val permissions: GrantPermissionRule = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GrantPermissionRule.grant(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    } else {
        GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    private val state = CleanAppState()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(permissions).around(state).around(compose).around(ScreenshotOnFailure())
        .around(AccessibilityChecks(compose))

    @Test
    fun reclamoCompletoSeEnviaYSeSigue() {
        openClaimsTab()
        fillAndSend(type = "Bache", severity = "Media", description = "Pozo grande frente a la plaza")

        // El seguimiento muestra primero la cola y, cuando WorkManager lo envía, el código y el área.
        compose.waitForText("R-2026-000123")
        compose.onNodeWithText("Área: Obras Públicas", substring = true).assertExists()

        val sent = state.backend.calls("POST /rest/v1/rpc/submit_claim").single().json
        assertEquals(2, sent.getValue("p_type_id").jsonPrimitive.int)
        assertEquals("MEDIA", sent.getValue("p_severity").jsonPrimitive.content)
        assertEquals(-31.3702, sent.getValue("p_latitude").jsonPrimitive.content.toDouble(), 0.0001)

        // “Atrás” vuelve a la lista (no al formulario), con el reclamo enviado.
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForText("Mis reclamos")
        compose.onNodeWithText("R-2026-000123", substring = true).assertIsDisplayed()
    }

    @Test
    fun sinConexionQuedaEnLaColaHastaQueVuelva() {
        state.backend.offline = true
        openClaimsTab()
        fillAndSend(type = "Luminaria", severity = "Baja", description = "Columna apagada en la esquina")

        compose.waitForText("Todavía no se envió. Se enviará solo cuando haya conexión.")
        compose.waitUntil(WAIT_MS) { state.backend.calls("POST /rest/v1/rpc/submit_claim").isNotEmpty() }
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForText("Pendiente de envío")
        compose.onNodeWithText("Luminaria", substring = true).assertIsDisplayed()
    }

    @Test
    fun rechazadoPorElTopeDiarioSePuedeDescartar() {
        state.backend.rejectWith = "DAILY_LIMIT"
        openClaimsTab()
        fillAndSend(type = "Bache", severity = "Baja", description = "Pozo chico en la vereda")

        compose.waitForText("llegaste al límite de 5 reclamos por día")
        compose.onNodeWithText("Reintentar").assertIsDisplayed()
        compose.onNodeWithText("Descartar").performClick()
        compose.waitForText("Todavía no hiciste reclamos")
    }

    @Test
    fun severidadAltaAvisaDeEmergenciaYPideFoto() {
        openClaimsTab()
        compose.onNode(hasText("Nuevo reclamo") or hasContentDescription("Nuevo reclamo")).performClick()
        compose.waitForText("Bache")
        compose.onNodeWithText("Bache").performClick()
        compose.onNodeWithText("Alta").performScrollTo().performClick()

        compose.waitForText("¿Hay peligro ahora?")
        compose.onNodeWithText("Llamar al 911").assertIsDisplayed()
        compose.onNodeWithText("Seguir con el reclamo").performClick()

        compose.onNodeWithText("Siguiente").performClick()
        compose.onNodeWithText("Descripción").performTextInput("Socavón que corta la calle")
        compose.onNodeWithText("Siguiente").performClick()
        compose.waitForText("Sumá al menos una foto.")
        assertEquals(emptyList<Any>(), state.backend.calls("POST /rest/v1/rpc/submit_claim"))
    }

    @Test
    fun ruidosNoOfreceSeveridadAlta() {
        openClaimsTab()
        compose.onNode(hasText("Nuevo reclamo") or hasContentDescription("Nuevo reclamo")).performClick()
        compose.waitForText("Ruidos molestos")
        compose.onNodeWithText("Ruidos molestos").performScrollTo().performClick()
        compose.waitForText("Este tipo de reclamo no ofrece severidad Alta.")
    }

    private fun openClaimsTab() {
        compose.waitForText("Accesos rápidos")
        compose.onAllNodesWithText("Reclamos").let { tabs ->
            tabs[tabs.fetchSemanticsNodes().lastIndex].performClick()
        }
        compose.waitForText("Todavía no hiciste reclamos")
    }

    private fun fillAndSend(type: String, severity: String, description: String) {
        compose.onNode(hasText("Nuevo reclamo") or hasContentDescription("Nuevo reclamo")).performClick()
        compose.waitForText(type)
        compose.onNodeWithText(type).performScrollTo().performClick()
        compose.onNodeWithText(severity).performScrollTo().performClick()
        compose.onNodeWithText("Siguiente").performClick()

        compose.onNodeWithText("Descripción").performTextInput(description)
        compose.onNodeWithText("Siguiente").performClick()

        // Paso 3: la app pide la ubicación sola (permiso ya dado, GPS simulado).
        compose.waitForText("Precisión del GPS: 8 m")
        // La primera vez se pide el consentimiento; después la app lo recuerda.
        compose.onAllNodesWithText("Acepto que la municipalidad", substring = true).fetchSemanticsNodes()
            .takeIf { it.isNotEmpty() }
            ?.let { compose.onNodeWithText("Acepto que la municipalidad", substring = true).performClick() }
        compose.onNodeWithText("Enviar reclamo").performClick()
        compose.waitForText("Seguimiento")
    }
}

internal const val WAIT_MS = 10_000L

/** Espera a que aparezca un texto (red, Room y WorkManager son asincrónicos). */
fun <A : androidx.activity.ComponentActivity> AndroidComposeTestRule<*, A>.waitForText(
    text: String,
    timeoutMs: Long = 10_000,
) {
    waitUntil(timeoutMs) { onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
}
