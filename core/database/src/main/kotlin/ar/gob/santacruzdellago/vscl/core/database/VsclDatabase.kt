package ar.gob.santacruzdellago.vscl.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import ar.gob.santacruzdellago.vscl.core.database.dao.ClaimDao
import ar.gob.santacruzdellago.vscl.core.database.dao.HolidayDao
import ar.gob.santacruzdellago.vscl.core.database.dao.ListingDao
import ar.gob.santacruzdellago.vscl.core.database.dao.NoticeDao
import ar.gob.santacruzdellago.vscl.core.database.dao.OrdinanceDao
import ar.gob.santacruzdellago.vscl.core.database.dao.ServiceDao
import ar.gob.santacruzdellago.vscl.core.database.dao.SyncMetadataDao
import ar.gob.santacruzdellago.vscl.core.database.dao.WeatherDao
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimEventEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimPhotoEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ClaimTypeEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.HolidayEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ListingEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.NoticeEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.OrdinanceEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.OrdinanceFtsEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.ServiceEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import ar.gob.santacruzdellago.vscl.core.database.entity.WeatherEntity

/**
 * Base local, fuente única de verdad de la UI. Cada feature agrega sus entidades
 * (turismo, digesto con FTS4, cola de reclamos) con una migración y su esquema exportado.
 */
@Database(
    entities = [
        SyncMetadataEntity::class,
        ServiceEntity::class,
        NoticeEntity::class,
        WeatherEntity::class,
        HolidayEntity::class,
        ListingEntity::class,
        OrdinanceEntity::class,
        OrdinanceFtsEntity::class,
        ClaimTypeEntity::class,
        ClaimEntity::class,
        ClaimPhotoEntity::class,
        ClaimEventEntity::class,
    ],
    version = 6,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
    ],
)
abstract class VsclDatabase : RoomDatabase() {
    abstract fun syncMetadataDao(): SyncMetadataDao
    abstract fun serviceDao(): ServiceDao
    abstract fun noticeDao(): NoticeDao
    abstract fun weatherDao(): WeatherDao
    abstract fun holidayDao(): HolidayDao
    abstract fun listingDao(): ListingDao
    abstract fun ordinanceDao(): OrdinanceDao
    abstract fun claimDao(): ClaimDao

    companion object {
        const val NAME = "vscl.db"
    }
}
