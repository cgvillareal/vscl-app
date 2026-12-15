package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Estado de sincronización de cada JSON publicado (accommodations.json, ordinances.json…).
 * Guarda el ETag para pedir con `If-None-Match` y la versión del `meta.json`.
 */
@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val resource: String,
    val etag: String?,
    val version: String?,
    @ColumnInfo(name = "fetched_at") val fetchedAtEpochMillis: Long,
)
