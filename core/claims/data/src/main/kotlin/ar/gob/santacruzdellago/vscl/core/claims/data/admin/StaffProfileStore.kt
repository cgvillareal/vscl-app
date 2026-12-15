package ar.gob.santacruzdellago.vscl.core.claims.data.admin

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

/** Último perfil leído: permite abrir Gestión sin conexión con el rol que tenía el agente. */
interface StaffProfileStore {
    suspend fun load(): StaffProfileDto?

    suspend fun save(profile: StaffProfileDto?)
}

internal class DataStoreStaffProfileStore(private val dataStore: DataStore<Preferences>) : StaffProfileStore {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): StaffProfileDto? = dataStore.data.first()[KEY]?.let {
        runCatching { json.decodeFromString(StaffProfileDto.serializer(), it) }.getOrNull()
    }

    override suspend fun save(profile: StaffProfileDto?) {
        dataStore.edit { prefs ->
            if (profile ==
                null
            ) {
                prefs.remove(KEY)
            } else {
                prefs[KEY] = json.encodeToString(StaffProfileDto.serializer(), profile)
            }
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("staff_profile")
    }
}
