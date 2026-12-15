package ar.gob.santacruzdellago.vscl.feature.digest.presentation.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ar.gob.santacruzdellago.vscl.feature.digest.presentation.DigestRoute
import kotlinx.serialization.Serializable

@Serializable
data object DigestDestination

fun NavGraphBuilder.digestScreen(modifier: Modifier = Modifier) {
    composable<DigestDestination> { DigestRoute(modifier) }
}
