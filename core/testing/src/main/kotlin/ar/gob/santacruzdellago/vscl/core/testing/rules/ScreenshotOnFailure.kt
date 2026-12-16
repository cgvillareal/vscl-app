package ar.gob.santacruzdellago.vscl.core.testing.rules

import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Captura de pantalla cuando un test falla. Va a la carpeta de salida adicional que AGP baja sola a
 * `build/outputs/connected_android_test_additional_output/` (en CI se sube como artefacto).
 */
class ScreenshotOnFailure : TestWatcher() {
    override fun failed(e: Throwable?, description: Description) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val output = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val dir = (output?.let(::File) ?: File(instrumentation.targetContext.filesDir, "test-screenshots")).apply {
            mkdirs()
        }
        File(dir, "${description.methodName}.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)
        }
    }
}

/** PNG ignora la calidad, pero el parámetro es obligatorio. */
private const val PNG_QUALITY = 100
