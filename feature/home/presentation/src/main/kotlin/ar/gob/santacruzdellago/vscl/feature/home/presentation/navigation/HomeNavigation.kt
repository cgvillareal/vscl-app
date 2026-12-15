package ar.gob.santacruzdellago.vscl.feature.home.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ar.gob.santacruzdellago.vscl.feature.home.presentation.HomeRoute
import ar.gob.santacruzdellago.vscl.feature.home.presentation.QuickAccess
import kotlinx.serialization.Serializable

@Serializable
data object HomeDestination

fun NavGraphBuilder.homeScreen(
    onQuickAccess: (QuickAccess) -> Unit,
    noticesSection: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    composable<HomeDestination> { HomeRoute(onQuickAccess, noticesSection, modifier) }
}
