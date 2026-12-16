package ar.gob.santacruzdellago.vscl.scraper.model

import kotlinx.serialization.Serializable

@Serializable
enum class OrdinanceWarning {
    /** El título dice otro año que la sección donde está publicada (ej.: ORD 470 “2020” dentro de 2026). */
    YEAR_MISMATCH,

    /** Varias ordenanzas distintas enlazan el mismo archivo (ej.: ORD 02-2012 y 03-2012). */
    SHARED_FILE,

    /** El enlace no es una URL válida (ej.: ORD 192-2018 BIS tiene el título pegado como enlace). */
    BROKEN_LINK,
}

/** Ordenanza del digesto. El año es siempre el de la sección; `labeledYear` guarda el del título si difiere. */
@Serializable
data class Ordinance(
    val id: String,
    val number: Int,
    /** “BIS” o “TER” cuando la ordenanza lo lleva (ORD 192-2018 BIS). */
    val suffix: String? = null,
    val year: Int,
    val title: String,
    val url: String?,
    val labeledYear: Int? = null,
    val warnings: List<OrdinanceWarning> = emptyList(),
)
