package com.longarc.android.healthhelper.model

enum class RecordKind {
    HEART_RATE,
    BLOOD_PRESSURE,
    BLOOD_SUGAR
}

enum class BloodPressureType {
    LOW,
    IDEAL,
    NORMAL,
    NORMAL_HIGH,
    HYPERTENSION
}

enum class BloodSugarType {
    HYPO,
    NORMAL,
    ELEVATED,
    HYPER
}

enum class BloodSugarState {
    ALL,
    DEFAULT,
    DURING_FASTING,
    BEFORE_EATING,
    AFTER_EATING_1H,
    AFTER_EATING_2H,
    BEFORE_BEDTIME,
    BEFORE_WORKOUT,
    AFTER_WORKOUT
}

data class HeartRateRecord(
    val id: Long,
    val bpm: Int,
    val measuredAt: Long
)

data class BloodPressureRecord(
    val id: Long,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int,
    val measuredAt: Long,
    val type: BloodPressureType
)

data class BloodSugarRecord(
    val id: Long,
    val valueMmolL: Double,
    val state: BloodSugarState,
    val measuredAt: Long,
    val type: BloodSugarType
)

data class Reminder(
    val id: Long,
    val kind: RecordKind,
    val hour: Int,
    val minute: Int,
    val weekdaysMask: Int,
    val enabled: Boolean
)

data class BloodPressureStats(
    val maxSystolic: Int,
    val minSystolic: Int,
    val avgSystolic: Double,
    val maxDiastolic: Int,
    val minDiastolic: Int,
    val avgDiastolic: Double,
    val total: Int
)

data class BloodSugarStats(
    val latest: Double,
    val avg3Days: Double,
    val avgTotal: Double,
    val total: Int
)
