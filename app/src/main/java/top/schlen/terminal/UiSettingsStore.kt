package top.schlen.terminal

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.uiSettingsDataStore by preferencesDataStore(name = "ui_settings")

object UiSettingsKeys {
    val LAST_PAGE = stringPreferencesKey("last_page")
}
