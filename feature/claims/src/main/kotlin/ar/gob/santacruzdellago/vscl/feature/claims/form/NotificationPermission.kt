package ar.gob.santacruzdellago.vscl.feature.claims.form

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * El permiso de notificaciones se pide recién después de enviar un reclamo (o sumarse a uno), cuando
 * el vecino entiende para qué sirve. Devuelve una función que pide el permiso si falta (Android 13+)
 * y sigue con [next] cuando responde, sea cual sea la respuesta.
 */
@Composable
internal fun rememberAfterNotificationPermission(): (next: () -> Unit) -> Unit {
    val context = LocalContext.current
    val pending = remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending.value?.invoke()
        pending.value = null
    }
    return { next ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !context.canPostNotifications()) {
            pending.value = next
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            next()
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Context.canPostNotifications(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
