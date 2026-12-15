package ar.gob.santacruzdellago.vscl.feature.digest.data.di

import ar.gob.santacruzdellago.vscl.feature.digest.data.OfflineFirstDigestRepository
import ar.gob.santacruzdellago.vscl.feature.digest.domain.DigestRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val digestDataModule = module {
    singleOf(::OfflineFirstDigestRepository) { bind<DigestRepository>() }
}
