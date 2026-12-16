package ar.gob.santacruzdellago.vscl.core.designsystem.a11y

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.core.testing.compose.assertAccessible
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** El chequeo propio de accesibilidad detecta lo que tiene que detectar. */
@RunWith(AndroidJUnit4::class)
class AccessibilityChecksTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `componentes de Material 3 con texto pasan`() {
        compose.setContent {
            VsclTheme {
                Column {
                    Button(onClick = {}) { Text("Enviar") }
                    IconButton(onClick = {}) { Icon(Icons.Filled.Close, contentDescription = "Cerrar") }
                }
            }
        }
        compose.assertAccessible()
    }

    @Test
    fun `detecta un boton sin nombre`() {
        compose.setContent {
            VsclTheme { IconButton(onClick = {}) { Icon(Icons.Filled.Close, contentDescription = null) } }
        }
        val error = assertThrows(AssertionError::class.java) { compose.assertAccessible() }
        assertTrue(error.message, "sin nombre para TalkBack" in error.message.orEmpty())
    }

    @Test
    fun `compose amplia a 48 dp el area tactil de cualquier accion, aunque se vea mas chica`() {
        compose.setContent {
            VsclTheme { Text("x", Modifier.size(20.dp).semantics { onClick { true } }) }
        }
        val touch = compose.onNodeWithText("x").fetchSemanticsNode().touchBoundsInRoot
        assertTrue("$touch", touch.width >= 48f && touch.height >= 48f)
        compose.assertAccessible()
    }
}
