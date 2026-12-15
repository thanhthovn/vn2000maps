package com.thanhtho.vn2000maps

data class SurveyLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String
)
