package ar.gob.santacruzdellago.vscl.feature.services.data

import ar.gob.santacruzdellago.vscl.core.database.dao.ServiceDao
import ar.gob.santacruzdellago.vscl.core.database.dao.SyncMetadataDao
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.DatasetDto
import ar.gob.santacruzdellago.vscl.core.network.sync
import ar.gob.santacruzdellago.vscl.feature.services.domain.MunicipalService
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServicesRepository
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineFirstServicesRepository(
    private val fetcher: ConditionalJsonFetcher,
    private val serviceDao: ServiceDao,
    private val syncDao: SyncMetadataDao,
    private val clock: Clock,
) : ServicesRepository {

    override fun observeServices(): Flow<List<MunicipalService>> =
        serviceDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun refresh(): Result<Unit> = fetcher.sync(
        path = FILE,
        etag = syncDao.get(FILE)?.etag,
        deserializer = DatasetDto.serializer(ServiceDto.serializer()),
    ) { dataset, etag ->
        serviceDao.replaceAll(dataset.items.mapIndexed { index, dto -> dto.toEntity(index) })
        syncDao.upsert(SyncMetadataEntity(FILE, etag, dataset.version, clock.millis()))
    }

    private companion object {
        const val FILE = "services.json"
    }
}
