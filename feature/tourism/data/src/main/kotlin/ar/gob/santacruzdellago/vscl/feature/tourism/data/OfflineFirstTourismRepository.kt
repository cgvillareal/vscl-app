package ar.gob.santacruzdellago.vscl.feature.tourism.data

import ar.gob.santacruzdellago.vscl.core.database.dao.ListingDao
import ar.gob.santacruzdellago.vscl.core.database.dao.SyncMetadataDao
import ar.gob.santacruzdellago.vscl.core.database.entity.SyncMetadataEntity
import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.DatasetDto
import ar.gob.santacruzdellago.vscl.core.network.sync
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Listing
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.TourismRepository
import java.time.Clock
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineFirstTourismRepository(
    private val fetcher: ConditionalJsonFetcher,
    private val listingDao: ListingDao,
    private val syncDao: SyncMetadataDao,
    private val clock: Clock,
) : TourismRepository {

    override fun observeListings(type: ListingType): Flow<List<Listing>> =
        listingDao.observeByType(type.name).map { list -> list.map { it.toDomain() } }

    override fun observeListing(id: String): Flow<Listing?> = listingDao.observeById(id).map { it?.toDomain() }

    override suspend fun refresh(): Result<Unit> = coroutineScope {
        val results = FILES.map { (type, file) -> async { sync(type, file) } }.map { it.await() }
        results.firstOrNull { it.isFailure } ?: Result.success(Unit)
    }

    private suspend fun sync(type: ListingType, file: String): Result<Unit> = fetcher.sync(
        path = file,
        etag = syncDao.get(file)?.etag,
        deserializer = DatasetDto.serializer(ListingDto.serializer()),
    ) { dataset, etag ->
        listingDao.replaceType(type.name, dataset.items.mapIndexed { index, dto -> dto.toEntity(type, index) })
        syncDao.upsert(SyncMetadataEntity(file, etag, dataset.version, clock.millis()))
    }

    private companion object {
        val FILES = mapOf(
            ListingType.ACCOMMODATION to "accommodations.json",
            ListingType.GASTRONOMY to "gastronomy.json",
        ).toList()
    }
}
