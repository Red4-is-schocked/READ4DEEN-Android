package com.read4deen.app

import android.app.Application

/** Process-wide handle to the application context, used by the stores and services. */
object Graph {
    lateinit var app: Application
}

class ReadApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Graph.app = this
        Localizer.init(this)
        Prefs.init(this)
        SecureStore.init(this)
        AppSettings.init()
        BookmarkStore.init()
        DhikrStore.init()
        ReadingState.init()
        PrayerStore.init()
    }
}
