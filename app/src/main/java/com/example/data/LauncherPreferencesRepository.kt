package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EssentialSlot
import com.example.model.LauncherPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.flipCoverDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "flipcover_preferences"
)

class LauncherPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val USE_24H = booleanPreferencesKey("use_24h_format")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val COVER_PREVIEW = booleanPreferencesKey("cover_preview_mode")
        val PINNED_PHONE = stringPreferencesKey("pinned_slot_phone")
        val PINNED_MESSAGES = stringPreferencesKey("pinned_slot_messages")
        val PINNED_ZALO = stringPreferencesKey("pinned_slot_zalo")
        val PINNED_CHROME = stringPreferencesKey("pinned_slot_chrome")

        fun keyForSlot(slot: EssentialSlot): Preferences.Key<String> = when (slot) {
            EssentialSlot.PHONE -> PINNED_PHONE
            EssentialSlot.MESSAGES -> PINNED_MESSAGES
            EssentialSlot.ZALO -> PINNED_ZALO
            EssentialSlot.CHROME -> PINNED_CHROME
        }
    }

    val preferencesFlow: Flow<LauncherPrefs> = context.flipCoverDataStore.data.map { prefs ->
        val pinned = buildMap {
            EssentialSlot.entries.forEach { slot ->
                val pkg = prefs[Keys.keyForSlot(slot)]
                if (!pkg.isNullOrBlank()) {
                    put(slot, pkg)
                }
            }
        }
        LauncherPrefs(
            use24HourFormat = prefs[Keys.USE_24H] ?: true,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: false,
            coverPreviewMode = prefs[Keys.COVER_PREVIEW] ?: false,
            pinnedPackages = pinned,
        )
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        context.flipCoverDataStore.edit { prefs ->
            prefs[Keys.USE_24H] = enabled
        }
    }

    suspend fun setShowSeconds(enabled: Boolean) {
        context.flipCoverDataStore.edit { prefs ->
            prefs[Keys.SHOW_SECONDS] = enabled
        }
    }

    suspend fun setCoverPreviewMode(enabled: Boolean) {
        context.flipCoverDataStore.edit { prefs ->
            prefs[Keys.COVER_PREVIEW] = enabled
        }
    }

    suspend fun setPinnedPackage(slot: EssentialSlot, packageName: String) {
        context.flipCoverDataStore.edit { prefs ->
            prefs[Keys.keyForSlot(slot)] = packageName
        }
    }

    suspend fun clearPinnedPackage(slot: EssentialSlot) {
        context.flipCoverDataStore.edit { prefs ->
            prefs.remove(Keys.keyForSlot(slot))
        }
    }
}
