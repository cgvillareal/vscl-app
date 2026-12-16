package ar.gob.santacruzdellago.vscl.core.network

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SafeRequestTest {

    @Test
    fun `devuelve el valor si no hay error`() = runTest {
        assertEquals(Result.success(42), safeRequest { 42 })
    }

    @Test
    fun `un AppError pasa sin cambios`() = runTest {
        val error = AppError.NotFound()
        assertSame(error, safeRequest { throw error }.exceptionOrNull())
    }

    @Test(expected = CancellationException::class)
    fun `la cancelacion se relanza`() = runTest {
        safeRequest { throw CancellationException("cancelado") }
    }
}
