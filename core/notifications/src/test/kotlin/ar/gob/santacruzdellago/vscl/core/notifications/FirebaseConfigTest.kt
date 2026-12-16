package ar.gob.santacruzdellago.vscl.core.notifications

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FirebaseConfigTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val config = FirebaseConfig("demo-vscl", "123456789", "AIzaDemo", "1:123456789:android:abc")

    @Test
    fun `sin datos no inicializa y la app sigue sin avisos`() {
        assertFalse(FirebaseConfig("", "", "", "").isConfigured)
        assertFalse(FirebaseSetup.initialize(context, config.copy(appId = " ")))
        assertTrue(FirebaseApp.getApps(context).isEmpty())
    }

    @Test
    fun `con datos inicializa una sola vez`() {
        assertTrue(FirebaseSetup.initialize(context, config))
        assertTrue(FirebaseSetup.initialize(context, config))
        assertEquals(1, FirebaseApp.getApps(context).size)
        assertEquals("demo-vscl", FirebaseApp.getInstance().options.projectId)
    }
}
