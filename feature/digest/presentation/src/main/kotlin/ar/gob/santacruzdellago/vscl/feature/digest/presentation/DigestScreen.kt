package ar.gob.santacruzdellago.vscl.feature.digest.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.digest.domain.OrdinanceWarning
import java.time.format.DateTimeFormatter
import org.koin.compose.viewmodel.koinViewModel

data class DigestCallbacks(
    val onQueryChange: (String) -> Unit = {},
    val onYearSelect: (Int?) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onOpenPdf: (String) -> Unit = {},
)

@Composable
fun DigestRoute(modifier: Modifier = Modifier, viewModel: DigestViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val external = rememberExternalActions()
    DigestScreen(
        state = state,
        callbacks = DigestCallbacks(
            viewModel::onQueryChange,
            viewModel::onYearSelect,
            viewModel::refresh,
            external::openWeb,
        ),
        modifier = modifier,
    )
}

@Composable
fun DigestScreen(state: DigestUiState, callbacks: DigestCallbacks, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        state.error?.let { StaleDataNotice(it.asString(), callbacks.onRetry) }
        OutlinedTextField(
            value = state.query,
            onValueChange = callbacks.onQueryChange,
            label = { Text(stringResource(R.string.feature_digest_search)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.SpaceM, vertical = Dimens.SpaceS),
        )
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Dimens.SpaceM),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        ) {
            FilterChip(
                selected = state.selectedYear == null,
                onClick = { callbacks.onYearSelect(null) },
                label = { Text(stringResource(R.string.feature_digest_all_years)) },
            )
            state.years.forEach { year ->
                FilterChip(
                    selected = state.selectedYear == year,
                    onClick = { callbacks.onYearSelect(year) },
                    label = { Text(year.toString()) },
                )
            }
        }
        when {
            state.isLoading -> LoadingState()

            state.items.isEmpty() -> EmptyState(
                title = stringResource(R.string.feature_digest_empty),
                body = stringResource(R.string.feature_digest_empty_hint),
            )

            else -> {
                Text(
                    summary(state),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.SpaceM, vertical = Dimens.SpaceS),
                )
                LazyColumn(
                    contentPadding = PaddingValues(start = Dimens.SpaceM, end = Dimens.SpaceM, bottom = Dimens.SpaceM),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                ) {
                    items(state.items, key = { it.id }) { OrdinanceRow(it, callbacks.onOpenPdf) }
                }
            }
        }
    }
}

@Composable
private fun summary(state: DigestUiState): String {
    val count = pluralStringResource(R.plurals.feature_digest_count, state.items.size, state.items.size)
    val updated = state.updatedOn?.let { stringResource(R.string.feature_digest_updated, it.format(DAY_MONTH)) }
    return listOfNotNull(count, updated).joinToString(" · ")
}

@Composable
private fun OrdinanceRow(ordinance: OrdinanceUi, onOpenPdf: (String) -> Unit) {
    val url = ordinance.url
    val openLabel = stringResource(R.string.feature_digest_open_pdf)
    Card(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .then(
                if (url !=
                    null
                ) {
                    Modifier.clickable(onClickLabel = openLabel, role = Role.Button) { onOpenPdf(url) }
                } else {
                    Modifier
                },
            ),
    ) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                Text(ordinance.code, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text(
                    stringResource(if (url != null) R.string.feature_digest_pdf else R.string.feature_digest_no_pdf),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (url !=
                        null
                    ) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Text(ordinance.title, style = MaterialTheme.typography.bodyLarge)
            if (ordinance.warnings.isNotEmpty()) {
                HorizontalDivider()
                ordinance.warnings.sortedBy { it.ordinal }.forEach { warning ->
                    Text(
                        warningText(warning, ordinance.labeledYear),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Marcador de inconsistencias: texto explícito, no solo un color o un ícono. */
@Composable
private fun warningText(warning: OrdinanceWarning, labeledYear: Int?): String = when (warning) {
    OrdinanceWarning.YEAR_MISMATCH ->
        labeledYear?.let { stringResource(R.string.feature_digest_year_mismatch, it) }
            ?: stringResource(R.string.feature_digest_year_mismatch_unknown)

    OrdinanceWarning.SHARED_FILE -> stringResource(R.string.feature_digest_shared_file)

    OrdinanceWarning.BROKEN_LINK -> stringResource(R.string.feature_digest_broken_link)
}

private val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

@Preview(showBackground = true)
@Composable
private fun DigestScreenPreview() {
    VsclTheme {
        DigestScreen(
            state = DigestUiState(
                isLoading = false,
                years = listOf(2026, 2025, 2024),
                selectedYear = 2026,
                items = listOf(
                    OrdinanceUi(
                        "ord-490-2026",
                        "ORD 490-2026",
                        "Autorización al D.E.M. a instalar reductores",
                        "https://x",
                        emptySet(),
                        null,
                    ),
                    OrdinanceUi(
                        "ord-470-2026",
                        "ORD 470-2026",
                        "Venta de bienes de uso y vehículos",
                        "https://x",
                        setOf(OrdinanceWarning.YEAR_MISMATCH),
                        2020,
                    ),
                ),
                updatedOn = java.time.LocalDate.of(2026, 12, 14),
            ),
            callbacks = DigestCallbacks(),
        )
    }
}
