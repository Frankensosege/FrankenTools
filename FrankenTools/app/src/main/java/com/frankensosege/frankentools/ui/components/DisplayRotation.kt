package com.frankensosege.frankentools.ui.components

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Surface
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

@Composable
fun rememberDisplayRotation(): Int {
    val context = LocalContext.current
    val view = LocalView.current
    var rotation by remember(view) { mutableIntStateOf(view.displayRotation()) }

    DisposableEffect(context, view) {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                rotation = view.displayRotation()
            }
        }
        displayManager?.registerDisplayListener(listener, null)
        rotation = view.displayRotation()
        onDispose { displayManager?.unregisterDisplayListener(listener) }
    }
    return rotation
}

/** 호출된 동안에만 화면 꺼짐을 방지하고, 컴포지션 이탈 시 해제함. */
@Composable
fun KeepScreenOnEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

private fun View.displayRotation(): Int = display?.rotation ?: Surface.ROTATION_0