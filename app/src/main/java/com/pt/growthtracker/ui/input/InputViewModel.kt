package com.pt.growthtracker.ui.input

import androidx.lifecycle.ViewModel
import com.pt.growthtracker.domain.model.ChildData
import com.pt.growthtracker.domain.model.Gender
import com.pt.growthtracker.domain.processor.AgeProcessor
import java.util.*

class InputViewModel : ViewModel() {

    fun validateAndProcess(
        dob: Date,
        gender: Gender,
        weightStr: String,
        heightStr: String,
        hcStr: String
    ): ChildData? {
        val weight = weightStr.toDoubleOrNull()
        val height = heightStr.toDoubleOrNull()
        val hc = hcStr.toDoubleOrNull()

        // Decoupled validation logic
        if (weight == null || height == null) return null
        if (weight <= 0 || height <= 0) return null

        return ChildData(
            dob = dob,
            gender = gender,
            weightKg = weight,
            heightCm = height,
            headCircumferenceCm = hc
        )
    }

    fun getDisplayAge(dob: Date): String {
        val age = AgeProcessor.calculateAge(dob)
        return "${age.ageYears}y ${age.ageMonths}m (${age.totalMonths} total months)"
    }
}
