package ar.gob.santacruzdellago.vscl.core.claims.data

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SubmitResultDto
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseException
import ar.gob.santacruzdellago.vscl.core.claims.domain.SubmitRejection
import ar.gob.santacruzdellago.vscl.core.database.dao.ClaimDao
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEntity
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Envía la cola de reclamos: primero las fotos (al bucket privado, en la carpeta del usuario) y
 * después el reclamo con `submit_claim`. El id del reclamo es el de la cola, así que reintentar
 * después de un corte no duplica nada. Lo corre `SubmitClaimsWorker`.
 */
class ClaimUploader(
    private val dao: ClaimDao,
    private val api: SupabaseApi,
    private val config: SupabaseConfig,
    private val files: LocalFiles,
) {
    enum class Outcome { DONE, RETRY }

    suspend fun uploadPending(): Outcome {
        if (!config.isConfigured) return Outcome.DONE
        val outcomes = dao.pending().map { upload(it) }
        return if (Outcome.RETRY in outcomes) Outcome.RETRY else Outcome.DONE
    }

    // Cualquier otra falla deja el reclamo fallido en lugar de reintentar sin fin.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun upload(claim: ClaimEntity): Outcome = try {
        val paths = uploadPhotos(claim.id)
        val result = api.rpc(
            "submit_claim",
            submitBody(claim, paths),
            ListSerializer(SubmitResultDto.serializer()),
        ).first()
        val dueAt = result.dueAt?.let { parseTimestamp(it).toEpochMilli() }
        dao.markSent(claim.id, result.code, result.status, result.areaName, dueAt)
        Outcome.DONE
    } catch (e: CancellationException) {
        throw e
    } catch (e: SupabaseException) {
        onServerError(claim.id, e)
    } catch (_: FileNotFoundException) {
        // La foto ya no está en el teléfono (se borraron los datos de la app a medias).
        dao.markFailed(claim.id, SubmitRejection.PHOTO_REQUIRED.name)
        Outcome.DONE
    } catch (_: IOException) {
        Outcome.RETRY // sin conexión o timeout: WorkManager reintenta con espera creciente
    } catch (_: Exception) {
        dao.markFailed(claim.id, SubmitRejection.UNKNOWN.name)
        Outcome.DONE
    }

    private suspend fun uploadPhotos(claimId: String): List<String> {
        val photos = dao.photos(claimId)
        if (photos.isEmpty()) return emptyList()
        val userId = api.userId()
        return photos.map { photo ->
            photo.remotePath ?: "$userId/$claimId/${photo.position + 1}.jpg".also { path ->
                api.upload(BUCKET, path, files.read(photo.localPath))
                dao.setRemotePath(photo.id, path)
            }
        }
    }

    private suspend fun onServerError(claimId: String, e: SupabaseException): Outcome = when {
        e.isBusinessRule && e.message == "PHOTO_NOT_UPLOADED" -> {
            dao.clearRemotePaths(claimId) // el bucket no tiene la foto: se vuelve a subir
            Outcome.RETRY
        }

        e.isBusinessRule -> {
            dao.markFailed(claimId, rejectionOf(e.message).name)
            Outcome.DONE
        }

        e.isServerError || e.status == TOO_MANY_REQUESTS || e.status == UNAUTHORIZED -> Outcome.RETRY

        else -> {
            dao.markFailed(claimId, SubmitRejection.UNKNOWN.name)
            Outcome.DONE
        }
    }

    private fun submitBody(claim: ClaimEntity, photoPaths: List<String>) = buildJsonObject {
        put("p_id", claim.id)
        put("p_type_id", claim.typeId)
        put("p_severity", claim.reportedSeverity)
        put("p_description", claim.description)
        put("p_latitude", claim.lat)
        put("p_longitude", claim.lng)
        put("p_address", claim.address)
        put("p_reference", claim.reference)
        put("p_contact", claim.contact)
        put("p_photo_paths", JsonArray(photoPaths.map(::JsonPrimitive)))
    }

    companion object {
        const val BUCKET = "claim-photos"
        private const val TOO_MANY_REQUESTS = 429
        private const val UNAUTHORIZED = 401
    }
}
