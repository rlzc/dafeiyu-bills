package com.dafeiyu.bills.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.BuildConfig
import com.dafeiyu.bills.data.AppPreferences
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import com.dafeiyu.bills.model.AnnouncementEntry
import com.dafeiyu.bills.model.Platform
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 应用内公告原文阅读器：点击“查看原文”后在 App 内直接打开官方页面，
 * 不需要跳到系统浏览器；顶部保留“浏览器”按钮作为兜底。
 */
class ArticleReaderActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        val url = intent.getStringExtra(EXTRA_URL)?.trim().orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE)?.trim().orEmpty().ifBlank { "公告原文" }
        val source = intent.getStringExtra(EXTRA_SOURCE)?.trim().orEmpty()
        val platform = intent.getStringExtra(EXTRA_PLATFORM)?.let { raw ->
            runCatching { Platform.valueOf(raw) }.getOrNull()
        }
        setContent {
            val preferences = remember { AppPreferences(applicationContext) }
            val appearance = remember { preferences.loadAppearance() }
            val pack = appearance?.themePack ?: ThemePack.APPLE
            val mode = appearance?.mode ?: AppearanceMode.SYSTEM
            val systemDark = isSystemInDarkTheme()
            val dark = when (mode) {
                AppearanceMode.SYSTEM -> systemDark
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK -> true
            }
            when (pack) {
                ThemePack.APPLE -> AppleTheme(darkTheme = dark) {
                    val palette = AppleTheme.palette
                    ApplyReaderBarIcons(dark)
                    ArticleReaderScreen(
                        url = url,
                        title = title,
                        source = source,
                        colors = ReaderColors(
                            background = palette.background,
                            surface = palette.card,
                            label = palette.label,
                            secondaryLabel = palette.secondaryLabel,
                            accent = when (platform) {
                                Platform.OPENCODE -> palette.teal
                                Platform.DEEPSEEK -> palette.blue
                                null -> palette.blue
                            },
                            divider = palette.separator.copy(alpha = 0.45f),
                            isDark = dark,
                            fontFamily = AppleType.body.fontFamily,
                        ),
                        onBack = { finish() },
                    )
                }
                ThemePack.MIUIX -> MiuixTheme(colors = if (dark) darkColorScheme() else lightColorScheme()) {
                    val colors = MiuixTheme.colorScheme
                    ApplyReaderBarIcons(dark)
                    ArticleReaderScreen(
                        url = url,
                        title = title,
                        source = source,
                        colors = ReaderColors(
                            background = colors.surface,
                            surface = colors.surfaceContainer,
                            label = colors.onSurface,
                            secondaryLabel = colors.onSurfaceVariantSummary,
                            accent = colors.primary,
                            divider = colors.dividerLine,
                            isDark = dark,
                            fontFamily = null,
                        ),
                        onBack = { finish() },
                    )
                }
            }
        }
    }

    companion object {
        private const val EXTRA_URL = "article_url"
        private const val EXTRA_TITLE = "article_title"
        private const val EXTRA_SOURCE = "article_source"
        private const val EXTRA_PLATFORM = "article_platform"

        fun open(context: Context, entry: AnnouncementEntry) {
            val url = entry.url?.trim().orEmpty()
            if (url.isBlank()) {
                Toast.makeText(context, "这条公告暂时没有原文链接", Toast.LENGTH_SHORT).show()
                return
            }
            val intent = Intent(context, ArticleReaderActivity::class.java).apply {
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_TITLE, entry.title)
                putExtra(EXTRA_SOURCE, entry.sourceLabel)
                putExtra(EXTRA_PLATFORM, entry.platform.name)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
                .onFailure { Toast.makeText(context, "无法打开原文", Toast.LENGTH_SHORT).show() }
        }
    }
}

private data class ReaderColors(
    val background: Color,
    val surface: Color,
    val label: Color,
    val secondaryLabel: Color,
    val accent: Color,
    val divider: Color,
    val isDark: Boolean,
    val fontFamily: FontFamily?,
)

