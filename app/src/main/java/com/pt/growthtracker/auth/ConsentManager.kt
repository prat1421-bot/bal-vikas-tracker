package com.pt.growthtracker.auth

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Handles the User Messaging Platform (UMP) consent flow for AdMob.
 * This ensures GDPR compliance before showing ads.
 */
class ConsentManager(private val activity: Activity) {

    private val consentInformation: ConsentInformation =
        UserMessagingPlatform.getConsentInformation(activity)

    /**
     * Helper interface for consent gathering callbacks.
     */
    fun interface OnConsentGatheringFinishedListener {
        fun onConsentGatheringFinished(error: FormError?)
    }

    /**
     * Standard error model for Consent gathering.
     */
    data class FormError(val errorCode: Int, val message: String)

    /**
     * Main entry point to start the consent gathering process.
     */
    fun gatherConsent(
        onConsentGatheringFinishedListener: OnConsentGatheringFinishedListener
    ) {
        val params = if (com.pt.growthtracker.BuildConfig.DEBUG) {
            // Debug settings to test outside the EEA during development
            val debugSettings = ConsentDebugSettings.Builder(activity)
                .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                .addTestDeviceHashedId("715E5927A67A47733C5F591407D52F7F")
                .build()

            ConsentRequestParameters.Builder()
                .setConsentDebugSettings(debugSettings)
                .setTagForUnderAgeOfConsent(false)
                .build()
        } else {
            // Production parameters
            ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()
        }

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.e("ConsentManager", "Error: ${formError.message}")
                        onConsentGatheringFinishedListener.onConsentGatheringFinished(
                            FormError(formError.errorCode, formError.message)
                        )
                    } else {
                        onConsentGatheringFinishedListener.onConsentGatheringFinished(null)
                    }
                }
            },
            { requestUpdateError ->
                Log.e("ConsentManager", "Request Update Error: ${requestUpdateError.message}")
                onConsentGatheringFinishedListener.onConsentGatheringFinished(
                    FormError(requestUpdateError.errorCode, requestUpdateError.message)
                )
            }
        )
    }

    /**
     * Checks if ads can be requested based on the current consent status.
     */
    fun canRequestAds(): Boolean {
        return consentInformation.canRequestAds()
    }

    /**
     * Returns whether the privacy options form (settings) should be displayed.
     */
    fun isPrivacyOptionsRequired(): Boolean {
        return consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    /**
     * Shows the privacy options form for the user to change their consent settings.
     */
    fun showPrivacyOptionsForm(
        onConsentFormDismissedListener: ConsentForm.OnConsentFormDismissedListener
    ) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity, onConsentFormDismissedListener)
    }
}
