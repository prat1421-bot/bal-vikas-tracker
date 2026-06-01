package com.pt.growthtracker.ui.compliance

import android.app.Activity
import com.pt.growthtracker.auth.ConsentManager

/**
 * Orchestrates compliance checks (like GDPR/UMP) and AdMob initialization logic.
 */
class ComplianceManager(private val activity: Activity) {

    private val consentManager = ConsentManager(activity)

    fun interface ComplianceListener {
        fun onComplianceCheckFinished(canShowAds: Boolean)
    }

    /**
     * Executes the full compliance flow.
     */
    fun checkCompliance(listener: ComplianceListener) {
        consentManager.gatherConsent { error ->
            // Even if there's an error, we proceed to check canRequestAds()
            listener.onComplianceCheckFinished(consentManager.canRequestAds())
        }
    }

    /**
     * Helper for on-demand checks.
     */
    fun canRequestAds(): Boolean = consentManager.canRequestAds()
}
