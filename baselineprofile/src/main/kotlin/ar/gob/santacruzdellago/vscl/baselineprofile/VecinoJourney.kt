package ar.gob.santacruzdellago.vscl.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until

/** Paquete de la app del vecino (los builds de benchmark no llevan sufijo). */
const val VECINO_PACKAGE = "ar.gob.santacruzdellago.vscl"

private const val WAIT_MS = 10_000L

/** Espera la pantalla de inicio. */
fun MacrobenchmarkScope.waitForHome() {
    device.wait(Until.hasObject(By.text("Accesos rápidos")), WAIT_MS)
}

/**
 * Recorrido del vecino: las pestañas que se abren en el primer uso, con scroll en las listas.
 * Sin datos publicados las listas quedan vacías y el perfil cubre menos (ver docs/fase-8.md).
 */
fun MacrobenchmarkScope.tourTabs() {
    openTab("Turismo")
    device.wait(Until.hasObject(By.textStartsWith("Hab. municipal")), WAIT_MS) // fichas con datos
    scrollMainList()
    openTab("Digesto")
    device.wait(Until.hasObject(By.textStartsWith("ORD ")), WAIT_MS)
    scrollMainList()
    openTab("Reclamos")
    device.wait(Until.hasObject(By.text("Nuevo reclamo")), WAIT_MS)
    openTab("Más")
    device.wait(Until.hasObject(By.text("Servicios y contacto")), WAIT_MS)
    openTab("Inicio")
    waitForHome()
}

/** La pestaña de la barra inferior: el texto más abajo en la pantalla (“Reclamos” también es un acceso). */
private fun MacrobenchmarkScope.openTab(label: String) {
    device.wait(Until.hasObject(By.text(label)), WAIT_MS)
    device.findObjects(By.text(label)).maxByOrNull { it.visibleBounds.top }?.click()
    device.waitForIdle()
}

/** Fling abajo y arriba; la lista se busca de nuevo antes de cada gesto porque se recompone al llegar datos. */
private fun MacrobenchmarkScope.scrollMainList() {
    listOf(Direction.DOWN, Direction.UP).forEach { direction ->
        device.waitForIdle()
        try {
            device.findObject(By.scrollable(true))?.run {
                setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
                fling(direction)
            }
        } catch (_: StaleObjectException) {
            // Se recompuso en medio del gesto: el código ya corrió, alcanza para el perfil.
        }
    }
    device.waitForIdle()
}

private const val GESTURE_MARGIN_DIVISOR = 5
