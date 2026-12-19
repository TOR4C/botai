package com.companionai.app.avatar

import android.content.Context
import android.os.Handler
import android.os.Looper
import app.rive.runtime.kotlin.RiveAnimationView
import app.rive.runtime.kotlin.core.Fit
import com.companionai.app.core.interfaces.AvatarController
import com.companionai.app.core.model.EmotionType
import com.companionai.app.core.model.GestureType
import com.companionai.app.core.model.StageBgMode
import com.companionai.app.core.model.VisemeWeights
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Alternative lightweight 2D Rive renderer implementing AvatarController.
 * Expects a Rive State Machine named "State Machine 1" with optional inputs:
 * - Number: "emotion_index" (0..5), "emotion_intensity" (0..1), "mouth_open" (0..1)
 * - Trigger: "nod", "shake_head", "tilt_head", "wave"
 */
class RiveAvatarController(
    private val context: Context? = null,
    private val stateMachineName: String = "State Machine 1"
) : AvatarController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var riveView: RiveAnimationView? = null

    fun attachView(view: RiveAnimationView) {
        riveView = view
    }

    override suspend fun loadModel(path: String, framing: String) {
        val bytes = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (file.exists()) {
                    file.readBytes()
                } else {
                    context?.assets?.open(path)?.use { it.readBytes() }
                }
            }.getOrNull()
        } ?: return

        mainHandler.post {
            runCatching {
                riveView?.setRiveBytes(
                    bytes = bytes,
                    stateMachineName = stateMachineName,
                    fit = if (framing == "close_up") Fit.COVER else Fit.CONTAIN
                )
            }
        }
    }

    override fun setEmotion(emotion: EmotionType, intensity: Float) {
        val index = emotion.ordinal.toFloat()
        val clamped = intensity.coerceIn(0f, 1f)
        mainHandler.post {
            runCatching {
                riveView?.setNumberState(stateMachineName, "emotion_index", index)
                riveView?.setNumberState(stateMachineName, "emotion_intensity", clamped)
            }
        }
    }

    override fun updateLipSync(openness: Float, visemes: VisemeWeights) {
        val clamped = openness.coerceIn(0f, 1f)
        mainHandler.post {
            runCatching {
                riveView?.setNumberState(stateMachineName, "mouth_open", clamped)
                riveView?.setNumberState(stateMachineName, "viseme_aa", visemes.aa)
                riveView?.setNumberState(stateMachineName, "viseme_oh", visemes.oh)
            }
        }
    }

    override fun triggerGesture(gesture: GestureType) {
        if (gesture == GestureType.NONE) return
        val triggerName = gesture.name.lowercase()
        mainHandler.post {
            runCatching {
                riveView?.fireState(stateMachineName, triggerName)
            }
        }
    }

    override fun setStageBackground(mode: StageBgMode) {
        val colorInt = runCatching {
            if (mode == StageBgMode.TRANSPARENT) {
                android.graphics.Color.TRANSPARENT
            } else {
                android.graphics.Color.parseColor(mode.hexColor)
            }
        }.getOrDefault(android.graphics.Color.TRANSPARENT)
        mainHandler.post {
            riveView?.setBackgroundColor(colorInt)
        }
    }

    override fun setTargetFps(fps: Int) = Unit

    override fun setShadowsEnabled(enabled: Boolean) = Unit

    override fun pauseRendering() {
        mainHandler.post { runCatching { riveView?.pause() } }
    }

    override fun resumeRendering() {
        mainHandler.post { runCatching { riveView?.play() } }
    }

    override fun release() {
        mainHandler.post {
            runCatching { riveView?.stop() }
            riveView = null
        }
    }
}
