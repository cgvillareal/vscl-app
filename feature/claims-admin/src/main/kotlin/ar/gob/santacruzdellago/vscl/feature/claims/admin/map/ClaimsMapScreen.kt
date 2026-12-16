package ar.gob.santacruzdellago.vscl.feature.claims.admin.map

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.claims.domain.MunicipalArea
import ar.gob.santacruzdellago.vscl.core.designsystem.component.SeverityBadge
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.component.mapAccent
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.feature.claims.admin.R
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxItem
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxUiState
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.UrgencyText
import ar.gob.santacruzdellago.vscl.feature.claims.admin.toLevel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.word
import java.io.File
import org.koin.compose.viewmodel.koinViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/** Mapa de reclamos abiertos (con los filtros de la bandeja) para planificar recorridas. */
@Composable
fun ClaimsMapRoute(
    onOpenClaim: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InboxViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ClaimsMapScreen(state, onOpenClaim, viewModel::refresh, modifier)
}

@Composable
fun ClaimsMapScreen(
    state: InboxUiState,
    onOpenClaim: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val open = state.items.filter { it.claim.isOpen }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = open.find { it.claim.id == selectedId }
    val description = pluralStringResource(R.plurals.feature_claims_admin_map_description, open.size, open.size)
    Box(modifier.fillMaxSize()) {
        ClaimsOsmMap(
            open,
            onSelect = { selectedId = it },
            Modifier.fillMaxSize().semantics {
                contentDescription =
                    description
            },
        )
        Column(Modifier.align(Alignment.TopCenter)) {
            state.error?.let { StaleDataNotice(it.asString(), onRetry) }
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(Dimens.SpaceS)) {
            selected?.let { SelectedClaim(it, onOpenClaim) }
            Text(
                stringResource(R.string.feature_claims_admin_map_attribution),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

@Composable
private fun SelectedClaim(item: InboxItem, onOpen: (String) -> Unit) {
    val claim = item.claim
    Card(onClick = { onOpen(claim.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(claim.code, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                SeverityBadge(claim.severity.toLevel())
            }
            Text(listOfNotNull(claim.typeName, claim.address).joinToString(" · "))
            UrgencyText(item.urgency)
        }
    }
}

@Composable
private fun ClaimsOsmMap(items: List<InboxItem>, onSelect: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { createMapView(context) }
    val colors = items.associate { it.claim.id to it.claim.severity.toLevel().mapAccent.toArgb() }
    // El color acompaña: el texto del marcador dice la severidad (TalkBack y daltonismo).
    val titles = items.associate { (claim) ->
        claim.id to
            stringResource(R.string.feature_claims_admin_map_marker, claim.code, claim.typeName, claim.severity.word())
    }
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
            items.forEach { item ->
                val claim = item.claim
                view.overlays += Marker(view).apply {
                    id = claim.id
                    title = titles[claim.id]
                    position = OsmGeoPoint(claim.location.latitude, claim.location.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    ContextCompat.getDrawable(view.context, R.drawable.feature_claims_admin_pin)?.mutate()?.let { pin ->
                        DrawableCompat.setTint(pin, colors.getValue(claim.id))
                        icon = pin
                    }
                    setOnMarkerClickListener { _, _ ->
                        onSelect(claim.id)
                        true
                    }
                }
            }
            view.invalidate()
        },
    )
}

private fun createMapView(context: Context): MapView {
    Configuration.getInstance().apply {
        userAgentValue = context.packageName
        osmdroidBasePath = File(context.cacheDir, "osmdroid")
        osmdroidTileCache = File(osmdroidBasePath, "tiles")
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        controller.setZoom(DEFAULT_ZOOM)
        controller.setCenter(OsmGeoPoint(MunicipalArea.CENTER.latitude, MunicipalArea.CENTER.longitude))
    }
}

private const val DEFAULT_ZOOM = 14.0
