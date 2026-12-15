package ar.gob.santacruzdellago.vscl.core.testing

import ar.gob.santacruzdellago.vscl.core.common.dispatchers.DispatcherProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** Todos los dispatchers apuntan al mismo [TestDispatcher]: el test controla el tiempo virtual. */
class TestDispatcherProvider(val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()) : DispatcherProvider {
    override val main: CoroutineDispatcher get() = testDispatcher
    override val io: CoroutineDispatcher get() = testDispatcher
    override val default: CoroutineDispatcher get() = testDispatcher
}
