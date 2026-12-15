package ar.gob.santacruzdellago.vscl.feature.home.domain

import java.time.LocalDate

enum class HolidayType { INAMOVIBLE, TRASLADABLE, PUENTE, OTRO }

data class Holiday(val date: LocalDate, val name: String, val type: HolidayType)
