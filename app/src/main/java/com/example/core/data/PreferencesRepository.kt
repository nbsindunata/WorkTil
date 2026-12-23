package com.example.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.workTilPrefs by preferencesDataStore(name = "worktil_preferences")

data class WorkTilPreferences(
    val themeId: AppThemeId = AppThemeId.EXECUTIVE_NAVY,
    val language: AppLanguage = AppLanguage.ID,
    val biometricLockEnabled: Boolean = false,
    val defaultCompression: CompressionLevel = CompressionLevel.BALANCED
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_id")
        val LANGUAGE = stringPreferencesKey("language_code")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val COMPRESSION = stringPreferencesKey("compression_level")
    }

    val preferences: Flow<WorkTilPreferences> = context.workTilPrefs.data.map { prefs ->
        WorkTilPreferences(
            themeId = AppThemeId.fromKey(prefs[Keys.THEME] ?: AppThemeId.EXECUTIVE_NAVY.key),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ID.code),
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            defaultCompression = CompressionLevel.fromKey(
                prefs[Keys.COMPRESSION] ?: CompressionLevel.BALANCED.key
            )
        )
    }

    suspend fun setTheme(themeId: AppThemeId) {
        context.workTilPrefs.edit { it[Keys.THEME] = themeId.key }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.workTilPrefs.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.workTilPrefs.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setCompressionLevel(level: CompressionLevel) {
        context.workTilPrefs.edit { it[Keys.COMPRESSION] = level.key }
    }
}
