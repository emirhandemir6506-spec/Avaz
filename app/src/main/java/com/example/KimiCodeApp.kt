package com.example

import android.app.Application
import com.example.data.database.KimiDatabase

class KimiCodeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Warm up and initialize Room SQLite Database globally
        KimiDatabase.getDatabase(this)
    }
}
