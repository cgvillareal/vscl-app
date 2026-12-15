package ar.gob.santacruzdellago.vscl.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.content.getSystemService

/**
 * Canales de la app: el vecino tiene “Mis reclamos” y “Urgentes”; Gestión, “Gestión” y “Urgentes”.
 * “Urgentes” (altas) va con la importancia más alta que admite un canal: suena y aparece arriba.
 */
object NotificationChannels {
    fun register(context: Context, app: PushApp) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        app.channels.forEach { channel ->
            val (name, description, importance) = when (channel) {
                PushChannel.MIS_RECLAMOS -> Triple(
                    R.string.channel_my_claims,
                    R.string.channel_my_claims_description,
                    NotificationManager.IMPORTANCE_DEFAULT,
                )

                PushChannel.GESTION -> Triple(
                    R.string.channel_gestion,
                    R.string.channel_gestion_description,
                    NotificationManager.IMPORTANCE_DEFAULT,
                )

                PushChannel.URGENTES -> Triple(
                    R.string.channel_urgent,
                    R.string.channel_urgent_description,
                    NotificationManager.IMPORTANCE_HIGH,
                )
            }
            manager.createNotificationChannel(
                NotificationChannel(channel.id, context.getString(name), importance).apply {
                    this.description = context.getString(description)
                },
            )
        }
    }
}
