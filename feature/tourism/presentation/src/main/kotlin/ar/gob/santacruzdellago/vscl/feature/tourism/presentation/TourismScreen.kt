package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.component.VsclAsyncImage
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import org.koin.compose.viewmodel.koinViewModel

/** Callbacks de la lista: filtros, navegación y contacto. */
data class TourismCallbacks(
    val onTabChange: (ListingType) -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onCategoryToggle: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onOpenListing: (String) -> Unit = {},
    val onOpenMap: () -> Unit = {},
    val contact: ContactActions = ContactActions(),
)

@Composable
fun TourismRoute(
    onOpenListing: (String) -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TourismViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val external = rememberExternalActions()
    TourismScreen(
        state = state,
        callbacks = TourismCallbacks(
            onTabChange = viewModel::onTabChange,
            onQueryChange = viewModel::onQueryChange,
            onCategoryToggle = viewModel::onCategoryToggle,
            onRetry = viewModel::refresh,
            onOpenListing = onOpenListing,
            onOpenMap = onOpenMap,
            contact = ContactActions.from(external),
        ),
        modifier = modifier,
    )
}

@Composable
fun TourismScreen(state: TourismUiState, callbacks: TourismCallbacks, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        state.error?.let { StaleDataNotice(it.asString(), callbacks.onRetry) }
        OutlinedTextField(
            value = state.query,
            onValueChange = callbacks.onQueryChange,
            label = { Text(stringResource(R.string.feature_tourism_search)) },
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
                selected = state.tab == ListingType.ACCOMMODATION,
                onClick = { callbacks.onTabChange(ListingType.ACCOMMODATION) },
                label = { Text(stringResource(R.string.feature_tourism_tab_accommodation, state.accommodationCount)) },
            )
            FilterChip(
                selected = state.tab == ListingType.GASTRONOMY,
                onClick = { callbacks.onTabChange(ListingType.GASTRONOMY) },
                label = { Text(stringResource(R.string.feature_tourism_tab_gastronomy, state.gastronomyCount)) },
            )
            AssistChip(onClick = callbacks.onOpenMap, label = { Text(stringResource(R.string.feature_tourism_map)) })
        }
        if (state.categories.isNotEmpty()) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.SpaceM),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            ) {
                state.categories.forEach { category ->
                    FilterChip(
                        selected = category == state.selectedCategory,
                        onClick = { callbacks.onCategoryToggle(category) },
                        label = { Text(category) },
                    )
                }
            }
        }
        when {
            state.isLoading -> LoadingState()

            state.items.isEmpty() -> EmptyState(stringResource(R.string.feature_tourism_empty))

            else -> LazyColumn(
                contentPadding = PaddingValues(Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            ) {
                items(state.items, key = { it.id }) { ListingCard(it, callbacks) }
            }
        }
    }
}

@Composable
private fun ListingCard(listing: ListingUi, callbacks: TourismCallbacks) {
    Card(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { callbacks.onOpenListing(listing.id) },
    ) {
        Row(Modifier.padding(Dimens.SpaceS), horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)) {
            VsclAsyncImage(url = listing.imageUrl, contentDescription = null, modifier = Modifier.size(IMAGE_SIZE))
            Column(Modifier.weight(1f)) {
                Text(
                    listing.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.feature_tourism_license, listing.license),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (listing.categories.isNotEmpty()) {
                    Text(listing.categories, style = MaterialTheme.typography.bodySmall)
                }
                ContactButtons(listing.whatsapp, listing.phone, listing.directions, callbacks.contact)
            }
        }
    }
}

/** Solo los botones con dato; con texto y no solo ícono, para que se entiendan y se lean en voz alta. */
@Composable
internal fun ContactButtons(whatsapp: String?, phone: String?, directions: Directions?, actions: ContactActions) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
        whatsapp?.let {
            TextButton(onClick = { actions.onWhatsApp(it) }) { Text(stringResource(R.string.feature_tourism_whatsapp)) }
        }
        phone?.let {
            TextButton(onClick = { actions.onCall(it) }) { Text(stringResource(R.string.feature_tourism_call)) }
        }
        directions?.let {
            TextButton(onClick = {
                actions.onDirections(it)
            }) { Text(stringResource(R.string.feature_tourism_directions)) }
        }
    }
}

private val IMAGE_SIZE = 96.dp

@Preview(showBackground = true)
@Composable
private fun TourismScreenPreview() {
    VsclTheme {
        TourismScreen(
            state = TourismUiState(
                isLoading = false,
                tab = ListingType.GASTRONOMY,
                accommodationCount = 26,
                gastronomyCount = 14,
                categories = listOf("Restaurante", "Parrilla", "Cafetería"),
                items = listOf(
                    ListingUi(
                        "gast-237",
                        "Parrila Daniel",
                        "237",
                        "Restaurante · Parrilla",
                        null,
                        "+5493541000000",
                        null,
                        null,
                    ),
                    ListingUi(
                        "gast-861",
                        "Grido",
                        "861",
                        "Heladería",
                        null,
                        null,
                        "+543541000000",
                        Directions.Link("https://maps.app.goo.gl/x"),
                    ),
                ),
            ),
            callbacks = TourismCallbacks(),
        )
    }
}
