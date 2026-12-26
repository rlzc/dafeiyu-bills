package com.dafeiyu.bills.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Refresh
import android.app.DownloadManager
import android.os.Environment
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.widget.Toast
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import org.json.JSONObject
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

class ConsoleWebActivity : ComponentActivity() {
    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkTheme = intent.getBooleanExtra(EXTRA_DARK_THEME, false)
        val themePack = ThemePack.fromKey(intent.getStringExtra(EXTRA_THEME_PACK)) ?: ThemePack.APPLE
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        val cookie = intent.getStringExtra(EXTRA_COOKIE).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "控制台" }
        val token = intent.getStringExtra(EXTRA_TOKEN).orEmpty()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            val view = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            ConsoleWebTheme(themePack = themePack, darkTheme = darkTheme) {
                ConsoleWebContent(
                    url = url,
                    cookie = cookie,
                    token = token,
                    title = title,
                    darkTheme = darkTheme,
                    themePack = themePack,
                    onWebViewCreated = { webView = it },
                    onClose = ::finish,
                )
            }
        }
    }

    override fun onDestroy() {
        webView?.stopLoading()
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_COOKIE = "cookie"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TOKEN = "token"
        const val EXTRA_THEME_PACK = "theme_pack"
        const val EXTRA_DARK_THEME = "dark_theme"
    }
}

@Composable
private fun ConsoleWebTheme(
    themePack: ThemePack,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    if (themePack == ThemePack.APPLE) {
        AppleTheme(darkTheme = darkTheme, content = content)
    } else {
        MiuixTheme(
            colors = if (darkTheme) darkColorScheme() else lightColorScheme(),
            content = content,
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ConsoleWebContent(
    url: String,
    cookie: String,
    token: String,
    title: String,
    darkTheme: Boolean,
    themePack: ThemePack,
    onWebViewCreated: (WebView) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val background = if (themePack == ThemePack.APPLE) {
        AppleTheme.palette.background
    } else {
        MiuixTheme.colorScheme.surface
    }
    val card = if (themePack == ThemePack.APPLE) AppleTheme.palette.card else MiuixTheme.colorScheme.surfaceContainerHigh
    val textColor = if (themePack == ThemePack.APPLE) AppleTheme.palette.label else MiuixTheme.colorScheme.onSurface
    var progress by remember { mutableIntStateOf(0) }
    var pageTitle by remember { mutableStateOf(title) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadSignal by remember { mutableIntStateOf(0) }
    var currentWebView by remember { mutableStateOf<WebView?>(null) }
    var tokenInjected by remember { mutableStateOf(false) }

    BackHandler {
        val web = currentWebView
        if (web != null && web.canGoBack()) web.goBack() else onClose()
    }

    Column(modifier = Modifier.fillMaxSize().background(background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(card).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "返回",
                    colorFilter = ColorFilter.tint(textColor),
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            BasicText(
                text = pageTitle,
                style = TextStyle(color = textColor, fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(card).clickable {
                    loadError = null
                    reloadSignal++
                },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "刷新",
                    colorFilter = ColorFilter.tint(textColor),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        if (progress in 1..99) {
            Box(
                modifier = Modifier.fillMaxWidth().height(2.dp).background(background),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress / 100f)
                        .height(2.dp)
                        .background(if (themePack == ThemePack.APPLE) AppleTheme.palette.blue else MiuixTheme.colorScheme.primary),
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    val web = WebView(context)
                    web.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    web.settings.javaScriptEnabled = true
                    web.settings.domStorageEnabled = true
                    web.settings.databaseEnabled = true
                    web.settings.loadWithOverviewMode = true
                    web.settings.useWideViewPort = true
                    web.settings.setSupportMultipleWindows(false)
                    web.settings.javaScriptCanOpenWindowsAutomatically = false
                    web.settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(web, true)
                        setCookies(web, url, cookie)
                    }
                    web.setDownloadListener(DownloadListener { downloadUrl, userAgent, contentDisposition, mimetype, _ ->
                        val scheme = runCatching { Uri.parse(downloadUrl).scheme?.lowercase() }.getOrNull()
                        if (scheme != "http" && scheme != "https") {
                            Toast.makeText(context, "无法下载此链接", Toast.LENGTH_SHORT).show()
                            return@DownloadListener
                        }
                        runCatching {
                            val fileName = URLUtil.guessFileName(downloadUrl, contentDisposition, mimetype)
                            val request = DownloadManager.Request(Uri.parse(downloadUrl))
                                .setMimeType(mimetype)
                                .setTitle(fileName)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                            if (userAgent.isNotBlank()) request.addRequestHeader("User-Agent", userAgent)
                            if (cookie.isNotBlank()) request.addRequestHeader("Cookie", cookie)
                            context.getSystemService(DownloadManager::class.java).enqueue(request)
                            Toast.makeText(context, "已开始下载", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, "下载失败", Toast.LENGTH_SHORT).show()
                        }
                    })
                    web.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val scheme = request.url.scheme?.lowercase().orEmpty()
                            return scheme != "http" && scheme != "https"
                        }

                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            super.onPageFinished(view, loadedUrl)
                            if (token.isNotBlank() && !tokenInjected) {
                                tokenInjected = true
                                val quoted = JSONObject.quote(token)
                                view?.evaluateJavascript(
                                    "try{localStorage.setItem('userToken', JSON.stringify({value:$quoted,__version:'0'}));}catch(e){}",
                                ) { view?.reload() }
                            }
                            val loadedTitle = view?.title?.takeIf { it.isNotBlank() }
                            if (loadedTitle != null) pageTitle = loadedTitle
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                loadError = error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "页面加载失败"
                            }
                        }
                    }
                    web.webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (!title.isNullOrBlank()) pageTitle = title
                        }
                    }
                    currentWebView = web
                    onWebViewCreated(web)
                    web
                },
                update = { web ->
                    if (web.url.isNullOrBlank() && url.isNotBlank()) {
                        web.loadUrl(url, cookieHeaders(cookie))
                    }
                },
            )
            LaunchedEffect(reloadSignal, url) {
                if (reloadSignal > 0) {
                    reloadSignal = 0
                    val web = currentWebView
                    if (web != null) {
                        if (web.url.isNullOrBlank()) {
                            web.loadUrl(url, cookieHeaders(cookie))
                        } else {
                            web.reload()
                        }
                    }
                }
            }
            loadError?.let { message ->
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(card)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BasicText(
                        text = message,
                        style = TextStyle(color = textColor, fontSize = 15.sp),
                    )
                    BasicText(
                        text = "重试",
                        style = TextStyle(
                            color = if (themePack == ThemePack.APPLE) AppleTheme.palette.blue else MiuixTheme.colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.clickable {
                            loadError = null
                            reloadSignal++
                        },
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { currentWebView?.stopLoading() }
    }
}

private fun CookieManager.setCookies(webView: WebView, pageUrl: String, rawCookie: String) {
    if (rawCookie.isBlank()) return
    val uri = runCatching { Uri.parse(pageUrl) }.getOrNull() ?: return
    val host = uri.host ?: return
    val origin = "${uri.scheme ?: "https"}://$host/"
    rawCookie.split(';').forEach { part ->
        val item = part.trim()
        if (item.isNotBlank() && '=' in item) {
            setCookie(origin, "$item; path=/")
        }
    }
    CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
    flush()
}

private fun cookieHeaders(raw: String): Map<String, String> =
    if (raw.isBlank()) emptyMap() else mapOf("Cookie" to raw)
