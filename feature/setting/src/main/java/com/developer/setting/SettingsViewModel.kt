package com.developer.setting

import androidx.lifecycle.ViewModel
import com.developer.common.AppVersion
import com.developer.common.LANGUAGE_RUSSIAN
import com.developer.common.MarketUrl
import com.developer.domain.AppSettings
import com.developer.domain.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appSettings: AppSettings,
    @AppVersion val appVersion: String,
    @MarketUrl val marketUrl: String
) : ViewModel() {
    var authUpdate: String?
        get() = appSettings.autoUpdate
        set(value) {
            appSettings.autoUpdate = value
        }

    var themeMode: ThemeMode
        get() = appSettings.theme
        set(value) {
            appSettings.theme = value
        }

    fun currentLanguage(): String = appSettings.language ?: LANGUAGE_RUSSIAN

    fun language(charSequence: String) {
        appSettings.language = charSequence
    }
}
