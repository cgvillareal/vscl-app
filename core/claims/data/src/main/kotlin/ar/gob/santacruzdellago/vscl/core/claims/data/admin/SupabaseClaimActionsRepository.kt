package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import ar.gob.santacruzdellago.vscl.core.claims.data.LocalFiles
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimSeverity
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimStatus
import ar.gob.santacruzdellago.vscl.core.claims.domain.LocalPhoto
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimActionsRepository
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Acciones del personal. Cada una es un RPC que valida rol, transición y motivo en el servidor; después
 * se vuelve a leer el reclamo para que la bandeja y el detalle muestren el estado nuevo. Las fotos (zona
 * asegurada, cierre) se suben primero a la carpeta del agente.
 */
class SupabaseClaimActionsRepository(
    private val api: SupabaseApi,
    private val files: LocalFiles,
    private val inbox: SupabaseAdminClaimsRepository,
    private val newId: () -> String,
) : ClaimActionsRepository {

    override suspend fun changeStatus(
        id: String,
        target: ClaimStatus,
        publicNote: String?,
        internalNote: String?,
        areaId: Int?,
    ): Result<Unit> = act(id, "change_claim_status") {
        put("p_to", target.name)
        putText("p_public_note", publicNote)
        putText("p_internal_note", internalNote)
        areaId?.let { put("p_area_id", it) }
    }

    override suspend fun setSeverity(id: String, severity: ClaimSeverity, reason: String?): Result<Unit> =
        act(id, "set_claim_severity") {
            put("p_severity", severity.name)
            putText("p_reason", reason)
        }

    override suspend fun assign(id: String, userId: String): Result<Unit> = act(id, "assign_claim") {
        put("p_assignee", userId)
    }

    override suspend fun addNote(id: String, publicNote: String?, internalNote: String?): Result<Unit> =
        act(id, "add_claim_note") {
            putText("p_public_note", publicNote)
            putText("p_internal_note", internalNote)
        }

    override suspend fun markMitigated(id: String, photo: LocalPhoto, note: String?): Result<Unit> {
        val path = upload(id, photo).getOrElse { return Result.failure(it) }
        return act(id, "mark_mitigated") {
            put("p_photo_path", path)
            putText("p_note", note)
        }
    }

    override suspend fun resolve(id: String, note: String, photo: LocalPhoto?): Result<Unit> {
        val path = photo?.let { upload(id, it).getOrElse { error -> return Result.failure(error) } }
        return act(id, "resolve_claim") {
            put("p_note", note)
            putText("p_photo_path", path)
        }
    }

    private suspend fun upload(claimId: String, photo: LocalPhoto): Result<String> = runCatchingSupabase {
        val path = "${api.userId()}/$claimId/${newId()}.jpg"
        api.upload(BUCKET, path, files.read(photo.path))
        files.delete(photo.path)
        path
    }

    private suspend fun act(
        id: String,
        function: String,
        params: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit,
    ): Result<Unit> = runCatchingSupabase {
        val body = buildJsonObject {
            put("p_claim_id", id)
            params()
        }
        // Sin leer la respuesta: varias acciones son `returns void` (204 sin cuerpo) y el resultado se ve al
        // volver a leer el reclamo. Leerla como JSON fallaba con la acción ya hecha (“Algo salió mal”).
        api.rpcUnit(function, body)
    }.onSuccess { inbox.refreshClaim(id) }

    private fun kotlinx.serialization.json.JsonObjectBuilder.putText(key: String, value: String?) {
        value?.trim()?.takeIf { it.isNotEmpty() }?.let { put(key, JsonPrimitive(it)) }
    }

    private companion object {
        const val BUCKET = "claim-photos"
    }
}
