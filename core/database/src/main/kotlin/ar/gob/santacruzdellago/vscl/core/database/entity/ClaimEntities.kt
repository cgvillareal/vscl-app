package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tipo de reclamo (tabla `claim_types` de Supabase). Severidades separadas por coma. */
@Entity(tableName = "claim_types")
data class ClaimTypeEntity(
    @PrimaryKey val id: Int,
    val code: String,
    val name: String,
    val icon: String?,
    val photoRequired: Boolean,
    val allowedSeverities: String,
    val helpBaja: String?,
    val helpMedia: String?,
    val helpAlta: String?,
    val descriptionHint: String?,
    val urgentAction: String?,
    val sortOrder: Int,
)

/**
 * Reclamo propio o seguido. El id lo genera el teléfono y el servidor lo respeta, así que la
 * misma fila pasa de la cola (`syncState` PENDING) a enviada (SENT) sin cambiar de identidad.
 * Las ubicaciones y la referencia solo existen para los reclamos creados en este teléfono.
 */
@Entity(tableName = "claims", indices = [Index("syncState")])
data class ClaimEntity(
    @PrimaryKey val id: String,
    val code: String?,
    val typeId: Int,
    val typeName: String,
    val status: String,
    val severity: String,
    val reportedSeverity: String,
    val description: String,
    val lat: Double?,
    val lng: Double?,
    val address: String?,
    val reference: String?,
    val contact: String?,
    val areaName: String?,
    val createdAt: Long,
    val dueAt: Long?,
    val isMine: Boolean,
    val syncState: String,
    val rejection: String?,
    val resolvedAt: Long? = null,
    val rating: Int? = null,
    val ratingComment: String? = null,
)

/** Foto de un reclamo propio: [remotePath] queda en null hasta subirla al bucket. */
@Entity(
    tableName = "claim_photos",
    foreignKeys = [ForeignKey(ClaimEntity::class, ["id"], ["claimId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("claimId")],
)
data class ClaimPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val claimId: String,
    val localPath: String,
    val remotePath: String?,
    val position: Int,
)

/** Paso del historial visible para el vecino (vista `claim_timeline`). */
@Entity(
    tableName = "claim_events",
    foreignKeys = [ForeignKey(ClaimEntity::class, ["id"], ["claimId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("claimId")],
)
data class ClaimEventEntity(
    @PrimaryKey val id: Long,
    val claimId: String,
    val kind: String,
    val toStatus: String?,
    val fromSeverity: String?,
    val toSeverity: String?,
    val areaName: String?,
    val publicNote: String?,
    val createdAt: Long,
)
