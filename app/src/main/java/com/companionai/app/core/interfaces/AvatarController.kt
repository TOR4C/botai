package com.companionai.app.core.interfaces

import com.companionai.app.core.model.EmotionType
import com.companionai.app.core.model.GestureType
import com.companionai.app.core.model.StageBgMode
import com.companionai.app.core.model.VisemeWeights

interface AvatarController {
    suspend fun loadModel(path: String, framing: String)
    fun setEmotion(emotion: EmotionType, intensity: Float)
    fun updateLipSync(openness: Float, visemes: VisemeWeights)
    fun triggerGesture(gesture: GestureType)
    fun setStageBackground(mode: StageBgMode)
    fun setTargetFps(fps: Int)
    fun setShadowsEnabled(enabled: Boolean)
    fun pauseRendering()
    fun resumeRendering()
    fun release()
}
