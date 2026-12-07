package com.developer.currency

import android.app.Application
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.developer.domain.AppSettings
import com.developer.domain.LocaleManager
import com.developer.setting.toNightMode
import com.developer.sync.initializers.Sync
import com.google.firebase.FirebaseApp
import com.yandex.mobile.ads.common.YandexAds
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class CurrencyApp : Application() {
    companion object {
        lateinit var localeManager: LocaleManager
        private const val YANDEX_MOBILE_ADS_TAG = "YandexMobileAds"
    }

    @Inject
    lateinit var appSettings: AppSettings

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        localeManager.setLocale(this)
    }

    override fun onCreate() {
        super.onCreate()
        localeManager = LocaleManager(appSettings)
        FirebaseApp.initializeApp(this@CurrencyApp)
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())

        YandexAds.initialize(this) {
            Timber.tag(YANDEX_MOBILE_ADS_TAG).d("SDK initialized")
        }

        AppCompatDelegate.setDefaultNightMode(appSettings.theme.toNightMode())

        if (appSettings.autoUpdate == "1") {
            Sync.initialize(this)
        }
    }
}