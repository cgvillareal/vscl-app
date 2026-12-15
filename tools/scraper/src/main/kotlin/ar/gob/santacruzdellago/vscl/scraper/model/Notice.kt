package ar.gob.santacruzdellago.vscl.scraper.model

import kotlinx.serialization.Serializable

@Serializable
data class Attachment(val name: String, val url: String)

/**
 * Aviso de la portada. Los posts de la WP REST API son de prueba (Lorem Ipsum),
 * así que los avisos reales salen de los bloques de Elementor de la portada.
 * `month` (AAAA-MM) se toma de la carpeta del PDF subido: el sitio no muestra fechas.
 */
@Serializable
data class Notice(
    val id: String,
    val title: String,
    val body: List<String>,
    val attachments: List<Attachment> = emptyList(),
    val month: String? = null,
)
