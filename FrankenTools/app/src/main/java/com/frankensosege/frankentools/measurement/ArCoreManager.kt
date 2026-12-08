package com.frankensosege.frankentools.measurement

import android.content.Context
import com.google.ar.core.ArCoreApk
import kotlinx.coroutines.delay

enum class ArCoreSupport {
    UNKNOWN,
    READY,
    INSTALL_REQUIRED,
    UNSUPPORTED,
}

class ArCoreManager(context: Context) {

    private val appContext: Context = context.applicationContext

    suspend fun checkSupport(): ArCoreSupport {
        repeat(MAX_POLL_COUNT) {
            val availability = ArCoreApk.getInstance().checkAvailability(appContext)
            if (!availability.isTransient) return availability.toSupport()
            delay(POLL_INTERVAL_MILLIS)
        }
        return ArCoreSupport.UNKNOWN
    }

    private companion object {
        const val MAX_POLL_COUNT = 10
        const val POLL_INTERVAL_MILLIS = 200L
    }
}

private fun ArCoreApk.Availability.toSupport(): ArCoreSupport = when (this) {
    ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArCoreSupport.READY
    ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
    ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED,
        -> ArCoreSupport.INSTALL_REQUIRED
    ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE -> ArCoreSupport.UNSUPPORTED
    else -> ArCoreSupport.UNKNOWN
}