package ar.gob.santacruzdellago.vscl.core.claims.data.remote

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/** Sesión de Supabase Auth. El vecino entra con login anónimo: [userId] es su identidad. */
data class Session(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val userId: String,
)

interface SessionStore {
    suspend fun load(): Session?

    suspend fun save(session: Session?)
}

class DataStoreSessionStore(private val dataStore: DataStore<Preferences>) : SessionStore {

    override suspend fun load(): Session? {
        val prefs = dataStore.data.first()
        val access = prefs[ACCESS]
        val refresh = prefs[REFRESH]
        val user = prefs[USER]
        return if (access != null && refresh != null && user != null) {
            Session(access, refresh, prefs[EXPIRES] ?: 0, user)
        } else {
            null
        }
    }

    override suspend fun save(session: Session?) {
        dataStore.edit { prefs ->
            if (session == null) {
                listOf(ACCESS, REFRESH, USER).forEach { prefs.remove(it) }
                prefs.remove(EXPIRES)
            } else {
                prefs[ACCESS] = session.accessToken
                prefs[REFRESH] = session.refreshToken
                prefs[EXPIRES] = session.expiresAtEpochSeconds
                prefs[USER] = session.userId
            }
        }
    }

    private companion object {
        val ACCESS = stringPreferencesKey("supabase_access_token")
        val REFRESH = stringPreferencesKey("supabase_refresh_token")
        val EXPIRES = longPreferencesKey("supabase_expires_at")
        val USER = stringPreferencesKey("supabase_user_id")
    }
}
