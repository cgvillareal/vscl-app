package ar.gob.santacruzdellago.vscl.feature.claims

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormError
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormStep
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.DeadlineLight
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.PickedLocation
import ar.gob.santacruzdellago.vscl.core.claims.domain.SubmitRejection
import ar.gob.santacruzdellago.vscl.core.claims.domain.SyncState
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.AccessibilityChecks
import ar.gob.santacruzdellago.vscl.feature.claims.detail.ClaimDetailCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.detail.ClaimDetailScreen
import ar.gob.santacruzdellago.vscl.feature.claims.detail.ClaimDetailUiState
import ar.gob.santacruzdellago.vscl.feature.claims.detail.RatingForm
import ar.gob.santacruzdellago.vscl.feature.claims.detail.ResolvedCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.detail.ResolvedUiState
import ar.gob.santacruzdellago.vscl.feature.claims.form.ClaimFormCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.form.ClaimFormScreen
import ar.gob.santacruzdellago.vscl.feature.claims.form.ClaimFormUiState
import ar.gob.santacruzdellago.vscl.feature.claims.list.ClaimsCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.list.ClaimsScreen
import ar.gob.santacruzdellago.vscl.feature.claims.list.ClaimsUiState
import ar.gob.santacruzdellago.vscl.feature.claims.privacy.MyDataCallbacks
import ar.gob.santacruzdellago.vscl.feature.claims.privacy.MyDataScreen
import ar.gob.santacruzdellago.vscl.feature.claims.privacy.MyDataUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ClaimsScreensTest {

    @get:Rule(order = 0)
    val compose = createComposeRule()

    /** Al final de cada test: áreas táctiles de 48 dp y nombres para TalkBack. */
    @get:Rule(order = 1)
    val accessibility = AccessibilityChecks(compose)

    private val events = mutableListOf<String>()

    @Test
    fun `lista con estado y severidad en texto, pendientes y nuevo reclamo`() {
        compose.setContent {
            VsclTheme {
                ClaimsScreen(
                    state = ClaimsUiState(
                        isLoading = false,
                        mine = listOf(
                            claim("a"),
                            claim("b", syncState = SyncState.PENDING),
                            claim("c", syncState = SyncState.FAILED),
                        ),
                        following = listOf(claim("d", status = ClaimStatus.EN_CURSO, isMine = false)),
                        error = UiText.Dynamic("Sin conexión"),
                    ),
                    callbacks = ClaimsCallbacks(
                        onNewClaim = { events += "nuevo" },
                        onOpenClaim = { events += "abrir $it" },
                        onRetry = { events += "reintentar" },
                    ),
                )
            }
        }
        compose.onNodeWithText("R-2026-000123 · Asignado").assertIsDisplayed().performClick()
        compose.onNodeWithText("Pendiente de envío").assertIsDisplayed()
        compose.onNodeWithText("No se pudo enviar").assertIsDisplayed()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("R-2026-000123 · En curso"))
        compose.onNodeWithText("Reclamos que seguís").assertIsDisplayed()
        compose.onNodeWithText("Nuevo reclamo", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Reintentar").performClick()
        assertEquals(listOf("abrir a", "nuevo", "reintentar"), events)
    }

    @Test
    fun `lista vacia explica para que sirve`() {
        compose.setContent { VsclTheme { ClaimsScreen(ClaimsUiState(isLoading = false), ClaimsCallbacks()) } }
        compose.onNodeWithText("Todavía no hiciste reclamos").assertIsDisplayed()
    }

    @Test
    fun `paso 1 tipos y severidades con ayuda del tipo y aviso de emergencia`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    state = ClaimFormUiState(
                        typesLoading = false,
                        types = listOf(LUMINARIA, BACHE),
                        type = LUMINARIA,
                        severity = ClaimSeverity.ALTA,
                        showEmergencyNotice = true,
                        errors = setOf(ClaimFormError.SEVERITY_REQUIRED),
                    ),
                    callbacks = formCallbacks(),
                )
            }
        }
        compose.onNodeWithText("¿Hay peligro ahora?").assertIsDisplayed()
        compose.onNodeWithText("Llamar al 911").performClick()
        compose.onNodeWithText("Bomberos (100)").performClick()
        compose.onNodeWithText("Seguir con el reclamo").performClick()
        compose.onNodeWithText("Cable suelto o columna caída", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Bache").performClick()
        compose.onNodeWithText("Media", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("Elegí qué tan grave es.").assertExists()
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithText("Siguiente").performClick()
        assertEquals(
            listOf("llamar 911", "llamar 100", "seguir", "tipo BACHE", "severidad MEDIA", "atrás", "siguiente"),
            events,
        )
    }

    @Test
    fun `paso 1 sin tipos ofrece reintentar y ruidos explica que no hay alta`() {
        compose.setContent {
            VsclTheme { ClaimFormScreen(ClaimFormUiState(typesLoading = false), formCallbacks()) }
        }
        compose.onNodeWithText("Reintentar").performClick()
        assertEquals(listOf("tipos"), events)
    }

    @Test
    fun `ruidos no ofrece alta`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    ClaimFormUiState(typesLoading = false, types = listOf(RUIDOS), type = RUIDOS),
                    formCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Este tipo de reclamo no ofrece severidad Alta.").assertExists()
        compose.onNodeWithText("Alta", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `paso 2 fotos, descripcion con contador y contacto`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    state = ClaimFormUiState(
                        step = ClaimFormStep.PHOTOS_AND_DESCRIPTION,
                        type = LUMINARIA,
                        severity = ClaimSeverity.ALTA,
                        description = "Apagada",
                        photos = listOf(LocalPhoto("/fotos/1.jpg")),
                        photoBusy = true,
                    ),
                    callbacks = formCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Paso 2 de 3").assertIsDisplayed()
        compose.onNodeWithText("Obligatoria para este reclamo").assertIsDisplayed()
        compose.onNodeWithText("7/500", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Quitar la foto 1").performClick()
        compose.onNodeWithText("Galería").assertIsNotEnabled()
        compose.onNodeWithText("Apagada").performTextInput(" de noche")
        compose.onNodeWithText("Contacto (opcional)").performScrollTo().performTextInput("vecina@example.org")
        compose.onNodeWithText("Atrás").performClick()
        assertEquals(listOf("quitar /fotos/1.jpg", "descripción", "contacto", "atrás"), events.distinct())
    }

    @Test
    fun `paso 2 con lugar para mas fotos abre galeria y camara`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    ClaimFormUiState(step = ClaimFormStep.PHOTOS_AND_DESCRIPTION, type = BACHE),
                    formCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Opcional").assertIsDisplayed()
        compose.onNodeWithText("Galería").performClick()
        compose.onNodeWithText("Cámara").performClick()
        assertEquals(listOf("galería", "cámara"), events)
    }

    @Test
    fun `paso 3 mapa, direccion, aviso fuera de la zona y consentimiento`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    state = ClaimFormUiState(
                        step = ClaimFormStep.LOCATION,
                        location = PickedLocation(GeoPoint(-31.2447, -64.4655), 12f, "Av. Los Pinos 120"),
                        errors = setOf(ClaimFormError.CONSENT_REQUIRED),
                    ),
                    callbacks = formCallbacks(),
                    map = { _, onMoved, modifier ->
                        Box(modifier.testTag("mapa"))
                        onMoved(-31.0, -64.0)
                    },
                )
            }
        }
        compose.onNodeWithTag("mapa").assertExists()
        compose.onNodeWithText("Av. Los Pinos 120").assertExists()
        compose.onNodeWithText("Precisión del GPS: 12 m").assertExists()
        compose.onNodeWithText("El punto parece estar", substring = true).assertExists()
        compose.onNodeWithText(
            "Referencia (opcional)",
        ).performScrollTo().performTextInput("frente a la escuela")
        // La casilla y su error quedan fijos junto al botón de enviar, fuera del scroll.
        compose.onNodeWithText("Para enviar el reclamo marcá la casilla de arriba.").assertIsDisplayed()
        compose.onNodeWithText("Acepto", substring = true).assertIsDisplayed().performClick()
        compose.onNodeWithText("Usar mi ubicación").performScrollTo().performClick()
        compose.onNodeWithText("Enviar reclamo").performClick()
        assertEquals("pin -31.0", events.first())
        assertEquals(listOf("referencia", "consentimiento true", "ubicar", "siguiente"), events.distinct().drop(1))
    }

    @Test
    fun `paso 3 con el consentimiento ya dado y enviando`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    state = ClaimFormUiState(
                        step = ClaimFormStep.LOCATION,
                        location = PickedLocation(GeoPoint(-31.37, -64.51), 8f, "Plaza central"),
                        consent = true,
                        consentRemembered = true,
                        submitting = true,
                    ),
                    callbacks = formCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Ya aceptaste", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Acepto", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Enviando…").assertIsDisplayed()
        compose.onNodeWithText("Enviar reclamo").assertDoesNotExist()
        compose.onNodeWithText("Atrás").assertIsNotEnabled()
    }

    @Test
    fun `paso 3 con pin manual y buscando ubicacion`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    state = ClaimFormUiState(
                        step = ClaimFormStep.LOCATION,
                        locating = true,
                        location = PickedLocation(GeoPoint(-31.37, -64.52), accuracyMeters = null),
                    ),
                    callbacks = formCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Buscando tu ubicación…").assertIsNotEnabled()
        compose.onNodeWithText("Ubicación ajustada a mano").assertExists()
    }

    @Test
    fun `duplicado cercano ofrece sumarse o crear otro`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(ClaimFormUiState(step = ClaimFormStep.LOCATION, nearby = NEARBY), formCallbacks())
            }
        }
        compose.onNodeWithText("Ya hay un reclamo igual cerca").assertIsDisplayed()
        compose.onNodeWithText(
            "R-2026-000009 · Asignado · a 23 m · 2 vecinos sumados",
            substring = true,
        ).assertIsDisplayed()
        compose.onNodeWithText("Sumarme").performClick()
        compose.onNodeWithText("Es otro problema").performClick()
        assertEquals(listOf("sumarme", "crear"), events)
    }

    @Test
    fun `duplicado propio ofrece verlo`() {
        compose.setContent {
            VsclTheme {
                ClaimFormScreen(
                    ClaimFormUiState(step = ClaimFormStep.LOCATION, nearby = NEARBY.copy(isFollowing = true)),
                    formCallbacks(),
                )
            }
        }
        compose.onNodeWithText("Ya reportaste o seguís este problema (R-2026-000009).").assertIsDisplayed()
        compose.onNodeWithText("Ver el reclamo").assertIsDisplayed()
    }

    @Test
    fun `seguimiento con plazo, severidad ajustada con motivo e historial`() {
        val adjusted = claim().copy(
            severity = ClaimSeverity.BAJA,
            reportedSeverity = ClaimSeverity.MEDIA,
            address = "Av. Los Pinos 120",
            timeline = listOf(
                ClaimEvent(
                    ClaimEvent.Kind.STATUS,
                    ClaimStatus.ASIGNADO,
                    areaName = "Obras Públicas",
                    createdAt = CREATED,
                ),
                ClaimEvent(
                    ClaimEvent.Kind.SEVERITY,
                    fromSeverity = ClaimSeverity.MEDIA,
                    toSeverity = ClaimSeverity.BAJA,
                    publicNote = "No impide circular",
                    createdAt = CREATED,
                ),
                ClaimEvent(ClaimEvent.Kind.MITIGATED, createdAt = CREATED),
                ClaimEvent(ClaimEvent.Kind.NOTE, publicNote = "¿Podés indicar la altura?", createdAt = CREATED),
            ),
        )
        compose.setContent {
            VsclTheme {
                ClaimDetailScreen(
                    ClaimDetailUiState(isLoading = false, claim = adjusted, deadline = DeadlineLight.YELLOW),
                    ClaimDetailCallbacks(),
                )
            }
        }
        compose.onNodeWithText("R-2026-000123 · Asignado").assertIsDisplayed()
        compose.onNodeWithText("Área: Obras Públicas").assertIsDisplayed()
        compose.onNodeWithText("Por vencer · Plazo: 25/12/2026 09:00").assertIsDisplayed()
        compose.onNodeWithText("Vos indicaste Media.").assertExists()
        compose.onNodeWithText("El área la ajustó: “No impide circular”").assertExists()
        compose.onNodeWithText("Asignado · Obras Públicas").performScrollTo()
        compose.onNodeWithText("Severidad: Media → Baja").assertExists()
        compose.onNodeWithText("Zona asegurada").assertExists()
        compose.onNodeWithText("Mensaje del área").assertExists()
    }

    @Test
    fun `seguimiento de un reclamo rechazado por el servidor`() {
        compose.setContent {
            VsclTheme {
                ClaimDetailScreen(
                    ClaimDetailUiState(
                        isLoading = false,
                        claim = claim(syncState = SyncState.FAILED).copy(rejection = SubmitRejection.DAILY_LIMIT),
                    ),
                    ClaimDetailCallbacks(onRetry = { events += "reintentar" }, onDiscard = { events += "descartar" }),
                )
            }
        }
        compose.onNodeWithText(
            "No se pudo enviar: llegaste al límite de 5 reclamos por día. Probá mañana.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Reintentar").performClick()
        compose.onNodeWithText("Descartar").performClick()
        assertEquals(listOf("reintentar", "descartar"), events)
    }

    @Test
    fun `seguimiento pendiente, seguido o inexistente`() {
        var state by androidx.compose.runtime.mutableStateOf(
            ClaimDetailUiState(isLoading = false, claim = claim(syncState = SyncState.PENDING)),
        )
        compose.setContent { VsclTheme { ClaimDetailScreen(state, ClaimDetailCallbacks()) } }
        compose.onNodeWithText("Todavía no se envió. Se enviará solo cuando haya conexión.").assertIsDisplayed()

        state =
            ClaimDetailUiState(isLoading = false, claim = claim(isMine = false), error = UiText.Dynamic("Sin conexión"))
        compose.onNodeWithText("Lo seguís").assertIsDisplayed()
        compose.onNodeWithText("Sin conexión").assertIsDisplayed()

        state = ClaimDetailUiState(isLoading = false)
        compose.onNodeWithText("No encontramos este reclamo en el teléfono.").assertIsDisplayed()
    }

    @Test
    fun `textos de los rechazos y estados`() {
        val rejections = SubmitRejection.entries.map { it.messageRes() } + (null as SubmitRejection?).messageRes()
        assertEquals(7, rejections.size)
        assertEquals(8, ClaimStatus.entries.map { it.labelRes() }.distinct().size)
        assertEquals(10, ClaimFormError.entries.map { it.messageRes() }.distinct().size)
        assertEquals(3, DeadlineLight.entries.map { it.labelRes() }.distinct().size)
    }

    @Test
    fun `reclamo resuelto con estrellas accesibles, calificacion y reapertura con motivo`() {
        compose.setContent {
            VsclTheme {
                ClaimDetailScreen(
                    state = ClaimDetailUiState(
                        isLoading = false,
                        claim = claim("c1", status = ClaimStatus.RESUELTO),
                        resolved = ResolvedUiState(canRate = true, rating = RatingForm(stars = 3), reopenDaysLeft = 1),
                    ),
                    callbacks = ClaimDetailCallbacks(
                        resolved = ResolvedCallbacks(
                            onStars = { events += "estrellas $it" },
                            onSendRating = { events += "calificar" },
                            onReopen = { events += "reabrir $it" },
                        ),
                    ),
                )
            }
        }

        compose.onNodeWithText("¿Cómo te atendimos?").assertIsDisplayed()
        compose.onNode(hasContentDescription("3 de 5 estrellas") and isSelected()).assertExists()
        compose.onNodeWithContentDescription("5 de 5 estrellas").assertIsNotSelected().performClick()
        compose.onNodeWithText("Enviar calificación").performScrollTo().performClick()
        compose.onNodeWithText("Reabrir reclamo · queda 1 día").performScrollTo().performClick()
        compose.onNodeWithText("¿Qué sigue sin resolverse? (opcional)").performTextInput("Sigue el pozo")
        compose.onNodeWithText("Reabrir").performClick()

        assertEquals(listOf("estrellas 5", "calificar", "reabrir Sigue el pozo"), events)
    }

    @Test
    fun `calificacion enviada muestra el agradecimiento`() {
        compose.setContent {
            VsclTheme {
                ClaimDetailScreen(
                    state = ClaimDetailUiState(
                        isLoading = false,
                        claim = claim("c1", status = ClaimStatus.RESUELTO),
                        resolved = ResolvedUiState(canRate = true, rating = RatingForm(stars = 5, isSaved = true)),
                    ),
                    callbacks = ClaimDetailCallbacks(),
                )
            }
        }
        compose.onNodeWithText("¡Gracias por calificar!", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Enviar calificación").assertDoesNotExist()
    }

    @Test
    fun `seguimiento resuelto en tema oscuro y con letra al 200 por ciento`() {
        compose.setContent {
            LargeFont {
                VsclTheme(darkTheme = true) {
                    ClaimDetailScreen(
                        state = ClaimDetailUiState(
                            isLoading = false,
                            claim = claim("c1", status = ClaimStatus.RESUELTO),
                            resolved = ResolvedUiState(
                                canRate = true,
                                rating = RatingForm(stars = 4),
                                reopenDaysLeft = 3,
                            ),
                        ),
                        callbacks = ClaimDetailCallbacks(),
                    )
                }
            }
        }
        compose.onNodeWithText("Media").assertIsDisplayed()
        compose.onNodeWithText("4 de 5 estrellas").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Enviar calificación").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reabrir reclamo · quedan 3 días").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `tus datos explica que se borra, confirma y avisa al terminar`() {
        var state by mutableStateOf(MyDataUiState())
        var confirmed = 0
        compose.setContent {
            VsclTheme {
                MyDataScreen(
                    state = state,
                    callbacks = MyDataCallbacks(
                        onAskToDelete = { state = state.copy(confirming = true) },
                        onDismiss = { state = state.copy(confirming = false) },
                        onConfirmDelete = { confirmed++ },
                    ),
                )
            }
        }
        compose.onNodeWithText("Qué guardamos").assertIsDisplayed()
        compose.onNodeWithText("sin nada que los vincule a vos", substring = true).assertExists()
        compose.onNodeWithText("Política de privacidad").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Borrar mis datos").performScrollTo().performClick()
        compose.onNodeWithText("¿Borrar tus datos?").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("¿Borrar tus datos?").assertDoesNotExist()

        compose.onNodeWithText("Borrar mis datos").performScrollTo().performClick()
        compose.onNodeWithText("Borrar").performClick()
        assertEquals(1, confirmed)

        state = MyDataUiState(deleted = true)
        compose.onNodeWithText("Listo: borramos tus datos de la app y del servidor.").assertIsDisplayed()
        compose.onNodeWithText("Volver").assertIsDisplayed()
    }

    private fun formCallbacks() = ClaimFormCallbacks(
        onBack = { events += "atrás" },
        onNext = { events += "siguiente" },
        onRetryTypes = { events += "tipos" },
        onTypeSelected = { events += "tipo ${it.code}" },
        onSeveritySelected = { events += "severidad ${it.name}" },
        onEmergencyDismissed = { events += "seguir" },
        onCall = { events += "llamar $it" },
        onDescriptionChange = { events += "descripción" },
        onContactChange = { events += "contacto" },
        onPickFromGallery = { events += "galería" },
        onTakePhoto = { events += "cámara" },
        onRemovePhoto = { events += "quitar ${it.path}" },
        onLocate = { events += "ubicar" },
        onPinMoved = { lat, _ -> events += "pin $lat" },
        onReferenceChange = { events += "referencia" },
        onConsentChange = { events += "consentimiento $it" },
        onJoinNearby = { events += "sumarme" },
        onIgnoreNearby = { events += "crear" },
    )
}

private operator fun <T> androidx.compose.runtime.MutableState<T>.setValue(
    thisObj: Any?,
    property: kotlin.reflect.KProperty<*>,
    value: T,
) {
    this.value = value
}

private operator fun <T> androidx.compose.runtime.MutableState<T>.getValue(
    thisObj: Any?,
    property: kotlin.reflect.KProperty<*>,
): T = value

/** Letra del sistema al 200 % (el máximo de Android 14). */
@androidx.compose.runtime.Composable
private fun LargeFont(content: @androidx.compose.runtime.Composable () -> Unit) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides
            androidx.compose.ui.unit.Density(density.density, fontScale = 2f),
        content = content,
    )
}
