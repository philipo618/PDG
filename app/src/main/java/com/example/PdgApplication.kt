package com.example

import android.app.Application
import com.example.data.local.CareerRepository
import com.example.data.local.PdgDatabase
import com.example.data.local.SettingsStore

class PdgApplication : Application() {
    val database by lazy { PdgDatabase.getInstance(this) }
    val careerRepository by lazy { CareerRepository(database.pdgDao()) }
    val settingsStore by lazy { SettingsStore(this) }
}
