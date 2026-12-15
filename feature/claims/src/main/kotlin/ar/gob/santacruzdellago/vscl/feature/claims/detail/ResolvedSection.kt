package ar.gob.santacruzdellago.vscl.feature.claims.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimPhotos
import ar.gob.santacruzdellago.vscl.core.claims.domain.Rating
import ar.gob.santacruzdellago.vscl.core.designsystem.component.VsclAsyncImage
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.feature.claims.R

/** Acciones del reclamo resuelto (boceto 10). */
data class ResolvedCallbacks(
    val onStars: (Int) -> Unit = {},
    val onComment: (String) -> Unit = {},
    val onSendRating: () -> Unit = {},
    val onReopen: (String) -> Unit = {},
)

@Composable
internal fun ResolvedSection(state: ResolvedUiState, callbacks: ResolvedCallbacks) {
    HorizontalDivider(Modifier.padding(vertical = Dimens.SpaceS))
    state.photos?.let { BeforeAfter(it) }
    state.error?.let {
        Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
    if (state.canRate) RatingCard(state.rating, callbacks)
    state.reopenDaysLeft?.let { days -> ReopenButton(days, state.isReopening, callbacks.onReopen) }
}

@Composable
private fun BeforeAfter(photos: ClaimPhotos) {
    if (photos.before.isEmpty() && photos.after.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS), modifier = Modifier.fillMaxWidth()) {
        PhotoColumn(stringResource(R.string.feature_claims_before), photos.before.firstOrNull(), Modifier.weight(1f))
        PhotoColumn(stringResource(R.string.feature_claims_after), photos.after.firstOrNull(), Modifier.weight(1f))
    }
}

@Composable
private fun PhotoColumn(label: String, url: String?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        if (url != null) {
            VsclAsyncImage(url, stringResource(R.string.feature_claims_photo_of, label), Modifier.size(PHOTO_SIZE))
        } else {
            Text(stringResource(R.string.feature_claims_no_photo), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RatingCard(form: RatingForm, callbacks: ResolvedCallbacks) {
    Text(
        stringResource(R.string.feature_claims_rating_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Stars(form.stars, enabled = !form.isSending, onStars = callbacks.onStars)
    form.stars?.let {
        Text(
            stringResource(R.string.feature_claims_rating_value, it, Rating.range.last),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    OutlinedTextField(
        value = form.comment,
        onValueChange = callbacks.onComment,
        label = { Text(stringResource(R.string.feature_claims_rating_comment)) },
        placeholder = { Text(stringResource(R.string.feature_claims_rating_comment_hint)) },
        supportingText = { Text("${form.comment.length} / ${Rating.COMMENT_MAX_LENGTH}") },
        enabled = !form.isSending,
        modifier = Modifier.fillMaxWidth(),
    )
    if (form.isSaved) {
        Text(stringResource(R.string.feature_claims_rating_thanks), style = MaterialTheme.typography.bodyMedium)
    } else {
        Button(
            onClick = callbacks.onSendRating,
            enabled = form.stars != null && !form.isSending,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.feature_claims_rating_send)) }
    }
}

/** Estrellas de 48 dp; cada una dice “3 de 5” y si está elegida, no solo el color. */
@Composable
private fun Stars(selected: Int?, enabled: Boolean, onStars: (Int) -> Unit) {
    Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
        Rating.range.forEach { value ->
            val isOn = selected != null && value <= selected
            val description = stringResource(R.string.feature_claims_rating_value, value, Rating.range.last)
            val stateText = stringResource(
                if (value ==
                    selected
                ) {
                    R.string.feature_claims_rating_selected
                } else {
                    R.string.feature_claims_rating_not_selected
                },
            )
            Icon(
                Icons.Filled.Star,
                contentDescription = description,
                tint = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .selectable(
                        selected = value == selected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onStars(value) },
                    )
                    .semantics { stateDescription = stateText }
                    .size(Dimens.MinTouchTarget)
                    .padding(Dimens.SpaceS),
            )
        }
    }
}

@Composable
private fun ReopenButton(daysLeft: Int, isReopening: Boolean, onReopen: (String) -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { asking = true }, enabled = !isReopening, modifier = Modifier.fillMaxWidth()) {
        Text(pluralStringResource(R.plurals.feature_claims_reopen, daysLeft, daysLeft))
    }
    if (asking) ReopenDialog(onDismiss = { asking = false }, onConfirm = { onReopen(it).also { asking = false } })
}

@Composable
private fun ReopenDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_claims_reopen_title)) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(REASON_MAX_LENGTH) },
                label = { Text(stringResource(R.string.feature_claims_reopen_reason)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }) { Text(stringResource(R.string.feature_claims_reopen_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_claims_cancel)) } },
    )
}

private val PHOTO_SIZE = 160.dp
private const val REASON_MAX_LENGTH = 500
