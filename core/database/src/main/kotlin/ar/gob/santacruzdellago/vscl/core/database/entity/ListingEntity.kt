package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Ficha de alojamiento o gastronomía (`accommodations.json` y `gastronomy.json`).
 * `type` es ACCOMMODATION o GASTRONOMY; `categories` y `warnings` van separados por `|`.
 * La usan el feature de turismo y el mapa, por eso vive en core.
 */
@Entity(tableName = "listings", indices = [Index("type")])
data class ListingEntity(
    @PrimaryKey val id: String,
    val type: String,
    val name: String,
    val license: String,
    val categories: String,
    val imageUrl: String?,
    val phone: String?,
    val whatsapp: String?,
    val mapsUrl: String?,
    val instagram: String?,
    val facebook: String?,
    val website: String?,
    val email: String?,
    val lat: Double?,
    val lng: Double?,
    val warnings: String,
    val position: Int,
) {
    companion object {
        const val SEPARATOR = "|"
    }
}
