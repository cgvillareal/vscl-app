package ar.gob.santacruzdellago.vscl.core.notifications

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Token de FCM del teléfono, o null si Firebase no está configurado o no respondió. */
fun interface PushTokenProvider {
    suspend fun current(): String?
}

internal class FirebasePushTokenProvider(private val context: Context) : PushTokenProvider {
    override suspend fun current(): String? {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        return suspendCancellableCoroutine { continuation ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                continuation.resume(if (task.isSuccessful) task.result else null)
            }
        }
    }
}
