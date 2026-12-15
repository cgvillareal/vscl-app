package ar.gob.santacruzdellago.vscl.core.claims.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Supabase Auth (GoTrue) con renovación del token.
 *
 * - Vecino ([anonymous] = true): no crea cuenta; la primera vez que envía un reclamo se genera un
 *   usuario anónimo y su sesión queda en DataStore.
 * - Personal ([anonymous] = false): entra con e-mail y contraseña; sin sesión, las llamadas fallan con
 *   [SupabaseException.NOT_SIGNED_IN] y la app vuelve al login.
 */
class SupabaseAuth(
    private val client: HttpClient,
    private val config: SupabaseConfig,
    private val store: SessionStore,
    private val clock: Clock,
    private val anonymous: Boolean = true,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /** Sesión válida: la crea o la renueva si hace falta. */
    suspend fun session(): Session = mutex.withLock {
        val current = store.load()
        val now = clock.instant().epochSecond
        when {
            current == null -> signInAnonymously()
            current.expiresAtEpochSeconds - EXPIRY_MARGIN_SECONDS > now -> current
            else -> refresh(current)
        }
    }

    /** El servidor rechazó el token (401): la próxima llamada lo renueva. */
    suspend fun invalidate() = mutex.withLock {
        store.load()?.let { store.save(it.copy(expiresAtEpochSeconds = 0)) }
    }

    suspend fun currentUserId(): String? = store.load()?.userId

    /** Login del personal. Un 400 de GoTrue es “credenciales inválidas”. */
    suspend fun signInWithPassword(email: String, password: String): Session = mutex.withLock {
        request(
            "token",
            body = json.encodeToString(PasswordBody.serializer(), PasswordBody(email.trim(), password)),
            grantType = "password",
        )
    }

    /** Cierra la sesión en este teléfono (el token deja de usarse aunque el servidor no responda). */
    suspend fun signOut() = mutex.withLock { store.save(null) }

    private suspend fun signInAnonymously(): Session {
        if (!anonymous) throw SupabaseException.notSignedIn()
        return request("signup", body = "{}")
    }

    private suspend fun refresh(current: Session): Session = try {
        request(
            "token",
            body = json.encodeToString(RefreshBody.serializer(), RefreshBody(current.refreshToken)),
            grantType = "refresh_token",
        )
    } catch (e: SupabaseException) {
        if (e.status != BAD_REQUEST) throw e
        // Token de renovación vencido o revocado: no hay forma de recuperar al usuario anónimo.
        store.save(null)
        signInAnonymously()
    }

    private suspend fun request(path: String, body: String, grantType: String? = null): Session {
        val response = client.post("${config.baseUrl}/auth/v1/$path") {
            expectSuccess = false
            grantType?.let { parameter("grant_type", it) }
            header("apikey", config.anonKey)
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) throw SupabaseException.parse(response.status.value, text)
        val dto = json.decodeFromString(SessionDto.serializer(), text)
        val session = Session(
            accessToken = dto.accessToken,
            refreshToken = dto.refreshToken,
            expiresAtEpochSeconds = clock.instant().epochSecond + dto.expiresIn,
            userId = dto.user.id,
        )
        store.save(session)
        return session
    }

    @Serializable
    private data class PasswordBody(val email: String, val password: String)

    @Serializable
    private data class RefreshBody(@SerialName("refresh_token") val refreshToken: String)

    @Serializable
    private data class SessionDto(
        @SerialName("access_token") val accessToken: String,
        @SerialName("refresh_token") val refreshToken: String,
        @SerialName("expires_in") val expiresIn: Long,
        val user: UserDto,
    )

    @Serializable
    private data class UserDto(val id: String)

    private companion object {
        const val EXPIRY_MARGIN_SECONDS = 60
        const val BAD_REQUEST = 400
    }
}
