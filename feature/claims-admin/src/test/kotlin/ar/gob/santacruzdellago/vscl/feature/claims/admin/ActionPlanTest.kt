package ar.gob.santacruzdellago.vscl.feature.claims.admin

import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.ACCEPT
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.ADJUST_SEVERITY
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.ASSIGN
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.CONFIRM_SEVERITY
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.DERIVE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.MITIGATE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.NOTE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.PAUSE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.REJECT
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.REOPEN
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.RESOLVE
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.RESUME
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction.TAKE
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.ActionGroup
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.descriptionRes
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.isDestructive
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.nextHintRes
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.planActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionPlanTest {
    @Test
    fun `el próximo paso sigue el ciclo del reclamo`() {
        // Supervisor sobre un alto sin confirmar: primero la severidad.
        assertEquals(CONFIRM_SEVERITY, planActions(listOf(ADJUST_SEVERITY, TAKE, MITIGATE, CONFIRM_SEVERITY)).next)
        // Mesa de entradas con un "Otros" recibido: elegir el área.
        assertEquals(ACCEPT, planActions(listOf(ACCEPT, REJECT, NOTE)).next)
        // Confirmado: tomarlo antes que asegurar la zona.
        assertEquals(TAKE, planActions(listOf(TAKE, MITIGATE, DERIVE, NOTE)).next)
        // En curso y alto sin asegurar: la zona antes que resolver.
        assertEquals(MITIGATE, planActions(listOf(MITIGATE, PAUSE, RESOLVE, NOTE)).next)
        assertEquals(RESUME, planActions(listOf(RESUME, NOTE)).next)
        assertEquals(RESOLVE, planActions(listOf(PAUSE, RESOLVE, NOTE)).next)
    }

    @Test
    fun `decidir no se propone como próximo paso`() {
        assertNull(planActions(listOf(ASSIGN, DERIVE, REJECT, NOTE)).next)
        assertNull(planActions(listOf(REOPEN, NOTE)).next)
        assertNull(planActions(emptyList()).next)
    }

    @Test
    fun `el resto va agrupado, en orden y con rechazar al final`() {
        val plan = planActions(listOf(NOTE, REJECT, ASSIGN, DERIVE, PAUSE, ADJUST_SEVERITY, TAKE, CONFIRM_SEVERITY))
        assertEquals(CONFIRM_SEVERITY, plan.next)
        assertEquals(
            listOf(
                ActionGroup.SEVERITY to listOf(ADJUST_SEVERITY),
                ActionGroup.WORK to listOf(TAKE, PAUSE),
                ActionGroup.ROUTING to listOf(ASSIGN, DERIVE),
                ActionGroup.OTHER to listOf(NOTE, REJECT),
            ),
            plan.groups,
        )
        assertEquals(7, plan.othersCount)
    }

    @Test
    fun `cada acción tiene descripción y solo rechazar es destructiva`() {
        assertEquals(StaffAction.entries.size, StaffAction.entries.map { it.descriptionRes() }.toSet().size)
        assertEquals(listOf(REJECT), StaffAction.entries.filter { it.isDestructive })
        listOf(CONFIRM_SEVERITY, ACCEPT, TAKE, MITIGATE, RESUME, RESOLVE).forEach { assertNotNull(it.nextHintRes()) }
        assertTrue(listOf(ASSIGN, DERIVE, REJECT, NOTE, REOPEN, PAUSE).all { it.nextHintRes() == null })
    }
}
