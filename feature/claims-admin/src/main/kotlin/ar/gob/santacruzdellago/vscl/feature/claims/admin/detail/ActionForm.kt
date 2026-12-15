package ar.gob.santacruzdellago.vscl.feature.claims.admin.detail

import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.Area
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffMember

/** Qué pide cada acción en su diálogo. */
enum class FormField { TEXT, SEVERITY, AREA, AGENT, PHOTO, INTERNAL_TOGGLE }

internal fun StaffAction.fields(): Set<FormField> = when (this) {
    StaffAction.ADJUST_SEVERITY -> setOf(FormField.SEVERITY, FormField.TEXT)
    StaffAction.ACCEPT, StaffAction.DERIVE -> setOf(FormField.AREA, FormField.TEXT)
    StaffAction.ASSIGN -> setOf(FormField.AGENT)
    StaffAction.MITIGATE, StaffAction.RESOLVE -> setOf(FormField.PHOTO, FormField.TEXT)
    StaffAction.NOTE -> setOf(FormField.TEXT, FormField.INTERNAL_TOGGLE)
    StaffAction.PAUSE, StaffAction.REJECT, StaffAction.REOPEN -> setOf(FormField.TEXT)
    StaffAction.CONFIRM_SEVERITY, StaffAction.TAKE, StaffAction.RESUME -> emptySet()
}

/**
 * Diálogo abierto de una acción. Valida lo mismo que el servidor para no mandar algo que va a
 * rechazar: motivo en las que lo exigen, foto en “Zona asegurada”, área al derivar.
 */
data class ActionForm(
    val action: StaffAction,
    val text: String = "",
    val internal: Boolean = false,
    val severity: ClaimSeverity? = null,
    val areaId: Int? = null,
    val assigneeId: String? = null,
    val photo: LocalPhoto? = null,
    val importingPhoto: Boolean = false,
    val areas: List<Area> = emptyList(),
    val staff: List<StaffMember>? = null,
    val severities: List<ClaimSeverity> = ClaimSeverity.entries,
) {
    val fields: Set<FormField> get() = action.fields()

    private val needsText: Boolean
        get() = action.requiresReason || action == StaffAction.NOTE

    val canConfirm: Boolean
        get() = !importingPhoto &&
            (!needsText || text.isNotBlank()) &&
            (FormField.SEVERITY !in fields || severity != null) &&
            (FormField.AREA !in fields || areaId != null) &&
            (FormField.AGENT !in fields || assigneeId != null) &&
            (action != StaffAction.MITIGATE || photo != null)
}
