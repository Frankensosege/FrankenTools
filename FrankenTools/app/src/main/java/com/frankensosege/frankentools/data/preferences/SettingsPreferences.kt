package com.frankensosege.frankentools.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.frankensosege.frankentools.data.model.LevelTolerance
import com.frankensosege.frankentools.data.model.SelectedUnit
import com.frankensosege.frankentools.data.model.ThemeMode
import com.frankensosege.frankentools.data.strings.SupportedLanguage
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class AppSettings(
    val setupDone: Boolean,
    val themeMode: ThemeMode?,
    val language: SupportedLanguage,
    val unit: SelectedUnit,
    val showCompassOverlay: Boolean,
    val showLevelOverlay: Boolean,
    val trueNorthEnabled: Boolean,
    val levelTolerance: LevelTolerance,
)

class SettingsPreferences(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { cause ->
            if (cause is IOException) emit(emptyPreferences()) else throw cause
        }
        .map { preferences -> preferences.toAppSettings() }
        .distinctUntilChanged()

    suspend fun setSetupDone(done: Boolean) {
        dataStore.edit { it[Keys.SETUP_DONE] = done }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: SupportedLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setUnit(unit: SelectedUnit) {
        dataStore.edit { it[Keys.UNIT] = unit.name }
    }

    suspend fun setShowCompassOverlay(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_COMPASS_OVERLAY] = show }
    }

    suspend fun setShowLevelOverlay(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_LEVEL_OVERLAY] = show }
    }

    suspend fun setTrueNorthEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TRUE_NORTH_ENABLED] = enabled }
    }

    suspend fun setLevelTolerance(tolerance: LevelTolerance) {
        dataStore.edit { it[Keys.LEVEL_TOLERANCE] = tolerance.name }
    }
}

private object Keys {
    val SETUP_DONE = booleanPreferencesKey("setup_done")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LANGUAGE = stringPreferencesKey("language")
    val UNIT = stringPreferencesKey("unit")
    val SHOW_COMPASS_OVERLAY = booleanPreferencesKey("show_compass_overlay")
    val SHOW_LEVEL_OVERLAY = booleanPreferencesKey("show_level_overlay")
    val TRUE_NORTH_ENABLED = booleanPreferencesKey("true_north_enabled")
    val LEVEL_TOLERANCE = stringPreferencesKey("level_tolerance")
}

private fun Preferences.toAppSettings(): AppSettings = AppSettings(
    setupDone = this[Keys.SETUP_DONE] ?: false,
    themeMode = ThemeMode.fromName(this[Keys.THEME_MODE]),
    language = SupportedLanguage.fromCode(this[Keys.LANGUAGE]),
    unit = SelectedUnit.fromName(this[Keys.UNIT]),
    showCompassOverlay = this[Keys.SHOW_COMPASS_OVERLAY] ?: true,
    showLevelOverlay = this[Keys.SHOW_LEVEL_OVERLAY] ?: true,
    trueNorthEnabled = this[Keys.TRUE_NORTH_ENABLED] ?: false,
    levelTolerance = LevelTolerance.fromName(this[Keys.LEVEL_TOLERANCE]),
)