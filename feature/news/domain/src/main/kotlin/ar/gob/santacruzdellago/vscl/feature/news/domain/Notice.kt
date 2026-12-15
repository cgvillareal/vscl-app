package ar.gob.santacruzdellago.vscl.feature.news.domain

import java.time.YearMonth

data class Attachment(val name: String, val url: String)

/** Aviso municipal. `month` es aproximado (carpeta del PDF): el sitio no publica fechas. */
data class Notice(
    val id: String,
    val title: String,
    val body: List<String>,
    val attachments: List<Attachment> = emptyList(),
    val month: YearMonth? = null,
)
