package com.frankensosege.frankentools.sensor

import android.view.Surface
import com.frankensosege.frankentools.data.model.LevelTolerance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelEngineTest {

    @Test
    fun flatDevice_isZeroRollAndPitch() {
        val sample = LevelEngine.tiltFromAccelerometer(0f, 0f, 9.81f, Surface.ROTATION_0)
        assertEquals(0f, sample.roll, 0.01f)
        assertEquals(0f, sample.pitch, 0.01f)
    }

    @Test
    fun rightEdgeLower_givesPositiveRoll() {
        val sample = LevelEngine.tiltFromAccelerometer(-1.71f, 0f, 9.66f, Surface.ROTATION_0)
        assertEquals(10f, sample.roll, 0.5f)
    }

    @Test
    fun landscapeRotation_swapsAxes() {
        val sample = LevelEngine.tiltFromAccelerometer(0f, 1.71f, 9.66f, Surface.ROTATION_90)
        assertEquals(10f, sample.roll, 0.5f)
    }

    @Test
    fun isLevel_usesToleranceInclusive() {
        assertTrue(LevelEngine.isLevel(TiltSample(1.0f, -1.0f), LevelTolerance.ONE))
        assertFalse(LevelEngine.isLevel(TiltSample(1.1f, 0f), LevelTolerance.ONE))
    }
}