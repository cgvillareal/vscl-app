package ar.gob.santacruzdellago.vscl.feature.map.domain

/** Capas visibles del mapa. */
object MapFilter {

    /** Alterna [kind], pero nunca deja el mapa sin capas: un mapa vacío no explica por qué. */
    fun toggle(visible: Set<PlaceKind>, kind: PlaceKind): Set<PlaceKind> = when {
        kind !in visible -> visible + kind
        visible.size > 1 -> visible - kind
        else -> visible
    }

    fun apply(points: List<MapPoint>, visible: Set<PlaceKind>): List<MapPoint> = points.filter { it.kind in visible }
}
