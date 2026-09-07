package com.pt.growthtracker

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.view.View
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.speech.RecognizerIntent
import android.text.Editable
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import android.text.TextWatcher
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.Firebase
import com.google.android.gms.ads.*
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.*
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.pow

/**
 * The main entry point for the Child Growth Tracker application.
 * Refactored for better modularity and separation of Parent (Patient) and Healthcare Professional (HCP) logic.
 */
class MainActivity : AppCompatActivity(), SensorEventListener {

    // region Data Models
    data class LMSData(val l: Double, val m: Double, val s: Double)
    data class Measurement(
        val date: Long,
        val childName: String,
        val weight: Double,
        val height: Double,
        val ageMonths: Int,
        val bmi: Double,
        val muac: Double? = null,
        val hc: Double? = null
    )
    data class ZResult(val value: String, val status: String, val color: Int, val sdLimits: List<Double> = emptyList())
    data class InputData(
        val name: String,
        val height: Double,
        val weight: Double,
        val ageMonths: Int,
        val totalWeeks: Int,
        val isBoy: Boolean,
        val muac: Double?,
        val hc: Double?,
        val measurementDate: Long,
        val isMetric: Boolean,
        val ageSource: String
    )
    data class ChildProfile(
        val id: String,
        val name: String,
        val dob: Long,
        val isBoy: Boolean
    )
    data class AgeSelection(val totalMonths: Int, val totalWeeks: Int, val display: String, val source: String)
    data class VoiceFields(
        val sexIsBoy: Boolean? = null,
        val dob: Calendar? = null,
        val visitDate: Calendar? = null,
        val years: Int? = null,
        val months: Int? = null,
        val weeks: Int? = null,
        val weightKg: Double? = null,
        val heightCm: Double? = null,
        val headCircumferenceCm: Double? = null,
        val muacCm: Double? = null,
        val measurementMode: String? = null
    )
    // endregion

    // region Properties
    private lateinit var prefs: SharedPreferences
    private lateinit var firebaseAnalytics: FirebaseAnalytics
    private val gson = Gson()
    private var csvFileTag: String = ""
    private var labelTag: String = ""

    private lateinit var consentManager: com.pt.growthtracker.auth.ConsentManager
    private val isMobileAdsInitializeCalled = AtomicBoolean(false)

    // UI Components - Inputs
    private lateinit var etChildName: TextInputEditText
    private lateinit var rgGender: RadioGroup
    private lateinit var dpDOB: DatePicker
    private lateinit var tilDOA: View
    private lateinit var dpDOA: DatePicker
    private lateinit var etYears: TextInputEditText
    private lateinit var etMonths: TextInputEditText
    private lateinit var etWeeks: TextInputEditText
    private lateinit var toggleUnits: MaterialButtonToggleGroup
    private lateinit var tilHeightMetric: View
    private lateinit var llHeightImperial: View
    private lateinit var tilWeightMetric: View
    private lateinit var tilWeightImperial: View
    private lateinit var etHeight: TextInputEditText
    private lateinit var etHeightFt: TextInputEditText
    private lateinit var etHeightIn: TextInputEditText
    private lateinit var etWeight: TextInputEditText
    private lateinit var etWeightLb: TextInputEditText
    private lateinit var etMUAC: TextInputEditText
    private lateinit var etHC: TextInputEditText

    // UI Components - Actions & Displays
    private lateinit var btnAnalyze: Button
    private lateinit var btnSaveTracking: Button
    private lateinit var btnReset: Button
    private lateinit var btnPrintResults: Button
    private lateinit var btnDashboard: Button
    private lateinit var btnVoiceInput: Button
    private lateinit var btnSuggestMedian: Button
    private lateinit var btnApplyVoiceFields: Button
    private lateinit var tvLiveAge: TextView
    private lateinit var tvFavChild: TextView
    private lateinit var tvVoiceStatus: TextView
    private lateinit var tvVoicePreview: TextView
    private lateinit var mainScrollView: ScrollView
    private var currentChildId: String? = null
    private var lastAnalysisInput: InputData? = null
    private var lastAnalysisResults: Map<String, ZResult>? = null

    // UI Components - Result Cards
    private lateinit var cardAgeResult: CardView
    private lateinit var tvAgeResultName: TextView
    private lateinit var tvAgeResultValue: TextView
    private lateinit var tvBMIValue: TextView
    private lateinit var tvBMIZ: TextView
    private lateinit var tvBMIStatus: TextView
    private lateinit var tvBMIRef: TextView
    private lateinit var tvStuntingZ: TextView
    private lateinit var tvStuntingStatus: TextView
    private lateinit var tvStuntingRef: TextView
    private lateinit var tvWastingZ: TextView
    private lateinit var tvWastingStatus: TextView
    private lateinit var tvWastingRef: TextView
    private lateinit var tvUnderweightZ: TextView
    private lateinit var tvUnderweightStatus: TextView
    private lateinit var tvUnderweightRef: TextView
    private lateinit var tvMUACValue: TextView
    private lateinit var tvMUACStatus: TextView
    private lateinit var tvHCZ: TextView
    private lateinit var tvHCStatus: TextView
    private lateinit var tvHCRef: TextView
    private lateinit var cardStunting: CardView
    private lateinit var cardWasting: CardView
    private lateinit var cardUnderweight: CardView
    private lateinit var cardBMI: CardView
    private lateinit var cardMUAC: CardView
    private lateinit var cardHC: CardView
    private lateinit var cardTip: CardView

    // Charts
    private lateinit var chartBMI: LineChart
    private lateinit var chartStunting: LineChart
    private lateinit var chartWasting: LineChart
    private lateinit var chartUnderweight: LineChart
    // endregion

    private var sensorManager: SensorManager? = null
    private var lastShakeTime: Long = 0
    private var shakeCount = 0
    private var currentNativeAd: NativeAd? = null
    private var bannerAdView: AdView? = null
    private var printWebView: WebView? = null
    private var measurementModeNote: String? = null
    private var pendingVoiceFields: VoiceFields? = null
    private var pendingVoiceTranscript: String = ""

