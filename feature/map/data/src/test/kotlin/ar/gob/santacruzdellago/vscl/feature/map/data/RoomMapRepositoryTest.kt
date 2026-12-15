package ar.gob.santacruzdellago.vscl.feature.map.data

import ar.gob.santacruzdellago.vscl.core.database.entity.ListingEntity
import ar.gob.santacruzdellago.vscl.core.testing.dao.FakeListingDao
import ar.gob.santacruzdellago.vscl.feature.map.domain.GeoPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapPoint
import ar.gob.santacruzdellago.vscl.feature.map.domain.PlaceKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomMapRepositoryTest {

    private fun entity(id: String, type: String, lat: Double?, categories: String = "") = ListingEntity(
        id = id, type = type, name = id, license = "1", categories = categories, imageUrl = null, phone = null,
        whatsapp = null, mapsUrl = null, instagram = null, facebook = null, website = null, email = null,
        lat = lat, lng = lat?.let { -64.51 }, warnings = "", position = 0,
    )

    @Test
    fun `solo lugares con coordenadas y tipo conocido`() = runTest {
        val dao = FakeListingDao()
        dao.rows.value = listOf(
            entity("aloj-564", "ACCOMMODATION", -31.36),
            entity("aloj-644", "ACCOMMODATION", null),
            entity("gast-237", "GASTRONOMY", -31.37, "Restaurante|Parrilla"),
            entity("raro", "MUSEUM", -31.38),
        )

        assertEquals(
            listOf(
                MapPoint("aloj-564", "aloj-564", PlaceKind.ACCOMMODATION, GeoPoint(-31.36, -64.51)),
                MapPoint(
                    "gast-237",
                    "gast-237",
                    PlaceKind.GASTRONOMY,
                    GeoPoint(-31.37, -64.51),
                    "Restaurante · Parrilla",
                ),
            ),
            RoomMapRepository(dao).observePoints().first(),
        )
    }
}
