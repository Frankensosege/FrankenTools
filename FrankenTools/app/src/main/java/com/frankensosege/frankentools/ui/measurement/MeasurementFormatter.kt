package com.frankensosege.frankentools.ui.measurement

import com.frankensosege.frankentools.data.model.SelectedUnit
import java.util.Locale

/** 내부 기준 단위(m)를 표시 문자열로 환산함. */
object MeasurementFormatter {

    private const val YARDS_PER_METER = 1.0936133f
    private const val INCHES_PER_METER = 39.370079f
    private const val CM_PER_METER = 100f

    fun distance(meters: Float, unit: SelectedUnit): String = when (unit) {
        SelectedUnit.METRIC -> String.format(Locale.US, "%.2f m", meters)
        SelectedUnit.IMPERIAL -> String.format(Locale.US, "%.2f yd", meters * YARDS_PER_METER)
    }

    fun size(meters: Float, unit: SelectedUnit): String = when (unit) {
        SelectedUnit.METRIC -> if (meters < 1f) {
            String.format(Locale.US, "%.1f cm", meters * CM_PER_METER)
        } else {
            String.format(Locale.US, "%.2f m", meters)
        }
        SelectedUnit.IMPERIAL -> String.format(Locale.US, "%.1f in", meters * INCHES_PER_METER)
    }
}
