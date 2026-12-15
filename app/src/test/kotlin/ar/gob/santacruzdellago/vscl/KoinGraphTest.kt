package ar.gob.santacruzdellago.vscl

import android.content.Context
import ar.gob.santacruzdellago.vscl.core.common.di.commonModule
import ar.gob.santacruzdellago.vscl.core.database.di.databaseModule
import ar.gob.santacruzdellago.vscl.core.network.di.networkModule
import ar.gob.santacruzdellago.vscl.feature.home.data.di.homeDataModule
import ar.gob.santacruzdellago.vscl.feature.home.presentation.di.homePresentationModule
import ar.gob.santacruzdellago.vscl.feature.news.data.di.newsDataModule
import ar.gob.santacruzdellago.vscl.feature.news.presentation.di.newsPresentationModule
import ar.gob.santacruzdellago.vscl.feature.services.data.di.servicesDataModule
import ar.gob.santacruzdellago.vscl.feature.services.presentation.di.servicesPresentationModule
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.verify.verify

/** Todas las dependencias de los módulos Koin de la app se resuelven. */
class KoinGraphTest {

    @Test
    fun `el grafo de Koin de la app esta completo`() {
        // verifyAll revisa cada módulo por separado; la app los usa juntos.
        module {
            includes(
                commonModule,
                networkModule,
                databaseModule,
                homeDataModule,
                homePresentationModule,
                newsDataModule,
                newsPresentationModule,
                servicesDataModule,
                servicesPresentationModule,
            )
        }.verify(extraTypes = listOf(Context::class))
    }
}
