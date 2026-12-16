package ar.gob.santacruzdellago.vscl.gestion

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.core.testing.rules.ScreenshotOnFailure
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/** Flujos críticos de Gestión: login, bandeja por severidad, confirmar la severidad y tomar el reclamo. */
@RunWith(AndroidJUnit4::class)
class GestionFlowsTest {

    private lateinit var backend: GestionBackend

    /** Sin sesión y con el backend recién cargado: dos reclamos del área, el Alta sin confirmar. */
    private val cleanState = object : ExternalResource() {
        override fun before() {
            runBlocking { GlobalContext.get().get<StaffAuthRepository>().signOut() }
            GestionTestEnvironment.backend.reset()
            backend = GestionBackend(GestionTestEnvironment.backend).apply {
                add(
                    InboxRow(
                        MEDIA_ID,
                        "R-2026-000010",
                        "Bache",
                        "ASIGNADO",
                        "MEDIA",
                        true,
                        "Pozo en la vereda",
                        "2026-12-10T10:00:00+00:00",
                    ),
                )
                add(
                    InboxRow(
                        ALTA_ID,
                        "R-2026-000020",
                        "Calle de tierra",
                        "ASIGNADO",
                        "ALTA",
                        false,
                        "Socavón en la calle",
                        "2026-12-14T10:00:00+00:00",
                    ),
                )
            }
        }
    }
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS))
        .around(cleanState).around(compose).around(ScreenshotOnFailure()).around(AccessibilityChecks(compose))

    @Test
    fun loginConContrasenaIncorrecta() {
        login(password = "otra")
        waitForText("E-mail o contraseña incorrectos.")
    }

    @Test
    fun bandejaPorSeveridadConfirmarYTomar() {
        login(password = GestionBackend.PASSWORD)
        waitForText("R-2026-000020")

        // Alta primero aunque sea más nuevo (orden de la bandeja: severidad, después vencimiento).
        val alta = compose.onNodeWithText("R-2026-000020", substring = true).fetchSemanticsNode().boundsInRoot.top
        val media = compose.onNodeWithText("R-2026-000010", substring = true).fetchSemanticsNode().boundsInRoot.top
        assertTrue("Alta ($alta) debe ir antes que Media ($media)", alta < media)

        compose.onNodeWithText("R-2026-000020", substring = true).performClick()
        waitForText("Confirmar alta")
        compose.onNodeWithText("Confirmar alta").performScrollTo().performClick()
        compose.waitUntil(WAIT_MS) { backend.calls("POST /rest/v1/rpc/set_claim_severity").isNotEmpty() }
        assertEquals(
            "ALTA",
            backend.calls(
                "POST /rest/v1/rpc/set_claim_severity",
            ).single().json.getValue("p_severity").jsonPrimitive.content,
        )

        waitForText("Tomar")
        compose.onNodeWithText("Tomar").performScrollTo().performClick()
        waitForText("En curso")
        val take = backend.calls("POST /rest/v1/rpc/change_claim_status").single().json
        assertEquals(ALTA_ID, take.getValue("p_claim_id").jsonPrimitive.content)
        assertEquals("EN_CURSO", take.getValue("p_to").jsonPrimitive.content)
        compose.onNodeWithText("En curso", substring = true).assertIsDisplayed()
    }

    private fun login(password: String) {
        waitForText("Ingresar")
        compose.onNodeWithText("E-mail").performTextInput(GestionBackend.EMAIL)
        compose.onNodeWithText("Contraseña").performTextInput(password)
        compose.onNodeWithText("Ingresar").performClick()
    }

    private fun waitForText(text: String) = compose.waitUntil(WAIT_MS) {
        compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val MEDIA_ID = "00000000-0000-0000-0000-000000000010"
        const val ALTA_ID = "00000000-0000-0000-0000-000000000020"
    }
}
