package com.example.webview

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

class KotaroWebViewController {
    internal var webView: WebView? = null
    internal var customViewCallback: WebChromeClient.CustomViewCallback? = null
    internal var defaultUrl: String = "https://watch.imrtl.dev"

    fun reload() {
        val wv = webView ?: return
        val currentUrl = wv.url
        if (currentUrl.isNullOrBlank() || currentUrl == "about:blank" || !currentUrl.startsWith("http")) {
            wv.loadUrl(defaultUrl)
        } else {
            wv.reload()
        }
    }

    fun goBack(): Boolean {
        val wv = webView ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun sendChatMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        webView?.evaluateJavascript(NekoScriptInjector.buildSendChatScript(trimmed), null)
    }

    fun moveRemoteMouse(normX: Float, normY: Float) {
        webView?.evaluateJavascript(NekoScriptInjector.buildMouseMoveScript(normX, normY), null)
    }

    fun clickRemoteMouse(normX: Float, normY: Float, rightButton: Boolean = false) {
        webView?.evaluateJavascript(
            NekoScriptInjector.buildMouseClickScript(normX, normY, rightButton),
            null
        )
    }

    fun scrollRemoteMouse(normX: Float, normY: Float, deltaY: Float) {
        webView?.evaluateJavascript(
            NekoScriptInjector.buildMouseWheelScript(normX, normY, deltaY),
            null
        )
    }

    fun toggleRemoteControl() {
        webView?.evaluateJavascript(NekoScriptInjector.buildToggleControlScript(), null)
    }

    fun syncLayout(isDark: Boolean, isFullscreen: Boolean) {
        webView?.evaluateJavascript(
            NekoScriptInjector.buildSyncScript(isDark = isDark, isFullscreen = isFullscreen),
            null
        )
    }

    fun hideCustomView() {
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
    }
}

private class KotaroJsBridge(
    private val onSnapshot: (String) -> Unit
) {
    @JavascriptInterface
    fun onRoomSnapshot(json: String) {
        onSnapshot(json)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun KotaroWebViewHost(
    url: String,
    isDark: Boolean,
    isFullscreen: Boolean,
    controller: KotaroWebViewController,
    onProgressChanged: (Int) -> Unit,
    onPageReady: () -> Unit,
    onPageError: (String) -> Unit,
    onCanGoBackChanged: (Boolean) -> Unit,
    onEnterNativeCustomView: (View) -> Unit,
    onExitNativeCustomView: () -> Unit,
    onRoomSnapshot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentIsDark by rememberUpdatedState(isDark)
    val currentIsFullscreen by rememberUpdatedState(isFullscreen)
    val currentOnProgress by rememberUpdatedState(onProgressChanged)
    val currentOnReady by rememberUpdatedState(onPageReady)
    val currentOnError by rememberUpdatedState(onPageError)
    val currentOnCanGoBack by rememberUpdatedState(onCanGoBackChanged)
    val currentOnEnterCustomView by rememberUpdatedState(onEnterNativeCustomView)
    val currentOnExitCustomView by rememberUpdatedState(onExitNativeCustomView)
    val currentOnRoomSnapshot by rememberUpdatedState(onRoomSnapshot)

    var pendingAudioRequest by remember { mutableStateOf<PermissionRequest?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val req = pendingAudioRequest
        pendingAudioRequest = null
        if (req != null) {
            if (granted) {
                req.grant(req.resources)
            } else {
                val nonAudio = req.resources.filter { it != PermissionRequest.RESOURCE_AUDIO_CAPTURE }
                if (nonAudio.isNotEmpty()) {
                    req.grant(nonAudio.toTypedArray())
                } else {
                    req.deny()
                }
            }
        }
    }

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.TRANSPARENT)

            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(true)
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = WebSettings.LOAD_DEFAULT
                userAgentString = userAgentString.replace("; wv", "")
            }

            addJavascriptInterface(
                KotaroJsBridge { payload ->
                    post { currentOnRoomSnapshot(payload) }
                },
                "KotaroBridge"
            )

            webViewClient = object : WebViewClient() {
                private var mainFrameError = false

                override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, pageUrl, favicon)
                    mainFrameError = false
                    currentOnCanGoBack(view?.canGoBack() == true)
                }

                override fun onPageFinished(view: WebView?, pageUrl: String?) {
                    super.onPageFinished(view, pageUrl)
                    CookieManager.getInstance().flush()
                    currentOnCanGoBack(view?.canGoBack() == true)
                    if (!mainFrameError) {
                        currentOnReady()
                        view?.evaluateJavascript(
                            NekoScriptInjector.buildSyncScript(
                                isDark = currentIsDark,
                                isFullscreen = currentIsFullscreen
                            ),
                            null
                        )
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        mainFrameError = true
                        val reason = error?.description?.toString()?.ifBlank { null }
                            ?: "Unable to reach watch.imrtl.dev"
                        currentOnError(reason)
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    mainFrameError = true
                    handler?.cancel()
                    currentOnError("Secure connection verification failed.")
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    currentOnProgress(newProgress)
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    if (request == null) return
                    val needsMic = request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                    if (needsMic) {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            request.grant(request.resources)
                        } else {
                            pendingAudioRequest?.deny()
                            pendingAudioRequest = request
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    } else {
                        val safeResources = request.resources.filter {
                            it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                        }
                        if (safeResources.isNotEmpty()) {
                            request.grant(safeResources.toTypedArray())
                        } else {
                            request.deny()
                        }
                    }
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    controller.customViewCallback = callback
                    currentOnEnterCustomView(view)
                }

                override fun onHideCustomView() {
                    controller.customViewCallback = null
                    currentOnExitCustomView()
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val targetUrl = view?.hitTestResult?.extra
                    if (!targetUrl.isNullOrBlank()) {
                        view.loadUrl(targetUrl)
                    }
                    return false
                }
            }

            controller.webView = this
            loadUrl(url)
        }
    }

    LaunchedEffect(isDark, isFullscreen) {
        controller.syncLayout(isDark = isDark, isFullscreen = isFullscreen)
    }

    DisposableEffect(lifecycleOwner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    CookieManager.getInstance().flush()
                    webView.onPause()
                }
                Lifecycle.Event.ON_DESTROY -> {
                    CookieManager.getInstance().flush()
                    controller.webView = null
                    webView.destroy()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun CustomVideoViewHost(
    customView: View,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            FrameLayout(context).apply {
                (customView.parent as? ViewGroup)?.removeView(customView)
                addView(
                    customView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        },
        update = { container ->
            if (customView.parent !== container) {
                (customView.parent as? ViewGroup)?.removeView(customView)
                container.removeAllViews()
                container.addView(
                    customView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        },
        modifier = modifier
    )
}
