package com.sumavpn.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.sumavpn.app.data.VpnRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class SumaVpnApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runBlocking {
            val lang = VpnRepository(this@SumaVpnApplication).settingsFlow.first().languageCode
            if (lang == "en" || lang == "ru") {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
            }
        }
    }
}
