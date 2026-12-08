package com.frankensosege.frankentools

import android.app.Application
import com.frankensosege.frankentools.data.preferences.SettingsPreferences
import com.frankensosege.frankentools.data.strings.StringsDatabase
import com.frankensosege.frankentools.data.strings.StringsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FrankenToolsApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val stringsRepository: StringsRepository by lazy {
        StringsRepository(StringsDatabase.getInstance(this).stringsDao())
    }

    val settingsPreferences: SettingsPreferences by lazy { SettingsPreferences(this) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch(Dispatchers.IO) {
            stringsRepository.seed()
        }
    }
}