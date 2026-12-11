package com.frankensosege.frankentools.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompassEngineTest {

    @Test
    fun normalize_wrapsIntoZeroTo360() {
        assertEquals(350f, CompassEngine.normalize(-10f), 0.001f)
        assertEquals(10f, CompassEngine.normalize(370f), 0.001f)
        assertEquals(0f, CompassEngine.normalize(360f), 0.001f)
    }

    @Test
    fun directionOf_usesEightPointBoundaries() {
        assertEquals(CompassDirection.N, CompassEngine.directionOf(0f))
        assertEquals(CompassDirection.N, CompassEngine.directionOf(22.4f))
        assertEquals(CompassDirection.NE, CompassEngine.directionOf(22.5f))
        assertEquals(CompassDirection.E, CompassEngine.directionOf(90f))
        assertEquals(CompassDirection.N, CompassEngine.directionOf(337.5f))
        assertEquals(CompassDirection.N, CompassEngine.directionOf(359.9f))
    }

    @Test
    fun toDisplayAzimuth_appliesDeclinationOnlyForTrueNorth() {
        assertEquals(90f, CompassEngine.toDisplayAzimuth(90f, 10f, useTrueNorth = false), 0.001f)
        assertEquals(100f, CompassEngine.toDisplayAzimuth(90f, 10f, useTrueNorth = true), 0.001f)
    }

    @Test
    fun smoothAngle_crossesNorthBoundaryShortestWay() {
        assertEquals(0f, CompassEngine.smoothAngle(previous = 350f, current = 10f, alpha = 0.5f), 0.001f)
    }

    @Test
    fun isInterference_followsProvisionalRange() {
        assertFalse(CompassEngine.isInterference(null))
        assertFalse(CompassEngine.isInterference(45f))
        assertTrue(CompassEngine.isInterference(20f))
        assertTrue(CompassEngine.isInterference(80f))
    }

    @Test
    fun truncateToTenth_neverReaches360() {
        assertEquals(359.9f, CompassEngine.truncateToTenth(359.96f), 0.001f)
        assertEquals(0f, CompassEngine.truncateToTenth(360f), 0.001f)
        assertEquals(12.3f, CompassEngine.truncateToTenth(12.34f), 0.001f)
    }
}