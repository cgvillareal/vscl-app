package ar.gob.santacruzdellago.vscl.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ar.gob.santacruzdellago.vscl.core.designsystem.R
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.SeverityHigh
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.SeverityHighContainer
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.SeverityLow
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.SeverityLowContainer
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.SeverityMedium
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.SeverityMediumContainer
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.SeverityOnContainer
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme

/**
 * Chip de severidad. Siempre lleva texto además del color:
 * la severidad nunca se comunica solo con color (daltonismo, TalkBack).
 */
@Composable
fun SeverityBadge(level: SeverityLevel, modifier: Modifier = Modifier) {
    val (container, dot) = severityColors(level)
    Row(
        modifier = modifier
            .background(container, RoundedCornerShape(Dimens.CornerM))
            .padding(horizontal = Dimens.SpaceS, vertical = Dimens.SpaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(Dimens.SpaceS).background(dot, CircleShape))
        Spacer(Modifier.width(Dimens.SpaceXs))
        Text(
            text = stringResource(level.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = SeverityOnContainer,
        )
    }
}

/** Color de acento del nivel (semáforo de plazos). Siempre acompaña a un texto, nunca lo reemplaza. */
val SeverityLevel.accent: Color
    get() = severityColors(this).second

internal fun SeverityLevel.labelRes(): Int = when (this) {
    SeverityLevel.Baja -> R.string.core_designsystem_severity_low
    SeverityLevel.Media -> R.string.core_designsystem_severity_medium
    SeverityLevel.Alta -> R.string.core_designsystem_severity_high
}

private fun severityColors(level: SeverityLevel): Pair<Color, Color> = when (level) {
    SeverityLevel.Baja -> SeverityLowContainer to SeverityLow
    SeverityLevel.Media -> SeverityMediumContainer to SeverityMedium
    SeverityLevel.Alta -> SeverityHighContainer to SeverityHigh
}

@Preview
@Composable
private fun SeverityBadgePreview() {
    VsclTheme {
        Row {
            SeverityLevel.entries.forEach {
                SeverityBadge(it)
                Spacer(Modifier.width(Dimens.SpaceS))
            }
        }
    }
}
