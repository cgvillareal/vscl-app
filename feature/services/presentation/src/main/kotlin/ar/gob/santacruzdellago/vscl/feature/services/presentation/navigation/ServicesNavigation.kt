package ar.gob.santacruzdellago.vscl.feature.services.presentation.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import ar.gob.santacruzdellago.vscl.feature.services.presentation.ServicesRoute
import kotlinx.serialization.Serializable

/** Servicios y contacto. `focusId` resalta un servicio (lo usan los accesos rápidos de Inicio). */
@Serializable
data class ServicesDestination(val focusId: String? = null)

fun NavGraphBuilder.servicesScreen(modifier: Modifier = Modifier, onOpenMyData: (() -> Unit)? = null) {
    composable<ServicesDestination> { entry ->
        ServicesRoute(
            focusId = entry.toRoute<ServicesDestination>().focusId,
            modifier = modifier,
            onOpenMyData = onOpenMyData,
        )
    }
}
