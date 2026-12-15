package ar.gob.santacruzdellago.vscl.feature.news.presentation

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.feature.news.domain.NewsRepository
import ar.gob.santacruzdellago.vscl.feature.news.domain.Notice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeNewsRepository : NewsRepository {
    val notices = MutableStateFlow<List<Notice>>(emptyList())
    var failNextRefresh = false

    override fun observeNotices(): Flow<List<Notice>> = notices
    override fun observeNotice(id: String): Flow<Notice?> = notices.map { list -> list.find { it.id == id } }
    override suspend fun refresh(): Result<Unit> = if (failNextRefresh) {
        failNextRefresh = false
        Result.failure(AppError.Network())
    } else {
        Result.success(Unit)
    }
}
