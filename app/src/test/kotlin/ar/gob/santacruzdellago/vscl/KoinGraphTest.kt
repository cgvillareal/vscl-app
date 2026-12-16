package ar.gob.santacruzdellago.vscl

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.verify.verify

/** Todas las dependencias de los módulos Koin de la app se resuelven. */
class KoinGraphTest {

    @Test
    fun `el grafo de Koin de la app esta completo`() {
        // verifyAll revisa cada módulo por separado; la app los usa juntos.
        module { includes(appModules) }
            // String: id del reclamo que recibe el ViewModel del seguimiento con parametersOf.
            .verify(extraTypes = listOf(Context::class, String::class, SavedStateHandle::class))
    }
}
