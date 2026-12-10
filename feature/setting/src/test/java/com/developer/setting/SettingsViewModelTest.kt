package com.developer.setting

import android.content.SharedPreferences
import com.developer.domain.AppSettings
import com.developer.domain.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsViewModelTest {

    private val preferences = FakeSharedPreferences()
    private val viewModel = SettingsViewModel(
        appSettings = AppSettings(preferences),
        appVersion = APP_VERSION,
        marketUrl = MARKET_URL
    )

    @Test
    fun autoUpdateReadsAndWritesSettings() {
        assertNull(viewModel.authUpdate)

        viewModel.authUpdate = "1"
        assertEquals("1", viewModel.authUpdate)
        assertEquals("1", preferences.getString("authUpdate", null))

        viewModel.authUpdate = "0"
        assertEquals("0", viewModel.authUpdate)
    }

    @Test
    fun themeModeReadsAndWritesSettings() {
        assertEquals(ThemeMode.SYSTEM, viewModel.themeMode)

        viewModel.themeMode = ThemeMode.DARK
        assertEquals(ThemeMode.DARK, viewModel.themeMode)
        assertEquals("DARK", preferences.getString("theme", null))
    }

    @Test
    fun languageIsPersisted() {
        viewModel.language("en")

        assertEquals("en", preferences.getString("language", null))
    }

    @Test
    fun injectedVersionAndMarketUrlAreExposed() {
        assertEquals(APP_VERSION, viewModel.appVersion)
        assertEquals(MARKET_URL, viewModel.marketUrl)
    }

    /** SETTINGS_VALUE_CHANGED: переключение темы на LIGHT/DARK/SYSTEM. */
    @Test
    fun themeModeCanBeSwitchedBackToSystem() {
        viewModel.themeMode = ThemeMode.LIGHT
        viewModel.themeMode = ThemeMode.SYSTEM

        assertEquals(ThemeMode.SYSTEM, viewModel.themeMode)
    }

    private class FakeSharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = values.toMutableMap()

        override fun getString(key: String?, defValue: String?): String? = key?.let { values[it] as? String } ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            key?.let { values[it] as? MutableSet<String> } ?: defValues

        override fun getInt(key: String?, defValue: Int): Int = key?.let { values[it] as? Int } ?: defValue

        override fun getLong(key: String?, defValue: Long): Long = key?.let { values[it] as? Long } ?: defValue

        override fun getFloat(key: String?, defValue: Float): Float = key?.let { values[it] as? Float } ?: defValue

        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            key?.let { values[it] as? Boolean } ?: defValue

        override fun contains(key: String?): Boolean = key != null && values.containsKey(key)

        override fun edit(): SharedPreferences.Editor = FakeEditor()

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit

        private inner class FakeEditor : SharedPreferences.Editor {
            private val updated = mutableMapOf<String, Any?>()
            private val removed = mutableSetOf<String>()
            private var clearRequested = false

            override fun putString(key: String?, value: String?) = put(key, value)

            override fun putStringSet(key: String?, values: MutableSet<String>?) = put(key, values)

            override fun putInt(key: String?, value: Int) = put(key, value)

            override fun putLong(key: String?, value: Long) = put(key, value)

            override fun putFloat(key: String?, value: Float) = put(key, value)

            override fun putBoolean(key: String?, value: Boolean) = put(key, value)

            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) removed += key
                return this
            }

            override fun clear(): SharedPreferences.Editor {
                clearRequested = true
                return this
            }

            override fun commit(): Boolean {
                applyChanges()
                return true
            }

            override fun apply() = applyChanges()

            private fun put(key: String?, value: Any?): SharedPreferences.Editor {
                if (key != null) updated[key] = value
                return this
            }

            private fun applyChanges() {
                if (clearRequested) values.clear()
                removed.forEach { values.remove(it) }
                values.putAll(updated)
            }
        }
    }

    private companion object {
        const val APP_VERSION = "2.7.0"
        const val MARKET_URL = "https://play.google.com/store/apps/details?id=com.developer.valyutaapp"
    }
}
