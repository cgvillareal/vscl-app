package ar.gob.santacruzdellago.vscl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ar.gob.santacruzdellago.vscl.core.claims.data.push.PushTokenScheduler
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclBrand
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.ui.VsclApp
import org.koin.android.ext.android.get

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Al abrir la app: por si cambió el token o se perdió un registro anterior. Sin sesión no hace nada.
        if (savedInstanceState == null) get<PushTokenScheduler>().schedule()
        setContent {
            VsclTheme(brand = VsclBrand.Vecino) {
                VsclApp()
            }
        }
    }
}
