package ar.gob.santacruzdellago.vscl.feature.claims.admin.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.DashboardRoute
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.AdminClaimDetailRoute
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxRoute
import ar.gob.santacruzdellago.vscl.feature.claims.admin.map.ClaimsMapRoute
import kotlinx.serialization.Serializable

@Serializable
data object InboxDestination

@Serializable
data object ClaimsMapDestination

@Serializable
data object DashboardDestination

/** También será el destino de las notificaciones de Gestión (Fase 7). */
@Serializable
data class AdminClaimDestination(val id: String)

/** Pestañas Bandeja, Mapa y Tablero, y el detalle de un reclamo. */
fun NavGraphBuilder.claimsAdminScreens(
    onOpenClaim: (String) -> Unit,
    modifier: Modifier = Modifier,
    detailDeepLinkBase: String? = null,
) {
    composable<InboxDestination> { InboxRoute(onOpenClaim, modifier) }
    composable<ClaimsMapDestination> { ClaimsMapRoute(onOpenClaim, modifier) }
    composable<DashboardDestination> { DashboardRoute(modifier) }
    composable<AdminClaimDestination>(
        deepLinks = listOfNotNull(detailDeepLinkBase?.let { navDeepLink<AdminClaimDestination>(basePath = it) }),
    ) { entry ->
        AdminClaimDetailRoute(entry.toRoute<AdminClaimDestination>().id, modifier)
    }
}
