package ar.gob.santacruzdellago.vscl.feature.news.domain

import kotlinx.coroutines.flow.Flow

interface NewsRepository {
    fun observeNotices(): Flow<List<Notice>>

    /** Emite null si el aviso no existe (ej.: se despublicó). */
    fun observeNotice(id: String): Flow<Notice?>

    suspend fun refresh(): Result<Unit>
}
