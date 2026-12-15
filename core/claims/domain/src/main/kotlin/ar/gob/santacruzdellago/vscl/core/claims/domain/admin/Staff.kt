package ar.gob.santacruzdellago.vscl.core.claims.domain.admin

/** Roles de VSCL Gestión (tabla `staff`). */
enum class StaffRole {
    AGENTE,
    SUPERVISOR,
    MESA_ENTRADAS,
    ADMIN,
    ;

    /** Mesa de entradas y admin trabajan todas las áreas; agente y supervisor, la suya. */
    val seesAllAreas: Boolean get() = this == MESA_ENTRADAS || this == ADMIN
}

data class StaffProfile(
    val userId: String,
    val name: String,
    val role: StaffRole,
    val areaId: Int?,
    val areaName: String?,
)

data class StaffMember(val userId: String, val name: String, val role: StaffRole)

data class Area(val id: Int, val name: String)
