package ar.gob.santacruzdellago.vscl.feature.news.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.text.asString
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import ar.gob.santacruzdellago.vscl.feature.news.domain.Attachment
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NewsRoute(
    onOpenNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NewsScreen(state, onOpenNotice, viewModel::refresh, modifier)
}

@Composable
fun NewsScreen(state: NewsUiState, onOpenNotice: (String) -> Unit, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    when {
        state.isLoading -> LoadingState(modifier)

        state.notices.isEmpty() -> EmptyState(stringResource(R.string.feature_news_empty), modifier)

        else -> Column(modifier.fillMaxSize()) {
            state.error?.let { StaleDataNotice(it.asString(), onRetry) }
            LazyColumn(
                contentPadding = PaddingValues(Dimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            ) {
                items(state.notices, key = { it.id }) { NoticeCard(it, onOpenNotice) }
            }
        }
    }
}

/** Bloque “Avisos municipales” de Inicio. La app lo inserta en Inicio: un feature no depende de otro. */
@Composable
fun LatestNoticesSection(
    onOpenNotice: (String) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewsViewModel = koinViewModel(key = "latest-notices") { parametersOf(LATEST_LIMIT) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LatestNoticesContent(state, onOpenNotice, onSeeAll, modifier)
}

@Composable
fun LatestNoticesContent(
    state: NewsUiState,
    onOpenNotice: (String) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.feature_news_latest_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = onSeeAll) { Text(stringResource(R.string.feature_news_see_all)) }
        }
        if (!state.isLoading && state.notices.isEmpty()) {
            Text(stringResource(R.string.feature_news_empty), style = MaterialTheme.typography.bodyMedium)
        }
        state.notices.forEach { NoticeCard(it, onOpenNotice) }
    }
}

@Composable
private fun NoticeCard(notice: NoticeUi, onOpen: (String) -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clickable(role = Role.Button) { onOpen(notice.id) },
    ) {
        Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            Text(notice.title, style = MaterialTheme.typography.titleSmall)
            Text(notice.preview, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
            val meta =
                listOfNotNull(notice.monthLabel, stringResource(R.string.feature_news_pdf).takeIf { notice.hasPdf })
            if (meta.isNotEmpty()) {
                Text(
                    meta.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun NoticeDetailRoute(noticeId: String, modifier: Modifier = Modifier) {
    val viewModel: NoticeDetailViewModel = koinViewModel(key = noticeId) { parametersOf(noticeId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val external = rememberExternalActions()
    NoticeDetailScreen(state, onOpenAttachment = { external.openWeb(it.url) }, modifier = modifier)
}

@Composable
fun NoticeDetailScreen(
    state: NoticeDetailUiState,
    onOpenAttachment: (Attachment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notice = state.notice
    when {
        state.isLoading -> LoadingState(modifier)

        notice == null -> EmptyState(stringResource(R.string.feature_news_not_found), modifier)

        else -> Column(
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.SpaceM),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
        ) {
            Text(
                notice.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics {
                    heading()
                },
            )
            notice.monthLabel?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
            notice.body.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            notice.attachments.forEach { attachment ->
                OutlinedButton(onClick = { onOpenAttachment(attachment) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.feature_news_open_pdf, attachment.name))
                }
            }
        }
    }
}

private const val LATEST_LIMIT = 2

@Preview(showBackground = true)
@Composable
private fun LatestNoticesPreview() {
    VsclTheme {
        LatestNoticesContent(
            state = NewsUiState(
                isLoading = false,
                notices = listOf(
                    NoticeUi(
                        "1",
                        "Llamado a oferta pública",
                        "La Municipalidad informa la venta de bienes…",
                        "junio 2026",
                        true,
                    ),
                    NoticeUi(
                        "2",
                        "Proyecto vial-pluvial barrio Villa Lago Azul",
                        "Se informa a los vecinos…",
                        null,
                        true,
                    ),
                ),
            ),
            onOpenNotice = {},
            onSeeAll = {},
            modifier = Modifier.padding(Dimens.SpaceM),
        )
    }
}
