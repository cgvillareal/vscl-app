package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Feriado nacional de ArgentinaDatos. `date` en ISO-8601 (`2026-11-20`), ordenable como texto. */
@Entity(tableName = "holidays", indices = [Index("year")])
data class HolidayEntity(@PrimaryKey val date: String, val year: Int, val name: String, val type: String)
