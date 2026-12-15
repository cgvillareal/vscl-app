package ar.gob.santacruzdellago.vscl.gestion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.gestion.ui.GestionApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            VsclTheme(brand = VsclBrand.Gestion) { GestionApp() }
        }
    }
}
