package com.frankensosege.frankentools.ui.measurement

import com.frankensosege.frankentools.data.model.SelectedUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class MeasurementFormatterTest {

    @Test
    fun metric() {
        assertEquals("1.23 m", MeasurementFormatter.distance(1.234f, SelectedUnit.METRIC))
        assertEquals("31.2 cm", MeasurementFormatter.size(0.312f, SelectedUnit.METRIC))
        assertEquals("1.50 m", MeasurementFormatter.size(1.5f, SelectedUnit.METRIC))
    }

    @Test
    fun imperial() {
        assertEquals("1.09 yd", MeasurementFormatter.distance(1f, SelectedUnit.IMPERIAL))
        assertEquals("10.0 in", MeasurementFormatter.size(0.254f, SelectedUnit.IMPERIAL))
    }
}
