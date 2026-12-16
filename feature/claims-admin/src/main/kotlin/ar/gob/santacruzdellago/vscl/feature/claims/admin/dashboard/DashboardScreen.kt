package ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AreaPerformance
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardPeriod
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardTotals
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import org.koin.compose.viewmodel.koinViewModel

data class DashboardCallbacks(
    val onPrevious: () -> Unit = {
    },
    val onNext: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

@Composable
fun DashboardRoute(modifier: Modifier = Modifier, viewModel: DashboardViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(state, DashboardCallbacks(viewModel::previous, viewModel::next, viewModel::retry), modifier)
}

@Composable
fun DashboardScreen(state: DashboardUiState, callbacks: DashboardCallbacks, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.SpaceM),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
    ) {
        PeriodBar(state, callbacks)
        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { StaleDataNotice(it.asString(), callbacks.onRetry) }
        if (!state.isLoading && state.error == null && state.rows.isEmpty()) {
            EmptyState(stringResource(R.string.feature_claims_admin_dashboard_empty))
        }
        if (state.rows.isNotEmpty()) {
            Tiles(state.totals)
            Metric(R.string.feature_claims_admin_dashboard_first_response, hours(state.totals.avgFirstResponseHours))
            ResolutionByArea(state.byResolution)
            HighSeverity(state.totals)
        }
    }
}

@Composable
private fun PeriodBar(state: DashboardUiState, callbacks: DashboardCallbacks) {
    val month = state.period.month.label()
    val scope =
        state.profile?.areaName?.let { stringResource(R.string.feature_claims_admin_dashboard_scope_area, month, it) }
            ?: stringResource(R.string.feature_claims_admin_dashboard_scope_all, month)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = callbacks.onPrevious) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.feature_claims_admin_dashboard_previous),
            )
        }
        Text(
            scope,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics {
                heading()
            },
        )
        IconButton(onClick = callbacks.onNext, enabled = state.canGoNext) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.feature_claims_admin_dashboard_next),
            )
        }
    }
}

@Composable
private fun Tiles(totals: DashboardTotals) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        Tile(R.string.feature_claims_admin_dashboard_open, totals.open.toString(), Modifier.weight(1f))
        Tile(R.string.feature_claims_admin_dashboard_overdue, totals.overdue.toString(), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        Tile(R.string.feature_claims_admin_dashboard_on_time, percent(totals.withinDeadlinePct), Modifier.weight(1f))
        Tile(R.string.feature_claims_admin_dashboard_rating, rating(totals.avgRating), Modifier.weight(1f))
    }
}

@Composable
private fun Tile(label: Int, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(Dimens.SpaceM)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ResolutionByArea(rows: List<AreaPerformance>) {
    Text(
        stringResource(R.string.feature_claims_admin_dashboard_resolution),
        style = MaterialTheme.typography.titleMedium,
    )
    val slowest = rows.mapNotNull { it.avgResolutionDays }.maxOrNull() ?: 0.0
    rows.forEach { row ->
        Column(Modifier.fillMaxWidth()) {
            Row {
                Text(row.areaName, modifier = Modifier.weight(1f))
                Text(
                    row.avgResolutionDays?.let(::decimal)
                        ?: stringResource(R.string.feature_claims_admin_dashboard_no_data),
                )
            }
            // La barra repite el número que ya está escrito: es una ayuda visual, no la única fuente.
            if (slowest > 0) {
                LinearProgressIndicator(
                    progress = { ((row.avgResolutionDays ?: 0.0) / slowest).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HighSeverity(totals: DashboardTotals) {
    HorizontalDivider()
    Text(stringResource(R.string.feature_claims_admin_dashboard_high), style = MaterialTheme.typography.titleMedium)
    Metric(R.string.feature_claims_admin_dashboard_mitigated, percent(totals.mitigatedOnTimePct))
    Metric(R.string.feature_claims_admin_dashboard_reclassified, percent(totals.highReclassifiedPct))
}

@Composable
private fun Metric(label: Int, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun percent(value: Double?): String = value?.let {
    stringResource(R.string.feature_claims_admin_dashboard_percent, NumberFormat.getIntegerInstance(SPANISH).format(it))
} ?: stringResource(R.string.feature_claims_admin_dashboard_no_data)

@Composable
private fun hours(value: Double?): String =
    value?.let(::decimal) ?: stringResource(R.string.feature_claims_admin_dashboard_no_data)

@Composable
private fun rating(value: Double?): String = value?.let {
    stringResource(R.string.feature_claims_admin_dashboard_rating_value, decimal(it))
} ?: stringResource(R.string.feature_claims_admin_dashboard_no_data)

/** “9,4”: una decimal con coma, como se escribe en Argentina. */
internal fun decimal(value: Double): String = NumberFormat.getNumberInstance(SPANISH).apply {
    minimumFractionDigits = 1
    maximumFractionDigits = 1
}.format(value)

/** “Octubre 2026”. */
internal fun YearMonth.label(): String =
    month.getDisplayName(TextStyle.FULL_STANDALONE, SPANISH).replaceFirstChar { it.titlecase(SPANISH) } + " $year"

private val SPANISH: Locale = Locale.forLanguageTag("es-AR")

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun DashboardPreview() {
    fun row(id: Int, name: String, days: Double) = AreaPerformance(
        id, name, open = 6, overdue = 1, highOpen = 0, created = 10, resolved = 8, avgFirstResponseHours = 3.0,
        avgResolutionDays = days, withinDeadlinePct = 87.0, mitigatedOnTimePct = 92.0, highReclassifiedPct = 18.0,
        avgRating = 4.4,
    )
    val rows = listOf(row(1, "Guardia Urbana", 0.6), row(2, "Servicios Públicos", 2.1), row(3, "Obras Públicas", 9.4))
    VsclTheme(brand = VsclBrand.Gestion) {
        DashboardScreen(
            DashboardUiState(
                period = DashboardPeriod(YearMonth.of(2026, 10)),
                isLoading = false,
                rows = rows,
                totals = DashboardTotals.of(rows),
            ),
            DashboardCallbacks(),
        )
    }
}
