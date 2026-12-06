package com.developer.domain

import android.content.SharedPreferences
import com.developer.datastore.enumValue
import com.developer.datastore.string
import javax.inject.Inject

class AppSettings @Inject constructor(
    private val preference: SharedPreferences
) {
    var language by preference.string("ru")

    var theme by preference.enumValue(ThemeMode.SYSTEM) {
        if (it) ThemeMode.DARK else ThemeMode.LIGHT
    }
}
