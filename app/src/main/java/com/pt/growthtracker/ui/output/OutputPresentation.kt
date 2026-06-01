package com.pt.growthtracker.ui.output

import android.graphics.Color
import com.pt.growthtracker.domain.model.DiagnosticResult

object OutputPresentation {

    /**
     * Maps an indicator key to its human-readable title.
     */
    fun getIndicatorTitle(key: String): String {
        return when (key.uppercase()) {
            "STUNTING" -> "Height-for-Age"
            "WASTING" -> "Weight-for-Height"
            "UNDERWEIGHT" -> "Weight-for-Age"
            "BMI" -> "BMI-for-Age"
            "HEAD_CIRC" -> "Head Circumference"
            else -> key
        }
    }

    /**
     * Formats a result for display in a standard Result Card.
     */
    fun formatDisplayValue(result: DiagnosticResult): String {
        return "${result.zScore} SD"
    }

    /**
     * Returns a neutral color for secondary UI elements.
     */
    fun getNeutralColor(): Int = Color.parseColor("#9CA3AF")
}
