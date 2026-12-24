package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class AppThemeMode(
    val storageValue: String,
    val label: String,
) {
    DAYLIGHT("daylight", "Daylight Mode"),
    NIGHT("night", "Night Mode");

    companion object {
        fun fromStorage(raw: String?): AppThemeMode? = when (raw) {
            DAYLIGHT.storageValue -> DAYLIGHT
            NIGHT.storageValue -> NIGHT
            else -> null
        }
    }
}

private val Context.qabiltooAppearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "qabiltoo_appearance_prefs",
)

object ThemePreferencesRepository {
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")

    fun observeThemeMode(context: Context): Flow<AppThemeMode?> =
        context.applicationContext.qabiltooAppearanceDataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(androidx.datastore.preferences.core.emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { prefs ->
                AppThemeMode.fromStorage(prefs[KEY_THEME_MODE])
            }

    suspend fun saveThemeMode(context: Context, mode: AppThemeMode) {
        context.applicationContext.qabiltooAppearanceDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageValue
        }
    }
}

@Immutable
data class ThemeModeController(
    val themeMode: AppThemeMode = AppThemeMode.DAYLIGHT,
    val onSelectThemeMode: (AppThemeMode) -> Unit = {},
) {
    val isNightMode: Boolean get() = themeMode == AppThemeMode.NIGHT

    fun toggle() {
        onSelectThemeMode(if (isNightMode) AppThemeMode.DAYLIGHT else AppThemeMode.NIGHT)
    }
}

val LocalThemeModeController = compositionLocalOf { ThemeModeController() }
