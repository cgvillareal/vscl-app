package ar.gob.santacruzdellago.vscl.scraper.publish

/**
 * Freno de publicación: si un archivo pierde más del 30 % de los ítems respecto de lo publicado
 * (o queda vacío), el sitio probablemente cambió de diseño y no hay que pisar los datos buenos.
 */
object DropGuard {

    const val MAX_DROP = 0.30
    private const val PERCENT = 100

    /** Devuelve los problemas encontrados; lista vacía = se puede publicar. */
    fun check(previous: Map<String, Int>, current: Map<String, Int>, maxDrop: Double = MAX_DROP): List<String> =
        current.mapNotNull { (file, count) ->
            val before = previous[file]
            when {
                count == 0 -> "$file quedó vacío"

                before != null && before > 0 && count < before * (1 - maxDrop) ->
                    "$file bajó de $before a $count ítems (más de ${(maxDrop * PERCENT).toInt()} %)"

                else -> null
            }
        }
}
