package ar.gob.santacruzdellago.vscl.feature.news.presentation.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import ar.gob.santacruzdellago.vscl.feature.news.presentation.NewsRoute
import ar.gob.santacruzdellago.vscl.feature.news.presentation.NoticeDetailRoute
import kotlinx.serialization.Serializable

@Serializable
data object NewsDestination

@Serializable
data class NoticeDestination(val id: String)

fun NavGraphBuilder.newsScreens(onOpenNotice: (String) -> Unit, modifier: Modifier = Modifier) {
    composable<NewsDestination> { NewsRoute(onOpenNotice = onOpenNotice, modifier = modifier) }
    composable<NoticeDestination> { entry ->
        NoticeDetailRoute(noticeId = entry.toRoute<NoticeDestination>().id, modifier = modifier)
    }
}
