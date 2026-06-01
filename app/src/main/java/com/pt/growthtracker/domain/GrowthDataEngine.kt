package com.pt.growthtracker.domain

import android.content.Context
import android.graphics.Color
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.Locale

/**
 * GrowthDataEngine: Core data layer and lookup engine for "Bal Vikas".
 * Handles WHO growth standard lookups from local JSON assets.
 */
object GrowthDataEngine {

    private val gson = Gson()

    data class AnalysisResult(
        val status: String,
        val color: Int,
        val valueLabel: String = "",
        val referenceInfo: String = "",
        val sdLimits: List<Double> = emptyList()
    )

    /**
     * OFFLINE FILE READER UTILITY
     */
    private fun readAssetFile(context: Context, fileName: String): String? {
        return try {
            context.assets.open(fileName).use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    reader.readText()
                }
            }
        } catch (e: IOException) {
            null
        }
    }

    /**
     * STATURE KEY ROUNDING HELPER
     */
    fun roundToStatureKey(height: Double): String {
        val rounded = Math.round(height * 2.0) / 2.0
        return String.format(Locale.US, "%.1f", rounded)
    }

    /**
     * CLINICAL TRACKING SWITCH ENGINE
     */
    fun analyzeChildMetrics(
        context: Context,
        indicatorType: String,
        isBoy: Boolean,
        totalMonths: Int,
        totalWeeks: Int,
        observedValue: Double,
        heightCm: Double = 0.0
    ): AnalysisResult {
        val fileName: String
        val lookupKey: Any
        val keyName: String
        val indicator = indicatorType.uppercase(Locale.US)

        try {
            when (indicator) {
                "WASTING" -> {
                    if (totalMonths > 60) return AnalysisResult("Wasting tracking disabled after 60 Months", Color.GRAY)
                    lookupKey = roundToStatureKey(heightCm).toDouble()
                    keyName = "cm"
                    fileName = if (totalMonths < 24) {
                        if (isBoy) "28_WHO_Simplified_Field_Tables_WFL_WFH_WFL-BOYS-Z-0-2.json"
                        else "30_WHO_Simplified_Field_Tables_WFL_WFH_WFL-GIRLS-Z-0-2.json"
                    } else {
                        if (isBoy) "27_WHO_Simplified_Field_Tables_WFL_WFH_WFH-BOYS-Z-2-5.json"
                        else "29_WHO_Simplified_Field_Tables_WFL_WFH_WFH-GIRLS-Z-2-5.json"
                    }
                }
                "STUNTING" -> {
                    keyName = if (totalWeeks <= 13 && totalMonths == 0) "Weeks" else "Months"
                    lookupKey = if (keyName == "Weeks") totalWeeks else totalMonths
                    fileName = when {
                        totalWeeks <= 13 && totalMonths == 0 -> 
                            if (isBoy) "13_WHO_Simplified_Field_Tables_Length_Height_for_Age_BOYS_Z_0_13.json"
                            else "15_WHO_Simplified_Field_Tables_Length_Height_for_Age_GIRLS_Z_0_13.json"
                        totalMonths < 24 -> 
                            if (isBoy) "16_WHO_Simplified_Field_Tables_Length_Height_for_Age_BOYS_Z_0_2.json"
                            else "11_WHO_Simplified_Field_Tables_Length_Height_for_Age_GIRLS_Z_0_2.json"
                        totalMonths <= 60 -> 
                            if (isBoy) "12_WHO_Simplified_Field_Tables_Length_Height_for_Age_BOYS_Z_2_5.json"
                            else "14_WHO_Simplified_Field_Tables_Length_Height_for_Age_GIRLS_Z_2_5.json"
                        else -> 
                            if (isBoy) "03_WHO_Simplified_Field_Tables_Stunting_5_19_Years_BOYS-Z-5-19YEARS.json"
                            else "04_WHO_Simplified_Field_Tables_Stunting_5_19_Years_GIRLS-Z-5-19YEARS.json"
                    }
                }
                "UNDERWEIGHT" -> {
                    if (totalMonths > 120) return AnalysisResult("Weight-for-Age tracking disabled after age 10", Color.GRAY)
                    keyName = if (totalWeeks <= 13 && totalMonths == 0) "Weeks" else "Months"
                    lookupKey = if (keyName == "Weeks") totalWeeks else totalMonths
                    fileName = when {
                        totalWeeks <= 13 && totalMonths == 0 -> 
                            if (isBoy) "25_WHO_Simplified_Field_Tables_Weight_for_Age_BOYS-Z-0-13.json"
                            else "23_WHO_Simplified_Field_Tables_Weight_for_Age_GIRLS-Z-0-13.json"
                        totalMonths <= 60 -> 
                            if (isBoy) "26_WHO_Simplified_Field_Tables_Weight_for_Age_BOYS-Z-0-5.json"
                            else "24_WHO_Simplified_Field_Tables_Weight_for_Age_GIRLS-Z-0-5.json"
                        else -> 
                            if (isBoy) "21_WHO_Simplified_Field_Tables_Weight_for_Age_5_10_Years_BOYS-Z-5-10YEARS.json"
                            else "22_WHO_Simplified_Field_Tables_Weight_for_Age_5_10_Years_GIRLS-Z-5-10YEARS.json"
                    }
                }
                "BMI" -> {
                    keyName = if (totalWeeks <= 13 && totalMonths == 0) "Weeks" else "Months"
                    lookupKey = if (keyName == "Weeks") totalWeeks else totalMonths
                    fileName = when {
                        totalWeeks <= 13 && totalMonths == 0 -> 
                            if (isBoy) "07_WHO_Simplified_Field_Tables_BMI_for_Age_BOYS-Z-0-13.json"
                            else "08_WHO_Simplified_Field_Tables_BMI_for_Age_GIRLS-Z-0-13.json"
                        totalMonths < 24 -> 
                            if (isBoy) "06_WHO_Simplified_Field_Tables_BMI_for_Age_BOYS-Z-0-2.json"
                            else "09_WHO_Simplified_Field_Tables_BMI_for_Age_GIRLS-Z-0-2.json"
                        totalMonths <= 60 -> 
                            if (isBoy) "05_WHO_Simplified_Field_Tables_BMI_for_Age_BOYS-Z-2-5.json"
                            else "10_WHO_Simplified_Field_Tables_BMI_for_Age_GIRLS-Z-2-5.json"
                        else -> 
                            if (isBoy) "01_WHO_Simplified_Field_Tables_BMI_for_Age_5_19_Years_BOYS-Z_BMI_5_19.json"
                            else "02_WHO_Simplified_Field_Tables_BMI_for_Age_5_19_Years_GIRLS-Z_BMI_5_19.json"
                    }
                }
                "HEAD_CIRC" -> {
                    keyName = if (totalWeeks <= 13 && totalMonths == 0) "Weeks" else "Months"
                    lookupKey = if (keyName == "Weeks") totalWeeks else totalMonths
                    fileName = when {
                        totalWeeks <= 13 && totalMonths == 0 -> 
                            if (isBoy) "18_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_BOYS_Z_0_13_WEEKS.json"
                            else "20_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_GIRLS_Z_0_13_WEEKS.json"
                        else -> 
                            if (isBoy) "17_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_BOYS_Z_0_5_MONTHS.json"
                            else "19_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_GIRLS_Z_0_5_MONTHS.json"
                    }
                }
                else -> return AnalysisResult("Invalid Indicator", Color.GRAY)
            }

            val jsonContent = readAssetFile(context, fileName) ?: return AnalysisResult("Data file missing", Color.GRAY)
            val type = object : TypeToken<List<Map<String, Any>>>() {}.type
            val dataList: List<Map<String, Any>> = gson.fromJson(jsonContent, type)
            
            val entry = dataList.find { e ->
                val v = e[keyName]
                if (v is Number) v.toDouble() == (lookupKey as Number).toDouble()
                else v.toString() == lookupKey.toString()
            } ?: return AnalysisResult("No data for $lookupKey", Color.GRAY)

            val sdLimits = listOf("-3 SD", "-2 SD", "-1 SD", "Median", "1 SD", "2 SD", "3 SD").map {
                (entry[it] as Number).toDouble()
            }
            
            val result = evaluateClassification(indicator, totalMonths, observedValue, sdLimits)
            return result.copy(sdLimits = sdLimits)
        } catch (e: Exception) {
            return AnalysisResult("Error: ${e.message}", Color.GRAY)
        }
    }

    private fun evaluateClassification(indicator: String, totalMonths: Int, observedValue: Double, sdLimits: List<Double>): AnalysisResult {
        val n3 = sdLimits[0]; val n2 = sdLimits[1]; val n1 = sdLimits[2]; val m = sdLimits[3]; val p1 = sdLimits[4]; val p2 = sdLimits[5]; val p3 = sdLimits[6]
        
        return when (indicator) {
            "WASTING" -> {
                when {
                    observedValue <= n3 -> AnalysisResult("SAM (Severe Acute Malnutrition) [<=-3SD]", Color.parseColor("#D32F2F"))
                    observedValue <= n2 -> AnalysisResult("MAM (Moderate Acute Malnutrition) [<=-2SD]", Color.parseColor("#F57C00"))
                    observedValue >= p3 -> AnalysisResult("Obese [>=+3SD]", Color.parseColor("#D32F2F"))
                    observedValue >= p2 -> AnalysisResult("Overweight [>=+2SD]", Color.parseColor("#F57C00"))
                    observedValue >= p1 -> AnalysisResult("Risk of Overweight [>=+1SD]", Color.parseColor("#FBC02D"))
                    else -> AnalysisResult("Normal Weight-for-Height", Color.parseColor("#388E3C"))
                }
            }
            "UNDERWEIGHT" -> {
                when {
                    observedValue <= n3 -> AnalysisResult("Severe Underweight [<=-3SD]", Color.parseColor("#D32F2F"))
                    observedValue <= n2 -> AnalysisResult("Moderate Underweight [<=-2SD]", Color.parseColor("#F57C00"))
                    observedValue >= p3 -> AnalysisResult("Very High Weight-for-Age [>=+3SD]", Color.parseColor("#D32F2F"))
                    observedValue >= p2 -> AnalysisResult("High Weight-for-Age [>=+2SD]", Color.parseColor("#F57C00"))
                    else -> AnalysisResult("Normal Weight-for-Age", Color.parseColor("#388E3C"))
                }
            }
            "STUNTING" -> {
                when {
                    observedValue <= n3 -> AnalysisResult("Severe Stunting [<=-3SD]", Color.parseColor("#D32F2F"))
                    observedValue <= n2 -> AnalysisResult("Moderate Stunting [<=-2SD]", Color.parseColor("#F57C00"))
                    observedValue >= p3 -> AnalysisResult("Very Tall [>=+3SD]", Color.parseColor("#1976D2"))
                    observedValue >= p2 -> AnalysisResult("Tall [>=+2SD]", Color.parseColor("#2196F3"))
                    else -> AnalysisResult("Normal Height-for-Age", Color.parseColor("#388E3C"))
                }
            }
            "HEAD_CIRC" -> {
                when {
                    observedValue <= n3 -> AnalysisResult("Severe Microcephaly [<=-3SD]", Color.parseColor("#D32F2F"))
                    observedValue <= n2 -> AnalysisResult("Microcephaly [<=-2SD]", Color.parseColor("#F57C00"))
                    observedValue >= p3 -> AnalysisResult("Severe Macrocephaly [>=+3SD]", Color.parseColor("#D32F2F"))
                    observedValue >= p2 -> AnalysisResult("Macrocephaly [>=+2SD]", Color.parseColor("#F57C00"))
                    else -> AnalysisResult("Normal Head Circumference", Color.parseColor("#388E3C"))
                }
            }
            "BMI" -> {
                if (totalMonths <= 60) {
                    when {
                        observedValue <= n3 -> AnalysisResult("Severely Wasted (Severe) [<=-3SD]", Color.parseColor("#D32F2F"))
                        observedValue <= n2 -> AnalysisResult("Wasted (Moderate) [<=-2SD]", Color.parseColor("#F57C00"))
                        observedValue >= p3 -> AnalysisResult("Obese (Severe Excess) [>=+3SD]", Color.parseColor("#D32F2F"))
                        observedValue >= p2 -> AnalysisResult("Overweight (Moderate Excess) [>=+2SD]", Color.parseColor("#F57C00"))
                        observedValue >= p1 -> AnalysisResult("Risk of Overweight [>=+1SD]", Color.parseColor("#FBC02D"))
                        else -> AnalysisResult("Normal BMI-for-Age", Color.parseColor("#388E3C"))
                    }
                } else {
                    when {
                        observedValue <= n3 -> AnalysisResult("Severe Thinness (Severe) [<=-3SD]", Color.parseColor("#D32F2F"))
                        observedValue <= n2 -> AnalysisResult("Thinness (Moderate) [<=-2SD]", Color.parseColor("#F57C00"))
                        observedValue >= p2 -> AnalysisResult("Obese (Severe Excess) [>=+2SD]", Color.parseColor("#D32F2F"))
                        observedValue >= p1 -> AnalysisResult("Overweight (Moderate Excess) [>=+1SD]", Color.parseColor("#F57C00"))
                        else -> AnalysisResult("Normal BMI-for-Age", Color.parseColor("#388E3C"))
                    }
                }
            }
            else -> AnalysisResult("Normal Range", Color.parseColor("#388E3C"))
        }
    }
}
