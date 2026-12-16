package ar.gob.santacruzdellago.vscl.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Genera `app/src/release/generated/baselineProfiles/baseline-prof.txt`: el código del arranque y de
 * las pestañas se compila al instalar, en lugar de interpretarse en los primeros usos.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = VECINO_PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        waitForHome()
        tourTabs()
    }
}
