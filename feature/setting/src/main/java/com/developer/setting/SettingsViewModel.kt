package com.developer.setting

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import com.developer.common.AppVersion
import com.developer.common.MarketUrl
import com.developer.datastore.string
import com.developer.domain.AppSettings
import com.developer.domain.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preference: SharedPreferences,
    private val appSettings: AppSettings,
    @AppVersion val appVersion: String,
    @MarketUrl val marketUrl: String
) : ViewModel() {
    var authUpdate by preference.string(key = "authUpdate")

    var themeMode: ThemeMode
        get() = appSettings.theme
        set(value) {
            appSettings.theme = value
        }

    fun language(charSequence: String) {
        appSettings.language = charSequence
    }
}