package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qrNhanhDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "qr_nhanh_prefs"
)

enum class QrDisplayMode(val storageKey: String) {
    OFFLINE_WITH_LOGO("offline_logo"),
    VIETQR_TEMPLATE("vietqr_template");

    companion object {
        fun fromKey(key: String?): QrDisplayMode =
            entries.firstOrNull { it.storageKey == key } ?: OFFLINE_WITH_LOGO
    }
}

data class UserPreferences(
    val autoMaxBrightness: Boolean = true,
    val clipboardSuggestionsEnabled: Boolean = true,
    val defaultTransferNote: String = "",
    val qrDisplayMode: QrDisplayMode = QrDisplayMode.OFFLINE_WITH_LOGO
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val AUTO_MAX_BRIGHTNESS = booleanPreferencesKey("auto_max_brightness")
        val CLIPBOARD_SUGGESTIONS = booleanPreferencesKey("clipboard_suggestions")
        val DEFAULT_TRANSFER_NOTE = stringPreferencesKey("default_transfer_note")
        val QR_DISPLAY_MODE = stringPreferencesKey("qr_display_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.qrNhanhDataStore.data.map { prefs ->
        UserPreferences(
            autoMaxBrightness = prefs[Keys.AUTO_MAX_BRIGHTNESS] ?: true,
            clipboardSuggestionsEnabled = prefs[Keys.CLIPBOARD_SUGGESTIONS] ?: true,
            defaultTransferNote = prefs[Keys.DEFAULT_TRANSFER_NOTE] ?: "",
            qrDisplayMode = QrDisplayMode.fromKey(prefs[Keys.QR_DISPLAY_MODE])
        )
    }

    suspend fun setAutoMaxBrightness(enabled: Boolean) {
        context.qrNhanhDataStore.edit { it[Keys.AUTO_MAX_BRIGHTNESS] = enabled }
    }

    suspend fun setClipboardSuggestionsEnabled(enabled: Boolean) {
        context.qrNhanhDataStore.edit { it[Keys.CLIPBOARD_SUGGESTIONS] = enabled }
    }

    suspend fun setDefaultTransferNote(note: String) {
        context.qrNhanhDataStore.edit { it[Keys.DEFAULT_TRANSFER_NOTE] = note.take(40) }
    }

    suspend fun setQrDisplayMode(mode: QrDisplayMode) {
        context.qrNhanhDataStore.edit { it[Keys.QR_DISPLAY_MODE] = mode.storageKey }
    }
}
