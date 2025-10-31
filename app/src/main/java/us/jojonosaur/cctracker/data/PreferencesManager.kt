package us.jojonosaur.cctracker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * DataStore for storing user preferences including selected banking apps.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesManager(private val context: Context) {

    companion object {
        private val SELECTED_BANK_APPS = stringSetPreferencesKey("selected_bank_apps")
    }

    /**
     * Get the set of selected banking app package names.
     */
    val selectedBankApps: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_BANK_APPS] ?: emptySet()
    }

    /**
     * Save selected banking apps.
     */
    suspend fun saveSelectedBankApps(apps: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_BANK_APPS] = apps
        }
    }

    /**
     * Add a banking app to the selected list.
     */
    suspend fun addBankApp(packageName: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[SELECTED_BANK_APPS] ?: emptySet()
            preferences[SELECTED_BANK_APPS] = current + packageName
        }
    }

    /**
     * Remove a banking app from the selected list.
     */
    suspend fun removeBankApp(packageName: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[SELECTED_BANK_APPS] ?: emptySet()
            preferences[SELECTED_BANK_APPS] = current - packageName
        }
    }

    /**
     * Check if a specific app is selected.
     */
    suspend fun isBankAppSelected(packageName: String): Boolean {
        var isSelected = false
        context.dataStore.data.map { preferences ->
            val apps = preferences[SELECTED_BANK_APPS] ?: emptySet()
            isSelected = apps.contains(packageName)
        }
        return isSelected
    }
}

