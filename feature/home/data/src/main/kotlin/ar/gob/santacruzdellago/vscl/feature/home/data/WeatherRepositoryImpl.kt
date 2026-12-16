package ar.gob.santacruzdellago.vscl.feature.home.data

import ar.gob.santacruzdellago.vscl.core.common.geo.VsclLocation
import ar.gob.santacruzdellago.vscl.core.database.dao.WeatherDao
import ar.gob.santacruzdellago.vscl.core.database.entity.WeatherEntity
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import ar.gob.santacruzdellago.vscl.core.network.safeRequest
import ar.gob.santacruzdellago.vscl.feature.home.domain.CurrentWeather
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherCondition
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class OpenMeteoResponse(val current: Current) {
    @Serializable
    data class Current(
        val time: String,
        @SerialName("temperature_2m") val temperature: Double,
        @SerialName("weather_code") val weatherCode: Int,
        @SerialName("is_day") val isDay: Int,
    )
}

/** Open-Meteo, sin clave. Se guarda la última medición para mostrarla sin conexión. */
internal class WeatherRepositoryImpl(
    private val client: HttpClient,
    private val config: NetworkConfig,
    private val dao: WeatherDao,
) : WeatherRepository {

    override fun observeCurrent(): Flow<CurrentWeather?> = dao.observe().map { entity ->
        entity?.let {
            CurrentWeather(
                temperatureC = it.temperatureC,
                condition = WeatherCondition.fromWmoCode(it.weatherCode),
                isDay = it.isDay,
                observedAt = LocalDateTime.parse(it.observedAt),
            )
        }
    }

    override suspend fun refresh(): Result<Unit> = safeRequest {
        val current = client.get(config.weatherBaseUrl + "forecast") {
            parameter("latitude", VsclLocation.LATITUDE)
            parameter("longitude", VsclLocation.LONGITUDE)
            parameter("current", "temperature_2m,weather_code,is_day")
            parameter("timezone", VsclLocation.TIME_ZONE)
        }.body<OpenMeteoResponse>().current
        dao.upsert(
            WeatherEntity(
                temperatureC = current.temperature,
                weatherCode = current.weatherCode,
                isDay = current.isDay == 1,
                observedAt = current.time,
            ),
        )
    }
}
