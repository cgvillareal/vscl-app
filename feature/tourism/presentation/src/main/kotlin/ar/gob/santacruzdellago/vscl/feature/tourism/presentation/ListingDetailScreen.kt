package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.gob.santacruzdellago.vscl.core.designsystem.component.EmptyState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.LoadingState
import ar.gob.santacruzdellago.vscl.core.designsystem.component.StaleDataNotice
import ar.gob.santacruzdellago.vscl.core.designsystem.component.VsclAsyncImage
import ar.gob.santacruzdellago.vscl.core.designsystem.external.rememberExternalActions
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.Dimens
import ar.gob.santacruzdellago.vscl.core.designsystem.theme.VsclTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ListingDetailRoute(listingId: String, onShowOnMap: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: ListingDetailViewModel = koinViewModel(key = listingId) { parametersOf(listingId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val external = rememberExternalActions()
    ListingDetailScreen(state, ContactActions.from(external), onShowOnMap, modifier)
}

@Composable
fun ListingDetailScreen(
    state: ListingDetailUiState,
    actions: ContactActions,
    onShowOnMap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listing = state.listing
    when {
        state.isLoading -> LoadingState(modifier)

        listing == null -> EmptyState(stringResource(R.string.feature_tourism_not_found), modifier)

        else -> Column(
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            VsclAsyncImage(
                url = listing.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(IMAGE_RATIO),
            )
            Column(Modifier.padding(Dimens.SpaceM), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)) {
                Text(
                    listing.name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics {
                        heading()
                    },
                )
                Text(
                    stringResource(R.string.feature_tourism_license, listing.license),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (listing.categories.isNotEmpty()) {
                    Text(
                        listing.categories,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                ContactButtons(listing.whatsapp, listing.phone, listing.directions, actions)
                if (listing.onMap) {
                    OutlinedButton(onClick = { onShowOnMap(listing.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.feature_tourism_show_on_map))
                    }
                }
                listing.links.forEach { link ->
                    OutlinedButton(onClick = { actions.onOpenLink(link.url) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(link.kind.labelRes()))
                    }
                }
                listing.email?.let { email ->
                    OutlinedButton(onClick = { actions.onEmail(email) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.feature_tourism_email, email))
                    }
                }
                if (listing.sharedSocialLink) {
                    StaleDataNotice(stringResource(R.string.feature_tourism_shared_social), onRetry = null)
                }
            }
        }
    }
}

private const val IMAGE_RATIO = 16f / 9f

private fun ExternalLink.Kind.labelRes(): Int = when (this) {
    ExternalLink.Kind.INSTAGRAM -> R.string.feature_tourism_instagram
    ExternalLink.Kind.FACEBOOK -> R.string.feature_tourism_facebook
    ExternalLink.Kind.WEBSITE -> R.string.feature_tourism_website
}

@Preview(showBackground = true)
@Composable
private fun ListingDetailPreview() {
    VsclTheme {
        ListingDetailScreen(
            state = ListingDetailUiState(
                isLoading = false,
                listing = ListingDetailUi(
                    id = "aloj-989",
                    name = "Cabañas Lo del Chavo",
                    license = "989",
                    categories = "",
                    imageUrl = null,
                    whatsapp = "+5493541000000",
                    phone = null,
                    email = null,
                    directions = Directions.Link("https://maps.app.goo.gl/x"),
                    links = listOf(ExternalLink(ExternalLink.Kind.FACEBOOK, "https://facebook.com/x")),
                    onMap = true,
                    sharedSocialLink = true,
                ),
            ),
            actions = ContactActions(),
            onShowOnMap = {},
        )
    }
}
