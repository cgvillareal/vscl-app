package ar.gob.santacruzdellago.vscl.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.PRIORITY_DEFAULT
import androidx.core.app.NotificationCompat.PRIORITY_HIGH
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

/** Muestra el aviso de un reclamo; al tocarlo abre su detalle con el deep link de la app. */
class ClaimNotifier(private val context: Context, private val app: PushApp) {

    fun show(message: PushMessage) {
        if (!canNotify()) return
        val text = message.text(app)
        val body = getString(text.body, text.bodyArgs)
        val notification = NotificationCompat.Builder(context, message.channel.id)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(text.title, text.titleArgs))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (message.channel == PushChannel.URGENTES) PRIORITY_HIGH else PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(openClaim(message.claimId))
            .build()
        // Un aviso por reclamo: el más nuevo reemplaza al anterior.
        @Suppress("MissingPermission") // canNotify() verifica el permiso
        NotificationManagerCompat.from(context).notify(TAG, message.claimId.hashCode(), notification)
    }

    private fun canNotify(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openClaim(claimId: String): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, app.claimDeepLink(claimId).toUri())
            .setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            claimId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    @Suppress("SpreadOperator") // getString recibe vararg; son uno o dos argumentos
    private fun getString(id: Int, args: List<Any>): String = context.getString(id, *args.resolved())

    private fun List<Any>.resolved(): Array<Any> =
        map { if (it is ResArg) context.getString(it.id) else it }.toTypedArray()

    private companion object {
        const val TAG = "claim"
    }
}
