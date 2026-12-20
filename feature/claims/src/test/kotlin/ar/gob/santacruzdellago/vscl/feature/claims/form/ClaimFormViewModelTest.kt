package ar.gob.santacruzdellago.vscl.feature.claims.form

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormError
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimFormStep
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.claims.BACHE
import ar.gob.santacruzdellago.vscl.feature.claims.FakeClaimTypesRepository
import ar.gob.santacruzdellago.vscl.feature.claims.FakeClaimsRepository
import ar.gob.santacruzdellago.vscl.feature.claims.FakeConsentStore
import ar.gob.santacruzdellago.vscl.feature.claims.FakeGeocoder
import ar.gob.santacruzdellago.vscl.feature.claims.FakeLocationProvider
import ar.gob.santacruzdellago.vscl.feature.claims.FakePhotoStore
import ar.gob.santacruzdellago.vscl.feature.claims.LUMINARIA
import ar.gob.santacruzdellago.vscl.feature.claims.NEARBY
import ar.gob.santacruzdellago.vscl.feature.claims.R
import ar.gob.santacruzdellago.vscl.feature.claims.RUIDOS
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClaimFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val types = FakeClaimTypesRepository()
    private val claims = FakeClaimsRepository()
    private val photos = FakePhotoStore()
    private val location = FakeLocationProvider()
    private val geocoder = FakeGeocoder()
    private val consent = FakeConsentStore()

    private fun viewModel() = ClaimFormViewModel(types, claims, photos, location, geocoder, consent) { "local-1" }

    /** Completa los tres pasos con un bache de severidad media. */
    private fun ClaimFormViewModel.fillValid() {
        onTypeSelected(BACHE)
        onSeveritySelected(ClaimSeverity.MEDIA)
        onNext()
        onDescriptionChange("Pozo que obliga a esquivarlo")
        onNext()
        onLocate()
        onConsentChange(true)
    }

    @Test
    fun `carga los tipos y avisa si no pudo refrescarlos`() = runTest {
        types.result = Result.failure(AppError.Network())
        val vm = viewModel()
        assertEquals(3, vm.uiState.value.types.size)
        assertFalse(vm.uiState.value.typesLoading)
        assertTrue(vm.uiState.value.typesError != null)

        types.result = Result.success(Unit)
        vm.refreshTypes()
        assertNull(vm.uiState.value.typesError)
    }

    @Test
    fun `la severidad no viene elegida y el paso 1 la exige`() = runTest {
        val vm = viewModel()
        assertNull(vm.uiState.value.severity)
        vm.onNext()
        assertEquals(setOf(ClaimFormError.TYPE_REQUIRED, ClaimFormError.SEVERITY_REQUIRED), vm.uiState.value.errors)

        vm.onTypeSelected(BACHE)
        vm.onSeveritySelected(ClaimSeverity.BAJA)
        vm.onNext()
        assertEquals(ClaimFormStep.PHOTOS_AND_DESCRIPTION, vm.uiState.value.step)
    }

    @Test
    fun `elegir alta muestra el aviso de emergencias y exige foto`() = runTest {
        val vm = viewModel()
        vm.onTypeSelected(BACHE)
        vm.onSeveritySelected(ClaimSeverity.ALTA)
        assertTrue(vm.uiState.value.showEmergencyNotice)
        assertTrue(vm.uiState.value.photoRequired)
        vm.onEmergencyNoticeDismissed()
        assertFalse(vm.uiState.value.showEmergencyNotice)

        vm.onNext()
        vm.onDescriptionChange("Socavón que corta la calle")
        vm.onNext()
        assertEquals(setOf(ClaimFormError.PHOTO_REQUIRED), vm.uiState.value.errors)
    }

    @Test
    fun `cambiar a un tipo sin alta borra la severidad elegida`() = runTest {
        val vm = viewModel()
        vm.onTypeSelected(BACHE)
        vm.onSeveritySelected(ClaimSeverity.ALTA)
        vm.onTypeSelected(RUIDOS)
        assertNull(vm.uiState.value.severity)
        vm.onSeveritySelected(ClaimSeverity.MEDIA)
        vm.onTypeSelected(BACHE)
        assertEquals(ClaimSeverity.MEDIA, vm.uiState.value.severity)
    }

    @Test
    fun `no envia si falta la foto en un tipo que la exige`() = runTest {
        val vm = viewModel()
        vm.onTypeSelected(LUMINARIA)
        vm.onSeveritySelected(ClaimSeverity.MEDIA)
        vm.onNext()
        vm.onDescriptionChange("Columna apagada hace tres días")
        vm.onSubmit()
        assertTrue(ClaimFormError.PHOTO_REQUIRED in vm.uiState.value.errors)
        assertEquals(ClaimFormStep.PHOTOS_AND_DESCRIPTION, vm.uiState.value.step)
        assertTrue(claims.enqueued.isEmpty())
    }

    @Test
    fun `fotos hasta 3, quitar borra el archivo y un error se informa`() = runTest {
        val vm = viewModel()
        vm.uiEvents.test {
            repeat(4) { vm.onPhotoPicked("content://foto/$it") }
            assertEquals(3, vm.uiState.value.photos.size)
            assertFalse(vm.uiState.value.canAddPhoto)

            val first = vm.uiState.value.photos.first()
            vm.onPhotoRemoved(first)
            assertEquals(listOf(first), photos.deleted)

            photos.fail = true
            vm.onPhotoPicked("content://foto/rota")
            assertTrue(awaitItem() is ClaimFormEvent.Message)
            assertEquals(2, vm.uiState.value.photos.size)
            assertFalse(vm.uiState.value.photoBusy)
        }
    }

    @Test
    fun `textos con tope y contacto invalido`() = runTest {
        val vm = viewModel()
        vm.onDescriptionChange("x".repeat(600))
        assertEquals(500, vm.uiState.value.description.length)
        vm.onReferenceChange("r".repeat(300))
        assertEquals(200, vm.uiState.value.reference.length)
        vm.onTypeSelected(BACHE)
        vm.onSeveritySelected(ClaimSeverity.BAJA)
        vm.onNext()
        vm.onContactChange("no es un contacto")
        vm.onNext()
        assertEquals(setOf(ClaimFormError.CONTACT_INVALID), vm.uiState.value.errors)
        vm.onContactChange("vecina@example.org")
        assertTrue(vm.uiState.value.errors.isEmpty())
    }

    @Test
    fun `ubica con el gps, busca la direccion y al mover el pin pasa a manual`() = runTest {
        val vm = viewModel()
        vm.onLocate()
        val gps = vm.uiState.value.location!!
        assertEquals(12f, gps.accuracyMeters)
        assertEquals("Av. Los Pinos 120", gps.address)
        assertFalse(vm.uiState.value.outsideArea)

        vm.onPinMoved(-31.2447, -64.4655) // Cosquín
        val manual = vm.uiState.value.location!!
        assertNull(manual.accuracyMeters)
        assertTrue(vm.uiState.value.outsideArea)
        assertEquals(2, geocoder.calls.size)
    }

    @Test
    fun `si el gps falla avisa y deja mover el pin`() = runTest {
        location.result = Result.failure(AppError.NotFound())
        val vm = viewModel()
        vm.uiEvents.test {
            vm.onLocate()
            assertEquals(ClaimFormEvent.Message(UiText.Resource(R.string.feature_claims_location_failed)), awaitItem())
        }
        assertNull(vm.uiState.value.location)
        assertFalse(vm.uiState.value.locating)
    }

    @Test
    fun `una ubicacion poco precisa pide ajustar el pin`() = runTest {
        location.result =
            Result.success(ar.gob.santacruzdellago.vscl.core.location.DeviceLocation(-31.37, -64.52, 120f))
        val vm = viewModel()
        vm.fillValid()
        vm.onSubmit()
        assertEquals(setOf(ClaimFormError.LOCATION_INACCURATE), vm.uiState.value.errors)
        assertEquals(ClaimFormStep.LOCATION, vm.uiState.value.step)
    }

    @Test
    fun `enviar sin duplicados encola el reclamo y abre su seguimiento`() = runTest {
        val vm = viewModel()
        vm.uiEvents.test {
            vm.fillValid()
            vm.onReferenceChange("frente a la escuela")
            vm.onNext() // en el último paso, “Siguiente” es “Enviar”
            assertEquals(ClaimFormEvent.Submitted("local-1"), awaitItem())
        }
        val draft = claims.enqueued.single()
        assertEquals("local-1" to "Av. Los Pinos 120", draft.localId to draft.location?.address)
        assertEquals("frente a la escuela", draft.reference)
        assertFalse(vm.uiState.value.submitting)
    }

    @Test
    fun `el consentimiento se recuerda al enviar y no se vuelve a pedir`() = runTest {
        val vm = viewModel()
        assertFalse(vm.uiState.value.consentRemembered)
        vm.uiEvents.test {
            vm.fillValid()
            vm.onSubmit()
            awaitItem()
        }
        assertTrue(consent.state.value)

        val next = viewModel()
        assertTrue(next.uiState.value.consentRemembered)
        assertTrue(next.uiState.value.consent)
        next.uiEvents.test {
            next.onTypeSelected(BACHE)
            next.onSeveritySelected(ClaimSeverity.MEDIA)
            next.onNext()
            next.onDescriptionChange("Pozo que obliga a esquivarlo")
            next.onNext()
            next.onLocate()
            next.onSubmit() // sin tildar nada
            assertEquals(ClaimFormEvent.Submitted("local-1"), awaitItem())
        }
    }

    @Test
    fun `sin enviar no se recuerda el consentimiento`() = runTest {
        val vm = viewModel()
        vm.fillValid()
        assertFalse(consent.state.value)
    }

    @Test
    fun `si hay un reclamo igual cerca ofrece sumarse`() = runTest {
        claims.nearby = Result.success(NEARBY)
        val vm = viewModel()
        vm.onPhotoPicked("content://foto/1")
        vm.uiEvents.test {
            vm.fillValid()
            vm.onSubmit()
            assertEquals(NEARBY, vm.uiState.value.nearby)

            vm.onJoinNearby()
            assertEquals(ClaimFormEvent.OpenExisting("c9"), awaitItem())
        }
        assertEquals(listOf("c9" to ClaimSeverity.MEDIA), claims.joined)
        assertTrue(claims.enqueued.isEmpty())
        assertEquals(listOf(LocalPhoto("/fotos/1.jpg")), photos.deleted)
        assertNull(vm.uiState.value.nearby)
    }

    @Test
    fun `es otro problema crea el reclamo y no vuelve a preguntar`() = runTest {
        claims.nearby = Result.success(NEARBY)
        val vm = viewModel()
        vm.uiEvents.test {
            vm.fillValid()
            vm.onSubmit()
            vm.onIgnoreNearby()
            assertEquals(ClaimFormEvent.Submitted("local-1"), awaitItem())
        }
        assertEquals(1, claims.nearbyCalls)
    }

    @Test
    fun `si ya es mio abre el existente y si sumarse falla avisa`() = runTest {
        claims.nearby = Result.success(NEARBY.copy(isMine = true))
        val vm = viewModel()
        vm.uiEvents.test {
            vm.fillValid()
            vm.onSubmit()
            vm.onJoinNearby()
            assertEquals(ClaimFormEvent.OpenExisting("c9"), awaitItem())
            assertTrue(claims.joined.isEmpty())

            claims.nearby = Result.success(NEARBY)
            claims.joinResult = Result.failure(AppError.Network())
            vm.onPinMoved(-31.3701, -64.5174) // nueva ubicación: vuelve a consultar
            vm.onSubmit()
            vm.onJoinNearby()
            assertTrue(awaitItem() is ClaimFormEvent.Message)
        }
    }

    @Test
    fun `sin conexion para consultar duplicados encola igual`() = runTest {
        claims.nearby = Result.failure(AppError.Network())
        val vm = viewModel()
        vm.uiEvents.test {
            vm.fillValid()
            vm.onSubmit()
            assertEquals(ClaimFormEvent.Submitted("local-1"), awaitItem())
        }
    }

    @Test
    fun `atras vuelve de paso y en el primero cierra`() = runTest {
        val vm = viewModel()
        assertFalse(vm.onBack())
        vm.onTypeSelected(BACHE)
        vm.onSeveritySelected(ClaimSeverity.BAJA)
        vm.onNext()
        assertTrue(vm.onBack())
        assertEquals(ClaimFormStep.TYPE_AND_SEVERITY, vm.uiState.value.step)
    }
}
