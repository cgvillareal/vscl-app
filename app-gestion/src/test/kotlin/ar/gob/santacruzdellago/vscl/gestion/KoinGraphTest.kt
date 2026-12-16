package ar.gob.santacruzdellago.vscl.gestion

import android.content.Context
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.verify.verify

/** Todas las dependencias de los módulos Koin de VSCL Gestión se resuelven. */
class KoinGraphTest {
    @Test
    fun `el grafo de Koin de Gestión está completo`() {
        // String: id del reclamo que recibe el detalle con parametersOf.
        // Boolean: LoginViewModel recibe si Supabase está configurado, calculado en la definición.
        module { includes(gestionModules) }
            .verify(extraTypes = listOf(Context::class, String::class, Boolean::class))
    }
}
