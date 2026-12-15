package ar.gob.santacruzdellago.vscl.feature.home.presentation

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.home.domain.DayPeriod
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    @Test
    fun `muestra saludo, clima, feriado, accesos y la seccion de avisos`() {
        val accesses = mutableListOf<QuickAccess>()
        compose.setContent {
            VsclTheme {
                HomeScreen(
                    state = HomeUiState(
                        dayPeriod = DayPeriod.AFTERNOON,
                        weather = WeatherUi("24°", WeatherCondition.CLEAR, isDay = true),
                        nextHoliday = HolidayUi("20/11", "Soberanía Nacional", 1),
                    ),
                    onQuickAccess = { accesses += it },
                    onRetry = {},
                    noticesSection = { Text("Sección de avisos") },
                )
            }
        }
        compose.onNodeWithText("Buenas tardes").assertIsDisplayed()
        compose.onNodeWithText("☀ 24° · Despejado").assertIsDisplayed()
        compose.onNodeWithText("Feriado: 20/11").assertIsDisplayed()
        compose.onNodeWithText("Falta 1 día").assertIsDisplayed()
        compose.onNodeWithText("Sección de avisos").assertExists()

        compose.onNodeWithText("Guardia Urbana").performClick()
        compose.onNodeWithText("Pagos").performClick()
        assertEquals(listOf(QuickAccess.GUARDIA_URBANA, QuickAccess.PAGOS), accesses)
    }
}
