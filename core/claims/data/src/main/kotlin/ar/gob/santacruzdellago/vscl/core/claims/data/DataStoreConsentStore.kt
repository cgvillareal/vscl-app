package ar.gob.santacruzdellago.vscl.core.claims.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import ar.gob.santacruzdellago.vscl.core.claims.domain.ConsentStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DataStoreConsentStore(private val dataStore: DataStore<Preferences>) : ConsentStore {
    override val accepted: Flow<Boolean> = dataStore.data.map { it[KEY] == true }.distinctUntilChanged()

    override suspend fun accept() {
        dataStore.edit { it[KEY] = true }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(KEY) }
    }

    private companion object {
        val KEY = booleanPreferencesKey("claims_consent")
    }
}
