package com.pt.growthtracker

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.MobileAds
import com.pt.growthtracker.auth.ConsentManager
import java.util.concurrent.atomic.AtomicBoolean

class SplashActivity : AppCompatActivity() {

    private lateinit var consentManager: ConsentManager
    private val isMobileAdsSdkInitialized = AtomicBoolean(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        consentManager = ConsentManager(this)

        // 2. Start UMP Consent Flow
        consentManager.gatherConsent { error ->
            if (error != null) {
                Log.w("BalVikas_Prod", "Consent error: ${error.message}")
            }

            // 3. Initialize Ads ONLY after consent gathering finished
            if (consentManager.canRequestAds()) {
                initializeMobileAdsSdk()
            }

            // Move to MainActivity
            navigateToMain()
        }
    }

    private fun initializeMobileAdsSdk() {
        if (isMobileAdsSdkInitialized.getAndSet(true)) return

        // Initialize Google Mobile Ads SDK
        MobileAds.initialize(this) { status ->
            Log.d("BalVikas_Prod", "Ads SDK Init Status: $status")
        }

        // Enable Test Devices (Search Logcat for "Test Device ID" to find your hashed ID)
        val configuration = com.google.android.gms.ads.RequestConfiguration.Builder()
            // .setTestDeviceIds(listOf("YOUR_HASHED_ID_HERE")) 
            .build()
        MobileAds.setRequestConfiguration(configuration)
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
