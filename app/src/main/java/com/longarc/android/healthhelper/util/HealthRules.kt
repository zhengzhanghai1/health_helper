package com.longarc.android.healthhelper.util

import com.longarc.android.healthhelper.model.BloodPressureType
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.model.BloodSugarType

object HealthRules {
    fun classifyBloodPressure(systolic: Int, diastolic: Int): BloodPressureType {
        return when {
            systolic >= 140 || diastolic >= 90 -> BloodPressureType.HYPERTENSION
            systolic < 90 || diastolic < 60 -> BloodPressureType.LOW
            systolic in 130..139 || diastolic in 85..89 -> BloodPressureType.NORMAL_HIGH
            systolic in 120..129 || diastolic in 80..84 -> BloodPressureType.NORMAL
            else -> BloodPressureType.IDEAL
        }
    }

    fun classifyBloodSugar(valueMmolL: Double, state: BloodSugarState): BloodSugarType {
        if (valueMmolL < 3.9) return BloodSugarType.HYPO

        val (normalMax, elevatedMax) = when (state) {
            BloodSugarState.DURING_FASTING,
            BloodSugarState.BEFORE_EATING -> 5.5 to 6.9

            BloodSugarState.AFTER_EATING_1H -> 7.8 to 10.9
            BloodSugarState.AFTER_EATING_2H -> 7.8 to 11.0

            BloodSugarState.DEFAULT,
            BloodSugarState.BEFORE_BEDTIME,
            BloodSugarState.BEFORE_WORKOUT,
            BloodSugarState.AFTER_WORKOUT,
            BloodSugarState.ALL -> 7.8 to 11.0
        }

        return when {
            valueMmolL <= normalMax -> BloodSugarType.NORMAL
            valueMmolL <= elevatedMax -> BloodSugarType.ELEVATED
            else -> BloodSugarType.HYPER
        }
    }
}
