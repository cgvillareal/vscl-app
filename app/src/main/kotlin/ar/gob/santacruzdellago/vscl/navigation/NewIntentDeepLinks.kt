package ar.gob.santacruzdellago.vscl.navigation

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.util.Consumer
import androidx.navigation.NavHostController

/**
 * Deep links que llegan con la app ya abierta (tocar un aviso con la actividad en primer plano). Los
 * que la abren desde cero los toma el NavHost del intent de inicio.
 */
@Composable
fun NewIntentDeepLinks(navController: NavHostController) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, navController) {
        val listener = Consumer<Intent> { intent -> navController.handleDeepLink(intent) }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
}
