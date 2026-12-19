package ar.gob.santacruzdellago.vscl.feature.claims.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.Area
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AreaPerformance
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardPeriod
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardTotals
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxFilter
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxSummary
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffEvent
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.DashboardCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.DashboardScreen
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.DashboardUiState
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.ActionForm
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.AdminClaimDetailScreen
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.AdminClaimDetailUiState
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.AdminDetailCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.FormCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxItem
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxScreen
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxUiState
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.urgency
import ar.gob.santacruzdellago.vscl.feature.claims.admin.login.LoginCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.admin.login.LoginScreen
import ar.gob.santacruzdellago.vscl.feature.claims.admin.login.LoginUiState
import ar.gob.santacruzdellago.vscl.feature.claims.admin.map.ClaimsMapScreen
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreensTest {
    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    private val events = mutableListOf<String>()

    private fun item(claim: ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim) =
        InboxItem(claim, claim.urgency(NOW))

    @Test
    fun `login muestra el error y habilita ingresar`() {
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                LoginScreen(
                    LoginUiState(
                        email = "ana@vscl.gob.ar",
                        password = "x",
                        error = UiText.Dynamic("E-mail o contraseña incorrectos."),
                    ),
                    LoginCallbacks(onEmailChange = { events += "email" }, onSubmit = { events += "ingresar" }),
                )
            }
        }
        compose.onNodeWithText("E-mail o contraseña incorrectos.").assertIsDisplayed()
        compose.onNodeWithText("Ingresar").assertIsEnabled().performClick()
        compose.onNodeWithText("Mostrar contraseña").performClick()
        assertEquals(listOf("ingresar"), events)
    }

    @Test
    fun `login sin proyecto configurado lo avisa`() {
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) { LoginScreen(LoginUiState(notConfigured = true), LoginCallbacks()) }
        }
        compose.onNodeWithText("Falta configurar", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Ingresar").assertIsNotEnabled()
    }

    @Test
    fun `bandeja con resumen, severidad en texto, urgencia y filtros`() {
        val alta =
            inboxClaim(
                "000123",
                severity = ClaimSeverity.ALTA,
                mitigationDueAt = NOW.plusSeconds(18 * 3_600),
                followers = 3,
            )
        val vencido =
            inboxClaim("000098", dueAt = NOW.minusSeconds(2 * 86_400L), confirmed = false, assigneeName = "Ana")
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                InboxScreen(
                    InboxUiState(
                        profile = SUPERVISOR,
                        isLoading = false,
                        items = listOf(item(alta), item(vencido)),
                        summary = InboxSummary(open = 24, high = 2, overdue = 1),
                        filter = InboxFilter(onlyOverdue = true),
                        error = UiText.Dynamic("Sin conexión"),
                    ),
                    InboxCallbacks(
                        onOpenClaim = { events += it },
                        onToggleSeverity = { events += it.name },
                        onClearFilters = { events += "limpiar" },
                        onSignOut = { events += "salir" },
                    ),
                )
            }
        }
        compose.onNodeWithText("Obras Públicas").assertIsDisplayed()
        compose.onNodeWithText("Sergio · Supervisor").assertIsDisplayed()
        compose.onNodeWithText("24 abiertos").assertIsDisplayed()
        compose.onNodeWithText("Vencidos 1").assertIsDisplayed()
        compose.onNodeWithText("Asegurar zona en 18 h").assertIsDisplayed()
        compose.onNodeWithText("+3 vecinos").assertIsDisplayed()
        compose.onNodeWithText("Vencido hace 2 d").assertIsDisplayed()
        // Una vez en el filtro y otra en la tarjeta del reclamo.
        compose.onAllNodesWithText("Sin confirmar").assertCountEquals(2)
        compose.onNodeWithText("Lo tiene Ana").assertIsDisplayed()
        compose.onNodeWithText("Sin conexión").assertIsDisplayed()
        compose.onNodeWithText("R-2026-000098").performClick()
        compose.onNodeWithContentDescription("Cerrar sesión").performClick()
        compose.onNodeWithText("Quitar filtros").performScrollTo().performClick()
        assertEquals(listOf("000098", "salir", "limpiar"), events)
    }

    @Test
    fun `bandeja vacía por los filtros`() {
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                InboxScreen(
                    InboxUiState(isLoading = false, filter = InboxFilter(onlyOverdue = true)),
                    InboxCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Ningún reclamo coincide con los filtros.").assertIsDisplayed()
        compose.onNodeWithText("Todas las áreas").assertIsDisplayed()
    }

    @Test
    fun `acciones con un próximo paso destacado y el resto agrupado y plegado`() {
        val claim = inboxClaim(confirmed = true)
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                AdminClaimDetailScreen(
                    AdminClaimDetailUiState(
                        isLoading = false,
                        claim = claim,
                        actions = listOf(StaffAction.TAKE, StaffAction.DERIVE, StaffAction.REJECT, StaffAction.NOTE),
                    ),
                    AdminDetailCallbacks(onAction = { events += it.name }),
                )
            }
        }
        compose.onNodeWithText("Próximo paso").assertIsDisplayed()
        compose.onNodeWithText("Tomalo para empezar a trabajar: el vecino ve que está en curso.").assertIsDisplayed()
        compose.onNodeWithText("Derivar").assertDoesNotExist()
        compose.onNodeWithText("Más acciones (3)").performClick()
        compose.onNodeWithText("Asignación").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Pasarlo a otra área, con motivo. El plazo vuelve a empezar.").performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Rechazar").performScrollTo().performClick()
        compose.onNodeWithText("Ocultar acciones").performScrollTo().performClick()
        compose.onNodeWithText("Derivar").assertDoesNotExist()
        compose.onNodeWithText("Tomar").performClick()
        assertEquals(listOf("REJECT", "TAKE"), events)
    }

    @Test
    fun `detalle con revisión de severidad, contacto, acciones e historial`() {
        val claim = inboxClaim(confirmed = false, followers = 2)
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                AdminClaimDetailScreen(
                    AdminClaimDetailUiState(
                        isLoading = false,
                        claim = claim,
                        urgency = claim.urgency(NOW),
                        actions = listOf(StaffAction.CONFIRM_SEVERITY, StaffAction.ADJUST_SEVERITY, StaffAction.TAKE),
                        history = listOf(
                            StaffEvent(
                                ClaimEvent(
                                    ClaimEvent.Kind.STATUS,
                                    ClaimStatus.ASIGNADO,
                                    areaName = "Obras Públicas",
                                    createdAt = NOW,
                                ),
                                null,
                                null,
                            ),
                            StaffEvent(
                                ClaimEvent(
                                    ClaimEvent.Kind.SEVERITY,
                                    fromSeverity = ClaimSeverity.ALTA,
                                    toSeverity = ClaimSeverity.MEDIA,
                                    publicNote = "No impide circular",
                                    createdAt = NOW,
                                ),
                                "Sergio",
                                null,
                            ),
                            StaffEvent(ClaimEvent(ClaimEvent.Kind.NOTE, createdAt = NOW), "Ana", "Llevar retro"),
                            StaffEvent(ClaimEvent(ClaimEvent.Kind.MITIGATED, createdAt = NOW), "Ana", null),
                        ),
                    ),
                    AdminDetailCallbacks(
                        onAction = { events += it.name },
                        onCall = { events += "llamar $it" },
                        onDirections = { events += "llegar ${it.code}" },
                    ),
                )
            }
        }
        compose.onNodeWithText("Severidad reportada: media").assertIsDisplayed()
        compose.onNodeWithText("Confirmá o ajustá la severidad.").assertIsDisplayed()
        compose.onNodeWithText("Confirmar media").performClick()
        compose.onNodeWithText("Más acciones (2)").performClick()
        compose.onNodeWithText("Tomar").performScrollTo().performClick()
        compose.onNodeWithText("“Pozo grande en la esquina”").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Referencia: Frente a la plaza").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cómo llegar").performScrollTo().performClick()
        compose.onNodeWithText("Llamar").performScrollTo().performClick()
        compose.onNodeWithText("Asignado · Obras Públicas").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Severidad: alta → media").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Interna: Llevar retro").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Zona asegurada").performScrollTo().assertIsDisplayed()
        assertEquals(listOf("CONFIRM_SEVERITY", "TAKE", "llegar R-2026-c1", "llamar 3541610200"), events)
    }

    @Test
    fun `diálogos de las acciones`() {
        var form by androidx.compose.runtime.mutableStateOf(
            ActionForm(StaffAction.DERIVE, areas = listOf(Area(2, "Servicios Públicos"))),
        )
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                AdminClaimDetailScreen(
                    AdminClaimDetailUiState(isLoading = false, claim = inboxClaim(), form = form),
                    AdminDetailCallbacks(
                        form = FormCallbacks(
                            onAreaChange = { events += "área $it" },
                            onTextChange = { events += "texto" },
                            onTakePhoto = { events += "foto" },
                            onConfirm = { events += "confirmar" },
                            onDismiss = { events += "cancelar" },
                        ),
                    ),
                )
            }
        }
        compose.onNodeWithText("Servicios Públicos").performClick()
        compose.onNodeWithText("Motivo (lo ve el vecino)").performTextInput("Poda")
        compose.onNodeWithText("Confirmar").assertIsNotEnabled()
        compose.onNodeWithText("Cancelar").performClick()

        form = ActionForm(StaffAction.MITIGATE, photo = LocalPhoto("/f.jpg"))
        compose.onNodeWithText("Foto lista").assertIsDisplayed()
        compose.onNodeWithText("Sacar otra foto").performClick()
        compose.onNodeWithText("Confirmar").assertIsEnabled().performClick()

        form = ActionForm(StaffAction.ASSIGN, staff = emptyList())
        compose.onNodeWithText("No hay agentes activos en el área.").assertIsDisplayed()

        form = ActionForm(StaffAction.ADJUST_SEVERITY)
        compose.onNodeWithText("Severidad nueva").assertIsDisplayed()

        form = ActionForm(StaffAction.NOTE)
        compose.onNodeWithText("Solo para el personal (el vecino no la ve)").assertIsDisplayed()

        // Al cambiar de diálogo el campo de texto puede volver a avisar: alcanza con el orden.
        assertEquals(listOf("área 2", "texto", "cancelar", "foto", "confirmar"), events.distinct())
    }

    @Test
    fun `detalle de un reclamo resuelto muestra la calificación del vecino`() {
        var claim by androidx.compose.runtime.mutableStateOf(
            inboxClaim().copy(status = ClaimStatus.RESUELTO, rating = 4, ratingComment = "Rápido y prolijo"),
        )
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                AdminClaimDetailScreen(
                    AdminClaimDetailUiState(isLoading = false, claim = claim),
                    AdminDetailCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Calificación del vecino").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("4 de 5 estrellas").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("“Rápido y prolijo”").performScrollTo().assertIsDisplayed()

        claim = claim.copy(ratingComment = null)
        compose.onNodeWithText("Sin comentario.").performScrollTo().assertIsDisplayed()

        claim = claim.copy(rating = null)
        compose.onNodeWithText("Calificación del vecino").assertDoesNotExist()
    }

    @Test
    fun `detalle en tema oscuro y con letra al 200 por ciento`() {
        compose.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides
                    androidx.compose.ui.unit.Density(density.density, fontScale = 2f),
            ) {
                VsclTheme(brand = VsclBrand.Gestion, darkTheme = true) {
                    AdminClaimDetailScreen(
                        AdminClaimDetailUiState(
                            isLoading = false,
                            claim = inboxClaim().copy(status = ClaimStatus.RESUELTO, rating = 5),
                        ),
                        AdminDetailCallbacks(),
                    )
                }
            }
        }
        compose.onNodeWithText("Calificación del vecino").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("5 de 5 estrellas").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `detalle de un reclamo que ya no está`() {
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                AdminClaimDetailScreen(AdminClaimDetailUiState(isLoading = false), AdminDetailCallbacks())
            }
        }
        compose.onNodeWithText("El reclamo ya no está en tu bandeja.").assertIsDisplayed()
    }

    @Test
    fun `tablero con totales, días por área y control de altas`() {
        fun row(id: Int, name: String, days: Double?) = AreaPerformance(
            id, name, open = 8, overdue = 1, highOpen = 0, created = 10, resolved = 8, avgFirstResponseHours = 2.0,
            avgResolutionDays = days, withinDeadlinePct = 87.0, mitigatedOnTimePct = 92.0, highReclassifiedPct = 18.0,
            avgRating = 4.4,
        )
        val rows = listOf(row(1, "Guardia Urbana", 0.6), row(3, "Obras Públicas", 9.4), row(4, "Ind. y Comercio", null))
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                DashboardScreen(
                    DashboardUiState(
                        period = DashboardPeriod(YearMonth.of(2026, 10)),
                        isLoading = false,
                        rows = rows,
                        totals = DashboardTotals.of(rows),
                    ),
                    DashboardCallbacks(onPrevious = { events += "anterior" }),
                )
            }
        }
        compose.onNodeWithText("Octubre 2026 · Todas las áreas").assertIsDisplayed()
        compose.onNodeWithText("24").assertIsDisplayed()
        compose.onNodeWithText("87 %").assertIsDisplayed()
        compose.onNodeWithText("4,4 ★").assertIsDisplayed()
        compose.onNodeWithText("Horas promedio hasta la primera respuesta").assertIsDisplayed()
        compose.onNodeWithText("2,0").assertIsDisplayed()
        compose.onNodeWithText("9,4").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sin datos").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("92 %").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("18 %").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Mes anterior").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Mes siguiente").assertIsNotEnabled()
        assertEquals(listOf("anterior"), events)
    }

    @Test
    fun `tablero sin áreas y mapa con su descripción`() {
        compose.setContent {
            VsclTheme(brand = VsclBrand.Gestion) {
                androidx.compose.foundation.layout.Column {
                    DashboardScreen(
                        DashboardUiState(
                            period = DashboardPeriod(YearMonth.of(2026, 10)),
                            profile = SUPERVISOR,
                            isLoading = false,
                        ),
                        DashboardCallbacks(),
                        androidx.compose.ui.Modifier.weight(1f),
                    )
                    ClaimsMapScreen(
                        InboxUiState(isLoading = false, items = listOf(item(inboxClaim()))),
                        onOpenClaim = {},
                        onRetry = {},
                        modifier = androidx.compose.ui.Modifier.weight(1f),
                    )
                }
            }
        }
        compose.onNodeWithText("Octubre 2026 · Obras Públicas").assertIsDisplayed()
        compose.onNodeWithText("No hay áreas para mostrar.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mapa con 1 reclamo abierto").assertExists()
        compose.onNodeWithText("© colaboradores de OpenStreetMap").assertExists()
    }
}
