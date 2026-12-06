package com.developer.datastore

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlin.enums.enumEntries
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import timber.log.Timber

fun Context.getSharedPreference(name: String? = "currency"): SharedPreferences =
    this.getSharedPreferences(name, Context.MODE_PRIVATE)

fun SharedPreferences.string(default: String? = null, key: String? = null) = object : ReadWriteProperty<Any, String?> {
    override fun getValue(thisRef: Any, property: KProperty<*>): String? = getString(key ?: property.name, default)
    override fun setValue(thisRef: Any, property: KProperty<*>, value: String?) = edit {
        when (value) {
            null -> remove(key ?: property.name)
            else -> putString(key ?: property.name, value)
        }
    }
}

fun SharedPreferences.boolean(default: Boolean = false, key: String? = null) =
    object : ReadWriteProperty<Any, Boolean> {
        override fun getValue(thisRef: Any, property: KProperty<*>): Boolean =
            getBoolean(key ?: property.name, default)

        override fun setValue(thisRef: Any, property: KProperty<*>, value: Boolean) =
            edit { putBoolean(key ?: property.name, value) }
    }

inline fun <reified T : Enum<T>> SharedPreferences.enumValue(
    default: T,
    key: String? = null,
    crossinline legacyBoolean: (Boolean) -> T? = { null }
) = object : ReadWriteProperty<Any, T> {
    override fun getValue(thisRef: Any, property: KProperty<*>): T =
        when (val value = all[key ?: property.name]) {
            is String -> enumEntries<T>().firstOrNull { it.name == value } ?: run {
                Timber.w("Unknown stored value \"$value\" for \"${property.name}\", using $default")
                default
            }

            is Boolean -> legacyBoolean(value) ?: default
            else -> default
        }

    override fun setValue(thisRef: Any, property: KProperty<*>, value: T) =
        edit { putString(key ?: property.name, value.name) }
}