    private val speechLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val spoken = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                    .orEmpty()
                handleVoiceText(spoken)
            } else {
                tvVoiceStatus.text = "Voice input cancelled. You can try again or enter values manually."
            }
        }

    private val audioPermissionLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchVoiceRecognizer()
            else tvVoiceStatus.text = "Microphone permission is needed for voice input."
        }

    companion object {
        private const val REAL_BANNER_AD_UNIT_ID = "ca-app-pub-7825764116575618/4748676633"
        private const val REAL_NATIVE_AD_UNIT_ID = "ca-app-pub-7825764116575618/8444682986"
        private const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
        private const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
        private const val PLAY_STORE_PACKAGE = "com.pt.growthtracker"
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            
            val acceleration = Math.sqrt((x * x + y * y + z * z).toDouble()) - SensorManager.GRAVITY_EARTH
            if (acceleration > 8) { 
                val now = System.currentTimeMillis()
                if (now - lastShakeTime < 1000) { 
                    shakeCount++
                    if (shakeCount >= 2) {
                        Log.d("AdInspector", "Double flick detected! Opening Ad Inspector...")
                        MobileAds.openAdInspector(this) { error ->
                            error?.let { 
                                Log.e("AdInspector", "Error: ${it.message}")
                                Toast.makeText(this, "Ad Inspector error: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                        shakeCount = 0
                    }
                } else {
                    shakeCount = 1
                }
                lastShakeTime = now
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun showAboutDialog() {
        val message = "${getString(R.string.app_name)}\n" +
                "Version 2.2\n\n" +
                "${getString(R.string.copyright_text)}\n\n" +
                "${getString(R.string.medical_disclaimer_text)}"
        
        val builder = MaterialAlertDialogBuilder(this)
            .setTitle("About Bal Vikas")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .setNegativeButton("Rate App") { _, _ -> requestAppReview() }

        if (consentManager.isPrivacyOptionsRequired()) {
            builder.setNeutralButton("Privacy Settings") { _, _ ->
                consentManager.showPrivacyOptionsForm { error ->
                    if (error != null) {
                        Toast.makeText(this, "Error showing privacy form: ${error.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        
        builder.show()
    }

    // region Lifecycle
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initSettings()
        firebaseAnalytics = Firebase.analytics
        setContentView(R.layout.activity_main)

        initViews()
        applyEdgeToEdgeInsets()
        setupListeners()
        handleUserRole()

        // --- ADMOB & UMP FLOW ---
        consentManager = com.pt.growthtracker.auth.ConsentManager(this)
        consentManager.gatherConsent { error ->
            if (error != null) {
                Log.w("AdMob", "Consent gathering failed: ${error.message}")
            }
            if (consentManager.canRequestAds()) {
                initializeMobileAdsSdk()
            }
        }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorManager?.registerListener(this, sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_NORMAL)

        askNotificationPermission()
        checkOnboarding()
    }
    // endregion

    private fun applyEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(mainScrollView) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun initializeMobileAdsSdk() {
        if (isMobileAdsInitializeCalled.getAndSet(true)) return
        MobileAds.initialize(this) { status ->
            Log.d("AdMob", "MobileAds initialized: $status")
            runOnUiThread { loadAds() }
        }
    }

    private fun loadAds() {
        if (!consentManager.canRequestAds()) return
        loadBottomBannerAd()
        loadNativeAd()
    }

    private fun loadBottomBannerAd() {
        val container = findViewById<FrameLayout>(R.id.adBannerContainer) ?: return
        container.post {
            if (!consentManager.canRequestAds()) return@post
            val widthPx = if (container.width > 0) container.width else resources.displayMetrics.widthPixels
            val adWidthDp = (widthPx / resources.displayMetrics.density).toInt().coerceAtLeast(320)
            val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this, adWidthDp)

            bannerAdView?.destroy()
            val banner = AdView(this).apply {
                adUnitId = if (BuildConfig.DEBUG) TEST_BANNER_AD_UNIT_ID else REAL_BANNER_AD_UNIT_ID
                setAdSize(adSize)
                adListener = object : AdListener() {
                    override fun onAdImpression() {
                        logSafeEvent("ad_shown", Bundle().apply { putString("format", "banner") })
                    }

                    override fun onAdClicked() {
                        logSafeEvent("ad_clicked", Bundle().apply { putString("format", "banner") })
                    }

                    override fun onAdLoaded() {
                        container.visibility = View.VISIBLE
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        container.visibility = View.GONE
                        Log.e("AdMob", "Banner Ad failed: ${error.code} ${error.message}")
                    }
                }
            }
            bannerAdView = banner
            container.removeAllViews()
            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.CENTER
            )
            container.addView(banner, params)
            banner.loadAd(AdRequest.Builder().build())
        }
    }

    private fun loadNativeAd() {
        val adContainer = findViewById<FrameLayout>(R.id.adContainerInline) ?: return
        
        val nativeUnitId = if (BuildConfig.DEBUG) TEST_NATIVE_AD_UNIT_ID else REAL_NATIVE_AD_UNIT_ID
        val adLoader = AdLoader.Builder(this, nativeUnitId)
            .forNativeAd { nativeAd ->
                currentNativeAd?.destroy()
                currentNativeAd = nativeAd
                val adView = layoutInflater.inflate(R.layout.layout_native_ad, null) as NativeAdView
                populateNativeAdView(nativeAd, adView)
                adContainer.removeAllViews()
                adContainer.addView(adView)
            }
            .withAdListener(object : AdListener() {
                override fun onAdImpression() {
                    logSafeEvent("ad_shown", Bundle().apply { putString("format", "native_inline") })
                }

                override fun onAdClicked() {
                    logSafeEvent("ad_clicked", Bundle().apply { putString("format", "native_inline") })
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e("AdMob", "Native Ad failed: ${error.message}")
                }
            })
            .build()

        adLoader.loadAd(AdRequest.Builder().build())
    }

    private fun populateNativeAdView(nativeAd: NativeAd, adView: NativeAdView) {
        adView.headlineView = adView.findViewById(R.id.ad_headline)
        adView.bodyView = adView.findViewById(R.id.ad_body)
        adView.callToActionView = adView.findViewById(R.id.ad_call_to_action)
        adView.iconView = adView.findViewById(R.id.ad_app_icon)
        adView.mediaView = adView.findViewById(R.id.ad_media)

        (adView.headlineView as TextView).text = nativeAd.headline
        nativeAd.mediaContent?.let { adView.mediaView?.setMediaContent(it) }

        if (nativeAd.body == null) {
            adView.bodyView?.visibility = View.INVISIBLE
        } else {
            adView.bodyView?.visibility = View.VISIBLE
            (adView.bodyView as TextView).text = nativeAd.body
        }

        if (nativeAd.callToAction == null) {
            adView.callToActionView?.visibility = View.INVISIBLE
        } else {
            adView.callToActionView?.visibility = View.VISIBLE
            (adView.callToActionView as Button).text = nativeAd.callToAction
        }

        if (nativeAd.icon == null) {
            adView.iconView?.visibility = View.GONE
        } else {
            (adView.iconView as ImageView).setImageDrawable(nativeAd.icon?.drawable)
            adView.iconView?.visibility = View.VISIBLE
        }

        adView.setNativeAd(nativeAd)
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager?.unregisterListener(this)
        bannerAdView?.destroy()
        currentNativeAd?.destroy()
        printWebView?.destroy()
    }

    // region Initialization
    private fun checkOnboarding() {
        val shown = prefs.getBoolean("onboarding_shown_v2", false)
        if (!shown) {
            showMinimumLegalOnboarding()
        }
    }

    private fun showMinimumLegalOnboarding() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Privacy & Medical Disclaimer")
            .setMessage(
                "Privacy: Measurements entered in the app stay on this device. The app uses Google AdMob/UMP for advertising and consent where required.\n\n" +
                    "Medical disclaimer: Bal Vikas provides WHO growth reference calculations for information and screening support only. It is not a diagnosis, treatment plan, or substitute for advice from a qualified healthcare professional.\n\n" +
                    "By continuing, you acknowledge this privacy notice and medical disclaimer."
            )
            .setPositiveButton("I Agree") { _, _ ->
                prefs.edit()
                    .putBoolean("onboarding_shown_v2", true)
                    .putBoolean("first_run", false)
                    .putString("user_role", "hc_prof")
                    .apply()
            }
            .setCancelable(false)
            .show()
    }

    private fun showOnboardingDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.onboarding_title)
            .setIcon(R.drawable.ic_launcher_foreground)
            .setMessage("Your comprehensive tool for monitoring child growth according to WHO standards.")
            .setPositiveButton("Next") { _, _ -> showOnboardingHowItWorks() }
            .setCancelable(false)
            .show()
    }

    private fun showOnboardingHowItWorks() {
        MaterialAlertDialogBuilder(this)
            .setTitle("How it Works")
            .setMessage("• Enter child metrics (Height, Weight, Age).\n" +
                    "• Bal Vikas calculates Z-Scores and determines growth status.\n" +
                    "• View detailed reference ranges for every indicator.\n" +
                    "• Track brain development and nutritional status instantly.")
            .setPositiveButton("Next") { _, _ -> showOnboardingIndicatorGuide() }
            .setNegativeButton("Back") { _, _ -> showOnboardingDialog() }
            .show()
    }

    private fun showOnboardingIndicatorGuide() {
        val view = layoutInflater.inflate(R.layout.dialog_onboarding_indicator_guide, null)
        val btnDownload = view.findViewById<View>(R.id.btnDownloadChart)
        btnDownload?.setOnClickListener {
            saveImageToGallery(R.drawable.guide_indicators, "WHO_Growth_Indicator_Guide.png")
        }

        MaterialAlertDialogBuilder(this)
            .setView(view)
            .setPositiveButton("Next") { _, _ -> showOnboardingZones() }
            .setNegativeButton("Back") { _, _ -> showOnboardingHowItWorks() }
            .show()
    }

    private fun showOnboardingZones() {
        val message = SpannableString("Understand the results at a glance:\n\n" +
                "• GREEN: Normal Range\n" +
                "• YELLOW: Moderate Concern (requires attention)\n" +
                "• RED: Severe Concern (consult a professional)\n" +
                "• BLUE: Tall / Very Tall range")
        
        val zones = listOf("GREEN" to "#22C55E", "YELLOW" to "#F59E0B", "RED" to "#EF4444", "BLUE" to "#3B82F6")
        zones.forEach { (text, color) ->
            val start = message.indexOf(text)
            if (start != -1) {
                message.setSpan(ForegroundColorSpan(Color.parseColor(color)), start, start + text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Growth Zones")
            .setMessage(message)
            .setPositiveButton("Next") { _, _ -> showOnboardingPrivacy() }
            .setNegativeButton("Back") { _, _ -> showOnboardingIndicatorGuide() }
            .show()
    }

    private fun showOnboardingPrivacy() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Privacy Policy")
            .setMessage("• Your data stays on your device. We operate entirely offline.\n" +
                    "• We use AdMob for non-personalized advertising to keep the app free.\n" +
                    "• No medical data or personal identification is shared with third parties.")
            .setPositiveButton("Next") { _, _ -> showOnboardingMedical() }
            .setNegativeButton("Back") { _, _ -> showOnboardingZones() }
            .show()
    }

    private fun showOnboardingMedical() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Medical Disclaimer")
            .setMessage("This app is for informational purposes only. It is NOT a substitute for professional medical advice, diagnosis, or treatment. Always consult with a qualified healthcare provider for clinical decisions.")
            .setPositiveButton("I Agree") { _, _ ->
                prefs.edit().putBoolean("onboarding_shown_v2", true).apply()
            }
            .setNegativeButton("Back") { _, _ -> showOnboardingPrivacy() }
            .setCancelable(false)
            .show()
    }

    private fun initSettings() {
        prefs = getSharedPreferences("growth_tracker_prefs", Context.MODE_PRIVATE)
        if (!prefs.contains("dark_mode")) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        } else {
            val isDarkMode = prefs.getBoolean("dark_mode", false)
            AppCompatDelegate.setDefaultNightMode(if (isDarkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        }
    }

    private fun initViews() {
        // Inputs
        etChildName = findViewById(R.id.etChildName)
        rgGender = findViewById(R.id.rgGender)
        dpDOB = findViewById(R.id.dpDOB)
        tilDOA = findViewById(R.id.tilDOA)
        dpDOA = findViewById(R.id.dpDOA)
        etYears = findViewById(R.id.etYears)
        etMonths = findViewById(R.id.etMonths)
        etWeeks = findViewById(R.id.etWeeks)
        toggleUnits = findViewById(R.id.toggleUnits)
        tilHeightMetric = findViewById(R.id.tilHeightMetric)
        llHeightImperial = findViewById(R.id.llHeightImperial)
        tilWeightMetric = findViewById(R.id.tilWeightMetric)
        tilWeightImperial = findViewById(R.id.tilWeightImperial)
        etHeight = findViewById(R.id.etHeight)
        etHeightFt = findViewById(R.id.etHeightFt)
        etHeightIn = findViewById(R.id.etHeightIn)
        etWeight = findViewById(R.id.etWeight)
        etWeightLb = findViewById(R.id.etWeightLb)
        etMUAC = findViewById(R.id.etMUAC)
        etHC = findViewById(R.id.etHC)

        etMonths.filters = arrayOf(InputFilter { source, start, end, dest, dstart, dend ->
            try {
                val input = (dest.subSequence(0, dstart).toString() + source.subSequence(start, end) + dest.subSequence(dend, dest.length)).toInt()
                if (input in 0..11) null else ""
            } catch (e: NumberFormatException) { "" }
        })

        btnAnalyze = findViewById(R.id.btnAnalyze)
        btnSaveTracking = findViewById(R.id.btnSaveTracking)
        btnReset = findViewById(R.id.btnReset)
        btnPrintResults = findViewById(R.id.btnPrintResults)
        btnDashboard = findViewById(R.id.btnDashboard)
        btnVoiceInput = findViewById(R.id.btnVoiceInput)
        btnSuggestMedian = findViewById(R.id.btnSuggestMedian)
        btnApplyVoiceFields = findViewById(R.id.btnApplyVoiceFields)
        tvLiveAge = findViewById(R.id.tvLiveAge)
        tvFavChild = findViewById(R.id.tvFavChild)
        tvVoiceStatus = findViewById(R.id.tvVoiceStatus)
        tvVoicePreview = findViewById(R.id.tvVoicePreview)
        mainScrollView = findViewById(R.id.mainScrollView)

        cardAgeResult = findViewById(R.id.cardAgeResult)
        tvAgeResultName = findViewById(R.id.tvAgeResultName)
        tvAgeResultValue = findViewById(R.id.tvAgeResultValue)
        
        tvBMIValue = findViewById(R.id.tvBMIValue)
        tvBMIZ = findViewById(R.id.tvBMIZ)
        tvBMIStatus = findViewById(R.id.tvBMIStatus)
        tvBMIRef = findViewById(R.id.tvBMIRef)
        tvStuntingZ = findViewById(R.id.tvStuntingZ)
        tvStuntingStatus = findViewById(R.id.tvStuntingStatus)
        tvStuntingRef = findViewById(R.id.tvStuntingRef)
        tvWastingZ = findViewById(R.id.tvWastingZ)
        tvWastingStatus = findViewById(R.id.tvWastingStatus)
        tvWastingRef = findViewById(R.id.tvWastingRef)
        tvUnderweightZ = findViewById(R.id.tvUnderweightZ)
        tvUnderweightStatus = findViewById(R.id.tvUnderweightStatus)
        tvUnderweightRef = findViewById(R.id.tvUnderweightRef)
        tvMUACValue = findViewById(R.id.tvMUACValue)
        tvMUACStatus = findViewById(R.id.tvMUACStatus)
        tvHCZ = findViewById(R.id.tvHCZ)
        tvHCStatus = findViewById(R.id.tvHCStatus)
        tvHCRef = findViewById(R.id.tvHCRef)

        cardStunting = findViewById(R.id.cardStunting)
        cardWasting = findViewById(R.id.cardWasting)
        cardUnderweight = findViewById(R.id.cardUnderweight)
        cardBMI = findViewById(R.id.cardBMI)
        cardMUAC = findViewById(R.id.cardMUAC)
        cardHC = findViewById(R.id.cardHC)
        cardTip = findViewById(R.id.cardTip)

        chartBMI = findViewById(R.id.chartBMI)
        chartStunting = findViewById(R.id.chartStunting)
        chartWasting = findViewById(R.id.chartWasting)
        chartUnderweight = findViewById(R.id.chartUnderweight)
    }

    private fun setupListeners() {
        findViewById<View>(R.id.btnThemeToggleContainer)?.setOnClickListener { toggleTheme() }
        findViewById<View>(R.id.btnChangeRole)?.setOnClickListener { 
            if (isParentRole()) showChildSelector() else showOnboarding() 
        }
        findViewById<View>(R.id.btnAbout)?.setOnClickListener { showAboutDialog() }

        findViewById<View>(R.id.tvHeaderTitle)?.setOnLongClickListener {
            MobileAds.openAdInspector(this) { error ->
                error?.let { 
                    Log.e("AdInspector", "Error: ${it.message}")
                    Toast.makeText(this, "Ad Inspector error: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            }
            true
        }

        btnAnalyze.setOnClickListener { performAnalysis() }
        btnReset.setOnClickListener { resetUI() }
        btnPrintResults.setOnClickListener { showDetailedReport() }
        btnVoiceInput.setOnClickListener { startVoiceInput() }
        btnApplyVoiceFields.setOnClickListener { applyPendingVoiceFields() }
        btnSuggestMedian.setOnClickListener { suggestMedianValues() }
        btnDashboard?.setOnClickListener { showDashboard() }
        addMedianVisibilityWatchers()
        updateMedianButtonVisibility()

        val onDateChangedListener = DatePicker.OnDateChangedListener { _, _, _, _ -> updateLiveAge() }
        dpDOB.init(dpDOB.year, dpDOB.month, dpDOB.dayOfMonth, onDateChangedListener)
        dpDOA.init(dpDOA.year, dpDOA.month, dpDOA.dayOfMonth, onDateChangedListener)

        rgGender.setOnCheckedChangeListener { _, _ -> updateLiveAge() }
        toggleUnits.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                handleUnitToggle(checkedId == R.id.btnMetric)
                updateMedianButtonVisibility()
            }
        }

        findViewById<View>(R.id.llResWho)?.setOnClickListener { openUrl("https://www.who.int/tools/child-growth-standards/standards") }
        findViewById<View>(R.id.llResNutrition)?.setOnClickListener { openUrl("https://www.who.int/health-topics/nutrition") }
        findViewById<View>(R.id.llResMilestones)?.setOnClickListener { openUrl("https://www.cdc.gov/ncbddd/actearly/milestones/") }
        findViewById<View>(R.id.llResEdd)?.setOnClickListener { openUrl("https://play.google.com/store/apps/details?id=com.pt.edd") }
        findViewById<View>(R.id.llResWebTools)?.setOnClickListener { openUrl("https://sites.google.com/view/partapthakur/excel-to-csv-batch-converter?authuser=0") }
        findViewById<View>(R.id.llResPrivacy)?.setOnClickListener { openUrl("https://sites.google.com/view/partapthakur/growth-tracker-0-to-19?authuser=0") }
    }
    // endregion

    // region Role Management
    private fun handleUserRole() {
        val currentRole = prefs.getString("user_role", "")
        if (currentRole == "parent") {
            prefs.edit().putString("user_role", "hc_prof").apply()
            Toast.makeText(this, "Parent mode switching to Professional mode.", Toast.LENGTH_SHORT).show()
        }

        initProfessionalRole()
        tvLiveAge.visibility = View.VISIBLE
        updateLiveAge()
    }

    private fun initProfessionalRole() {
        etChildName.isEnabled = true
        dpDOB.isEnabled = true
        for (i in 0 until rgGender.childCount) rgGender.getChildAt(i).isEnabled = true
        tilDOA.visibility = View.GONE
        tvFavChild.visibility = View.GONE
    }
    // endregion

    // region Voice, Rating, Median Suggestions
    private fun startVoiceInput() {
        logSafeEvent("voice_input_started")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        ) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            launchVoiceRecognizer()
        }
    }

    private fun launchVoiceRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak child details")
        }
        try {
            tvVoiceStatus.text = "Listening for child details..."
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            tvVoiceStatus.text = "Voice input is not available on this device. Please type values manually."
        }
    }

    private fun handleVoiceText(spoken: String) {
        val fields = parseVoiceFields(spoken)
        val detected = voiceDetectedFields(fields)

        pendingVoiceTranscript = spoken
        pendingVoiceFields = if (detected.isEmpty()) null else fields
        tvVoicePreview.visibility = View.VISIBLE
        tvVoicePreview.text = voicePreviewText(spoken, fields)
        btnApplyVoiceFields.visibility = View.VISIBLE

        tvVoiceStatus.text = if (detected.isEmpty()) {
            "Heard voice input, but no confident values were detected. Edit the review box, then tap Fill checked values."
        } else {
            "Please check or edit the detected values below, then tap Fill checked values."
        }
    }

    private fun applyPendingVoiceFields() {
        val editedText = tvVoicePreview.text?.toString().orEmpty()
        val correctedFields = parseVoiceFields(editedText)
        val correctedDetected = voiceDetectedFields(correctedFields)
        val fields = if (correctedDetected.isNotEmpty()) correctedFields else pendingVoiceFields ?: run {
            tvVoiceStatus.text = "No checked voice values are ready to fill."
            return
        }
        val filled = mutableListOf<String>()

        fields.sexIsBoy?.let {
            rgGender.check(if (it) R.id.rbBoy else R.id.rbGirl)
            filled += "sex"
        }
        fields.dob?.let {
            dpDOB.updateDate(it.get(Calendar.YEAR), it.get(Calendar.MONTH), it.get(Calendar.DAY_OF_MONTH))
            filled += "DOB"
        }
        fields.visitDate?.let {
            dpDOA.updateDate(it.get(Calendar.YEAR), it.get(Calendar.MONTH), it.get(Calendar.DAY_OF_MONTH))
            filled += "visit date"
        }
        fields.years?.let { etYears.setText(it.toString()); filled += "age years" }
        fields.months?.let { etMonths.setText(it.coerceIn(0, 11).toString()); filled += "age months" }
        fields.weeks?.let { etWeeks.setText(it.coerceIn(0, 52).toString()); filled += "age weeks" }
        fields.weightKg?.let { etWeight.setText(formatNumber(it, 2)); filled += "weight" }
        fields.heightCm?.let { etHeight.setText(formatNumber(it, 1)); filled += "height/length" }
        fields.headCircumferenceCm?.let { etHC.setText(formatNumber(it, 1)); filled += "head circumference" }
        fields.muacCm?.let { etMUAC.setText(formatNumber(it, 1)); filled += "MUAC" }
        fields.measurementMode?.let { measurementModeNote = it; filled += "measurement mode" }

        val heard = editedText.ifBlank { pendingVoiceTranscript }
        updateLiveAge()
        updateMedianButtonVisibility()
        btnApplyVoiceFields.visibility = View.GONE
        pendingVoiceFields = null
        pendingVoiceTranscript = ""
        tvVoicePreview.text = if (heard.isBlank()) {
            "Voice values filled: ${filled.joinToString(", ")}. Please correct any field manually if needed."
        } else {
            "Applied from review box:\n$heard\n\nVoice values filled: ${filled.joinToString(", ")}."
        }

        tvVoiceStatus.text = if (filled.isEmpty()) {
            "No checked voice values were filled."
        } else {
            logSafeEvent("voice_input_parsed", Bundle().apply {
                putInt("field_count", filled.size)
                putString("fields", filled.joinToString(","))
            })
            "Voice filled: ${filled.joinToString(", ")}."
        }
    }

    private fun voicePreviewText(spoken: String, fields: VoiceFields): String {
        val rows = voiceDetectedFields(fields)
        if (rows.isEmpty()) {
            return "No confident values detected.\nTry typing corrections here, for example:\nSex: Boy\nDOB: 12/05/2021\nWeight: 14.2 kg\nHeight: 98 cm\nMUAC: 13 cm"
        }
        return buildString {
            append("Edit detected values if needed:\n")
            rows.forEach { append(it).append('\n') }
        }.trimEnd()
    }

    private fun voiceDetectedFields(fields: VoiceFields): List<String> {
        val rows = mutableListOf<String>()
        fields.sexIsBoy?.let { rows += "Sex: ${if (it) "Boy" else "Girl"}" }
        fields.dob?.let { rows += "DOB: ${formatCalendarDate(it)}" }
        fields.visitDate?.let { rows += "Visit date: ${formatCalendarDate(it)}" }
        fields.years?.let { rows += "Age years: $it" }
        fields.months?.let { rows += "Age months: ${it.coerceIn(0, 11)}" }
        fields.weeks?.let { rows += "Age weeks: ${it.coerceIn(0, 52)}" }
        fields.weightKg?.let { rows += "Weight: ${formatNumber(it, 2)} kg" }
        fields.heightCm?.let { rows += "Length/height: ${formatNumber(it, 1)} cm" }
        fields.headCircumferenceCm?.let { rows += "Head circumference: ${formatNumber(it, 1)} cm" }
        fields.muacCm?.let { rows += "MUAC: ${formatNumber(it, 1)} cm" }
        fields.measurementMode?.let { rows += "Measurement mode: $it" }
        return rows
    }

    private fun parseVoiceFields(raw: String): VoiceFields {
        val text = normalizeSpeech(raw)
        return VoiceFields(
            sexIsBoy = when {
                Regex("\\b(boy|male)\\b").containsMatchIn(text) -> true
                Regex("\\b(girl|female)\\b").containsMatchIn(text) -> false
                else -> null
            },
            dob = extractDate(text, listOf("date of birth", "birth date", "dob", "born")),
            visitDate = extractDate(text, listOf("visit date", "assessment date", "measurement date", "date of assessment")),
            years = (extractNumberAfter(text, listOf("age years", "years", "year", "age"), listOf("year", "years", "yr", "yrs"))
                ?: extractNumberBeforeUnit(text, listOf("year", "years", "yr", "yrs")))?.toInt(),
            months = (extractNumberAfter(text, listOf("age months", "months", "month"), listOf("month", "months"))
                ?: extractNumberBeforeUnit(text, listOf("month", "months")))?.toInt(),
            weeks = (extractNumberAfter(text, listOf("age weeks", "weeks", "week"), listOf("week", "weeks"))
                ?: extractNumberBeforeUnit(text, listOf("week", "weeks")))?.toInt(),
            weightKg = extractNumberAfter(text, listOf("weight", "weighs", "wt"), listOf("kg", "kilogram", "kilograms", "kilo", "kilos")),
            heightCm = extractNumberAfter(text, listOf("height", "length", "ht"), listOf("cm", "centimeter", "centimeters")),
            headCircumferenceCm = extractNumberAfter(text, listOf("head circumference", "hc", "head circ"), listOf("cm", "centimeter", "centimeters")),
            muacCm = extractNumberAfter(text, listOf("muac", "mid upper arm", "arm circumference"), listOf("cm", "centimeter", "centimeters")),
            measurementMode = when {
                Regex("\\b(recumbent|lying|length)\\b").containsMatchIn(text) -> "length"
                Regex("\\b(standing|height)\\b").containsMatchIn(text) -> "height"
                else -> null
            }
        )
    }

    private fun normalizeSpeech(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace("slash", "/")
            .replace("dash", "/")
            .replace("hyphen", "/")
            .replace("date-of-birth", "date of birth")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun extractDate(text: String, labels: List<String>): Calendar? {
        labels.forEach { label ->
            val match = Regex("\\b${Regex.escape(label)}\\b\\s*(?:is|=|:)?\\s*([^,.;]+)").find(text) ?: return@forEach
            parseDatePhrase(match.groupValues[1])?.let { return it }
        }
        return null
    }

    private fun parseDatePhrase(phrase: String): Calendar? {
        Regex("(\\d{1,2})\\s*/\\s*(\\d{1,2})\\s*/\\s*(\\d{2,4})").find(phrase)?.let {
            return makeDate(it.groupValues[1].toInt(), it.groupValues[2].toInt(), normalizeYear(it.groupValues[3].toInt()))
        }

        val tokens = phrase.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.size < 3) return null
        val dayRead = readNumber(tokens, 0) ?: return null
        val monthIndex = dayRead.nextIndex
        val month = parseMonth(tokens.getOrNull(monthIndex) ?: "") ?: readNumber(tokens, monthIndex)?.value?.toInt()
        if (month == null) return null
        val yearStart = if (parseMonth(tokens.getOrNull(monthIndex) ?: "") != null) monthIndex + 1 else (readNumber(tokens, monthIndex)?.nextIndex ?: monthIndex + 1)
        val year = parseYear(tokens.drop(yearStart)) ?: return null
        return makeDate(dayRead.value.toInt(), month, year)
    }

    private fun makeDate(day: Int, month: Int, year: Int): Calendar? {
        if (day !in 1..31 || month !in 1..12 || year !in 2000..2099) return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
    }

    private fun parseMonth(token: String): Int? {
        val key = token.take(3)
        return listOf("jan","feb","mar","apr","may","jun","jul","aug","sep","oct","nov","dec").indexOf(key).takeIf { it >= 0 }?.plus(1)
    }

    private fun parseYear(tokens: List<String>): Int? {
        if (tokens.isEmpty()) return null
        tokens.first().toIntOrNull()?.let { return normalizeYear(it) }
        if (tokens.size >= 3 && tokens[0] == "twenty" && tokens[1] == "twenty") {
            numberWords[tokens[2]]?.let { return 2020 + it }
        }
        if (tokens.size >= 2 && tokens[0] == "twenty") {
            numberWords[tokens[1]]?.let { return 2020 + it }
        }
        if (tokens.size >= 3 && tokens[0] == "two" && tokens[1] == "thousand") {
            if (tokens.size >= 4 && tokens[2] == "twenty") {
                numberWords[tokens[3]]?.let { return 2020 + it }
            }
            numberWords[tokens[2]]?.let { return 2000 + it }
        }
        return null
    }

    private fun normalizeYear(year: Int): Int = if (year < 100) 2000 + year else year

    private fun extractNumberAfter(text: String, labels: List<String>, units: List<String>): Double? {
        labels.forEach { label ->
            Regex("\\b${Regex.escape(label)}\\b\\s*(?:is|=|:)?\\s*([^\\n,;]+)").find(text)?.let { match ->
                val tokens = match.groupValues[1].split(Regex("\\s+")).filter { it.isNotBlank() }
                for (i in tokens.indices.take(8)) {
                    val read = readNumber(tokens, i)
                    if (read != null) {
                        val next = tokens.getOrNull(read.nextIndex)?.trim(',', '.', ';')
                        if (units.isEmpty() || next == null || next in units || read.value > 0) return read.value
                    }
                }
            }
        }
        return null
    }

    private fun extractNumberBeforeUnit(text: String, units: List<String>): Double? {
        val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        for (i in tokens.indices) {
            val read = readNumber(tokens, i) ?: continue
            val next = tokens.getOrNull(read.nextIndex)?.trim(',', '.', ';')
            if (next in units) return read.value
        }
        return null
    }

    private data class NumberRead(val value: Double, val nextIndex: Int)

    private val numberWords = mapOf(
        "zero" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
        "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14,
        "fifteen" to 15, "sixteen" to 16, "seventeen" to 17, "eighteen" to 18,
        "nineteen" to 19, "twenty" to 20, "thirty" to 30, "forty" to 40,
        "fifty" to 50, "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
    )

    private fun readNumber(tokens: List<String>, start: Int): NumberRead? {
        val first = tokens.getOrNull(start)?.trim(',', '.', ';') ?: return null
        first.toDoubleOrNull()?.let { value ->
            if (tokens.getOrNull(start + 1) == "point") {
                val decimalToken = tokens.getOrNull(start + 2)
                val decimal = decimalToken?.toIntOrNull() ?: decimalToken?.let { numberWords[it] }
                if (decimal != null) return NumberRead("${value.toInt()}.$decimal".toDouble(), start + 3)
            }
            return NumberRead(value, start + 1)
        }
        var total = 0
        var index = start
        var consumed = false
        while (index < tokens.size) {
            val token = tokens[index].trim(',', '.', ';')
            if (token == "point") {
                val decimals = mutableListOf<Int>()
                var decimalIndex = index + 1
                while (decimalIndex < tokens.size) {
                    val digit = tokens[decimalIndex].toIntOrNull() ?: numberWords[tokens[decimalIndex]]
                    if (digit == null || digit !in 0..9) break
                    decimals += digit
                    decimalIndex++
                }
                if (consumed && decimals.isNotEmpty()) {
                    return NumberRead("$total.${decimals.joinToString("")}".toDouble(), decimalIndex)
                }
                break
            }
            val value = numberWords[token] ?: break
            total += value
            consumed = true
            index++
            if (index < tokens.size && tokens[index] == "point") continue
            val nextValue = if (index < tokens.size) numberWords[tokens[index]] else null
            if (value >= 20 && nextValue != null && nextValue in 1..9) continue
            if (value < 20) break
        }
        return if (consumed) NumberRead(total.toDouble(), index) else null
    }

    private fun addMedianVisibilityWatchers() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateMedianButtonVisibility()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        }
        listOf(etHeight, etHeightFt, etHeightIn, etWeight, etWeightLb, etMUAC, etHC).forEach {
            it.addTextChangedListener(watcher)
        }
    }

    private fun updateMedianButtonVisibility() {
        btnSuggestMedian.visibility = View.GONE
    }

    private fun suggestMedianValues() {
        val age = resolveAge() ?: run {
            Toast.makeText(this, "Enter DOB or manual age before suggesting WHO median values.", Toast.LENGTH_LONG).show()
            return
        }
        if (age.totalMonths == 0 && age.totalWeeks == 0 && etYears.text.isNullOrBlank() && etMonths.text.isNullOrBlank() && etWeeks.text.isNullOrBlank()) {
            Toast.makeText(this, "Enter DOB or age first. Median suggestions need age and sex.", Toast.LENGTH_LONG).show()
            return
        }
        val isBoy = rgGender.checkedRadioButtonId == R.id.rbBoy
        val engine = com.pt.growthtracker.domain.GrowthDataEngine
        val suggestions = linkedMapOf<TextInputEditText, Pair<String, String>>()
        engine.analyzeChildMetrics(this, "STUNTING", isBoy, age.totalMonths, age.totalWeeks, 0.0).sdLimits.getOrNull(3)?.let {
            suggestions[etHeight] = "Height/length" to formatNumber(it, 1)
        }
        engine.analyzeChildMetrics(this, "UNDERWEIGHT", isBoy, age.totalMonths, age.totalWeeks, 0.0).sdLimits.getOrNull(3)?.let {
            suggestions[etWeight] = "Weight" to formatNumber(it, 2)
        }
        if (age.totalMonths <= 60) {
            engine.analyzeChildMetrics(this, "HEAD_CIRC", isBoy, age.totalMonths, age.totalWeeks, 0.0).sdLimits.getOrNull(3)?.let {
                suggestions[etHC] = "Head circumference" to formatNumber(it, 1)
            }
        }
        if (suggestions.isEmpty()) {
            Toast.makeText(this, "No WHO median suggestion is available for this age route.", Toast.LENGTH_LONG).show()
            return
        }
        val existing = suggestions.filterKeys { !it.text.isNullOrBlank() }
        val apply: () -> Unit = {
            val filled = mutableListOf<String>()
            suggestions.forEach { (field, pair) ->
                field.setText(pair.second)
                filled += "${pair.first} ${pair.second}"
            }
            updateMedianButtonVisibility()
            Toast.makeText(this, "Suggested WHO median: ${filled.joinToString(", ")}", Toast.LENGTH_LONG).show()
        }
        if (existing.isNotEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Replace entered values?")
                .setMessage("WHO median suggestions will replace existing ${existing.values.joinToString { it.first }} fields. Continue?")
                .setPositiveButton("Replace") { _, _ -> apply() }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            apply()
        }
    }

    private fun requestAppReview() {
        logSafeEvent("rating_prompt_shown")
        prefs.edit().putLong("last_rating_prompt_time", System.currentTimeMillis()).apply()
        openPlayStoreListing()
    }

    private fun openPlayStoreListing() {
        openUrl("market://details?id=$PLAY_STORE_PACKAGE")
    }

    private fun logSafeEvent(name: String, bundle: Bundle = Bundle()) {
        firebaseAnalytics.logEvent(name, bundle)
    }
    // endregion

    // region Analysis Logic
    private fun performAnalysis() {
        val input = collectInputData() ?: return
        logSafeEvent("calculation_performed", Bundle().apply {
            putString("age_band", ageBand(input.ageMonths))
            putString("sex", if (input.isBoy) "boy" else "girl")
            putString("age_source", input.ageSource)
        })
        
        cardAgeResult.visibility = View.VISIBLE
        tvAgeResultName.text = input.name
        tvAgeResultValue.text = getString(R.string.age_result_format, input.ageMonths / 12, input.ageMonths % 12, input.ageMonths) + " (${input.totalWeeks} weeks)"

        val results = calculateZScores(input)
        btnPrintResults.visibility = View.VISIBLE
        lastAnalysisInput = input
        lastAnalysisResults = results

        results["stunting"]?.let {
            cardStunting.visibility = View.VISIBLE
            tvStuntingZ.text = it.value
            tvStuntingStatus.text = it.status
            tvStuntingStatus.background.setTint(it.color)
            tvStuntingRef.text = ""
            populateMainCutoffBar(findViewById(R.id.refBarStunting), it.sdLimits, "STUNTING")
        }
        results["wasting"]?.let {
            cardWasting.visibility = View.VISIBLE
            tvWastingZ.text = it.value
            tvWastingStatus.text = it.status
            tvWastingStatus.background.setTint(it.color)
            tvWastingRef.text = ""
            populateMainCutoffBar(findViewById(R.id.refBarWasting), it.sdLimits, "WASTING")
        }
        results["underweight"]?.let {
            cardUnderweight.visibility = View.VISIBLE
            tvUnderweightZ.text = it.value
            tvUnderweightStatus.text = it.status
            tvUnderweightStatus.background.setTint(it.color)
            tvUnderweightRef.text = ""
            populateMainCutoffBar(findViewById(R.id.refBarUnderweight), it.sdLimits, "UNDERWEIGHT")
        }
        results["bmi"]?.let {
            cardBMI.visibility = View.VISIBLE
            tvBMIValue.text = "Body Mass Index"
            tvBMIZ.text = it.value
            tvBMIStatus.text = it.status
            tvBMIStatus.background.setTint(it.color)
            tvBMIRef.text = ""
            populateMainCutoffBar(findViewById(R.id.refBarBMI), it.sdLimits, "BMI")
        }
        results["muac"]?.let {
            cardMUAC.visibility = View.VISIBLE
            tvMUACValue.text = it.value
            tvMUACStatus.text = it.status
            tvMUACStatus.background.setTint(it.color)
        }
        results["hc"]?.let {
            cardHC.visibility = View.VISIBLE
            tvHCZ.text = it.value
            tvHCStatus.text = it.status
            tvHCStatus.background.setTint(it.color)
            tvHCRef.text = ""
            populateMainCutoffBar(findViewById(R.id.refBarHC), it.sdLimits, "HEAD_CIRC")
        }

        showResultsPopUp(input.name, input.ageMonths, input.totalWeeks, results, "", false)
    }

    private fun collectInputData(): InputData? {
        val isMetric = toggleUnits.checkedButtonId == R.id.btnMetric
        val name = etChildName.text.toString().trim().ifEmpty { "Child" }
        val height: Double? = if (isMetric) etHeight.text.toString().toDoubleOrNull() else (etHeightFt.text.toString().toDoubleOrNull() ?: 0.0) * 30.48 + (etHeightIn.text.toString().toDoubleOrNull() ?: 0.0) * 2.54
        val weight: Double? = if (isMetric) etWeight.text.toString().toDoubleOrNull() else etWeightLb.text.toString().toDoubleOrNull()?.let { it * 0.453592 }
        val age = resolveAge()

        if (height == null || weight == null || height <= 0 || age == null || age.totalMonths < 0) {
            Toast.makeText(this, getString(R.string.input_error), Toast.LENGTH_SHORT).show()
            return null
        }
        val doa = Calendar.getInstance().apply { set(dpDOA.year, dpDOA.month, dpDOA.dayOfMonth) }
        return InputData(name, height, weight, age.totalMonths, age.totalWeeks, rgGender.checkedRadioButtonId == R.id.rbBoy, etMUAC.text.toString().toDoubleOrNull(), etHC.text.toString().toDoubleOrNull(), doa.timeInMillis, isMetric, age.source)
    }

    private fun calculateZScores(input: InputData): Map<String, ZResult> {
        val results = mutableMapOf<String, ZResult>()
        val engine = com.pt.growthtracker.domain.GrowthDataEngine
        results["stunting"] = engine.analyzeChildMetrics(this, "STUNTING", input.isBoy, input.ageMonths, input.totalWeeks, input.height).let { ZResult("%.1f cm".format(input.height), it.status, it.color, it.sdLimits) }
        results["wasting"] = engine.analyzeChildMetrics(this, "WASTING", input.isBoy, input.ageMonths, input.totalWeeks, input.weight, input.height).let { ZResult("%.1f kg".format(input.weight), it.status, it.color, it.sdLimits) }
        results["underweight"] = engine.analyzeChildMetrics(this, "UNDERWEIGHT", input.isBoy, input.ageMonths, input.totalWeeks, input.weight).let { ZResult("%.1f kg".format(input.weight), it.status, it.color, it.sdLimits) }
        if (input.ageMonths >= 60) {
            val bmi = input.weight / (input.height / 100.0).pow(2)
            results["bmi"] = engine.analyzeChildMetrics(this, "BMI", input.isBoy, input.ageMonths, input.totalWeeks, bmi).let { ZResult("BMI: %.1f".format(bmi), it.status, it.color, it.sdLimits) }
        }
        input.hc?.let { results["hc"] = engine.analyzeChildMetrics(this, "HEAD_CIRC", input.isBoy, input.ageMonths, input.totalWeeks, it).let { r -> ZResult("%.1f cm".format(it), r.status, r.color, r.sdLimits) } }
        input.muac?.let { results["muac"] = classifyMuac(it, input.ageMonths) }
        return results
    }

    private fun classifyMuac(value: Double, ageMonths: Int): ZResult {
        return if (ageMonths in 6..59) {
            when {
                value < 11.5 -> ZResult("%.1f cm".format(value), "SAM by MUAC [<11.5 cm]", Color.parseColor("#D32F2F"))
                value < 12.5 -> ZResult("%.1f cm".format(value), "MAM by MUAC [11.5 to <12.5 cm]", Color.parseColor("#F57C00"))
                else -> ZResult("%.1f cm".format(value), "Normal MUAC [>=12.5 cm]", Color.parseColor("#388E3C"))
            }
        } else {
            ZResult("%.1f cm".format(value), "MUAC cutoff applies to 6-59 months", Color.GRAY)
        }
    }

    private fun populateMainCutoffBar(container: LinearLayout, limits: List<Double>, indicator: String) {
        container.removeAllViews()
        if (limits.size < 7) {
            container.visibility = View.GONE
            return
        }
        container.visibility = View.VISIBLE
        val isHeightForAge = indicator.equals("STUNTING", ignoreCase = true)
        val isBmi = indicator.equals("BMI", ignoreCase = true)
        val positive2Color = if (isHeightForAge) Color.parseColor("#2196F3") else Color.parseColor("#F57C00")
        val positive3Color = if (isHeightForAge) Color.parseColor("#0D47A1") else Color.parseColor("#D32F2F")
        val cells = mutableListOf(
            Triple("<= -3 SD", limits[0], Color.parseColor("#D32F2F")),
            Triple("<= -2 SD", limits[1], Color.parseColor("#F57C00")),
            Triple("Median", limits[3], Color.parseColor("#388E3C"))
        )
        if (isBmi) cells.add(3, Triple("+1 SD", limits[4], Color.parseColor("#FBC02D")))
        cells += Triple(">= +2 SD", limits[5], positive2Color)
        cells += Triple(">= +3 SD", limits[6], positive3Color)

        cells.forEach { cell ->
            val textColor = if (cell.first == "+1 SD") Color.parseColor("#172033") else Color.WHITE
            val tv = TextView(this).apply {
                text = "${cell.first}\n${formatNumber(cell.second, 1)}"
                textSize = 10f
                setTextColor(textColor)
                setPadding(3, 6, 3, 6)
                gravity = android.view.Gravity.CENTER
                setBackgroundColor(cell.third)
                maxLines = 2
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(1, 0, 1, 0)
            }
            container.addView(tv, params)
        }
    }

    private fun formatSDLimits(limits: List<Double>, indicator: String): CharSequence {
        if (limits.size < 7) return ""
        val isHeightForAge = indicator.equals("STUNTING", ignoreCase = true)
        val isBmi = indicator.equals("BMI", ignoreCase = true)
        val positive2Color = if (isHeightForAge) Color.parseColor("#2196F3") else Color.parseColor("#F57C00")
        val positive3Color = if (isHeightForAge) Color.parseColor("#0D47A1") else Color.parseColor("#D32F2F")
        val cells = mutableListOf(
            Triple("-3SD", formatNumber(limits[0], 2), Color.parseColor("#D32F2F")),
            Triple("-2SD", formatNumber(limits[1], 2), Color.parseColor("#F57C00")),
            Triple("MED", formatNumber(limits[3], 2), Color.parseColor("#388E3C"))
        )
        if (isBmi) cells.add(3, Triple("+1SD", formatNumber(limits[4], 2), Color.parseColor("#FBC02D")))
        cells += Triple("+2SD", formatNumber(limits[5], 2), positive2Color)
        cells += Triple("+3SD", formatNumber(limits[6], 2), positive3Color)
        val cellWidth = 6
        val labelRow = cells.joinToString(" ") { centerCell(it.first, cellWidth) }
        val valueRow = cells.joinToString(" ") { centerCell(it.second, cellWidth) }
        val text = "$labelRow\n$valueRow"
        val span = SpannableString(text)
        val labelStart = 0
        val valueStart = labelRow.length + 1
        cells.forEachIndexed { index, cell ->
            val offset = index * (cellWidth + 1)
            val start1 = labelStart + offset
            val end1 = (start1 + cellWidth).coerceAtMost(text.length)
            val start2 = valueStart + offset
            val end2 = (start2 + cellWidth).coerceAtMost(text.length)
            listOf(start1 to end1, start2 to end2).forEach { (start, end) ->
                if (start < end) {
                    span.setSpan(BackgroundColorSpan(cell.third), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    val textColor = if (cell.first == "+1SD") Color.parseColor("#172033") else Color.WHITE
                    span.setSpan(ForegroundColorSpan(textColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        return span
    }

    private fun centerCell(value: String, width: Int): String {
        val clipped = value.take(width)
        val pad = (width - clipped.length).coerceAtLeast(0)
        val left = pad / 2
        val right = pad - left
        return " ".repeat(left) + clipped + " ".repeat(right)
    }

    private fun showDetailedReport() {
        val input = lastAnalysisInput ?: run {
            Toast.makeText(this, "Analyze first to generate a report.", Toast.LENGTH_SHORT).show()
            return
        }
        val results = lastAnalysisResults ?: return
        logSafeEvent("report_opened", Bundle().apply { putInt("indicator_count", results.size) })
        val view = layoutInflater.inflate(R.layout.dialog_detailed_report, null)
        val container = view.findViewById<LinearLayout>(R.id.reportContainer)
        populateReportContainer(container, input, results)

        MaterialAlertDialogBuilder(this)
            .setTitle("Detailed WHO Report")
            .setView(view)
            .setPositiveButton("Print") { _, _ -> printReport(input, results) }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun printReport(input: InputData, results: Map<String, ZResult>) {
        logSafeEvent("print_requested", Bundle().apply { putInt("indicator_count", results.size) })
        val html = buildReportHtml(input, results)
        printWebView?.destroy()
        printWebView = WebView(this).apply {
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
                    val jobName = "Bal Vikas WHO Report"
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    val attributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    printManager.print(jobName, adapter, attributes)
                }
            }
            loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        }
    }

    private fun populateReportContainer(container: LinearLayout, input: InputData, results: Map<String, ZResult>) {
        container.removeAllViews()
        addReportText(container, "Bal Vikas WHO Growth Report", 20, true)
        addReportText(container, "Generated: ${Date()}", 12, false)
        addReportText(container, "Child details", 16, true)
        addReportText(container, "Name: ${input.name}\nSex: ${if (input.isBoy) "Boy" else "Girl"}\nAge: ${input.ageMonths / 12}y ${input.ageMonths % 12}m (${input.totalWeeks} weeks)\nAge method: ${input.ageSource}\nMeasurement mode note: ${measurementModeNote ?: "Auto by age"}\nWeight: ${formatNumber(input.weight, 2)} kg\nLength/height: ${formatNumber(input.height, 1)} cm\nHC: ${input.hc?.let { formatNumber(it, 1) + " cm" } ?: "Not entered"}\nMUAC: ${input.muac?.let { formatNumber(it, 1) + " cm" } ?: "Not entered"}", 14, false)
        addReportText(container, "WHO assessment", 16, true)
        results.forEach { (key, result) ->
            addReportText(container, "${indicatorTitle(key)}\nEntered value: ${result.value}\nInterpretation: ${result.status}\nRoute: ${routeDescription(key, input)}", 14, false)
            addCutoffRow(container, result.sdLimits, key)
        }
        addReportText(container, "Methodology", 16, true)
        addReportText(container, "Age is calculated from DOB and visit date unless manual age is entered. WHO JSON reference tables bundled in the app are selected by sex, completed age or measured length/height. Measurements are classified against -3, -2, median, +2 and +3 SD cutoffs. Exact -2 SD and -3 SD values are included in the abnormal category. MUAC uses WHO programme cutoffs for children 6-59 months.", 14, false)
        addReportText(container, "Clinical caution", 16, true)
        addReportText(container, "This report is a screening aid. Confirm abnormal findings with repeat measurement and clinical assessment, especially with oedema, acute illness, prematurity, disability or measurement error.", 14, false)
    }

    private fun addReportText(container: LinearLayout, text: String, sp: Int, bold: Boolean) {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = sp.toFloat()
        tv.setTextColor(ContextCompat.getColor(this, R.color.text_main))
        tv.setPadding(0, 8, 0, 8)
        if (bold) tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        container.addView(tv)
    }

    private fun addCutoffRow(container: LinearLayout, limits: List<Double>, key: String) {
        if (limits.size < 7) return
        val isHeightForAge = key == "stunting"
        val isBmi = key == "bmi"
        val positive2Color = if (isHeightForAge) Color.parseColor("#2196F3") else Color.parseColor("#F57C00")
        val positive3Color = if (isHeightForAge) Color.parseColor("#0D47A1") else Color.parseColor("#D32F2F")
        val cells = mutableListOf(
            Triple("<= -3 SD", limits[0], Color.parseColor("#D32F2F")),
            Triple("<= -2 SD", limits[1], Color.parseColor("#F57C00")),
            Triple("Median", limits[3], Color.parseColor("#388E3C"))
        )
        if (isBmi) cells.add(3, Triple("+1 SD", limits[4], Color.parseColor("#FBC02D")))
        cells += Triple(">= +2 SD", limits[5], positive2Color)
        cells += Triple(">= +3 SD", limits[6], positive3Color)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 10)
        }
        cells.forEach { cell ->
            val tv = TextView(this).apply {
                text = "${cell.first}\n${formatNumber(cell.second, 2)}"
                textSize = 10f
                setTextColor(if (cell.first == "+1 SD") Color.parseColor("#172033") else Color.WHITE)
                setPadding(5, 7, 5, 7)
                gravity = android.view.Gravity.CENTER
                setBackgroundColor(cell.third)
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(2, 0, 2, 0)
            }
            row.addView(tv, params)
        }
        container.addView(row)
    }

    private fun buildReportHtml(input: InputData, results: Map<String, ZResult>): String {
        val cards = results.entries.joinToString("\n") { (key, result) ->
            """
            <section class="indicator-card">
              <div class="indicator-head">
                <div>
                  <h3>${escapeHtml(indicatorTitle(key))}</h3>
                  <p>${escapeHtml(routeDescription(key, input))}</p>
                </div>
                <div class="status-badge" style="background:${cssColor(result.color)}">${escapeHtml(result.status)}</div>
              </div>
              <table class="measure-table">
                <tr><th>Entered value</th><td>${escapeHtml(result.value)}</td></tr>
              </table>
              ${referenceCutoffHtml(result, key)}
            </section>
            """.trimIndent()
        }
        return """
            <!doctype html>
            <html><head><meta charset="utf-8">
            <style>
            @page{margin:14mm}
            *{box-sizing:border-box}
            body{font-family:Arial,sans-serif;color:#172033;padding:0;line-height:1.45;background:#ffffff}
            h1{font-size:24px;margin:0 0 6px;color:#0d47a1}
            h2{font-size:17px;margin:22px 0 8px;color:#16324f}
            h3{font-size:16px;margin:0;color:#111827}
            p{margin:4px 0}
            .report-shell{max-width:820px;margin:0 auto}
            .top-band{border-left:8px solid #1565c0;background:#eef6ff;padding:16px 18px;margin-bottom:16px}
            .note{font-size:12px;color:#4b5563}
            table{width:100%;border-collapse:collapse;margin-top:8px;font-size:12px}
            th,td{border:1px solid #d7dee8;padding:8px;text-align:left;vertical-align:top}
            th{background:#eef3f8;color:#263445}
            .indicator-card{border:1px solid #d7dee8;border-radius:10px;margin:14px 0;padding:12px;page-break-inside:avoid}
            .indicator-head{display:flex;justify-content:space-between;gap:12px;align-items:flex-start}
            .status-badge{color:#ffffff;border-radius:8px;padding:8px 10px;font-weight:bold;font-size:12px;max-width:280px;text-align:center}
            .measure-table th{width:32%}
            .cutoffs th,.cutoffs td{text-align:center;font-weight:bold}
            .c-red{background:#fde8e8;color:#b71c1c}
            .c-orange{background:#fff3e0;color:#b45309}
            .c-yellow{background:#fff8d6;color:#172033}
            .c-green{background:#e8f5e9;color:#1b5e20}
            .c-blue{background:#e3f2fd;color:#0d47a1}
            .c-darkblue{background:#dbeafe;color:#1e3a8a}
            .c-label{font-size:11px;text-transform:uppercase;letter-spacing:.02em}
            @media print{body{-webkit-print-color-adjust:exact;print-color-adjust:exact}.indicator-card{break-inside:avoid}}
            </style></head><body>
            <main class="report-shell">
            <div class="top-band">
              <h1>Bal Vikas WHO Growth Report</h1>
              <div class="note">Generated: ${escapeHtml(Date().toString())}</div>
            </div>
            <h2>Child details</h2>
            <table>
              <tr><th>Name</th><td>${escapeHtml(input.name)}</td><th>Sex</th><td>${if (input.isBoy) "Boy" else "Girl"}</td></tr>
              <tr><th>Age</th><td>${input.ageMonths / 12}y ${input.ageMonths % 12}m (${input.totalWeeks} weeks)</td><th>Age method</th><td>${escapeHtml(input.ageSource)}</td></tr>
              <tr><th>Measurement mode note</th><td colspan="3">${escapeHtml(measurementModeNote ?: "Auto by age")}</td></tr>
              <tr><th>Weight</th><td>${formatNumber(input.weight, 2)} kg</td><th>Length/height</th><td>${formatNumber(input.height, 1)} cm</td></tr>
              <tr><th>HC</th><td>${input.hc?.let { formatNumber(it, 1) + " cm" } ?: "Not entered"}</td><th>MUAC</th><td>${input.muac?.let { formatNumber(it, 1) + " cm" } ?: "Not entered"}</td></tr>
            </table>
            <h2>WHO assessment</h2>
            $cards
            <h2>Methodology</h2>
            <p>Age is calculated from DOB and visit date unless manual age is entered. WHO reference tables bundled in the app are selected by sex, completed age or measured length/height. Measurements are classified against SD cutoffs. Exact -2 SD and -3 SD values are included in the abnormal category; exact +2 SD and +3 SD values are included in the higher category where applicable. MUAC uses WHO programme cutoffs for children 6-59 months.</p>
            <h2>Clinical caution</h2>
            <p class="note">This report is a screening aid. Confirm abnormal findings with repeat measurement and clinical assessment, especially with oedema, acute illness, prematurity, disability or measurement error.</p>
            </main>
            </body></html>
        """.trimIndent()
    }

    private fun referenceCutoffHtml(result: ZResult, key: String): String {
        if (result.sdLimits.size < 7) {
            return "<p class=\"note\">WHO SD cutoff values are not available for this indicator route.</p>"
        }
        val isHeightForAge = key == "stunting"
        val isBmi = key == "bmi"
        val positive2Class = if (isHeightForAge) "c-blue" else "c-orange"
        val positive3Class = if (isHeightForAge) "c-darkblue" else "c-red"
        val cells = mutableListOf(
            Triple("<= -3 SD", result.sdLimits[0], "c-red"),
            Triple("<= -2 SD", result.sdLimits[1], "c-orange"),
            Triple("Median", result.sdLimits[3], "c-green")
        )
        if (isBmi) cells.add(3, Triple("+1 SD", result.sdLimits[4], "c-yellow"))
        cells += Triple(">= +2 SD", result.sdLimits[5], positive2Class)
        cells += Triple(">= +3 SD", result.sdLimits[6], positive3Class)
        val labels = cells.joinToString("") { "<th class=\"${it.third} c-label\">${it.first}</th>" }
        val values = cells.joinToString("") { "<td class=\"${it.third}\">${formatNumber(it.second, 2)}</td>" }
        return """
            <table class="cutoffs">
              <tr>$labels</tr>
              <tr>$values</tr>
            </table>
        """.trimIndent()
    }

    private fun cssColor(color: Int): String {
        return "#%06X".format(Locale.US, 0xFFFFFF and color)
    }

    private fun indicatorTitle(key: String): String = when (key) {
        "stunting" -> "Height-for-age"
        "wasting" -> "Weight-for-length/height"
        "underweight" -> "Weight-for-age"
        "bmi" -> "BMI-for-age"
        "muac" -> "MUAC screening"
        "hc" -> "Head circumference-for-age"
        else -> key
    }

    private fun routeDescription(key: String, input: InputData): String = when (key) {
        "stunting" -> if (input.ageMonths < 60) "WHO Child Growth Standards height-for-age" else "WHO 2007 5-19 height-for-age reference"
        "wasting" -> if (input.ageMonths < 24) "WHO weight-for-length" else "WHO weight-for-height"
        "underweight" -> "WHO weight-for-age; not interpreted after 10 years"
        "bmi" -> if (input.ageMonths < 60) "WHO BMI-for-age 0-5" else "WHO 2007 BMI-for-age 5-19"
        "muac" -> "WHO MUAC programme cutoffs for 6-59 months"
        "hc" -> "WHO head circumference-for-age"
        else -> "WHO reference"
    }

    private fun escapeHtml(value: String): String {
        return value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    private fun updateSubscriptionBanner() {
        val adBannerContainer = findViewById<FrameLayout>(R.id.adBannerContainer)
        val adContainerInline = findViewById<FrameLayout>(R.id.adContainerInline)
        if (!consentManager.canRequestAds()) {
            bannerAdView?.destroy()
            bannerAdView = null
            adBannerContainer?.removeAllViews()
            adBannerContainer?.visibility = View.GONE
            adContainerInline?.visibility = View.GONE
        } else {
            adBannerContainer?.visibility = View.VISIBLE
            adContainerInline?.visibility = View.VISIBLE
            loadAds()
        }
    }
    // endregion

    // region Shared Helpers
    private fun toggleTheme() {
        val nextMode = if (AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES) AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
        AppCompatDelegate.setDefaultNightMode(nextMode)
        prefs.edit().putBoolean("dark_mode", nextMode == AppCompatDelegate.MODE_NIGHT_YES).apply()
    }

    private fun handleUnitToggle(isMetric: Boolean) {
        tilHeightMetric.visibility = if (isMetric) View.VISIBLE else View.GONE
        llHeightImperial.visibility = if (isMetric) View.GONE else View.VISIBLE
        tilWeightMetric.visibility = if (isMetric) View.VISIBLE else View.GONE
        tilWeightImperial.visibility = if (isMetric) View.GONE else View.VISIBLE
    }

    private fun updateLiveAge() {
        val manualAge = resolveManualAge()
        if (manualAge != null) {
            tvLiveAge.text = "Age: ${manualAge.totalMonths / 12}y ${manualAge.totalMonths % 12}m (${manualAge.totalMonths} months, ${manualAge.totalWeeks} weeks) from manual age"
            return
        }
        val dob = Calendar.getInstance().apply { set(dpDOB.year, dpDOB.month, dpDOB.dayOfMonth) }
        val doa = Calendar.getInstance().apply { set(dpDOA.year, dpDOA.month, dpDOA.dayOfMonth) }
        val diffMs = doa.timeInMillis - dob.timeInMillis
        if (diffMs < 0) {
            tvLiveAge.text = "Error: DOB is after Measurement Date"; return
        }
        val totalMonths = (doa.get(Calendar.YEAR) - dob.get(Calendar.YEAR)) * 12 + (doa.get(Calendar.MONTH) - dob.get(Calendar.MONTH))
        tvLiveAge.text = "Age: ${totalMonths / 12}y ${totalMonths % 12}m ($totalMonths months)"
    }

    private fun resolveAge(): AgeSelection? {
        resolveManualAge()?.let { return it }
        val dob = Calendar.getInstance().apply { set(dpDOB.year, dpDOB.month, dpDOB.dayOfMonth) }
        val doa = Calendar.getInstance().apply { set(dpDOA.year, dpDOA.month, dpDOA.dayOfMonth) }
        val diffMs = doa.timeInMillis - dob.timeInMillis
        if (diffMs < 0) return null
        val totalMonths = (doa.get(Calendar.YEAR) - dob.get(Calendar.YEAR)) * 12 + (doa.get(Calendar.MONTH) - dob.get(Calendar.MONTH))
        val totalWeeks = (diffMs / (1000 * 60 * 60 * 24 * 7)).toInt()
        return AgeSelection(totalMonths, totalWeeks, "${totalMonths / 12}y ${totalMonths % 12}m", "DOB and visit date")
    }

    private fun resolveManualAge(): AgeSelection? {
        val yearsText = etYears.text?.toString()?.trim().orEmpty()
        val monthsText = etMonths.text?.toString()?.trim().orEmpty()
        val weeksText = etWeeks.text?.toString()?.trim().orEmpty()
        if (yearsText.isBlank() && monthsText.isBlank() && weeksText.isBlank()) return null
        val years = yearsText.toIntOrNull() ?: 0
        val months = (monthsText.toIntOrNull() ?: 0).coerceIn(0, 11)
        val weeks = (weeksText.toIntOrNull() ?: 0).coerceAtLeast(0)
        val totalMonths = years * 12 + months + (weeks / 4)
        val totalWeeks = years * 52 + months * 4 + weeks
        return AgeSelection(totalMonths, totalWeeks, "${years}y ${months}m ${weeks}w", "manual age")
    }

    private fun formatCalendarDate(calendar: Calendar): String {
        return "%02d/%02d/%04d".format(
            Locale.US,
            calendar.get(Calendar.DAY_OF_MONTH),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.YEAR)
        )
    }

    private fun formatNumber(value: Double, decimals: Int): String {
        return "%.${decimals}f".format(Locale.US, value).trimEnd('0').trimEnd('.')
    }

    private fun ageBand(ageMonths: Int): String {
        return when {
            ageMonths < 6 -> "0_5_months"
            ageMonths < 24 -> "6_23_months"
            ageMonths < 60 -> "24_59_months"
            ageMonths < 120 -> "5_9_years"
            else -> "10_19_years"
        }
    }

    private fun resetUI() {
        val today = Calendar.getInstance()
        dpDOB.updateDate(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH))
        dpDOA.updateDate(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH))
        etChildName.setText(""); etYears.setText(""); etMonths.setText(""); etWeeks.setText(""); etHeight.setText(""); etHeightFt.setText(""); etHeightIn.setText(""); etWeight.setText(""); etWeightLb.setText(""); etMUAC.setText(""); etHC.setText("")
        measurementModeNote = null
        pendingVoiceFields = null
        pendingVoiceTranscript = ""
        tvVoiceStatus.text = "Speak child details such as DOB, age, weight, height, HC and MUAC."
        tvVoicePreview.text = "Voice review box will appear here before filling values."
        btnApplyVoiceFields.visibility = View.GONE
        cardAgeResult.visibility = View.GONE; cardStunting.visibility = View.GONE; cardWasting.visibility = View.GONE; cardUnderweight.visibility = View.GONE; cardBMI.visibility = View.GONE; cardMUAC.visibility = View.GONE; cardHC.visibility = View.GONE
        updateLiveAge()
        updateMedianButtonVisibility()
    }

    private fun isParentRole(): Boolean = prefs.getString("user_role", "") == "parent"

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: Exception) { }
    }

    private fun saveImageToGallery(resourceId: Int, fileName: String) {
        // preserved structure
    }

    private fun showResultsPopUp(name: String, ageMonths: Int, weeks: Int, results: Map<String, ZResult>, tip: String, concerning: Boolean) {
        MaterialAlertDialogBuilder(this).setTitle("Analysis Complete").setMessage("Results for $name generated.").setPositiveButton("Close", null).show()
    }

    private fun showOnboarding() {
        MaterialAlertDialogBuilder(this).setTitle("Welcome").setMessage("WHO Child Growth Tracker.").setPositiveButton("Get Started") { _, _ ->
            prefs.edit().putBoolean("first_run", false).apply()
            handleUserRole()
        }.show()
    }

    private fun showChildSelector() {}
    private fun showDashboard() {}
    private fun askNotificationPermission() {}
    // endregion
}
