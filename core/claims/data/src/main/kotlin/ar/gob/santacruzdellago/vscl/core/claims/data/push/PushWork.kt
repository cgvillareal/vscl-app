package ar.gob.santacruzdellago.vscl.core.claims.data.push

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseException
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.notifications.PushListener
import ar.gob.santacruzdellago.vscl.core.notifications.PushMessage
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Agenda el registro del token con conexión (al abrir la app, token nuevo, primer reclamo, login). */
fun interface PushTokenScheduler {
    fun schedule()
}

class WorkManagerPushTokenScheduler(private val context: Context) : PushTokenScheduler {
    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<RegisterPushTokenWorker>()
            .setConstraints(connected)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private companion object {
        const val WORK_NAME = "register-push-token"
    }
}

class RegisterPushTokenWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params),
    KoinComponent {
    private val tokens: DeviceTokens by inject()

    override suspend fun doWork(): Result = retryOnNetworkError(runAttemptCount) { tokens.register() }
}

/** Al llegar un aviso, el seguimiento se pone al día (la UI observa Room). */
class SyncClaimWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params),
    KoinComponent {
    private val claims: ClaimsRepository by inject()

    override suspend fun doWork(): Result = retryOnNetworkError(runAttemptCount) { claims.refresh().getOrThrow() }

    companion object {
        private const val WORK_NAME = "sync-claims"

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncClaimWorker>()
                .setConstraints(connected)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
                .build()
            // Varios avisos seguidos: alcanza con una sincronización.
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}

/** App del vecino: registra el token nuevo y sincroniza sus reclamos con cada aviso. */
class VecinoPushListener(private val context: Context, private val scheduler: PushTokenScheduler) : PushListener {
    override fun onNewToken() = scheduler.schedule()

    override fun onMessage(message: PushMessage) = SyncClaimWorker.enqueue(context)
}

/** Gestión: la bandeja no se guarda en el teléfono, se recarga al abrirla; solo registra el token. */
class GestionPushListener(private val scheduler: PushTokenScheduler) : PushListener {
    override fun onNewToken() = scheduler.schedule()

    override fun onMessage(message: PushMessage) = Unit
}

private val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
private const val BACKOFF_SECONDS = 30L
private const val MAX_ATTEMPTS = 5

/** Reintenta lo que falla por red o por el servidor; lo demás no tiene arreglo reintentando. */
internal suspend fun retryOnNetworkError(attempt: Int, block: suspend () -> Unit): ListenableResult {
    val transient = try {
        block()
        return ListenableResult.success()
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        true
    } catch (e: SupabaseException) {
        e.isServerError
    } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
        false
    }
    return if (transient && attempt < MAX_ATTEMPTS) ListenableResult.retry() else ListenableResult.failure()
}

private typealias ListenableResult = androidx.work.ListenableWorker.Result
