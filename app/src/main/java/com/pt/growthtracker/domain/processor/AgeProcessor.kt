package com.pt.growthtracker.domain.processor

import com.pt.growthtracker.domain.model.AgeResult
import java.util.*

object AgeProcessor {

    fun calculateAge(dob: Date): AgeResult {
        val today = Calendar.getInstance()
        val birth = Calendar.getInstance().apply { time = dob }

        var years = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
        var months = today.get(Calendar.MONTH) - birth.get(Calendar.MONTH)
        
        if (today.get(Calendar.DAY_OF_MONTH) < birth.get(Calendar.DAY_OF_MONTH)) {
            months--
        }

        if (months < 0) {
            years--
            months += 12
        }

        val diffInMs = today.timeInMillis - birth.timeInMillis
        val totalWeeks = (diffInMs / (1000 * 60 * 60 * 24 * 7)).toInt()
        val totalMonths = (years * 12) + months

        return AgeResult(years, months, totalMonths, totalWeeks)
    }
}
