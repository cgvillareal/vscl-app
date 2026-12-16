package ar.gob.santacruzdellago.vscl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ar.gob.santacruzdellago.vscl.R
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.notifications.PushApp
import ar.gob.santacruzdellago.vscl.feature.claims.navigation.ClaimDetailDestination
import ar.gob.santacruzdellago.vscl.feature.claims.navigation.ClaimFormDestination
import ar.gob.santacruzdellago.vscl.feature.claims.navigation.ClaimsDestination
import ar.gob.santacruzdellago.vscl.feature.claims.navigation.MyDataDestination
import ar.gob.santacruzdellago.vscl.feature.claims.navigation.claimsScreens
import ar.gob.santacruzdellago.vscl.feature.digest.presentation.navigation.DigestDestination
import ar.gob.santacruzdellago.vscl.feature.digest.presentation.navigation.digestScreen
import ar.gob.santacruzdellago.vscl.feature.home.presentation.QuickAccess
import ar.gob.santacruzdellago.vscl.feature.home.presentation.navigation.HomeDestination
import ar.gob.santacruzdellago.vscl.feature.home.presentation.navigation.homeScreen
import ar.gob.santacruzdellago.vscl.feature.map.presentation.navigation.MapDestination
import ar.gob.santacruzdellago.vscl.feature.map.presentation.navigation.mapScreen
import ar.gob.santacruzdellago.vscl.feature.news.presentation.LatestNoticesSection
import ar.gob.santacruzdellago.vscl.feature.news.presentation.navigation.NewsDestination
import ar.gob.santacruzdellago.vscl.feature.news.presentation.navigation.NoticeDestination
import ar.gob.santacruzdellago.vscl.feature.news.presentation.navigation.newsScreens
import ar.gob.santacruzdellago.vscl.feature.services.presentation.navigation.ServicesDestination
import ar.gob.santacruzdellago.vscl.feature.services.presentation.navigation.servicesScreen
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.navigation.ListingDestination
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.navigation.TourismDestination
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.navigation.tourismScreens
import ar.gob.santacruzdellago.vscl.navigation.NewIntentDeepLinks
import ar.gob.santacruzdellago.vscl.navigation.TopLevelDestination

/**
 * Raíz de la app del vecino. Acá se conectan los features entre sí
 * (ningún feature conoce a otro): accesos rápidos → servicios, avisos dentro de Inicio.
 */
@Composable
fun VsclApp(navController: NavHostController = rememberNavController()) {
    NewIntentDeepLinks(navController)
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val topLevel = TopLevelDestination.entries.firstOrNull { destination.isOn(it) }

    Scaffold(
        topBar = { VsclTopBar(destination, isTopLevel = topLevel != null, onBack = navController::navigateUp) },
        bottomBar = {
            NavigationBar {
                TopLevelDestination.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = destination.isOn(tab),
                        onClick = { navController.navigateToTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { padding ->
        val screenModifier = Modifier.padding(padding)
        NavHost(navController, startDestination = HomeDestination) {
            homeScreen(
                onQuickAccess = { access ->
                    when (access) {
                        QuickAccess.RECLAMOS -> navController.navigateToTab(ClaimsDestination)

                        // Pasa a la pestaña Más (no se apila sobre Inicio). Sin restoreState: si no, la pila
                        // guardada de Más pisaría el servicio pedido.
                        else -> navController.navigate(ServicesDestination(focusId = access.serviceId)) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                },
                noticesSection = {
                    LatestNoticesSection(
                        onOpenNotice = { navController.navigate(NoticeDestination(it)) },
                        onSeeAll = { navController.navigate(NewsDestination) },
                    )
                },
                modifier = screenModifier,
            )
            newsScreens(onOpenNotice = { navController.navigate(NoticeDestination(it)) }, modifier = screenModifier)
            servicesScreen(modifier = screenModifier, onOpenMyData = { navController.navigate(MyDataDestination) })
            tourismScreens(
                onOpenListing = { navController.navigate(ListingDestination(it)) },
                onOpenMap = { navController.navigate(MapDestination()) },
                onShowOnMap = { navController.navigate(MapDestination(focusId = it)) },
                modifier = screenModifier,
            )
            mapScreen(onOpenListing = { navController.navigate(ListingDestination(it)) }, modifier = screenModifier)
            claimsScreens(
                onNewClaim = { navController.navigate(ClaimFormDestination) },
                onOpenClaim = { navController.navigate(ClaimDetailDestination(it)) },
                onCloseForm = navController::navigateUp,
                // El formulario se reemplaza por el seguimiento: “atrás” vuelve a la lista.
                onSubmitted = { id ->
                    navController.navigate(ClaimDetailDestination(id)) {
                        popUpTo<ClaimFormDestination> { inclusive = true }
                    }
                },
                onCloseDetail = navController::navigateUp,
                onCloseMyData = navController::navigateUp,
                modifier = screenModifier,
                detailDeepLinkBase = PushApp.VECINO.claimDeepLinkBase,
            )
            digestScreen(modifier = screenModifier)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VsclTopBar(destination: NavDestination?, isTopLevel: Boolean, onBack: () -> Unit) {
    // Inicio no lleva barra: el saludo hace de título (boceto 1).
    if (destination == null || destination.hasRoute(HomeDestination::class)) return
    TopAppBar(
        title = { Text(stringResource(titleFor(destination)), Modifier.semantics { heading() }) },
        navigationIcon = {
            if (!isTopLevel) {
                IconButton(onClick = onBack) {
                    @Suppress("DEPRECATION") // Icons.AutoMirrored no está en material-icons-core
                    Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
    )
}

private fun titleFor(destination: NavDestination): Int = when {
    destination.hasRoute(ServicesDestination::class) -> R.string.title_services
    destination.hasRoute(NewsDestination::class) -> R.string.title_news
    destination.hasRoute(NoticeDestination::class) -> R.string.title_notice
    destination.hasRoute(TourismDestination::class) -> R.string.tab_tourism
    destination.hasRoute(ListingDestination::class) -> R.string.title_listing
    destination.hasRoute(MapDestination::class) -> R.string.title_map
    destination.hasRoute(ClaimsDestination::class) -> R.string.tab_claims
    destination.hasRoute(ClaimFormDestination::class) -> R.string.title_claim_form
    destination.hasRoute(ClaimDetailDestination::class) -> R.string.title_claim_detail
    destination.hasRoute(DigestDestination::class) -> R.string.title_digest
    destination.hasRoute(MyDataDestination::class) -> R.string.title_my_data
    else -> R.string.app_name
}

private fun NavDestination?.isOn(tab: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true

/**
 * Cambio de pestaña sin apilar: conserva el estado de cada una (patrón de Navigation Compose).
 *
 * Inicio es la raíz del grafo: lo que se abrió encima (avisos) queda en su pila. Guardarla y
 * restaurarla al volver dejaba la pestaña “trabada” en esa pantalla, así que Inicio vuelve a la raíz.
 */
private fun NavHostController.navigateToTab(route: Any) {
    if (route == HomeDestination) {
        popBackStack<HomeDestination>(inclusive = false)
        return
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
