package com.frankensosege.frankentools.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

object PermissionCoordinator {
    const val CAMERA = Manifest.permission.CAMERA
    const val COARSE_LOCATION = Manifest.permission.ACCESS_COARSE_LOCATION

    fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}