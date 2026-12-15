package ar.gob.santacruzdellago.vscl.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import ar.gob.santacruzdellago.vscl.R
import ar.gob.santacruzdellago.vscl.feature.digest.presentation.navigation.DigestDestination
import ar.gob.santacruzdellago.vscl.feature.home.presentation.navigation.HomeDestination
import ar.gob.santacruzdellago.vscl.feature.services.presentation.navigation.ServicesDestination
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.navigation.TourismDestination
import kotlin.reflect.KClass
import kotlinx.serialization.Serializable

/** Reclamos (Fase 5) todavía no existe: muestra “Próximamente”. */
@Serializable
data object ClaimsDestination

/** Pestañas de la barra inferior del boceto: Inicio, Turismo, Reclamos, Digesto, Más. */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    val icon: ImageVector,
    @param:StringRes val labelRes: Int,
) {
    HOME(HomeDestination, HomeDestination::class, Icons.Filled.Home, R.string.tab_home),
    TOURISM(TourismDestination, TourismDestination::class, Icons.Filled.Place, R.string.tab_tourism),
    CLAIMS(ClaimsDestination, ClaimsDestination::class, Icons.Filled.Warning, R.string.tab_claims),

    @Suppress("DEPRECATION") // Icons.AutoMirrored no está en material-icons-core
    DIGEST(DigestDestination, DigestDestination::class, Icons.Filled.List, R.string.tab_digest),
    MORE(ServicesDestination(), ServicesDestination::class, Icons.Filled.Menu, R.string.tab_more),
}
