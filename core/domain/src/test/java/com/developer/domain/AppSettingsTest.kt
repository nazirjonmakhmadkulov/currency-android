package com.developer.domain

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AppSettingsTest {

    private val preferences = FakeSharedPreferences()
    private val settings = AppSettings(preferences)

    @Test
    fun defaultsAreUsedWhenNothingIsStored() {
        assertEquals("ru", settings.language)
        assertEquals(ThemeMode.SYSTEM, settings.theme)
        assertNull(settings.autoUpdate)
    }

    @Test
    fun languageIsPersisted() {
        settings.language = "en"

        assertEquals("en", settings.language)
        assertEquals("en", preferences.getString("language", null))
    }

    @Test
    fun themeIsPersistedAsEnumName() {
        settings.theme = ThemeMode.DARK

        assertEquals(ThemeMode.DARK, settings.theme)
        assertEquals("DARK", preferences.getString("theme", null))
    }

    @Test
    fun autoUpdateIsPersistedAndCanBeRemoved() {
        settings.autoUpdate = "1"
        assertEquals("1", settings.autoUpdate)

        settings.autoUpdate = null
        assertNull(settings.autoUpdate)
        assertFalse(preferences.contains("authUpdate"))
    }

    @Test
    fun legacyBooleanThemeIsMigrated() {
        preferences.seed("theme", true)
        assertEquals(ThemeMode.DARK, AppSettings(preferences).theme)

        preferences.seed("theme", false)
        assertEquals(ThemeMode.LIGHT, AppSettings(preferences).theme)
    }

    @Test
    fun unknownStoredThemeFallsBackToSystem() {
        preferences.seed("theme", "UNKNOWN")

        assertEquals(ThemeMode.SYSTEM, AppSettings(preferences).theme)
    }

    private class FakeSharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()

        fun seed(key: String, value: Any?) {
            values[key] = value
        }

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
}
