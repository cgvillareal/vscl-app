package ar.gob.santacruzdellago.vscl.feature.digest.domain

/** Inconsistencias del sitio que el scraper detecta; la app las muestra con texto. */
enum class OrdinanceWarning {
    /** El título dice otro año; vale el de la sección (ORD 470 “2020” publicada en 2026). */
    YEAR_MISMATCH,

    /** Otra ordenanza enlaza el mismo archivo: el PDF puede no ser el de esta. */
    SHARED_FILE,

    /** El sitio no tiene un enlace válido: no hay PDF para abrir. */
    BROKEN_LINK,
}

data class Ordinance(
    val id: String,
    val number: Int,
    val suffix: String? = null,
    val year: Int,
    val title: String,
    val url: String? = null,
    /** Año que decía el título, si no coincide con [year]. */
    val labeledYear: Int? = null,
    val warnings: Set<OrdinanceWarning> = emptySet(),
) {
    /** “ORD 470-2026”, “ORD 192 BIS-2018”. */
    val code: String get() = "ORD $number${suffix?.let { " $it" }.orEmpty()}-$year"
}
