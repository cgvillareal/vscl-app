package ar.gob.santacruzdellago.vscl

import android.content.Context
import ar.gob.santacruzdellago.vscl.core.common.di.commonModule
import ar.gob.santacruzdellago.vscl.core.database.di.databaseModule
import ar.gob.santacruzdellago.vscl.core.network.di.networkModule
import org.junit.Test
import org.koin.test.verify.verifyAll

/** Verifica en compilación de tests que todas las dependencias de los módulos Koin se resuelven. */
class KoinGraphTest {

    @Test
    fun `el grafo de Koin de la app esta completo`() {
        listOf(commonModule, networkModule, databaseModule).verifyAll(extraTypes = listOf(Context::class))
    }
}
