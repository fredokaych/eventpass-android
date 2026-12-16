package com.fredokaych.eventpass

import android.app.Application
import com.fredokaych.eventpass.di.AppContainer

class EventPassApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Both values come from secrets.properties (never committed to Git).
        container = AppContainer(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY)
    }
}
