package ar.gob.santacruzdellago.vscl.scraper.publish

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DropGuardTest {

    @Test
    fun `publica si la caida es menor al 30 por ciento`() {
        assertTrue(DropGuard.check(mapOf("a.json" to 26), mapOf("a.json" to 19)).isEmpty())
    }

    @Test
    fun `frena si cae mas del 30 por ciento`() {
        assertEquals(1, DropGuard.check(mapOf("a.json" to 26), mapOf("a.json" to 18)).size)
    }

    @Test
    fun `frena si un archivo queda vacio aunque no haya publicacion previa`() {
        assertEquals(1, DropGuard.check(emptyMap(), mapOf("a.json" to 0)).size)
    }

    @Test
    fun `la primera publicacion pasa`() {
        assertTrue(DropGuard.check(emptyMap(), mapOf("a.json" to 26)).isEmpty())
    }
}
