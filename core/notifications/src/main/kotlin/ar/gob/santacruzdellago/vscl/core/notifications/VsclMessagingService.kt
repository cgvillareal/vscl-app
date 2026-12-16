package ar.gob.santacruzdellago.vscl.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Recibe los mensajes de datos de `notify-claim`: muestra el aviso y deja que la app sincronice. */
class VsclMessagingService :
    FirebaseMessagingService(),
    KoinComponent {
    private val app: PushApp by inject()
    private val notifier: ClaimNotifier by inject()
    private val listener: PushListener by inject()

    override fun onNewToken(token: String) {
        listener.onNewToken()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val push = PushMessage.parse(message.data, app) ?: return
        notifier.show(push)
        listener.onMessage(push)
    }
}
