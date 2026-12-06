package com.developer.domain

import timber.log.Timber

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromValue(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: run {
                Timber.w("Unknown theme mode: %s, falling back to SYSTEM", value)
                SYSTEM
            }
    }
}
