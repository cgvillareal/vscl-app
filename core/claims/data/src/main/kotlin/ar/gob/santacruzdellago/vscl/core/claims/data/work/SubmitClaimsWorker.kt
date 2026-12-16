package ar.gob.santacruzdellago.vscl.core.claims.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ar.gob.santacruzdellago.vscl.core.claims.data.ClaimSyncScheduler
import ar.gob.santacruzdellago.vscl.core.claims.data.ClaimUploader
import ar.gob.santacruzdellago.vscl.core.claims.data.push.PushTokenScheduler
import java.util.concurrent.TimeUnit
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Envía la cola de reclamos con conexión; si falla la red, WorkManager reintenta con espera creciente. */
class SubmitClaimsWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params),
    KoinComponent {

    private val uploader: ClaimUploader by inject()
    private val pushTokens: PushTokenScheduler by inject()

    override suspend fun doWork(): Result = when (uploader.uploadPending()) {
        // Con el primer reclamo enviado ya hay sesión: recién ahí se registra el teléfono para los avisos.
        ClaimUploader.Outcome.DONE -> Result.success().also { pushTokens.schedule() }

        ClaimUploader.Outcome.RETRY -> Result.retry()
    }
}

class WorkManagerClaimSyncScheduler(private val context: Context) : ClaimSyncScheduler {

    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<SubmitClaimsWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        // Si ya hay un envío en curso, este corre después y toma lo que se haya sumado a la cola.
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    companion object {
        const val WORK_NAME = "submit-claims"
        private const val BACKOFF_SECONDS = 30L
    }
}
