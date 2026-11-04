package br.com.noticiastech.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import java.io.ByteArrayInputStream

/** Domínios de anúncios e redes de pop-up mais comuns (lista básica). */
private val AD_DOMAINS = listOf(
    "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
    "adsystem.com", "adnxs.com", "adsrvr.org", "criteo.com", "criteo.net", "taboola.com",
    "outbrain.com", "popads.net", "popcash.net", "propellerads.com", "propellerclick.com",
    "exoclick.com", "exosrv.com", "adsterra.com", "juicyads.com", "trafficjunky.net",
    "clickadu.com", "hilltopads.net", "adcash.com", "revcontent.com", "mgid.com",
    "zedo.com", "pubmatic.com", "rubiconproject.com", "openx.net", "smartadserver.com",
    "moatads.com", "amazon-adsystem.com", "onesignal.com"
)

private fun isAdHost(host: String?): Boolean {
    if (host == null) return false
    return AD_DOMAINS.any { host == it || host.endsWith(".$it") }
}

private fun baseDomain(host: String): String {
    val parts = host.lowercase().split(".")
    if (parts.size < 2) return host
    val second = parts[parts.size - 2]
    return if (parts.size >= 3 && parts.last().length == 2 &&
        second in setOf("com", "org", "net", "gov", "edu")
    ) parts.takeLast(3).joinToString(".") else parts.takeLast(2).joinToString(".")
}

/** Páginas que legitimamente redirecionam sozinhas para o site da matéria. */
private fun isTrustedRedirector(host: String): Boolean {
    val d = baseDomain(host)
    return d == "google.com" || d == "feedburner.com" || d == "feedproxy.google.com"
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ReaderScreen(
    url: String,
    title: String,
    dark: Boolean,
    blockPopups: Boolean,
    onClose: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var currentTitle by remember { mutableStateOf(title) }
    var menuOpen by remember { mutableStateOf(false) }
    val blocking by rememberUpdatedState(blockPopups)

    BackHandler {
        val w = webView
        if (w != null && w.canGoBack()) w.goBack() else onClose()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar à lista")
                    }
                },
                actions = {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "Compartilhar")
                    }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Abrir no navegador") },
                            onClick = { menuOpen = false; onOpenExternal() }
                        )
                        DropdownMenuItem(
                            text = { Text("Recarregar") },
                            onClick = { menuOpen = false; webView?.reload() }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.isAlgorithmicDarkeningAllowed = dark
                        // Sem janelas extras: window.open() não abre nada por conta própria
                        settings.setSupportMultipleWindows(false)
                        settings.javaScriptCanOpenWindowsAutomatically = !blockPopups

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                val scheme = request.url.scheme
                                if (scheme != "http" && scheme != "https") {
                                    // intent://, market:// etc. só abrem se você tocou num link
                                    if (request.hasGesture()) {
                                        try {
                                            ctx.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(request.url.toString()))
                                            )
                                        } catch (e: Exception) {
                                            // sem app para esse tipo de link
                                        }
                                    }
                                    return true
                                }

                                if (blocking && request.isForMainFrame && !request.hasGesture()) {
                                    val current = Uri.parse(view.url ?: "").host
                                    val next = request.url.host
                                    if (current != null && next != null &&
                                        !isTrustedRedirector(current) &&
                                        baseDomain(current) != baseDomain(next)
                                    ) {
                                        Toast.makeText(ctx, "Redirecionamento bloqueado", Toast.LENGTH_SHORT).show()
                                        return true
                                    }
                                }
                                return false
                            }

                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest
                            ): WebResourceResponse? {
                                if (blocking && isAdHost(request.url.host)) {
                                    return WebResourceResponse(
                                        "text/plain", "utf-8", ByteArrayInputStream(ByteArray(0))
                                    )
                                }
                                return null
                            }

                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                progress = 0
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                view.title?.takeIf { it.isNotBlank() }?.let { currentTitle = it }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) {
                                progress = newProgress
                            }

                            override fun onCreateWindow(
                                view: WebView,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: android.os.Message
                            ): Boolean = false

                            override fun onJsAlert(
                                view: WebView, url: String?, message: String?, result: JsResult
                            ): Boolean {
                                if (!blocking) return false
                                result.cancel()
                                return true
                            }

                            override fun onJsConfirm(
                                view: WebView, url: String?, message: String?, result: JsResult
                            ): Boolean {
                                if (!blocking) return false
                                result.cancel()
                                return true
                            }

                            override fun onJsPrompt(
                                view: WebView, url: String?, message: String?,
                                defaultValue: String?, result: JsPromptResult
                            ): Boolean {
                                if (!blocking) return false
                                result.cancel()
                                return true
                            }
                        }
                        loadUrl(url)
                        webView = this
                    }
                },
                onRelease = { it.destroy() }
            )
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
