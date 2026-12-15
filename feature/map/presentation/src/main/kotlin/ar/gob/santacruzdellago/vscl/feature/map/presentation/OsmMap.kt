package ar.gob.santacruzdellago.vscl.feature.map.presentation

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ar.gob.santacruzdellago.vscl.core.common.geo.VsclLocation
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import java.io.File
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

private const val DEFAULT_ZOOM = 14.0
private const val FOCUS_ZOOM = 16.0

/**
 * Mapa base de OpenStreetMap con osmdroid (sin clave). Respeta la política de uso de los tiles:
 * User-Agent propio y caché en disco de la app. La atribución la dibuja [MapScreen].
 */
@Composable
internal fun OsmMap(
    points: List<MapPoint>,
    selected: MapPoint?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val colors = mapOf(
        PlaceKind.ACCOMMODATION to MaterialTheme.colorScheme.primary,
        PlaceKind.GASTRONOMY to MaterialTheme.colorScheme.secondary,
    )
    val mapView = remember { createMapView(context) }

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlays.removeAll { it is Marker }
            points.forEach { point -> view.overlays += marker(view, point, colors.getValue(point.kind), onSelect) }
            selected?.let {
                view.controller.setZoom(FOCUS_ZOOM)
                view.controller.animateTo(OsmGeoPoint(it.location.latitude, it.location.longitude))
            }
            view.invalidate()
        },
    )
}

internal fun createMapView(context: Context): MapView {
    Configuration.getInstance().apply {
        userAgentValue = context.packageName
        osmdroidBasePath = File(context.cacheDir, "osmdroid")
        osmdroidTileCache = File(osmdroidBasePath, "tiles")
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        controller.setZoom(DEFAULT_ZOOM)
        controller.setCenter(OsmGeoPoint(VsclLocation.LATITUDE, VsclLocation.LONGITUDE))
    }
}

internal fun marker(view: MapView, point: MapPoint, color: Color, onSelect: (String) -> Unit) = Marker(view).apply {
    id = point.id
    title = point.name
    position = OsmGeoPoint(point.location.latitude, point.location.longitude)
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    ContextCompat.getDrawable(view.context, R.drawable.feature_map_pin)?.mutate()?.let { pin ->
        DrawableCompat.setTint(pin, color.toArgb())
        icon = pin
    }
    setOnMarkerClickListener(SelectOnClick(point.id, onSelect))
}

/** Tocar un marcador selecciona el lugar (tarjeta de Compose) en lugar del globo propio de osmdroid. */
internal class SelectOnClick(private val id: String, private val onSelect: (String) -> Unit) :
    Marker.OnMarkerClickListener {
    override fun onMarkerClick(marker: Marker, mapView: MapView): Boolean {
        onSelect(id)
        return true
    }
}
