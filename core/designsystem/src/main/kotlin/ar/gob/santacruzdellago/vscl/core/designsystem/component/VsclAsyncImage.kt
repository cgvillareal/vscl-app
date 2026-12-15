package ar.gob.santacruzdellago.vscl.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ar.gob.santacruzdellago.vscl.core.designsystem.R
import coil3.compose.AsyncImage

/** Imagen remota con el placeholder de sierras mientras carga, si falla o si la ficha no tiene foto. */
@Composable
fun VsclAsyncImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val placeholder = painterResource(R.drawable.core_designsystem_placeholder_sierras)
    AsyncImage(
        model = url,
        contentDescription = contentDescription,
        placeholder = placeholder,
        error = placeholder,
        fallback = placeholder,
        contentScale = contentScale,
        modifier = modifier,
    )
}
