package ar.gob.santacruzdellago.vscl.feature.claims.form

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ar.gob.santacruzdellago.vscl.core.claims.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.core.claims.domain.MunicipalArea
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.MapColors
import ar.gob.santacruzdellago.vscl.feature.claims.R
import java.io.File
import kotlin.math.abs
import org.osmdroid.config.Configuration
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay

private const val PICKER_ZOOM = 17.0
private const val SETTLE_MS = 400L
private val PIN_SIZE = 48.dp

/**
 * Mapa OSM con un pin fijo en el centro: el vecino mueve el mapa hasta que el pin quede sobre el
 * problema, o toca un punto y el mapa lo lleva bajo el pin. Pellizcar o tocar dos veces cambia el zoom.
 * Más fácil de usar con un dedo que arrastrar un marcador, y accesible con TalkBack
 * (el botón “Usar mi ubicación” resuelve lo mismo sin el mapa).
 */
@Composable
internal fun LocationPicker(point: GeoPoint?, onMoved: (Double, Double) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val filter = remember { PinMoveFilter(onMoved) }
    val mapView = remember { createPickerMapView(context, filter) }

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

    // osmdroid dibuja las teselas que van entrando fuera de su recuadro: sin recortar, al moverlo tapaba
    // los textos de arriba y de abajo del formulario.
    Box(modifier.clipToBounds()) {
        AndroidView(
            factory = { mapView },
            update = { view -> point?.let { filter.moveTo(view, it) } },
        )
        Icon(
            imageVector = Icons.Filled.Place,
            contentDescription = null,
            tint = MapColors.pin, // el mapa es claro en los dos temas
            // La punta del ícono marca el centro del mapa.
            modifier = Modifier.align(Alignment.Center).padding(bottom = PIN_SIZE).size(PIN_SIZE),
        )
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Text(
                text = stringResource(R.string.feature_claims_map_attribution),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = Dimens.SpaceXs),
            )
        }
    }
}

internal fun createPickerMapView(context: Context, filter: PinMoveFilter): MapView {
    Configuration.getInstance().apply {
        userAgentValue = context.packageName
        osmdroidBasePath = File(context.cacheDir, "osmdroid")
        osmdroidTileCache = File(osmdroidBasePath, "tiles")
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        controller.setZoom(PICKER_ZOOM)
        controller.setCenter(OsmGeoPoint(MunicipalArea.CENTER.latitude, MunicipalArea.CENTER.longitude))
        addMapListener(DelayedMapListener(filter, SETTLE_MS))
        overlays += MapEventsOverlay(TapToCenter(this))
        setOnTouchListener(KeepGesturesInMap)
    }
}

/**
 * El mapa está dentro del formulario, que tiene scroll: sin esto el formulario se queda con los arrastres
 * y los pellizcos. Mientras el dedo está sobre el mapa, le pide al contenedor que no intercepte.
 */
internal object KeepGesturesInMap : View.OnTouchListener {
    @SuppressLint("ClickableViewAccessibility") // no consume el toque: el mapa lo sigue manejando
    override fun onTouch(view: View, event: MotionEvent): Boolean {
        val inGesture = event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL
        view.parent?.requestDisallowInterceptTouchEvent(inGesture)
        return false
    }
}

/** Tocar un punto lleva el mapa hasta dejarlo bajo el pin; [PinMoveFilter] lo informa al terminar. */
internal class TapToCenter(private val map: MapView) : MapEventsReceiver {
    override fun singleTapConfirmedHelper(point: OsmGeoPoint): Boolean {
        map.controller.animateTo(point)
        return true
    }

    override fun longPressHelper(point: OsmGeoPoint): Boolean = false
}

/**
 * Informa el centro del mapa cuando el vecino termina de moverlo, e ignora los movimientos que hace
 * la app al centrar en el GPS (si no, cada lectura del GPS se tomaría como “ajustada a mano”).
 */
internal class PinMoveFilter(private val onMoved: (Double, Double) -> Unit) : MapListener {
    private var programmatic: GeoPoint? = null

    fun moveTo(view: MapView, point: GeoPoint) {
        val center = view.mapCenter
        if (prepareMove(point, center.latitude, center.longitude)) {
            view.controller.setCenter(OsmGeoPoint(point.latitude, point.longitude))
        }
    }

    override fun onScroll(event: ScrollEvent): Boolean {
        val center = event.source.mapCenter
        return report(center.latitude, center.longitude)
    }

    override fun onZoom(event: ZoomEvent): Boolean = false

    /** true si hay que mover el mapa a [point] (no está ya ahí). */
    internal fun prepareMove(point: GeoPoint, latitude: Double, longitude: Double): Boolean {
        if (isSame(point, latitude, longitude)) return false
        programmatic = point
        return true
    }

    /** true si el centro nuevo lo eligió el vecino (no es el que puso la app). */
    internal fun report(latitude: Double, longitude: Double): Boolean {
        val expected = programmatic
        if (expected != null && isSame(expected, latitude, longitude)) return false
        programmatic = null
        onMoved(latitude, longitude)
        return true
    }

    private fun isSame(point: GeoPoint, latitude: Double, longitude: Double) =
        abs(point.latitude - latitude) < EPSILON && abs(point.longitude - longitude) < EPSILON

    private companion object {
        /**
         * ~3 m. Al redimensionarse el mapa (aparece un texto, se va el teclado) osmdroid recalcula el centro con
         * redondeo de píxel (~1 m a zoom 17): con una tolerancia menor, el centro que puso la app volvía como
         * “ajustada a mano” y se perdía la precisión del GPS.
         */
        const val EPSILON = 3e-5
    }
}
