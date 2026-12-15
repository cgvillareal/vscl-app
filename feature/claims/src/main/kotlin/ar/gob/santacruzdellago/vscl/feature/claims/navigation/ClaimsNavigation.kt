package ar.gob.santacruzdellago.vscl.feature.claims.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import ar.gob.santacruzdellago.vscl.feature.claims.detail.ClaimDetailRoute
import ar.gob.santacruzdellago.vscl.feature.claims.form.ClaimFormRoute
import ar.gob.santacruzdellago.vscl.feature.claims.list.ClaimsRoute
import ar.gob.santacruzdellago.vscl.feature.claims.privacy.MyDataRoute
import kotlinx.serialization.Serializable

/** Pestaña “Reclamos”: los propios y los seguidos. */
@Serializable
data object ClaimsDestination

@Serializable
data object ClaimFormDestination

/** “Tus datos”: qué se guarda y el borrado (Ley 25.326). Se llega desde “Más”. */
@Serializable
data object MyDataDestination

/** También es el destino del deep link de los avisos (`vscl://reclamos/{id}`). */
@Serializable
data class ClaimDetailDestination(val id: String)

/**
 * Pantallas de reclamos. La navegación la decide la app: al enviar, el formulario se reemplaza por el
 * seguimiento del reclamo nuevo para que “atrás” vuelva a la lista y no al formulario vacío.
 */
fun NavGraphBuilder.claimsScreens(
    onNewClaim: () -> Unit,
    onOpenClaim: (String) -> Unit,
    onCloseForm: () -> Unit,
    onSubmitted: (String) -> Unit,
    onCloseDetail: () -> Unit,
    modifier: Modifier = Modifier,
    detailDeepLinkBase: String? = null,
    onCloseMyData: () -> Unit = onCloseDetail,
) {
    composable<MyDataDestination> { MyDataRoute(onDone = onCloseMyData, modifier = modifier) }
    composable<ClaimsDestination> { ClaimsRoute(onNewClaim, onOpenClaim, modifier) }
    composable<ClaimFormDestination> {
        ClaimFormRoute(onClose = onCloseForm, onSubmitted = onSubmitted, onOpenClaim = onSubmitted, modifier = modifier)
    }
    composable<ClaimDetailDestination>(
        deepLinks = listOfNotNull(detailDeepLinkBase?.let { navDeepLink<ClaimDetailDestination>(basePath = it) }),
    ) { entry ->
        ClaimDetailRoute(entry.toRoute<ClaimDetailDestination>().id, onCloseDetail, modifier)
    }
}
