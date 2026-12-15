package ar.gob.santacruzdellago.vscl.core.common.text

import android.content.res.Resources
import ar.gob.santacruzdellago.vscl.core.common.R
import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class UiTextTest {

    @Test
    fun `cada AppError tiene su mensaje`() {
        assertEquals(UiText.Resource(R.string.core_common_error_network), AppError.Network().toUiText())
        assertEquals(UiText.Resource(R.string.core_common_error_not_found), AppError.NotFound().toUiText())
        assertEquals(UiText.Resource(R.string.core_common_error_unknown), AppError.Unknown().toUiText())
    }

    @Test
    fun `una excepcion cualquiera se muestra como error desconocido`() {
        assertEquals(UiText.Resource(R.string.core_common_error_unknown), IOException("x").toUiText())
    }

    @Test
    fun `resource compara por id y argumentos`() {
        assertEquals(UiText.Resource(1, "a", 2), UiText.Resource(1, "a", 2))
        assertEquals(UiText.Resource(1, "a", 2).hashCode(), UiText.Resource(1, "a", 2).hashCode())
        assertNotEquals(UiText.Resource(1, "a"), UiText.Resource(1, "b"))
        assertNotEquals(UiText.Resource(1), UiText.Resource(2))
    }

    @Test
    fun `asString resuelve texto dinamico y recursos`() {
        val resources = mockk<Resources> {
            every { getString(7, "R-2026-000123") } returns "Reclamo R-2026-000123"
        }
        assertEquals("hola", UiText.Dynamic("hola").asString(resources))
        assertEquals("Reclamo R-2026-000123", UiText.Resource(7, "R-2026-000123").asString(resources))
    }
}
