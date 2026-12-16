package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Último clima de Open-Meteo (una sola fila). */
@Entity(tableName = "weather")
data class WeatherEntity(
    @PrimaryKey val id: Int = SINGLE_ROW,
    val temperatureC: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    /** Hora local de la medición, ISO-8601 (`2026-12-14T22:00`). */
    val observedAt: String,
) {
    companion object {
        const val SINGLE_ROW = 1
    }
}
