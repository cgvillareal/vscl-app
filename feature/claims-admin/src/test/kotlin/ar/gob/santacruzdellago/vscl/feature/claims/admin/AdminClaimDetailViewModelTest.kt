package ar.gob.santacruzdellago.vscl.feature.claims.admin

import app.cash.turbine.test
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionError
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ActionRejected
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.PhotoKind
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffEvent
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffRole
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.ActionForm
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.AdminClaimDetailViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.AdminDetailEvent
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.FormField
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AdminClaimDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val auth = FakeStaffAuth()
    private val claims = FakeAdminClaims()
    private val actions = FakeActions()
    private val directory = FakeDirectory()
    private val photos = FakePhotoStore()

    private fun viewModel(id: String = "c1") =
        AdminClaimDetailViewModel(id, claims, actions, directory, photos, auth, clock)

    private val done = AdminDetailEvent.Message(UiText.Resource(R.string.feature_claims_admin_done))

    @Test
    fun `muestra el reclamo, sus acciones según el rol, el historial y las fotos`() = runTest {
        claims.inbox.value = listOf(inboxClaim(confirmed = false))
        val event = StaffEvent(ClaimEvent(ClaimEvent.Kind.NOTE, createdAt = NOW), "Ana", "Llevar retro")
        claims.history = Result.success(listOf(event))
        claims.photos = Result.success(listOf(ClaimPhoto("https://x/1.jpg", PhotoKind.VECINO)))

        val state = viewModel().uiState.first { it.history.isNotEmpty() }

        assertEquals("c1", state.claim?.id)
        assertEquals(StaffAction.CONFIRM_SEVERITY, state.actions.first())
        assertTrue(StaffAction.DERIVE in state.actions)
        assertEquals(1, state.photos.size)
        assertEquals(0, claims.refreshes)

        auth.current.value = SUPERVISOR.copy(role = StaffRole.AGENTE)
        assertFalse(
            StaffAction.DERIVE in viewModel().uiState.first {
                it.claim != null && it.actions.isNotEmpty()
            }.actions,
        )
    }

    @Test
    fun `abierto desde fuera de la bandeja la carga y si no está lo dice`() = runTest {
        claims.history = Result.failure(AppError.Network())
        val state = viewModel("otro").uiState.first { !it.isLoading }
        assertNull(state.claim)
        assertEquals(1, claims.refreshes)
        assertTrue(state.error != null)
    }

    @Test
    fun `confirmar la severidad y tomar no abren diálogo`() = runTest {
        claims.inbox.value = listOf(inboxClaim(confirmed = false))
        val vm = viewModel()
        vm.uiState.first { it.claim != null }
        vm.uiEvents.test {
            vm.onAction(StaffAction.CONFIRM_SEVERITY)
            assertEquals(done, awaitItem())
            vm.onAction(StaffAction.TAKE)
            assertEquals(done, awaitItem())
        }
        assertEquals(listOf("severity c1 MEDIA null", "status c1 EN_CURSO null null null"), actions.calls)
        assertNull(vm.uiState.value.form)
    }

    @Test
    fun `pausar exige motivo y el error del servidor se explica`() = runTest {
        claims.inbox.value = listOf(inboxClaim(status = ClaimStatus.EN_CURSO))
        val vm = viewModel()
        vm.uiState.first { it.claim != null }

        vm.onAction(StaffAction.PAUSE)
        val form = vm.uiState.first { it.form != null }.form!!
        assertEquals(setOf(FormField.TEXT), form.fields)
        assertFalse(form.canConfirm)
        vm.confirm()
        assertTrue(actions.calls.isEmpty())

        actions.result = Result.failure(ActionRejected(ActionError.INVALID_TRANSITION))
        vm.onTextChange("  Faltan materiales ")
        vm.uiEvents.test {
            vm.confirm()
            assertEquals(
                AdminDetailEvent.Message(UiText.Resource(R.string.feature_claims_admin_error_transition)),
                awaitItem(),
            )
        }
        assertEquals("status c1 EN_ESPERA Faltan materiales null null", actions.calls.single())
        assertTrue("el diálogo queda abierto para reintentar", vm.uiState.value.form != null)

        actions.result = Result.success(Unit)
        vm.confirm()
        assertNull(vm.uiState.first { it.form == null }.form)
    }

    @Test
    fun `derivar elige otra área y ajustar elige otra severidad`() = runTest {
        claims.inbox.value = listOf(inboxClaim())
        val vm = viewModel()
        vm.uiState.first { it.claim != null }

        vm.onAction(StaffAction.DERIVE)
        val derive = vm.uiState.first { it.form?.areas?.isNotEmpty() == true }.form!!
        assertEquals(listOf(2), derive.areas.map { it.id })
        vm.onAreaChange(2)
        vm.onTextChange("Corresponde a poda")
        vm.confirm()
        vm.uiState.first { it.form == null }

        vm.onAction(StaffAction.ADJUST_SEVERITY)
        vm.onSeverityChange(ClaimSeverity.BAJA)
        vm.onTextChange("No impide circular")
        vm.confirm()
        vm.uiState.first { it.form == null }

        assertEquals(
            listOf("status c1 DERIVADO Corresponde a poda null 2", "severity c1 BAJA No impide circular"),
            actions.calls,
        )
    }

    @Test
    fun `asignar lista el personal del área y la nota puede ser interna`() = runTest {
        claims.inbox.value = listOf(inboxClaim())
        val vm = viewModel()
        vm.uiState.first { it.claim != null }

        vm.onAction(StaffAction.ASSIGN)
        assertEquals("Ana", vm.uiState.first { it.form?.staff != null }.form!!.staff!!.single().name)
        vm.onAssigneeChange("a1")
        vm.confirm()
        vm.uiState.first { it.form == null }

        vm.onAction(StaffAction.NOTE)
        vm.onTextChange("Llevar retro")
        vm.onInternalChange(true)
        vm.confirm()
        vm.uiState.first { it.form == null }
        vm.onAction(StaffAction.NOTE)
        vm.onTextChange("¿Podés indicar la columna?")
        vm.confirm()
        vm.uiState.first { it.form == null }

        assertEquals(
            listOf("assign c1 a1", "note c1 null Llevar retro", "note c1 ¿Podés indicar la columna? null"),
            actions.calls,
        )
    }

    @Test
    fun `zona asegurada pide foto, la cámara reemplaza la anterior y cancelar la borra`() = runTest {
        claims.inbox.value = listOf(inboxClaim(severity = ClaimSeverity.ALTA, mitigationDueAt = NOW.plusSeconds(60)))
        val vm = viewModel()
        vm.uiState.first { it.claim != null }

        vm.onAction(StaffAction.MITIGATE)
        assertFalse(vm.uiState.first { it.form != null }.form!!.canConfirm)
        vm.uiEvents.test {
            vm.onTakePhoto()
            assertEquals(AdminDetailEvent.TakePhoto, awaitItem())
        }
        vm.onPhotoTaken("content://foto/1")
        vm.onPhotoTaken("content://foto/2")
        val form = vm.uiState.first { it.form?.photo?.path == "/fotos/2.jpg" }.form!!
        assertTrue(form.canConfirm)
        assertEquals(listOf(LocalPhoto("/fotos/1.jpg")), photos.deleted)

        photos.fail = true
        vm.uiEvents.test {
            vm.onPhotoTaken("content://foto/3")
            assertEquals(
                AdminDetailEvent.Message(UiText.Resource(R.string.feature_claims_admin_photo_error)),
                awaitItem(),
            )
        }
        vm.onTextChange("Vallado")
        vm.confirm()
        vm.uiState.first { it.form == null }
        assertEquals("mitigated c1 /fotos/2.jpg Vallado", actions.calls.single())

        vm.onAction(StaffAction.RESOLVE)
        photos.fail = false
        vm.onPhotoTaken("content://foto/4")
        vm.uiState.first { it.form?.photo != null }
        vm.dismissForm()
        assertNull(vm.uiState.first { it.form == null }.form)
        assertEquals(LocalPhoto("/fotos/3.jpg"), photos.deleted.last())
    }

    @Test
    fun `resolver sin foto manda la nota`() = runTest {
        claims.inbox.value = listOf(inboxClaim(status = ClaimStatus.EN_CURSO))
        val vm = viewModel()
        vm.uiState.first { it.claim != null }
        vm.onAction(StaffAction.RESOLVE)
        vm.onTextChange("Se rellenó y compactó")
        vm.confirm()
        vm.uiState.first { it.form == null }
        assertEquals("resolve c1 Se rellenó y compactó null", actions.calls.single())
    }

    @Test
    fun `el formulario valida cada campo`() {
        assertTrue(ActionForm(StaffAction.REOPEN, text = "x").canConfirm)
        assertFalse(ActionForm(StaffAction.ACCEPT).canConfirm)
        assertTrue(ActionForm(StaffAction.ACCEPT, areaId = 3).canConfirm)
        assertFalse(ActionForm(StaffAction.ASSIGN).canConfirm)
        assertFalse(ActionForm(StaffAction.ADJUST_SEVERITY, text = "x").canConfirm)
        assertFalse(ActionForm(StaffAction.RESOLVE, text = "x", importingPhoto = true).canConfirm)
        assertTrue(ActionForm(StaffAction.TAKE).fields.isEmpty())
        assertEquals(setOf(FormField.TEXT, FormField.INTERNAL_TOGGLE), ActionForm(StaffAction.NOTE).fields)
    }
}
