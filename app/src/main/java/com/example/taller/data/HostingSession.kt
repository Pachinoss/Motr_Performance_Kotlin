package com.example.taller.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.taller.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayInputStream
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Comparte las cookies del hosting entre su verificación web y las peticiones nativas. */
class HostingSession(context: Context) : CookieJar {
    val userAgent = "MotorPerformanceAndroid/${BuildConfig.VERSION_NAME}"
    private val applicationContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val verificationMutex = Mutex()
    private val approvedBase = BuildConfig.API_BASE_URL.toHttpUrlOrNull()
    private val localCookies = mutableListOf<Cookie>()

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (isLocalDevelopment(url)) return synchronized(localCookies) {
            localCookies.removeAll { it.expiresAt <= System.currentTimeMillis() }
            localCookies.filter { it.matches(url) }
        }
        if (!isApproved(url)) return emptyList()
        // Esta API nativa incluye las cookies HttpOnly, sin exponerlas a JavaScript.
        return withCookies { cookieManager ->
            cookieManager.getCookie(url.toString()).orEmpty().split(';').mapNotNull { value ->
                Cookie.parse(url, value.trim())
            }
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (isLocalDevelopment(url)) {
            synchronized(localCookies) {
                cookies.forEach { cookie ->
                    localCookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                    localCookies.add(cookie)
                }
            }
            return
        }
        if (!isApproved(url) || cookies.isEmpty()) return
        withCookies { cookieManager ->
            cookies.forEach { cookie -> cookieManager.setCookie(url.toString(), cookie.toString()) }
            // OkHttp llama en su hilo de red. flush conserva también las rotaciones de sesión PHP.
            if (Looper.myLooper() != Looper.getMainLooper()) cookieManager.flush()
        }
    }

    suspend fun verify(baseUrl: String) {
        val base = baseUrl.toHttpUrlOrNull()
        if (base == null || !isApproved(base) || !base.encodedPath.endsWith('/')) {
            throw IOException("La dirección segura del taller no es válida.")
        }
        val endpoint = base.resolve("api/session")?.newBuilder()
            ?.addQueryParameter("client", "android")?.build()
            ?: throw IOException("No se pudo preparar la conexión con el taller.")

        // Cada navegación dispone de su propio plazo, después de obtener el bloqueo.
        verificationMutex.withLock {
            try {
                withTimeout(20_000L) {
                    withContext(Dispatchers.Main.immediate) { verifyInWebView(endpoint) }
                    withContext(Dispatchers.IO) { withCookies { it.flush() } }
                }
            } catch (timeout: TimeoutCancellationException) {
                throw IOException("El servidor tardó demasiado en verificar la conexión. Inténtalo de nuevo.", timeout)
            }
        }
    }

    private fun isApproved(url: HttpUrl): Boolean {
        val base = approvedBase ?: return false
        return base.isHttps && url.isHttps && url.host == base.host && url.port == base.port &&
            url.username.isEmpty() && url.password.isEmpty()
    }

    private fun isLocalDevelopment(url: HttpUrl): Boolean {
        val base = approvedBase ?: return false
        return (BuildConfig.DEBUG || BuildConfig.BUILD_TYPE == "localRelease") &&
            !base.isHttps && !url.isHttps && base.host == url.host && base.port == url.port &&
            url.host in setOf("127.0.0.1", "localhost", "10.0.2.2")
    }

    private fun manager(): CookieManager = try {
        // Se obtiene al usar la sesión, nunca durante la construcción del ViewModel.
        CookieManager.getInstance()
    } catch (failure: RuntimeException) {
        throw webViewUnavailable(failure)
    } catch (failure: LinkageError) {
        throw webViewUnavailable(failure)
    }

    private fun webViewUnavailable(cause: Throwable) = IOException(
        "No se pudo preparar la conexión web. Actualiza Android System WebView e inténtalo de nuevo.", cause
    )

    private fun <T> withCookies(action: (CookieManager) -> T): T = try {
        action(manager())
    } catch (failure: RuntimeException) {
        throw webViewUnavailable(failure)
    } catch (failure: LinkageError) {
        throw webViewUnavailable(failure)
    }

