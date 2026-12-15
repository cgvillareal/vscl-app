package ar.gob.santacruzdellago.vscl.core.common.error

import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppErrorTest {

    @Test
    fun `un AppError se mantiene igual`() {
        val error = AppError.NotFound("ORD 999-2026")
        assertSame(error, error.asAppError())
    }

    @Test
    fun `otra excepcion se envuelve como Unknown conservando la causa`() {
        val cause = IllegalStateException("json roto")
        val error = cause.asAppError()
        assertTrue(error is AppError.Unknown)
        assertSame(cause, error.cause)
    }
}
