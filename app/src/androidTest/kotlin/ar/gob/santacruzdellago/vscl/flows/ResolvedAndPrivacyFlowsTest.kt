package ar.gob.santacruzdellago.vscl.flows

import android.Manifest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import ar.gob.santacruzdellago.vscl.MainActivity
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.core.testing.rules.ScreenshotOnFailure
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Reclamo resuelto (boceto 10) y “Tus datos”, con un reclamo ya cargado en el servidor. */
@RunWith(AndroidJUnit4::class)
class ResolvedAndPrivacyFlowsTest {

    private val state = CleanAppState(signedIn = true) { backend ->
        backend.claims += StoredClaim(
            id = "11111111-1111-1111-1111-111111111111",
            code = "R-2026-000042",
            typeId = 1,
            typeName = "Luminaria",
            status = "RESUELTO",
            severity = "MEDIA",
            description = "Columna apagada frente a la escuela",
            areaName = "Servicios Públicos",
            resolvedAt = Instant.now().minus(1, ChronoUnit.DAYS).toString(),
        )
    }
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS))
        .around(state).around(compose).around(ScreenshotOnFailure()).around(AccessibilityChecks(compose))

    @Test
    fun calificaUnReclamoResuelto() {
        openClaimsTab()
        compose.waitForText("R-2026-000042")
        compose.onNodeWithText("R-2026-000042", substring = true).performClick()

        compose.waitForText("¿Cómo te atendimos?")
        compose.onNodeWithContentDescription("4 de 5 estrellas").performScrollTo().performClick()
        compose.onNodeWithText("Comentario (opcional)").performScrollTo().performTextInput("Rápido y prolijo")
        compose.onNodeWithText("Enviar calificación").performScrollTo().performClick()

        compose.waitUntil(WAIT_MS) { state.backend.calls("POST /rest/v1/rpc/rate_claim").isNotEmpty() }
        val body = state.backend.calls("POST /rest/v1/rpc/rate_claim").single().json
        assertEquals(4, body.getValue("p_rating").jsonPrimitive.int)
        assertEquals("Rápido y prolijo", body.getValue("p_comment").jsonPrimitive.content)
        assertEquals("11111111-1111-1111-1111-111111111111", body.getValue("p_claim_id").jsonPrimitive.content)
    }

    @Test
    fun borraSusDatosYLaListaQuedaVacia() {
        openClaimsTab()
        compose.waitForText("R-2026-000042")

        openTab("Más")
        compose.waitForText("Servicios y contacto")
        compose.onNodeWithText("Tus datos y cómo borrarlos").performScrollTo().performClick()
        compose.onNodeWithText("Borrar mis datos").performScrollTo().performClick()
        compose.onNodeWithText("Borrar").performClick()

        compose.waitForText("Listo: borramos tus datos")
        assertEquals(1, state.backend.calls("POST /rest/v1/rpc/delete_my_data").size)

        compose.onNodeWithText("Volver").performClick()
        openTab("Reclamos")
        compose.waitForText("Todavía no hiciste reclamos")
    }

    private fun openClaimsTab() {
        compose.waitForText("Accesos rápidos")
        openTab("Reclamos")
    }

    /** La pestaña de la barra inferior (“Reclamos” también es un acceso rápido de Inicio). */
    private fun openTab(label: String) {
        compose.waitUntil(WAIT_MS) { compose.onAllNodes(hasText(label)).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText(label).let { it[it.fetchSemanticsNodes().lastIndex].performClick() }
    }
}
