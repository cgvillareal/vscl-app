package ar.gob.santacruzdellago.vscl.core.claims.data

/** Agenda el envío de la cola cuando haya conexión. */
fun interface ClaimSyncScheduler {
    fun schedule()
}
