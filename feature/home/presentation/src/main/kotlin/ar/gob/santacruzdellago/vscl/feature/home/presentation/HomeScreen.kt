package ar.gob.santacruzdellago.vscl.feature.home.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.home.domain.DayPeriod
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherCondition
import org.koin.compose.viewmodel.koinViewModel

/**
 * Inicio. [noticesSection] lo provee la app (bloque de avisos del feature news):
 * así Inicio no depende de otro feature.
 */
@Composable
fun HomeRoute(
    onQuickAccess: (QuickAccess) -> Unit,
    noticesSection: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state, onQuickAccess, viewModel::refresh, noticesSection, modifier)
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onQuickAccess: (QuickAccess) -> Unit,
    onRetry: () -> Unit,
    noticesSection: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        state.error?.let { StaleDataNotice(it.asString(), onRetry) }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(Dimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
        ) {
            Column {
                Text(stringResource(state.dayPeriod.greetingRes()), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.feature_home_place), style = MaterialTheme.typography.bodyLarge)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                state.weather?.let { WeatherChip(it, Modifier.weight(1f)) }
                state.nextHoliday?.let { HolidayChip(it, Modifier.weight(1f)) }
            }
            Text(
                stringResource(R.string.feature_home_quick_access),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            QuickAccessGrid(onQuickAccess)
            noticesSection()
        }
    }
}

@Composable
private fun WeatherChip(weather: WeatherUi, modifier: Modifier = Modifier) {
    InfoCard(modifier) {
        val condition = stringResource(weather.condition.labelRes())
        Text(
            "${weather.condition.glyph(weather.isDay)} ${weather.temperature} · $condition",
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Composable
private fun HolidayChip(holiday: HolidayUi, modifier: Modifier = Modifier) {
    InfoCard(modifier) {
        Text(
            stringResource(R.string.feature_home_holiday, holiday.dateLabel),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(holiday.name, style = MaterialTheme.typography.bodySmall, maxLines = 2)
        val days = holiday.daysUntil.toInt()
        Text(
            if (days ==
                0
            ) {
                stringResource(R.string.feature_home_holiday_today)
            } else {
                pluralStringResource(R.plurals.feature_home_holiday_in_days, days, days)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InfoCard(modifier: Modifier, content: @Composable () -> Unit) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(Dimens.SpaceM)) { content() }
    }
}

@Composable
private fun QuickAccessGrid(onQuickAccess: (QuickAccess) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        maxItemsInEachRow = COLUMNS,
    ) {
        QuickAccess.entries.forEach { access ->
            Card(
                Modifier
                    .weight(1f)
                    .heightIn(min = TILE_MIN_HEIGHT)
                    .clickable(role = Role.Button) { onQuickAccess(access) },
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(Dimens.SpaceS),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs),
                ) {
                    Text(
                        access.glyph,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.clearAndSetSemantics {
                        },
                    )
                    Text(
                        stringResource(access.labelRes()),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(IntrinsicLabelWidth),
                    )
                }
            }
        }
    }
}

private const val COLUMNS = 3
private val TILE_MIN_HEIGHT = 88.dp
private val IntrinsicLabelWidth = 96.dp

private val QuickAccess.glyph: String
    get() = when (this) {
        QuickAccess.PAGOS -> "$"
        QuickAccess.RECLAMOS -> "⚠"
        QuickAccess.GUARDIA_URBANA -> "⚑"
        QuickAccess.AMBULANCIA -> "✚"
        QuickAccess.REGISTRO_CIVIL -> "✎"
        QuickAccess.LICENCIAS -> "▣"
    }

private fun QuickAccess.labelRes(): Int = when (this) {
    QuickAccess.PAGOS -> R.string.feature_home_access_payments
    QuickAccess.RECLAMOS -> R.string.feature_home_access_claims
    QuickAccess.GUARDIA_URBANA -> R.string.feature_home_access_guard
    QuickAccess.AMBULANCIA -> R.string.feature_home_access_ambulance
    QuickAccess.REGISTRO_CIVIL -> R.string.feature_home_access_registry
    QuickAccess.LICENCIAS -> R.string.feature_home_access_licenses
}

private fun DayPeriod.greetingRes(): Int = when (this) {
    DayPeriod.MORNING -> R.string.feature_home_greeting_morning
    DayPeriod.AFTERNOON -> R.string.feature_home_greeting_afternoon
    DayPeriod.NIGHT -> R.string.feature_home_greeting_night
}

private fun WeatherCondition.glyph(isDay: Boolean): String = when (this) {
    WeatherCondition.CLEAR -> if (isDay) "☀" else "☾"
    WeatherCondition.PARTLY_CLOUDY -> "⛅"
    WeatherCondition.CLOUDY, WeatherCondition.FOG, WeatherCondition.UNKNOWN -> "☁"
    WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> "☂"
    WeatherCondition.SNOW -> "❄"
    WeatherCondition.STORM -> "⚡"
}

private fun WeatherCondition.labelRes(): Int = when (this) {
    WeatherCondition.CLEAR -> R.string.feature_home_weather_clear
    WeatherCondition.PARTLY_CLOUDY -> R.string.feature_home_weather_partly_cloudy
    WeatherCondition.CLOUDY -> R.string.feature_home_weather_cloudy
    WeatherCondition.FOG -> R.string.feature_home_weather_fog
    WeatherCondition.DRIZZLE -> R.string.feature_home_weather_drizzle
    WeatherCondition.RAIN -> R.string.feature_home_weather_rain
    WeatherCondition.SNOW -> R.string.feature_home_weather_snow
    WeatherCondition.STORM -> R.string.feature_home_weather_storm
    WeatherCondition.UNKNOWN -> R.string.feature_home_weather_unknown
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    VsclTheme {
        HomeScreen(
            state = HomeUiState(
                dayPeriod = DayPeriod.MORNING,
                weather = WeatherUi("24°", WeatherCondition.CLEAR, isDay = true),
                nextHoliday = HolidayUi("20/11", "Día de la Soberanía Nacional", 6),
            ),
            onQuickAccess = {},
            onRetry = {},
            noticesSection = { Text("Avisos municipales") },
        )
    }
}
