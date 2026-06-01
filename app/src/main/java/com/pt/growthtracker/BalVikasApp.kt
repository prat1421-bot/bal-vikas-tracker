package com.pt.growthtracker

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.crashlytics

class BalVikasApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // 1. Initialize Firebase Immediately
        FirebaseApp.initializeApp(this)
        
        // Ensure Crashlytics is enabled in production
        Firebase.crashlytics.setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG)
        
        // Log an app-open event
        Firebase.analytics.logEvent("app_open_init", null)
    }
}
