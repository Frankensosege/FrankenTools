package com.frankensosege.frankentools.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun fromHour_followsDaylightBoundaries() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromHour(0))
        assertEquals(ThemeMode.DARK, ThemeMode.fromHour(5))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromHour(6))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromHour(17))
        assertEquals(ThemeMode.DARK, ThemeMode.fromHour(18))
    }
}