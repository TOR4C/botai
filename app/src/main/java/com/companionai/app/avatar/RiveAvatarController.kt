package com.companionai.app.avatar

import com.companionai.app.core.interfaces.AvatarController
import com.companionai.app.core.model.EmotionType
import com.companionai.app.core.model.GestureType
import com.companionai.app.core.model.StageBgMode
import com.companionai.app.core.model.VisemeWeights

/**
 * Alternative lightweight 2D Rive renderer adapter.
 * Conforms to the same AvatarController contract so Orchestrator remains engine-agnostic.
 */
class RiveAvatarController : AvatarController {
    override suspend fun loadModel(path: String, framing: String) = Unit
    override fun setEmotion(emotion: EmotionType, intensity: Float) = Unit
    override fun updateLipSync(openness: Float, visemes: VisemeWeights) = Unit
    override fun triggerGesture(gesture: GestureType) = Unit
    override fun setStageBackground(mode: StageBgMode) = Unit
    override fun setTargetFps(fps: Int) = Unit
    override fun setShadowsEnabled(enabled: Boolean) = Unit
    override fun pauseRendering() = Unit
    override fun resumeRendering() = Unit
    override fun release() = Unit
}
