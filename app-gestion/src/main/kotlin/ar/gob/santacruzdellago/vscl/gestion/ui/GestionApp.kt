package ar.gob.santacruzdellago.vscl.gestion.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.notifications.PushApp
import ar.gob.santacruzdellago.vscl.feature.claims.admin.login.LoginRoute
import ar.gob.santacruzdellago.vscl.feature.claims.admin.navigation.AdminClaimDestination
import ar.gob.santacruzdellago.vscl.feature.claims.admin.navigation.ClaimsMapDestination
import ar.gob.santacruzdellago.vscl.feature.claims.admin.navigation.DashboardDestination
import ar.gob.santacruzdellago.vscl.feature.claims.admin.navigation.InboxDestination
import ar.gob.santacruzdellago.vscl.feature.claims.admin.navigation.claimsAdminScreens
import ar.gob.santacruzdellago.vscl.gestion.R
import kotlin.reflect.KClass
import org.koin.compose.viewmodel.koinViewModel

enum class GestionTab(val route: Any, val routeClass: KClass<*>, val labelRes: Int, val icon: ImageVector) {
    INBOX(InboxDestination, InboxDestination::class, R.string.tab_inbox, Icons.AutoMirrored.Filled.List),
    MAP(ClaimsMapDestination, ClaimsMapDestination::class, R.string.tab_map, Icons.Filled.Place),
    DASHBOARD(DashboardDestination, DashboardDestination::class, R.string.tab_dashboard, Icons.Filled.Info),
}

/** Raíz de VSCL Gestión: login si no hay sesión; si hay, Bandeja, Mapa y Tablero (bocetos 11 a 13). */
@Composable
fun GestionApp(viewModel: SessionViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (state) {
        SessionState.Loading -> LoadingState()
        SessionState.SignedOut -> Scaffold { padding -> LoginRoute(Modifier.padding(padding)) }
        is SessionState.SignedIn -> SignedInApp()
    }
}

@Composable
private fun SignedInApp(navController: NavHostController = rememberNavController()) {
    NewIntentDeepLinks(navController)
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isDetail = destination?.hasRoute(AdminClaimDestination::class) == true
    Scaffold(
        topBar = { DetailTopBar(isDetail, navController::navigateUp) },
        bottomBar = {
            NavigationBar {
                GestionTab.entries.forEach { tab ->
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
        NavHost(navController, startDestination = InboxDestination) {
            claimsAdminScreens(
                onOpenClaim = { navController.navigate(AdminClaimDestination(it)) },
                modifier = Modifier.padding(padding),
                detailDeepLinkBase = PushApp.GESTION.claimDeepLinkBase,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailTopBar(isDetail: Boolean, onBack: () -> Unit) {
    // Las pestañas tienen su propio encabezado (área y rol, período); solo el detalle lleva barra.
    if (!isDetail) return
    TopAppBar(
        title = { Text(stringResource(R.string.title_claim), Modifier.semantics { heading() }) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                @Suppress("DEPRECATION") // Icons.AutoMirrored.Filled.ArrowBack no está en material-icons-core
                Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        },
    )
}

private fun NavDestination?.isOn(tab: GestionTab): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true

private fun NavHostController.navigateToTab(route: Any) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
