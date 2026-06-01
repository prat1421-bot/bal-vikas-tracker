package com.pt.growthtracker.domain.model

import java.util.Date

data class LMSData(val l: Double, val m: Double, val s: Double)

enum class Gender { BOY, GIRL }

enum class Severity { NORMAL, MODERATE, SEVERE, TALL, VERY_TALL }

data class DiagnosticResult(
    val indicator: String,
    val zScore: Double,
    val status: String,
    val color: Int,
    val sdLimits: List<Double> = emptyList()
)

data class ChildData(
    val dob: Date,
    val gender: Gender,
    val weightKg: Double,
    val heightCm: Double,
    val headCircumferenceCm: Double? = null,
    val muacCm: Double? = null
)

data class AgeResult(
    val ageYears: Int,
    val ageMonths: Int,
    val totalMonths: Int,
    val totalWeeks: Int
)

sealed class Result<out T> {
    data class Success<out T>(val data: T) : Result<T>()
    data class Error(val message: String) : Result<Nothing>()
}

data class GrowthDataPoint(
    val x: Float,
    val y: Float
)
