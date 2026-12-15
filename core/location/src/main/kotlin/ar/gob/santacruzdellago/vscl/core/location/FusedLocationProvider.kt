package ar.gob.santacruzdellago.vscl.core.location

import android.annotation.SuppressLint
import android.content.Context
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Fused Location de Play Services: una sola lectura de alta precisión, sin seguimiento continuo. */
class FusedLocationProvider(context: Context) : LocationProvider {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission") // la pantalla pide el permiso antes de llamar
    override suspend fun current(): Result<DeviceLocation> = suspendCancellableCoroutine { continuation ->
        val cancellation = CancellationTokenSource()
        continuation.invokeOnCancellation { cancellation.cancel() }
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token)
            .addOnSuccessListener { location ->
                val result = if (location == null) {
                    Result.failure(AppError.NotFound("Sin ubicación"))
                } else {
                    Result.success(
                        DeviceLocation(
                            location.latitude,
                            location.longitude,
                            location.accuracy.takeIf {
                                location.hasAccuracy()
                            },
                        ),
                    )
                }
                continuation.resume(result)
            }
            .addOnFailureListener { continuation.resume(Result.failure(AppError.Unknown(it))) }
    }
}
