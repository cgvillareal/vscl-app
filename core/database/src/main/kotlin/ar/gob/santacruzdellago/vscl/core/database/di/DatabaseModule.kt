package ar.gob.santacruzdellago.vscl.core.database.di

import androidx.room.Room
import ar.gob.santacruzdellago.vscl.core.database.VsclDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(androidContext(), VsclDatabase::class.java, VsclDatabase.NAME).build()
    }
    single { get<VsclDatabase>().syncMetadataDao() }
    single { get<VsclDatabase>().serviceDao() }
    single { get<VsclDatabase>().noticeDao() }
    single { get<VsclDatabase>().weatherDao() }
    single { get<VsclDatabase>().holidayDao() }
    single { get<VsclDatabase>().listingDao() }
    single { get<VsclDatabase>().ordinanceDao() }
    single { get<VsclDatabase>().claimDao() }
}
