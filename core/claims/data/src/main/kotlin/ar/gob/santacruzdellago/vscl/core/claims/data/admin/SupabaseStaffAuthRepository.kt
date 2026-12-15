package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import ar.gob.santacruzdellago.vscl.core.claims.data.push.DeviceTokens
import ar.gob.santacruzdellago.vscl.core.claims.data.push.PushTokenScheduler
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseAuth
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseException
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffProfile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject

/** Problemas del login que la pantalla explica con texto. */
class StaffSignInException(val reason: Reason, cause: Throwable? = null) : Exception(reason.name, cause) {
    enum class Reason { INVALID_CREDENTIALS, NOT_STAFF, NETWORK }
}

/**
 * Sesión del personal. El perfil (rol y área) sale de `my_staff_profile()` y se guarda para poder
 * abrir la app sin conexión; si el servidor dice que ya no es personal activo, se cierra la sesión.
 */
class SupabaseStaffAuthRepository(
    private val auth: SupabaseAuth,
    private val api: SupabaseApi,
    private val store: StaffProfileStore,
    private val deviceTokens: DeviceTokens? = null,
    private val pushTokens: PushTokenScheduler? = null,
) : StaffAuthRepository {

    /** null = todavía no se leyó el estado guardado. */
    private val state = MutableStateFlow<Loaded?>(null)

    override val profile: Flow<StaffProfile?> = state.asStateFlow().filterNotNull().map { it.profile }

    /** Lee el perfil guardado; la app lo llama al arrancar, antes de decidir si muestra el login. */
    suspend fun restore() {
        val saved = if (api.hasSession()) store.load()?.toDomain() else null
        state.value = Loaded(saved)
    }

    override suspend fun signIn(email: String, password: String): Result<StaffProfile> = try {
        auth.signInWithPassword(email, password)
        val profile = fetchProfile()
        if (profile == null) {
            auth.signOut()
            Result.failure(StaffSignInException(StaffSignInException.Reason.NOT_STAFF))
        } else {
            pushTokens?.schedule()
            Result.success(profile.toDomain().also { publish(profile) })
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SupabaseException) {
        val reason = if (e.status in CLIENT_ERRORS) {
            StaffSignInException.Reason.INVALID_CREDENTIALS
        } else {
            StaffSignInException.Reason.NETWORK
        }
        Result.failure(StaffSignInException(reason, e))
    } catch (e: java.io.IOException) {
        Result.failure(StaffSignInException(StaffSignInException.Reason.NETWORK, e))
    }

    override suspend fun signOut() {
        // Que el teléfono deje de recibir avisos del área; sin conexión, se cierra la sesión igual.
        runCatchingSupabase { deviceTokens?.unregister() }
        auth.signOut()
        store.save(null)
        state.value = Loaded(null)
    }

    override suspend fun refreshProfile(): Result<StaffProfile?> = runCatchingSupabase {
        val profile = fetchProfile()
        if (profile == null) signOut() else publish(profile)
        profile?.toDomain()
    }.onFailure { error ->
        if (error is SupabaseException && error.isNotSignedIn) signOut()
    }

    private suspend fun fetchProfile(): StaffProfileDto? =
        api.rpc("my_staff_profile", JsonObject(emptyMap()), ListSerializer(StaffProfileDto.serializer())).firstOrNull()

    private suspend fun publish(profile: StaffProfileDto) {
        store.save(profile)
        state.value = Loaded(profile.toDomain())
    }

    private data class Loaded(val profile: StaffProfile?)

    private companion object {
        val CLIENT_ERRORS = 400..499
    }
}