    private fun hasServerCookies(url: String): Boolean = withCookies { cookieManager ->
        val names = cookieManager.getCookie(url).orEmpty().split(';').map { it.substringBefore('=').trim() }
        val hostingCookie = "__test" in names
        val phpSession = names.any { it.contains("SESSID", ignoreCase = true) || it.contains("SESSION", ignoreCase = true) }
        hostingCookie && phpSession
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun verifyInWebView(endpoint: HttpUrl) = suspendCancellableCoroutine<Unit> { continuation ->
        var browser: WebView? = null
        var finished = false
        var navigation = 0

        fun finish(error: IOException? = null) {
            if (finished) return
            finished = true
            val currentBrowser = browser
            browser = null
            // Todas las operaciones del WebView, incluida su destrucción, se hacen en Main.
            runCatching {
                currentBrowser?.stopLoading()
                currentBrowser?.webViewClient = WebViewClient()
                currentBrowser?.removeAllViews()
                currentBrowser?.destroy()
            }
            if (continuation.isActive) {
                if (error == null) continuation.resume(Unit) else continuation.resumeWithException(error)
            }
        }

        continuation.invokeOnCancellation {
            if (Looper.myLooper() == Looper.getMainLooper()) finish()
            else mainHandler.post { finish() }
        }
        if (!continuation.isActive) return@suspendCancellableCoroutine

        try {
            val cookieManager = manager()
            cookieManager.setAcceptCookie(true)
            val view = WebView(applicationContext)
            browser = view
            cookieManager.setAcceptThirdPartyCookies(view, false)
            view.settings.apply {
                userAgentString = userAgent
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                safeBrowsingEnabled = true
            }
            view.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val allowed = request.url.toString().toHttpUrlOrNull()?.let(::isApproved) == true
                    if (!allowed && request.isForMainFrame) {
                        finish(IOException("La verificación intentó salir del servidor seguro del taller."))
                    }
                    return !allowed
                }

                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    val allowed = request.url.toString().toHttpUrlOrNull()?.let(::isApproved) == true
                    if (allowed) return null
                    if (request.isForMainFrame) mainHandler.post {
                        finish(IOException("La verificación intentó salir del servidor seguro del taller."))
                    }
                    return WebResourceResponse(
                        "text/plain", "UTF-8", 403, "Blocked", emptyMap(),
                        ByteArrayInputStream(byteArrayOf())
                    )
                }

                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    navigation++
                    if (url.toHttpUrlOrNull()?.let(::isApproved) != true) {
                        finish(IOException("La verificación intentó salir del servidor seguro del taller."))
                    }
                }

                override fun onPageFinished(view: WebView, url: String) {
                    if (finished || url.toHttpUrlOrNull()?.let(::isApproved) != true) return
                    val currentNavigation = navigation
                    // Solo detecta si la navegación sigue en la comprobación; el servidor ejecuta su propio JS.
                    try {
                        view.evaluateJavascript(
                            "Boolean(document.querySelector('script[src*=\"aes.js\"]') || typeof slowAES !== 'undefined')"
                        ) { challengePage ->
                            if (finished || currentNavigation != navigation || view.url != url) return@evaluateJavascript
                            try {
                                if (challengePage == "false" && hasServerCookies(url)) finish()
                            } catch (failure: IOException) {
                                finish(failure)
                            }
                        }
                    } catch (failure: RuntimeException) {
                        finish(webViewUnavailable(failure))
                    } catch (failure: LinkageError) {
                        finish(webViewUnavailable(failure))
                    }
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) finish(IOException("No se pudo verificar la conexión con el taller."))
                }

                override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                    handler.cancel()
                    finish(IOException("No se pudo verificar la conexión segura con el taller."))
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    finish(IOException("La verificación web se ha interrumpido. Inténtalo de nuevo."))
                    return true
                }
            }
            view.loadUrl(endpoint.toString())
        } catch (failure: IOException) {
            finish(failure)
        } catch (failure: RuntimeException) {
            finish(webViewUnavailable(failure))
        } catch (failure: LinkageError) {
            finish(webViewUnavailable(failure))
        }
    }
}
