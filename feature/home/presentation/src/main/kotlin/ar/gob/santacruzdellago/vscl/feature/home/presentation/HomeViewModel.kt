package ar.gob.santacruzdellago.vscl.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.gob.santacruzdellago.vscl.core.common.text.UiText
import ar.gob.santacruzdellago.vscl.core.common.text.toUiText
import ar.gob.santacruzdellago.vscl.feature.home.domain.DayPeriod
import ar.gob.santacruzdellago.vscl.feature.home.domain.GetNextHolidayUseCase
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val getNextHoliday: GetNextHolidayUseCase,
    private val weatherRepository: WeatherRepository,
    private val clock: Clock,
) : ViewModel() {

    private val error = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        weatherRepository.observeCurrent(),
        getNextHoliday(),
        error,
    ) { weather, holiday, err ->
        HomeUiState(
            dayPeriod = DayPeriod.of(LocalTime.now(clock)),
            weather = weather?.toUi(),
            nextHoliday = holiday?.toUi(LocalDate.now(clock)),
            error = err,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        HomeUiState(dayPeriod = DayPeriod.of(LocalTime.now(clock))),
    )

    init {
        refresh()
    }

    /** Clima y feriados en paralelo; el aviso aparece solo si falla el clima (los feriados se cachean por año). */
    fun refresh() {
        viewModelScope.launch {
            val holidays = async { getNextHoliday.refresh() }
            val weather = weatherRepository.refresh()
            holidays.await()
            error.value = weather.exceptionOrNull()?.toUiText()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
