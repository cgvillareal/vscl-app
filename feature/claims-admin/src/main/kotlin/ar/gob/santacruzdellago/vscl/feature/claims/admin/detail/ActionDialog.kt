package ar.gob.santacruzdellago.vscl.feature.claims.admin.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.InboxClaim
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAction
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityBadge
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import ar.gob.santacruzdellago.vscl.feature.claims.admin.labelRes
import ar.gob.santacruzdellago.vscl.feature.claims.admin.toLevel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.word

data class FormCallbacks(
    val onTextChange: (String) -> Unit = {},
    val onInternalChange: (Boolean) -> Unit = {},
    val onSeverityChange: (ClaimSeverity) -> Unit = {},
    val onAreaChange: (Int) -> Unit = {},
    val onAssigneeChange: (String) -> Unit = {},
    val onTakePhoto: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

@Composable
internal fun ActionDialog(form: ActionForm, claim: InboxClaim?, busy: Boolean, callbacks: FormCallbacks) {
    AlertDialog(
        onDismissRequest = callbacks.onDismiss,
        title = {
            Text(
                if (form.action == StaffAction.CONFIRM_SEVERITY) {
                    stringResource(form.action.labelRes(), claim?.severity?.word().orEmpty())
                } else {
                    stringResource(form.action.labelRes())
                },
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            ) {
                if (FormField.SEVERITY in form.fields) SeverityField(form, claim, callbacks)
                if (FormField.AREA in form.fields) AreaField(form, callbacks)
                if (FormField.AGENT in form.fields) AgentField(form, callbacks)
                if (FormField.PHOTO in form.fields) PhotoField(form, callbacks)
                if (FormField.TEXT in form.fields) TextField(form, callbacks)
                if (FormField.INTERNAL_TOGGLE in form.fields) InternalToggle(form, callbacks)
            }
        },
        confirmButton = {
            TextButton(onClick = callbacks.onConfirm, enabled = form.canConfirm && !busy) {
                Text(stringResource(R.string.feature_claims_admin_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = callbacks.onDismiss) {
                Text(stringResource(R.string.feature_claims_admin_dialog_cancel))
            }
        },
    )
}

@Composable
private fun SeverityField(form: ActionForm, claim: InboxClaim?, callbacks: FormCallbacks) {
    Text(stringResource(R.string.feature_claims_admin_choose_severity))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        form.severities.filter { it != claim?.severity }.forEach { severity ->
            FilterChip(
                selected = form.severity == severity,
                onClick = { callbacks.onSeverityChange(severity) },
                label = { SeverityBadge(severity.toLevel()) },
            )
        }
    }
}

@Composable
private fun AreaField(form: ActionForm, callbacks: FormCallbacks) {
    Text(stringResource(R.string.feature_claims_admin_choose_area))
    if (form.areas.isEmpty()) Text(stringResource(R.string.feature_claims_admin_loading_list))
    form.areas.forEach { area ->
        Choice(area.name, selected = form.areaId == area.id) { callbacks.onAreaChange(area.id) }
    }
}

@Composable
private fun AgentField(form: ActionForm, callbacks: FormCallbacks) {
    Text(stringResource(R.string.feature_claims_admin_choose_agent))
    when {
        form.staff == null -> Text(stringResource(R.string.feature_claims_admin_loading_list))

        form.staff.isEmpty() -> Text(stringResource(R.string.feature_claims_admin_no_agents))

        else -> form.staff.forEach { member ->
            Choice(
                "${member.name} · ${stringResource(member.role.labelRes())}",
                selected = form.assigneeId == member.userId,
            ) { callbacks.onAssigneeChange(member.userId) }
        }
    }
}

@Composable
private fun PhotoField(form: ActionForm, callbacks: FormCallbacks) {
    val required = form.action == StaffAction.MITIGATE
    val hint = when {
        required -> R.string.feature_claims_admin_photo_required
        else -> R.string.feature_claims_admin_photo_optional
    }
    Text(stringResource(hint))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        OutlinedButton(
            onClick = callbacks.onTakePhoto,
            enabled = !form.importingPhoto,
            modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
        ) {
            Text(
                stringResource(
                    if (form.photo ==
                        null
                    ) {
                        R.string.feature_claims_admin_take_photo
                    } else {
                        R.string.feature_claims_admin_retake_photo
                    },
                ),
            )
        }
        if (form.photo != null) {
            Text(stringResource(R.string.feature_claims_admin_photo_ready), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun TextField(form: ActionForm, callbacks: FormCallbacks) {
    val label = when {
        form.action == StaffAction.RESOLVE -> R.string.feature_claims_admin_resolve_note
        form.action == StaffAction.NOTE -> R.string.feature_claims_admin_note
        form.action.requiresReason -> R.string.feature_claims_admin_reason
        else -> R.string.feature_claims_admin_reason_optional
    }
    OutlinedTextField(
        value = form.text,
        onValueChange = callbacks.onTextChange,
        label = { Text(stringResource(label)) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun InternalToggle(form: ActionForm, callbacks: FormCallbacks) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .toggleable(value = form.internal, role = Role.Checkbox, onValueChange = callbacks.onInternalChange),
    ) {
        Checkbox(checked = form.internal, onCheckedChange = null)
        Text(stringResource(R.string.feature_claims_admin_note_internal), Modifier.padding(start = Dimens.SpaceS))
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = Dimens.SpaceS))
    }
}
