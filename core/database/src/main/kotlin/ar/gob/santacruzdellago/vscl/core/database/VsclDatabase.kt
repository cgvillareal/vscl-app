package ar.gob.santacruzdellago.vscl.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import ar.gob.santacruzdellago.vscl.core.database.dao.SyncMetadataDao
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity

/**
 * Base local, fuente única de verdad de la UI. Cada feature agrega sus entidades
 * (turismo, digesto con FTS4, cola de reclamos) con una migración y su esquema exportado.
 */
@Database(
    entities = [SyncMetadataEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class VsclDatabase : RoomDatabase() {
    abstract fun syncMetadataDao(): SyncMetadataDao

    companion object {
        const val NAME = "vscl.db"
    }
}
