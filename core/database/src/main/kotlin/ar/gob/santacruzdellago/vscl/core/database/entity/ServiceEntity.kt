package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Servicio o contacto municipal de `services.json`. `position` conserva el orden curado. */
@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val phone: String?,
    val whatsapp: String?,
    val url: String?,
    val address: String?,
    val mapsUrl: String?,
    val pending: Boolean,
    val position: Int,
)
