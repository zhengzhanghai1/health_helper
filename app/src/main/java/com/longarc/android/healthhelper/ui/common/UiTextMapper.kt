package com.longarc.android.healthhelper.ui.common

import android.content.Context
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.model.BloodPressureType
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.model.BloodSugarType
import com.longarc.android.healthhelper.model.RecordKind

object UiTextMapper {
    fun bpTypeText(context: Context, type: BloodPressureType): String = when (type) {
        BloodPressureType.LOW -> context.getString(R.string.low_bp)
        BloodPressureType.IDEAL -> context.getString(R.string.ideal_bp)
        BloodPressureType.NORMAL -> context.getString(R.string.normal_bp)
        BloodPressureType.NORMAL_HIGH -> context.getString(R.string.normal_high_bp)
        BloodPressureType.HYPERTENSION -> context.getString(R.string.high_bp)
    }

    fun bgTypeText(context: Context, type: BloodSugarType): String = when (type) {
        BloodSugarType.HYPO -> context.getString(R.string.hypo_bg)
        BloodSugarType.NORMAL -> context.getString(R.string.normal_bg)
        BloodSugarType.ELEVATED -> context.getString(R.string.elevated_bg)
        BloodSugarType.HYPER -> context.getString(R.string.hyper_bg)
    }

    fun bgStateText(context: Context, state: BloodSugarState): String = when (state) {
        BloodSugarState.ALL -> context.getString(R.string.all)
        BloodSugarState.DEFAULT -> context.getString(R.string.default_state)
        BloodSugarState.DURING_FASTING -> context.getString(R.string.during_fasting)
        BloodSugarState.BEFORE_EATING -> context.getString(R.string.before_eating)
        BloodSugarState.AFTER_EATING_1H -> context.getString(R.string.after_eating_1h)
        BloodSugarState.AFTER_EATING_2H -> context.getString(R.string.after_eating_2h)
        BloodSugarState.BEFORE_BEDTIME -> context.getString(R.string.before_bedtime)
        BloodSugarState.BEFORE_WORKOUT -> context.getString(R.string.before_workout)
        BloodSugarState.AFTER_WORKOUT -> context.getString(R.string.after_workout)
    }

    fun recordKindText(context: Context, kind: RecordKind): String = when (kind) {
        RecordKind.HEART_RATE -> context.getString(R.string.heart_rate)
        RecordKind.BLOOD_PRESSURE -> context.getString(R.string.blood_pressure)
        RecordKind.BLOOD_SUGAR -> context.getString(R.string.blood_sugar)
    }
}
