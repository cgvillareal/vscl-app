package ar.gob.santacruzdellago.vscl.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Aviso municipal de `notices.json`. Los adjuntos se guardan como JSON (`attachmentsJson`). */
@Entity(tableName = "notices")
data class NoticeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val attachmentsJson: String,
    val month: String?,
    val position: Int,
)
