package ar.gob.santacruzdellago.vscl.core.testing

import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertSame
import org.junit.Test

class TestDispatcherProviderTest {

    @Test
    fun `main io y default usan el dispatcher de test`() {
        val dispatcher = StandardTestDispatcher()
        val provider = TestDispatcherProvider(dispatcher)
        listOf(provider.main, provider.io, provider.default).forEach { assertSame(dispatcher, it) }
    }
}
