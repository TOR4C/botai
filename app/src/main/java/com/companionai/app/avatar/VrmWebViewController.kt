package com.companionai.app.avatar

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.companionai.app.core.interfaces.AvatarController
import com.companionai.app.core.model.EmotionType
import com.companionai.app.core.model.GestureType
import com.companionai.app.core.model.StageBgMode
import com.companionai.app.core.model.VisemeWeights

class VrmWebViewController(private val context: Context) : AvatarController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val assetLoader = WebViewAssetLoader.Builder()
        .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
        .addPathHandler("/files/", WebViewAssetLoader.InternalStoragePathHandler(context, context.filesDir))
        .build()

    private var webView: WebView? = null
    private var pageReady = false
    private val pendingScripts = ArrayDeque<String>()

    @SuppressLint("SetJavaScriptEnabled")
    fun attachWebView(view: WebView) {
        if (webView === view) return
        webView = view
        pageReady = false

        view.setBackgroundColor(Color.TRANSPARENT)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            cacheMode = WebSettings.LOAD_NO_CACHE
            mediaPlaybackRequiresUserGesture = false
        }

        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                v: WebView?,
                request: WebResourceRequest
            ): WebResourceResponse? {
                return assetLoader.shouldInterceptRequest(request.url)
            }

            override fun onPageFinished(v: WebView?, url: String?) {
                super.onPageFinished(v, url)
                pageReady = true
                flushPendingScripts()
            }
        }

        view.loadUrl("https://appassets.androidplatform.net/assets/vrm_stage/index.html")
    }

    private fun evalJs(script: String) {
        mainHandler.post {
            val view = webView
            if (view == null || !pageReady) {
                if (pendingScripts.size < 24) pendingScripts.addLast(script)
                return@post
            }
            view.evaluateJavascript(script, null)
        }
    }

    private fun flushPendingScripts() {
        val view = webView ?: return
        while (pendingScripts.isNotEmpty()) {
            val script = pendingScripts.removeFirst()
            view.evaluateJavascript(script, null)
        }
    }

    fun loadModelWithStyle(
        path: String,
        framing: String,
        accentHex: String,
        personaName: String,
        scale: Float = 1.0f
    ) {
        val resolvedPath = toWebViewAssetUrl(path)
        val safePath = escapeJs(resolvedPath)
        val safeFraming = escapeJs(framing)
        val safeAccent = escapeJs(accentHex)
        val safeName = escapeJs(personaName)
        val safeScale = scale.coerceIn(0.65f, 1.45f)
        evalJs("window.CompanionStage && window.CompanionStage.loadModel('$safePath','$safeFraming','$safeAccent','$safeName',$safeScale);")
    }

    private fun toWebViewAssetUrl(rawPath: String): String {
        val filesRoot = context.filesDir.absolutePath.trimEnd('/') + "/"
        return if (rawPath.startsWith(filesRoot)) {
            val relative = rawPath.removePrefix(filesRoot)
            "https://appassets.androidplatform.net/files/$relative"
        } else {
            rawPath
        }
    }

    override suspend fun loadModel(path: String, framing: String) {
        loadModelWithStyle(path, framing, "#2BD4E0", "Companion")
    }

    override fun setEmotion(emotion: EmotionType, intensity: Float) {
        val safeEmo = emotion.name.lowercase()
        val safeInt = intensity.coerceIn(0f, 1f)
        evalJs("window.CompanionStage && window.CompanionStage.setEmotion('$safeEmo', $safeInt);")
    }

    override fun updateLipSync(openness: Float, visemes: VisemeWeights) {
        val o = openness.coerceIn(0f, 1f)
        evalJs(
            "window.CompanionStage && window.CompanionStage.updateLipSync($o,${visemes.aa},${visemes.ih},${visemes.ou},${visemes.ee},${visemes.oh});"
        )
    }

    override fun triggerGesture(gesture: GestureType) {
        if (gesture == GestureType.NONE) return
        val g = gesture.name.lowercase()
        evalJs("window.CompanionStage && window.CompanionStage.triggerGesture('$g');")
    }

    override fun setStageBackground(mode: StageBgMode) {
        evalJs("window.CompanionStage && window.CompanionStage.setBackground('${mode.name}','${mode.hexColor}');")
    }

    override fun setTargetFps(fps: Int) {
        evalJs("window.CompanionStage && window.CompanionStage.setTargetFps($fps);")
    }

    override fun setShadowsEnabled(enabled: Boolean) {
        evalJs("window.CompanionStage && window.CompanionStage.setShadowsEnabled($enabled);")
    }

    override fun pauseRendering() {
        evalJs("window.CompanionStage && window.CompanionStage.pause();")
        mainHandler.post { webView?.onPause() }
    }

    override fun resumeRendering() {
        mainHandler.post { webView?.onResume() }
        evalJs("window.CompanionStage && window.CompanionStage.resume();")
    }

    override fun release() {
        mainHandler.post {
            pendingScripts.clear()
            webView?.stopLoading()
            webView?.destroy()
            webView = null
            pageReady = false
        }
    }

    private fun escapeJs(input: String): String =
        input.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "")
}
