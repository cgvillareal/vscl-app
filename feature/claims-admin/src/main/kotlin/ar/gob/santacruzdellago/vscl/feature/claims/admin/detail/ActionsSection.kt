package ar.gob.santacruzdellago.vscl.feature.claims.admin.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import ar.gob.santacruzdellago.vscl.feature.claims.admin.labelRes
import ar.gob.santacruzdellago.vscl.feature.claims.admin.word

/**
 * Acciones del detalle: el próximo paso destacado, con una línea que dice por qué, y el resto
 * agrupado y con descripción, plegado para no competir con el próximo paso.
 */
@Composable
internal fun ActionsSection(
    claim: InboxClaim,
    actions: List<StaffAction>,
    enabled: Boolean,
    onAction: (StaffAction) -> Unit,
) {
    if (actions.isEmpty()) return
    val plan = remember(actions) { planActions(actions) }
    plan.next?.let { NextStepCard(claim, it, enabled, onAction) }
    if (plan.groups.isEmpty()) return
    // Sin próximo paso, las acciones son todo lo que hay: se muestran abiertas.
    var expanded by rememberSaveable(plan.next) { mutableStateOf(plan.next == null) }
    if (plan.next == null) {
        Text(
            stringResource(R.string.feature_claims_admin_actions),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
    } else {
        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
        ) {
            Text(
                if (expanded) {
                    stringResource(R.string.feature_claims_admin_less_actions)
                } else {
                    stringResource(R.string.feature_claims_admin_more_actions, plan.othersCount)
                },
            )
            Spacer(Modifier.size(Dimens.SpaceXs))
            Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
        }
    }
    if (expanded) OtherActions(claim, plan, enabled, onAction)
}

@Composable
private fun NextStepCard(claim: InboxClaim, action: StaffAction, enabled: Boolean, onAction: (StaffAction) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            Text(
                stringResource(R.string.feature_claims_admin_next_step),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            action.nextHintRes()?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
            Button(
                onClick = { onAction(action) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTouchTarget),
            ) {
                Icon(action.icon(), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(actionLabel(claim, action))
            }
        }
    }
}

@Composable
private fun OtherActions(claim: InboxClaim, plan: ActionPlan, enabled: Boolean, onAction: (StaffAction) -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        plan.groups.forEachIndexed { index, (group, actions) ->
            if (index > 0) HorizontalDivider()
            Text(
                stringResource(group.titleRes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = Dimens.SpaceM, end = Dimens.SpaceM, top = Dimens.SpaceM)
                    .semantics { heading() },
            )
            actions.forEach { action -> ActionRow(claim, action, enabled, onAction) }
        }
    }
}

@Composable
private fun ActionRow(claim: InboxClaim, action: StaffAction, enabled: Boolean, onAction: (StaffAction) -> Unit) {
    val color = if (action.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(
        headlineContent = { Text(actionLabel(claim, action), fontWeight = FontWeight.Medium) },
        supportingContent = { Text(stringResource(action.descriptionRes())) },
        leadingContent = { Icon(action.icon(), contentDescription = null) },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface,
            headlineColor = color,
            leadingIconColor = if (action.isDestructive) color else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clickable(enabled = enabled, role = Role.Button) { onAction(action) },
    )
}

@Composable
private fun actionLabel(claim: InboxClaim, action: StaffAction): String = if (action == StaffAction.CONFIRM_SEVERITY) {
    stringResource(action.labelRes(), claim.severity.word())
} else {
    stringResource(action.labelRes())
}

private fun StaffAction.icon(): ImageVector = when (this) {
    StaffAction.CONFIRM_SEVERITY -> Icons.Filled.Check
    StaffAction.ADJUST_SEVERITY -> Icons.Filled.Edit
    StaffAction.ACCEPT -> Icons.AutoMirrored.Filled.ArrowForward
    StaffAction.TAKE, StaffAction.RESUME -> Icons.Filled.PlayArrow
    StaffAction.PAUSE -> Icons.Filled.DateRange
    StaffAction.DERIVE -> Icons.AutoMirrored.Filled.Send
    StaffAction.REJECT -> Icons.Filled.Close
    StaffAction.RESOLVE -> Icons.Filled.CheckCircle
    StaffAction.REOPEN -> Icons.Filled.Refresh
    StaffAction.ASSIGN -> Icons.Filled.Person
    StaffAction.MITIGATE -> Icons.Filled.Warning
    StaffAction.NOTE -> Icons.AutoMirrored.Filled.List
}
