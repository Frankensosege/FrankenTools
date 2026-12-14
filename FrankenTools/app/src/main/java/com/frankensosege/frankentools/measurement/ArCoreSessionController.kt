package com.frankensosege.frankentools.measurement

import android.app.Activity
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException

sealed interface SessionResult {
    data class Running(val depthSupported: Boolean) : SessionResult
    data object InstallPending : SessionResult
    data object InstallRequired : SessionResult
    data object Unsupported : SessionResult
    data object Error : SessionResult
}

/**
 * ARCore Session 수명주기 관리. 메인 스레드에서 resume/pause/close를 호출하고,
 * GL 스레드는 [runningSession]만 읽음. 호출 순서: GL 뷰 onPause → [pause] / [resume] → GL 뷰 onResume.
 */
class ArCoreSessionController {

    private var session: Session? = null
    private var installRequested = false
    @Volatile
    var depthSupported: Boolean = false
        private set

    @Volatile
    private var running: Session? = null

    fun runningSession(): Session? = running

    fun resume(activity: Activity): SessionResult {
        try {
            if (session == null) {
                val status = ArCoreApk.getInstance().requestInstall(activity, !installRequested)
                if (status == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                    installRequested = true
                    return SessionResult.InstallPending
                }
                session = createConfiguredSession(activity)
            }
            val current = checkNotNull(session)
            current.resume()
            running = current
            return SessionResult.Running(depthSupported)
        } catch (_: UnavailableUserDeclinedInstallationException) {
            return SessionResult.InstallRequired
        } catch (_: UnavailableArcoreNotInstalledException) {
            return SessionResult.InstallRequired
        } catch (_: UnavailableApkTooOldException) {
            return SessionResult.InstallRequired
        } catch (_: UnavailableDeviceNotCompatibleException) {
            return SessionResult.Unsupported
        } catch (_: UnavailableException) {
            return SessionResult.Error
        } catch (_: CameraNotAvailableException) {
            return SessionResult.Error
        } catch (_: SecurityException) {
            return SessionResult.Error
        }
    }

    /** 재시도 시 설치 요청 상태를 초기화함. */
    fun resetInstallRequest() {
        installRequested = false
    }

    fun pause() {
        running = null
        session?.pause()
    }

    fun close() {
        running = null
        session?.close()
        session = null
    }

    private fun createConfiguredSession(activity: Activity): Session {
        val created = Session(activity.applicationContext)
        val depth = created.isDepthModeSupported(Config.DepthMode.AUTOMATIC)
        val config = Config(created).apply {
            setFocusMode(Config.FocusMode.AUTO)
            setPlaneFindingMode(Config.PlaneFindingMode.DISABLED)
            setLightEstimationMode(Config.LightEstimationMode.DISABLED)
            setDepthMode(if (depth) Config.DepthMode.AUTOMATIC else Config.DepthMode.DISABLED)
        }
        created.configure(config)
        depthSupported = depth
        return created
    }
}