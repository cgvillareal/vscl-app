package ar.gob.santacruzdellago.vscl.feature.tourism.presentation

import ar.gob.santacruzdellago.vscl.core.common.error.AppError
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.Listing
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.ListingType
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.TourismRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTourismRepository : TourismRepository {
    val listings = MutableStateFlow<List<Listing>>(emptyList())
    var failNextRefresh = false

    override fun observeListings(type: ListingType): Flow<List<Listing>> = listings.map { list ->
        list.filter {
            it.type ==
                type
        }
    }
    override fun observeListing(id: String): Flow<Listing?> = listings.map { list -> list.find { it.id == id } }
    override suspend fun refresh(): Result<Unit> = if (failNextRefresh) {
        failNextRefresh = false
        Result.failure(AppError.Network())
    } else {
        Result.success(Unit)
    }
}
