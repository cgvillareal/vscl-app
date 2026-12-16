package ar.gob.santacruzdellago.vscl.feature.news.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Los avisos en el orden publicado; con [limit] solo los primeros (Inicio muestra dos). */
class GetLatestNoticesUseCase(private val repository: NewsRepository) {
    operator fun invoke(limit: Int? = null): Flow<List<Notice>> = repository.observeNotices()
        .map { notices -> if (limit == null) notices else notices.take(limit) }
}
