package com.frankensosege.frankentools.measurement

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.view.Surface
import com.google.ar.core.Session
import com.google.ar.core.exceptions.CameraNotAvailableException
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class ArCoreRenderer(
    private val controller: ArCoreSessionController,
    private val probe: DepthProbe? = null,
    private val processor: MeasurementFrameProcessor? = null,
) : GLSurfaceView.Renderer {

    private val background = BackgroundRenderer()

    @Volatile
    private var displayRotation = Surface.ROTATION_0

    @Volatile
    private var geometryChanged = true

    private var viewportWidth = 0
    private var viewportHeight = 0
    private var boundSession: Session? = null

    fun onDisplayRotationChange(rotation: Int) {
        displayRotation = rotation
        geometryChanged = true
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        background.createOnGlThread()
        boundSession = null
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width
        viewportHeight = height
        geometryChanged = true
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val session = controller.runningSession() ?: return

        if (boundSession !== session) {
            session.setCameraTextureName(background.textureId)
            boundSession = session
            geometryChanged = true
        }
        if (geometryChanged && viewportWidth > 0 && viewportHeight > 0) {
            session.setDisplayGeometry(displayRotation, viewportWidth, viewportHeight)
            geometryChanged = false
        }

        val frame = try {
            session.update()
        } catch (_: CameraNotAvailableException) {
            return
        }
        background.draw(frame)
        probe?.onFrame(frame)
        processor?.onFrame(frame)
    }
}