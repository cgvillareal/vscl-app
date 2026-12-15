package ar.gob.santacruzdellago.vscl.feature.news.data

import ar.gob.santacruzdellago.vscl.core.database.dao.NoticeDao
import ar.gob.santacruzdellago.vscl.core.database.dao.SyncMetadataDao
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.DatasetDto
import ar.gob.santacruzdellago.vscl.core.network.sync
import ar.gob.santacruzdellago.vscl.feature.news.domain.NewsRepository
import ar.gob.santacruzdellago.vscl.feature.news.domain.Notice
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineFirstNewsRepository(
    private val fetcher: ConditionalJsonFetcher,
    private val noticeDao: NoticeDao,
    private val syncDao: SyncMetadataDao,
    private val clock: Clock,
) : NewsRepository {

    override fun observeNotices(): Flow<List<Notice>> = noticeDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeNotice(id: String): Flow<Notice?> = noticeDao.observeById(id).map { it?.toDomain() }

    override suspend fun refresh(): Result<Unit> = fetcher.sync(
        path = FILE,
        etag = syncDao.get(FILE)?.etag,
        deserializer = DatasetDto.serializer(NoticeDto.serializer()),
    ) { dataset, etag ->
        noticeDao.replaceAll(dataset.items.mapIndexed { index, dto -> dto.toEntity(index) })
        syncDao.upsert(SyncMetadataEntity(FILE, etag, dataset.version, clock.millis()))
    }

    private companion object {
        const val FILE = "notices.json"
    }
}
