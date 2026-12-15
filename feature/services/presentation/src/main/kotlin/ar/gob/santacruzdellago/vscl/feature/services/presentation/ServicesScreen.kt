package ar.gob.santacruzdellago.vscl.feature.services.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServiceCategory
import org.koin.compose.viewmodel.koinViewModel

/** Acciones de cada servicio: la pantalla no sabe cómo se llama ni cómo se abre una web. */
data class ServiceActions(
    val onCall: (String) -> Unit = {},
    val onWhatsApp: (String) -> Unit = {},
    val onOpenWeb: (String) -> Unit = {},
    val onOpenMap: (String) -> Unit = {},
)

@Composable
fun ServicesRoute(
    focusId: String?,
    modifier: Modifier = Modifier,
    onOpenMyData: (() -> Unit)? = null,
    viewModel: ServicesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val external = rememberExternalActions()
    ServicesScreen(
        state = state,
        focusId = focusId,
        actions = ServiceActions(external::call, external::whatsapp, external::openWeb, external::openMap),
        onRetry = viewModel::refresh,
        modifier = modifier,
        onOpenMyData = onOpenMyData,
    )
}

@Composable
fun ServicesScreen(
    state: ServicesUiState,
    focusId: String?,
    actions: ServiceActions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMyData: (() -> Unit)? = null,
) {
    if (state.isLoading) {
        LoadingState(modifier)
        return
    }
    val listState = rememberLazyListState()
    // Inicio abre esta pantalla con un servicio elegido (ej.: Guardia Urbana): se lleva a la vista.
    LaunchedEffect(focusId, state.sections) {
        val index = state.sections.flatMap { listOf(null) + it.items.map { item -> item.id } }.indexOf(focusId)
        if (index >= 0) listState.scrollToItem(index)
    }
    Column(modifier.fillMaxSize()) {
        state.error?.let { StaleDataNotice(message = it.asString(), onRetry = onRetry) }
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(Dimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
        ) {
            state.sections.forEach { section ->
                item(key = section.category.name) {
                    Text(
                        text = stringResource(section.category.titleRes()),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .padding(top = Dimens.SpaceM)
                            .semantics { heading() },
                    )
                }
                items(section.items, key = { it.id }) { service ->
                    ServiceCard(service, actions, highlighted = service.id == focusId)
                }
            }
            // La pantalla “Tus datos” es de reclamos: la conecta la app (ningún feature conoce a otro).
            onOpenMyData?.let { open -> item(key = "privacidad") { PrivacyEntry(open) } }
        }
    }
}

@Composable
private fun ServiceCard(service: ServiceUi, actions: ServiceActions, highlighted: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (highlighted) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
            Text(service.name, style = MaterialTheme.typography.titleSmall)
            service.address?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (service.pending) {
                Text(
                    text = stringResource(R.string.feature_services_pending),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                service.phone?.let {
                    ActionButton(stringResource(R.string.feature_services_call, it)) { actions.onCall(it) }
                }
                service.whatsapp?.let {
                    ActionButton(stringResource(R.string.feature_services_whatsapp)) { actions.onWhatsApp(it) }
                }
                service.url?.let {
                    ActionButton(stringResource(R.string.feature_services_open)) { actions.onOpenWeb(it) }
                }
                service.mapsUrl?.let {
                    ActionButton(stringResource(R.string.feature_services_directions)) { actions.onOpenMap(it) }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text(label) }
}

private fun ServiceCategory.titleRes(): Int = when (this) {
    ServiceCategory.EMERGENCY -> R.string.feature_services_section_emergency
    ServiceCategory.PAYMENTS -> R.string.feature_services_section_payments
    ServiceCategory.MUNICIPAL -> R.string.feature_services_section_municipal
}

@Composable
private fun PrivacyEntry(onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        Text(
            text = stringResource(R.string.feature_services_privacy_section),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = Dimens.SpaceM).semantics { heading() },
        )
        OutlinedButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.feature_services_privacy_my_data))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ServicesScreenPreview() {
    VsclTheme {
        ServicesScreen(
            state = ServicesUiState(
                isLoading = false,
                sections = listOf(
                    ServiceSectionUi(
                        ServiceCategory.EMERGENCY,
                        listOf(ServiceUi("911", "Emergencias", "911", null, null, null, null, pending = false)),
                    ),
                    ServiceSectionUi(
                        ServiceCategory.MUNICIPAL,
                        listOf(
                            ServiceUi(
                                "municipalidad",
                                "Municipalidad",
                                "+543541684159",
                                "+5493541684159",
                                null,
                                "https://maps.app.goo.gl/RrRVw5GUFs6EFEcu7",
                                "Cruce Ruta Nacional N°38 y Ruta Provincial N°28",
                                pending = false,
                            ),
                            ServiceUi("guardia-urbana", "Guardia Urbana", null, null, null, null, null, pending = true),
                        ),
                    ),
                ),
            ),
            focusId = "guardia-urbana",
            actions = ServiceActions(),
            onRetry = {},
        )
    }
}
