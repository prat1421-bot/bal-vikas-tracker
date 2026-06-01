package com.pt.growthtracker.domain

import com.pt.growthtracker.domain.model.LMSData
import kotlin.math.pow

object GrowthCalculator {

    /**
     * core WHO Z-score calculation formula:
     * z = ((value / M)^L - 1) / (L * S)
     */
    fun calculateZScore(value: Double, lms: LMSData): Double {
        return if (lms.l != 0.0) {
            ((value / lms.m).pow(lms.l) - 1.0) / (lms.l * lms.s)
        } else {
            Math.log(value / lms.m) / lms.s
        }
    }

    /**
     * Inverse calculation to find values for specific SD limits
     */
    fun calculateValueForSD(sd: Double, lms: LMSData): Double {
        return if (lms.l != 0.0) {
            lms.m * (1 + lms.l * lms.s * sd).pow(1.0 / lms.l)
        } else {
            lms.m * Math.exp(lms.s * sd)
        }
    }
}
