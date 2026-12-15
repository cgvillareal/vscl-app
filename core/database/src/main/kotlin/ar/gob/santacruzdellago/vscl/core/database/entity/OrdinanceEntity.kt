package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

/** Ordenanza de `ordinances.json`. `warnings` va separado por `|` (YEAR_MISMATCH, SHARED_FILE, BROKEN_LINK). */
@Entity(tableName = "ordinances", indices = [Index("year"), Index("number")])
data class OrdinanceEntity(
    @PrimaryKey val id: String,
    val number: Int,
    val suffix: String?,
    val year: Int,
    val title: String,
    val url: String?,
    val labeledYear: Int?,
    val warnings: String,
)

/**
 * Índice de texto completo sobre el título, con el contenido en [OrdinanceEntity] (Room mantiene
 * los triggers). `unicode61` ignora mayúsculas y tildes: “autorizacion” encuentra “AUTORIZACIÓN”.
 */
@Fts4(contentEntity = OrdinanceEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "ordinances_fts")
data class OrdinanceFtsEntity(val title: String)
