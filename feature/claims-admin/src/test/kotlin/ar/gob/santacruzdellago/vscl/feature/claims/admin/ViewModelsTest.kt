package ar.gob.santacruzdellago.vscl.feature.claims.admin

import ar.gob.santacruzdellago.vscl.core.claims.data.admin.StaffSignInException
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AreaPerformance
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.testing.MainDispatcherRule
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.DashboardViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.login.LoginViewModel
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ViewModelsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val auth = FakeStaffAuth()
    private val claims = FakeAdminClaims()

    @Test
    fun `login valida, entra y explica cada error con texto`() = runTest {
        val vm = LoginViewModel(auth, configured = true)
        assertFalse(vm.uiState.value.canSubmit)
        vm.signIn()
        assertTrue(auth.signIns.isEmpty())

        vm.onEmailChange(" ana@vscl.gob.ar ")
        vm.onPasswordChange("secreta")
        assertTrue(vm.uiState.value.canSubmit)
        vm.signIn()
        assertEquals(listOf("ana@vscl.gob.ar" to "secreta"), auth.signIns)
        assertEquals("", vm.uiState.value.password)
        assertNull(vm.uiState.value.error)

        val reasons = mapOf(
            StaffSignInException.Reason.INVALID_CREDENTIALS to R.string.feature_claims_admin_login_invalid,
            StaffSignInException.Reason.NOT_STAFF to R.string.feature_claims_admin_login_not_staff,
            StaffSignInException.Reason.NETWORK to R.string.feature_claims_admin_login_network,
        )
        reasons.forEach { (reason, text) ->
            auth.signInResult = Result.failure(StaffSignInException(reason))
            vm.onPasswordChange("x")
            vm.signIn()
            assertEquals(UiText.Resource(text), vm.uiState.value.error)
        }
        auth.signInResult = Result.failure(AppError.Unknown())
        vm.onPasswordChange("x")
        vm.signIn()
        assertTrue(vm.uiState.value.error is UiText.Resource)
    }

    @Test
    fun `sin proyecto configurado no se puede ingresar`() {
        val vm = LoginViewModel(auth, configured = false)
        vm.onEmailChange("a@b.c")
        vm.onPasswordChange("x")
        assertTrue(vm.uiState.value.notConfigured)
        assertFalse(vm.uiState.value.canSubmit)
    }

    @Test
    fun `la bandeja ordena, filtra, resume y cierra sesión`() = runTest {
        claims.inbox.value = listOf(
            inboxClaim("baja", severity = ClaimSeverity.BAJA),
            inboxClaim("alta", severity = ClaimSeverity.ALTA, assigneeName = "Ana"),
            inboxClaim("vencido", dueAt = NOW.minusSeconds(60), confirmed = false),
        )
        val vm = InboxViewModel(claims, auth, clock)
        val state = vm.uiState.first { !it.isLoading }

        assertEquals(listOf("alta", "vencido", "baja"), state.items.map { it.claim.id })
        assertEquals(SUPERVISOR, state.profile)
        assertEquals(3, state.summary.open)
        assertEquals(1, state.summary.overdue)
        assertEquals(1, claims.refreshes)

        vm.toggleSeverity(ClaimSeverity.ALTA)
        assertEquals(listOf("alta"), vm.uiState.first { it.filter.severities.isNotEmpty() }.items.map { it.claim.id })
        vm.toggleSeverity(ClaimSeverity.ALTA)
        vm.toggleOverdue()
        assertEquals(listOf("vencido"), vm.uiState.first { it.filter.onlyOverdue }.items.map { it.claim.id })
        vm.toggleOverdue()
        vm.toggleUnassigned()
        assertEquals(2, vm.uiState.first { it.filter.onlyUnassigned }.items.size)
        vm.toggleUnconfirmed()
        assertEquals(listOf("vencido"), vm.uiState.first { it.filter.onlyUnconfirmed }.items.map { it.claim.id })
        vm.toggleClosed()
        assertTrue(vm.uiState.first { it.filter.includeClosed }.filter.isActive)
        vm.clearFilters()
        assertFalse(vm.uiState.first { !it.filter.isActive }.filter.isActive)

        vm.signOut()
        assertTrue(auth.signedOut)
    }

    @Test
    fun `si no hay red la bandeja lo avisa sin bloquear`() = runTest {
        claims.refreshResult = Result.failure(AppError.Network())
        val vm = InboxViewModel(claims, auth, clock)
        val state = vm.uiState.first { it.error != null }
        assertTrue(state.items.isEmpty())
        claims.refreshResult = Result.success(Unit)
        vm.refresh()
        assertNull(vm.uiState.first { it.error == null }.error)
    }

    private fun row(id: Int, days: Double?) = AreaPerformance(
        id, "Área $id", open = 2, overdue = 1, highOpen = 0, created = 4, resolved = 3, avgFirstResponseHours = null,
        avgResolutionDays = days, withinDeadlinePct = 80.0, mitigatedOnTimePct = null, highReclassifiedPct = null,
        avgRating = null,
    )

    @Test
    fun `el tablero pide el mes en curso y navega entre meses`() = runTest {
        val directory = FakeDirectory()
        directory.performance = Result.success(listOf(row(1, 9.4), row(2, null), row(3, 0.6)))
        val vm = DashboardViewModel(directory, auth, clock)
        val state = vm.uiState.first { !it.isLoading }

        assertEquals(YearMonth.of(2026, 12), state.period.month)
        assertEquals(
            Instant.parse("2026-12-01T03:00:00Z") to Instant.parse("2027-01-01T03:00:00Z"),
            directory.periods.single(),
        )
        assertEquals(6, state.totals.open)
        assertEquals(listOf(3, 1, 2), state.byResolution.map { it.areaId })
        assertFalse(state.canGoNext)
        assertEquals(SUPERVISOR, vm.uiState.first { it.profile != null }.profile)

        vm.next()
        assertEquals(1, directory.periods.size)
        vm.previous()
        assertEquals(YearMonth.of(2026, 11), vm.uiState.first { !it.isLoading }.period.month)
        assertTrue(vm.uiState.value.canGoNext)
        vm.next()
        assertEquals(YearMonth.of(2026, 12), vm.uiState.first { !it.isLoading }.period.month)

        directory.performance = Result.failure(AppError.Network())
        vm.retry()
        assertTrue(vm.uiState.first { !it.isLoading }.error != null)
    }
}
