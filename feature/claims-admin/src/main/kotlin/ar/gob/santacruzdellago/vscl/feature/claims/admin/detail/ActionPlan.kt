package ar.gob.santacruzdellago.vscl.feature.claims.admin.detail

import androidx.annotation.StringRes
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R

/** Grupos en los que se muestran las acciones que no son el próximo paso. */
internal enum class ActionGroup(@StringRes val titleRes: Int) {
    SEVERITY(R.string.feature_claims_admin_group_severity),
    WORK(R.string.feature_claims_admin_group_work),
    ROUTING(R.string.feature_claims_admin_group_routing),
    OTHER(R.string.feature_claims_admin_group_other),
}

/**
 * Cómo se presentan las acciones posibles: una sola destacada como [next] y el resto en [groups],
 * para que quien atiende el reclamo sepa qué sigue sin leer todos los botones.
 */
internal data class ActionPlan(val next: StaffAction?, val groups: List<Pair<ActionGroup, List<StaffAction>>>) {
    val othersCount: Int get() = groups.sumOf { it.second.size }
}

internal fun planActions(actions: List<StaffAction>): ActionPlan {
    val next = NEXT_STEP_ORDER.firstOrNull { it in actions }
    val rest = DISPLAY_ORDER.filter { it in actions && it != next }
    val groups = ActionGroup.entries
        .map { group -> group to rest.filter { it.group() == group } }
        .filter { it.second.isNotEmpty() }
    return ActionPlan(next, groups)
}

internal fun StaffAction.group(): ActionGroup = when (this) {
    StaffAction.CONFIRM_SEVERITY, StaffAction.ADJUST_SEVERITY -> ActionGroup.SEVERITY

    StaffAction.TAKE, StaffAction.RESUME, StaffAction.MITIGATE, StaffAction.RESOLVE, StaffAction.PAUSE ->
        ActionGroup.WORK

    StaffAction.ASSIGN, StaffAction.ACCEPT, StaffAction.DERIVE -> ActionGroup.ROUTING

    StaffAction.NOTE, StaffAction.REOPEN, StaffAction.REJECT -> ActionGroup.OTHER
}

/** Rechazar cierra el reclamo sin resolverlo: se muestra con el color de error y al final. */
internal val StaffAction.isDestructive: Boolean get() = this == StaffAction.REJECT

/** Por qué conviene hacer esto ahora; solo para las acciones que pueden ser el próximo paso. */
@StringRes
internal fun StaffAction.nextHintRes(): Int? = when (this) {
    StaffAction.CONFIRM_SEVERITY -> R.string.feature_claims_admin_next_confirm
    StaffAction.ACCEPT -> R.string.feature_claims_admin_next_accept
    StaffAction.TAKE -> R.string.feature_claims_admin_next_take
    StaffAction.MITIGATE -> R.string.feature_claims_admin_next_mitigate
    StaffAction.RESUME -> R.string.feature_claims_admin_next_resume
    StaffAction.RESOLVE -> R.string.feature_claims_admin_next_resolve
    else -> null
}

@StringRes
internal fun StaffAction.descriptionRes(): Int = when (this) {
    StaffAction.CONFIRM_SEVERITY -> R.string.feature_claims_admin_desc_confirm
    StaffAction.ADJUST_SEVERITY -> R.string.feature_claims_admin_desc_adjust
    StaffAction.ACCEPT -> R.string.feature_claims_admin_desc_accept
    StaffAction.TAKE -> R.string.feature_claims_admin_desc_take
    StaffAction.RESUME -> R.string.feature_claims_admin_desc_resume
    StaffAction.PAUSE -> R.string.feature_claims_admin_desc_pause
    StaffAction.DERIVE -> R.string.feature_claims_admin_desc_derive
    StaffAction.REJECT -> R.string.feature_claims_admin_desc_reject
    StaffAction.RESOLVE -> R.string.feature_claims_admin_desc_resolve
    StaffAction.REOPEN -> R.string.feature_claims_admin_desc_reopen
    StaffAction.ASSIGN -> R.string.feature_claims_admin_desc_assign
    StaffAction.MITIGATE -> R.string.feature_claims_admin_desc_mitigate
    StaffAction.NOTE -> R.string.feature_claims_admin_desc_note
}

/**
 * Orden del ciclo de vida: primero se confirma la severidad y se elige el área, después se toma,
 * en los altos se asegura la zona, y al final se resuelve. Asignar, derivar o rechazar son decisiones
 * y nunca se proponen como próximo paso.
 */
private val NEXT_STEP_ORDER = listOf(
    StaffAction.CONFIRM_SEVERITY,
    StaffAction.ACCEPT,
    StaffAction.TAKE,
    StaffAction.MITIGATE,
    StaffAction.RESUME,
    StaffAction.RESOLVE,
)

private val DISPLAY_ORDER = listOf(
    StaffAction.CONFIRM_SEVERITY,
    StaffAction.ADJUST_SEVERITY,
    StaffAction.TAKE,
    StaffAction.RESUME,
    StaffAction.MITIGATE,
    StaffAction.RESOLVE,
    StaffAction.PAUSE,
    StaffAction.ASSIGN,
    StaffAction.ACCEPT,
    StaffAction.DERIVE,
    StaffAction.NOTE,
    StaffAction.REOPEN,
    StaffAction.REJECT,
)
