package ar.gob.santacruzdellago.vscl.feature.tourism.domain

import kotlinx.coroutines.flow.Flow

interface TourismRepository {
    fun observeListings(type: ListingType): Flow<List<Listing>>

    /** Emite null si la ficha ya no está publicada. */
    fun observeListing(id: String): Flow<Listing?>

    /** Descarga alojamientos y gastronomía; falla si falla alguno de los dos. */
    suspend fun refresh(): Result<Unit>
}
