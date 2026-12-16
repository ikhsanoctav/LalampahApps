package com.lalampah.app

import android.app.Application

class LalampahApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Inisialisasi library global (Dependency Injection, Logger, dsb) di sini
    }
}
