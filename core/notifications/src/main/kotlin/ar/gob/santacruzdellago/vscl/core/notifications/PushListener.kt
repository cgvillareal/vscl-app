package ar.gob.santacruzdellago.vscl.core.notifications

/**
 * Lo que hace cada app con un token nuevo o un aviso recibido (registrarlo en Supabase, sincronizar
 * los reclamos). Se inyecta con Koin para que este módulo no conozca a `core:claims`.
 */
interface PushListener {
    fun onNewToken()

    fun onMessage(message: PushMessage)
}
