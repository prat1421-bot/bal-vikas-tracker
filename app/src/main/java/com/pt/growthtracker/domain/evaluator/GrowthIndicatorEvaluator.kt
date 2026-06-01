package com.pt.growthtracker.domain.evaluator

import android.graphics.Color
import com.pt.growthtracker.domain.model.Severity

object GrowthIndicatorEvaluator {

    fun getStatusColor(indicator: String, zScore: Double): Int {
        val severity = evaluateSeverity(indicator, zScore)
        return when (severity) {
            Severity.NORMAL -> Color.parseColor("#22C55E")
            Severity.MODERATE -> Color.parseColor("#F59E0B")
            Severity.SEVERE -> Color.parseColor("#EF4444")
            Severity.TALL -> Color.parseColor("#2196F3")
            Severity.VERY_TALL -> Color.parseColor("#1976D2")
        }
    }

    private fun evaluateSeverity(indicator: String, zScore: Double): Severity {
        return when (indicator.uppercase()) {
            "STUNTING" -> {
                when {
                    zScore <= -3.0 -> Severity.SEVERE
                    zScore <= -2.0 -> Severity.MODERATE
                    zScore >= 3.0 -> Severity.VERY_TALL
                    zScore >= 2.0 -> Severity.TALL
                    else -> Severity.NORMAL
                }
            }
            "WASTING", "UNDERWEIGHT", "BMI" -> {
                when {
                    zScore <= -3.0 || zScore >= 3.0 -> Severity.SEVERE
                    zScore <= -2.0 || zScore >= 2.0 -> Severity.MODERATE
                    else -> Severity.NORMAL
                }
            }
            else -> Severity.NORMAL
        }
    }
}
