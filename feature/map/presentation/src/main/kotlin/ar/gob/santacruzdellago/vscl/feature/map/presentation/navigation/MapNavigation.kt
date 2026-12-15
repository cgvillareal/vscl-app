package ar.gob.santacruzdellago.vscl.feature.map.presentation.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import ar.gob.santacruzdellago.vscl.feature.map.presentation.MapRoute
import kotlinx.serialization.Serializable

@Serializable
data class MapDestination(val focusId: String? = null)

fun NavGraphBuilder.mapScreen(onOpenListing: (String) -> Unit, modifier: Modifier = Modifier) {
    composable<MapDestination> { entry ->
        MapRoute(entry.toRoute<MapDestination>().focusId, onOpenListing, modifier)
    }
}
