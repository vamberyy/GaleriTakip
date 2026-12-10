package com.galeritakip

import android.app.Application
import com.galeritakip.data.AppDatabase

class GaleriTakipApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Veritabanını başlat
        AppDatabase.getDatabase(this)
    }
}