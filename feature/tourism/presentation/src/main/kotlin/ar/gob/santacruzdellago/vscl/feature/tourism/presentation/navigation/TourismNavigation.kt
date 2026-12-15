package ar.gob.santacruzdellago.vscl.feature.tourism.presentation.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.ListingDetailRoute
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.TourismRoute
import kotlinx.serialization.Serializable

@Serializable
data object TourismDestination

@Serializable
data class ListingDestination(val id: String)

/** El mapa es otro feature: la app decide adónde llevan [onOpenMap] y [onShowOnMap]. */
fun NavGraphBuilder.tourismScreens(
    onOpenListing: (String) -> Unit,
    onOpenMap: () -> Unit,
    onShowOnMap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    composable<TourismDestination> { TourismRoute(onOpenListing, onOpenMap, modifier) }
    composable<ListingDestination> { entry ->
        ListingDetailRoute(entry.toRoute<ListingDestination>().id, onShowOnMap, modifier)
    }
}
