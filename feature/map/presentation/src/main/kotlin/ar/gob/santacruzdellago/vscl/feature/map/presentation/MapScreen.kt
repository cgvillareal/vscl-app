package ar.gob.santacruzdellago.vscl.feature.map.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.map.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

data class MapCallbacks(
    val onToggleKind: (PlaceKind) -> Unit = {},
    val onSelect: (String) -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onOpenListing: (String) -> Unit = {},
)

@Composable
fun MapRoute(focusId: String?, onOpenListing: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: MapViewModel = koinViewModel(key = "map-$focusId") { parametersOf(focusId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MapScreen(
        state = state,
        callbacks = MapCallbacks(viewModel::onToggleKind, viewModel::onSelect, viewModel::onDismiss, onOpenListing),
        modifier = modifier,
    )
}

/** [map] es el mapa real (osmdroid); en tests y previews se reemplaza por otro composable. */
@Composable
fun MapScreen(
    state: MapUiState,
    callbacks: MapCallbacks,
    modifier: Modifier = Modifier,
    map: @Composable (Modifier) -> Unit = { OsmMap(state.points, state.selected, callbacks.onSelect, it) },
) {
    Box(modifier.fillMaxSize()) {
        map(Modifier.fillMaxSize())
        Column(
            Modifier
                .align(Alignment.TopStart)
                .padding(Dimens.SpaceS),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                PlaceKind.entries.forEach { kind ->
                    FilterChip(
                        selected = kind in state.visibleKinds,
                        onClick = { callbacks.onToggleKind(kind) },
                        label = { Text(stringResource(kind.labelRes())) },
                    )
                }
            }
            if (!state.isLoading && state.points.isEmpty()) {
                Surface(shape = MaterialTheme.shapes.small, tonalElevation = Dimens.SpaceXs) {
                    Text(
                        stringResource(R.string.feature_map_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(Dimens.SpaceS),
                    )
                }
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            state.selected?.let { SelectedPlaceCard(it, callbacks) }
            // Atribución obligatoria de los tiles de OpenStreetMap.
            Text(
                stringResource(R.string.feature_map_attribution),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(Dimens.SpaceXs),
            )
        }
    }
}

@Composable
private fun SelectedPlaceCard(point: MapPoint, callbacks: MapCallbacks) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.SpaceM),
    ) {
        Column(Modifier.padding(Dimens.SpaceM)) {
            Text(point.name, style = MaterialTheme.typography.titleMedium)
            Text(
                listOf(
                    stringResource(point.kind.singularRes()),
                    point.detail,
                ).filter(String::isNotBlank).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = callbacks.onDismiss) { Text(stringResource(R.string.feature_map_close)) }
                TextButton(onClick = {
                    callbacks.onOpenListing(point.id)
                }) { Text(stringResource(R.string.feature_map_open)) }
            }
        }
    }
}

internal fun PlaceKind.labelRes(): Int = when (this) {
    PlaceKind.ACCOMMODATION -> R.string.feature_map_accommodation
    PlaceKind.GASTRONOMY -> R.string.feature_map_gastronomy
}

private fun PlaceKind.singularRes(): Int = when (this) {
    PlaceKind.ACCOMMODATION -> R.string.feature_map_accommodation_one
    PlaceKind.GASTRONOMY -> R.string.feature_map_gastronomy_one
}

@Preview(showBackground = true)
@Composable
private fun MapScreenPreview() {
    val point =
        MapPoint("gast-237", "Parrila Daniel", PlaceKind.GASTRONOMY, GeoPoint(-31.36, -64.52), "Restaurante · Parrilla")
    VsclTheme {
        MapScreen(
            state = MapUiState(isLoading = false, points = listOf(point), selected = point),
            callbacks = MapCallbacks(),
            map = { Box(it) },
        )
    }
}
