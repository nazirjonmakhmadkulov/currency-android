package com.developer.domain

import android.content.SharedPreferences
import com.developer.datastore.enumValue
import com.developer.datastore.string
import javax.inject.Inject

class AppSettings @Inject constructor(
    private val preference: SharedPreferences
) {
    var language by preference.string("ru", key = "language")

    var theme by preference.enumValue(ThemeMode.SYSTEM, key = "theme") {
        if (it) ThemeMode.DARK else ThemeMode.LIGHT
    }

    var autoUpdate by preference.string(key = "authUpdate")
}