@Composable
private fun ApplyReaderBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ArticleReaderScreen(
    url: String,
    title: String,
    source: String,
    colors: ReaderColors,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val initialUrl = remember(url) {
        url.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
    }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun openExternally() {
        val target = initialUrl ?: return
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
            .onFailure { Toast.makeText(context, "没有可用的浏览器", Toast.LENGTH_SHORT).show() }
    }

    BackHandler {
        val current = webView
        if (current != null && current.canGoBack()) current.goBack() else onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.let { view ->
                view.stopLoading()
                view.destroy()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .statusBarsPadding()
                .height(60.dp)
                .padding(start = 4.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Image(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(colors.label),
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        fontFamily = colors.fontFamily,
                        color = colors.label,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (source.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = source,
                        style = TextStyle(
                            fontFamily = colors.fontFamily,
                            color = colors.secondaryLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f))
                    .clickable(enabled = initialUrl != null, role = Role.Button) { openExternally() }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.Image(
                    imageVector = Icons.Rounded.OpenInBrowser,
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(colors.accent),
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                BasicText(
                    text = "浏览器",
                    style = TextStyle(
                        fontFamily = colors.fontFamily,
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        Box(Modifier.fillMaxWidth().height(2.dp)) {
            if (loading && errorMessage == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0, 100) / 100f)
                        .fillMaxHeight()
                        .background(colors.accent),
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (initialUrl == null) {
                ReaderErrorOverlay(
                    message = "这条公告的原文链接无效或暂不可用",
                    colors = colors,
                    onRetry = null,
                    onOpenBrowser = null,
                )
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(colors.background.toArgb())
                            if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                loadsImagesAutomatically = true
                                javaScriptCanOpenWindowsAutomatically = false
                                setSupportMultipleWindows(false)
                                cacheMode = WebSettings.LOAD_DEFAULT
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                builtInZoomControls = true
                                displayZoomControls = false
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val uri = request.url
                                    val scheme = uri.scheme?.lowercase()
                                    if (scheme == "http" || scheme == "https") return false
                                    if (scheme == "mailto" || scheme == "tel") {
                                        try {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        } catch (_: Exception) {
                                            // 没有可处理该协议的应用时忽略
                                        }
                                    }
                                    return true
                                }

                                override fun onPageStarted(view: WebView, pageUrl: String?, favicon: Bitmap?) {
                                    loading = true
                                    progress = 0
                                    errorMessage = null
                                }

                                override fun onPageFinished(view: WebView, pageUrl: String?) {
                                    loading = false
                                    progress = 100
                                }

                                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                    if (!request.isForMainFrame) return
                                    loading = false
                                    errorMessage = describeWebError(error)
                                }

                                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                                    if (!request.isForMainFrame) return
                                    val status = errorResponse.statusCode
                                    if (status >= 400) {
                                        loading = false
                                        errorMessage = "页面加载失败（HTTP $status）"
                                    }
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                    if (newProgress >= 100) loading = false
                                }
                            }
                            webView = this
                            loadUrl(initialUrl)
                        }
                    },
                    update = { view -> view.setBackgroundColor(colors.background.toArgb()) },
                )
                val message = errorMessage
                if (message != null) {
                    ReaderErrorOverlay(
                        message = message,
                        colors = colors,
                        onRetry = {
                            errorMessage = null
                            loading = true
                            progress = 0
                            webView?.let { view ->
                                view.stopLoading()
                                view.loadUrl(initialUrl)
                            }
                        },
                        onOpenBrowser = { openExternally() },
                    )
                }
            }
        }
    }
}

private fun describeWebError(error: WebResourceError): String = when (error.errorCode) {
    WebViewClient.ERROR_HOST_LOOKUP, WebViewClient.ERROR_CONNECT -> "无法连接服务器，请检查网络后重试"
    WebViewClient.ERROR_TIMEOUT -> "连接超时，请稍后重试"
    else -> {
        val raw = error.description?.toString().orEmpty()
        when {
            raw.contains("ERR_INTERNET_DISCONNECTED") || raw.contains("ERR_NETWORK_CHANGED") ->
                "当前网络不可用，请检查网络后重试"
            raw.isNotBlank() -> raw
            else -> "网络连接失败"
        }
    }
}

@Composable
private fun ReaderErrorOverlay(
    message: String,
    colors: ReaderColors,
    onRetry: (() -> Unit)?,
    onOpenBrowser: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            text = "原文暂时无法加载",
            style = TextStyle(
                fontFamily = colors.fontFamily,
                color = colors.label,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = message,
            style = TextStyle(
                fontFamily = colors.fontFamily,
                color = colors.secondaryLabel,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
            ),
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (onRetry != null || onOpenBrowser != null) {
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onRetry != null) {
                    ReaderPillButton(text = "重试", filled = true, colors = colors, onClick = onRetry)
                }
                if (onOpenBrowser != null) {
                    ReaderPillButton(text = "用浏览器打开", filled = false, colors = colors, onClick = onOpenBrowser)
                }
            }
        }
    }
}

@Composable
private fun ReaderPillButton(
    text: String,
    filled: Boolean,
    colors: ReaderColors,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    val background = if (filled) colors.accent else colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f)
    val foreground = if (filled) Color.White else colors.accent
    Box(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                fontFamily = colors.fontFamily,
                color = foreground,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}
