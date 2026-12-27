package com.dafeiyu.bills.ui

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleBadge
import com.dafeiyu.bills.design.apple.AppleCard
import com.dafeiyu.bills.design.apple.AppleHairline
import com.dafeiyu.bills.design.apple.AppleLiquidBackground
import com.dafeiyu.bills.design.apple.ApplePrimaryButton
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import com.dafeiyu.bills.update.GitHubUpdater
import com.dafeiyu.bills.update.InstalledAppVersion
import com.dafeiyu.bills.update.UpdateRelease
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.io.File
import java.util.Locale

class GitHubUpdateActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkTheme = intent.getBooleanExtra(EXTRA_DARK_THEME, false)
        val themePack = ThemePack.fromKey(intent.getStringExtra(EXTRA_THEME_PACK)) ?: ThemePack.APPLE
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
            UpdateTheme(themePack, darkTheme) {
                GitHubUpdateRoute(
                    themePack = themePack,
                    resumeTick = resumeTick,
                    onBack = { finish() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }

    companion object {
        const val EXTRA_THEME_PACK = "theme_pack"
        const val EXTRA_DARK_THEME = "dark_theme"
    }
}

@Composable
private fun UpdateTheme(themePack: ThemePack, darkTheme: Boolean, content: @Composable () -> Unit) {
    if (themePack == ThemePack.APPLE) {
        AppleTheme(darkTheme = darkTheme, content = content)
    } else {
        MiuixTheme(
            colors = if (darkTheme) darkColorScheme() else lightColorScheme(),
            content = content,
        )
    }
}

@Composable
private fun GitHubUpdateRoute(
    themePack: ThemePack,
    resumeTick: Int,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val installed = remember { GitHubUpdater.installedVersion(context) }
    var latest by remember { mutableStateOf<UpdateRelease?>(null) }
    var checking by remember { mutableStateOf(false) }
    var checkedOnce by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    fun checkUpdates() {
        if (checking || downloading) return
        checking = true
        message = null
        messageIsError = false
        scope.launch {
            GitHubUpdater.fetchLatestRelease().fold(
                onSuccess = { release ->
                    latest = release
                    checkedOnce = true
                    checking = false
                },
                onFailure = { error ->
                    checkedOnce = true
                    checking = false
                    message = error.message ?: "检查更新失败，请稍后再试"
                    messageIsError = true
                },
            )
        }
    }

    fun install(apk: File) {
        if (!GitHubUpdater.canInstallPackages(context)) {
            waitingForInstallPermission = true
            message = "请先允许「安装未知应用」，返回后会自动继续安装。"
            messageIsError = false
            GitHubUpdater.openUnknownSourcesSettings(context)
            return
        }
        waitingForInstallPermission = false
        GitHubUpdater.launchInstaller(context, apk).onFailure { error ->
            message = "无法启动系统安装器：${error.message ?: "未知错误"}"
            messageIsError = true
        }
    }

    fun downloadAndInstall(release: UpdateRelease) {
        if (downloading) return
        val existing = downloadedApk
        if (existing != null && existing.exists()) {
            install(existing)
            return
        }
        if (release.assetUrl.isNullOrBlank()) {
            message = "该 Release 没有附带 APK 安装包，请前往发布页查看"
            messageIsError = true
            return
        }
        downloading = true
        progress = 0
        message = null
        messageIsError = false
        scope.launch {
            val result = GitHubUpdater.downloadApk(context, release) { percent ->
                mainHandler.post { progress = percent }
            }
            downloading = false
            result.fold(
                onSuccess = { file ->
                    downloadedApk = file
                    progress = 100
                    install(file)
                },
                onFailure = { error ->
                    message = error.message ?: "下载失败，请稍后再试"
                    messageIsError = true
                },
            )
        }
    }

    LaunchedEffect(Unit) {
        checkUpdates()
    }

    LaunchedEffect(resumeTick) {
        if (resumeTick > 1 && waitingForInstallPermission) {
            val apk = downloadedApk
            if (apk != null && apk.exists() && GitHubUpdater.canInstallPackages(context)) {
                waitingForInstallPermission = false
                message = null
                install(apk)
            }
        }
    }

    val updateAvailable = latest?.isNewerThan(installed.versionName) == true
    val onDownload: () -> Unit = {
        latest?.let { if (updateAvailable) downloadAndInstall(it) }
    }
    val onOpenReleases: () -> Unit = { GitHubUpdater.openReleasesPage(context) }

    if (themePack == ThemePack.APPLE) {
        AppleUpdateScreen(
            installed = installed,
            latest = latest,
            updateAvailable = updateAvailable,
            checking = checking,
            checkedOnce = checkedOnce,
            message = message,
            messageIsError = messageIsError,
            downloading = downloading,
            progress = progress,
            downloaded = downloadedApk != null,
            onBack = onBack,
            onCheck = ::checkUpdates,
            onDownload = onDownload,
            onOpenReleases = onOpenReleases,
        )
    } else {
        MiuixUpdateScreen(
            installed = installed,
            latest = latest,
            updateAvailable = updateAvailable,
            checking = checking,
            checkedOnce = checkedOnce,
            message = message,
            messageIsError = messageIsError,
            downloading = downloading,
            progress = progress,
            downloaded = downloadedApk != null,
            onBack = onBack,
            onCheck = ::checkUpdates,
            onDownload = onDownload,
            onOpenReleases = onOpenReleases,
        )
    }
}
@Composable
private fun AppleUpdateScreen(
    installed: InstalledAppVersion,
    latest: UpdateRelease?,
    updateAvailable: Boolean,
    checking: Boolean,
    checkedOnce: Boolean,
    message: String?,
    messageIsError: Boolean,
    downloading: Boolean,
    progress: Int,
    downloaded: Boolean,
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onOpenReleases: () -> Unit,
) {
    val palette = AppleTheme.palette
    AppleLiquidBackground(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(0.6.dp, palette.cardBorder, CircleShape)
                            .updateCleanClickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "返回",
                            colorFilter = ColorFilter.tint(palette.label),
                            modifier = Modifier.size(27.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    BasicText(
                        text = "应用更新",
                        style = AppleType.title1.copy(color = palette.label),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    AppleBadge(text = "v${installed.versionName}", color = palette.blue)
                }
            }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(17.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    BasicText(
                        text = "当前版本",
                        style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = "v${installed.versionName}",
                        style = AppleType.title3.copy(color = palette.label),
                    )
                    Spacer(Modifier.height(8.dp))
                    BasicText(
                        text = "通过 GitHub Release 更新清单检查 ${GitHubUpdater.REPO_FULL_NAME} 的最新版本。",
                        style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    )
                    Spacer(Modifier.height(13.dp))
                    ApplePrimaryButton(
                        text = if (checking) "正在检查…" else "检查更新",
                        icon = Icons.Rounded.Refresh,
                        onClick = onCheck,
                        enabled = !checking && !downloading,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!message.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            text = message,
                            style = AppleType.footnote.copy(
                                color = if (messageIsError) palette.red else palette.blue,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
            if (latest != null) {
                item {
                    AppleCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(17.dp),
                        shape = RoundedCornerShape(26.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = if (updateAvailable) "发现新版本" else "已是最新版本",
                                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                                )
                                Spacer(Modifier.height(2.dp))
                                BasicText(
                                    text = if (updateAvailable) latest.title else "v${installed.versionName}",
                                    style = AppleType.title2.copy(color = palette.label),
                                )
                            }
                            if (updateAvailable) {
                                AppleBadge(text = "可更新", color = palette.green)
                            } else {
                                AppleBadge(text = "最新", color = palette.teal)
                            }
                        }
                        Spacer(Modifier.height(11.dp))
                        AppleHairline()
                        Spacer(Modifier.height(11.dp))
                        BasicText(
                            text = buildString {
                                append("发布时间 ")
                                append(latest.publishedAtLabel)
                                if (latest.assetSize > 0) {
                                    append(" · 安装包 ")
                                    append(formatUpdateSize(latest.assetSize))
                                }
                            },
                            style = AppleType.footnote.copy(color = palette.secondaryLabel),
                        )
                        if (!latest.assetName.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            BasicText(
                                text = latest.assetName,
                                style = AppleType.caption.copy(color = palette.secondaryLabel),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(11.dp))
                        BasicText(
                            text = "更新内容",
                            style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                        )
                        Spacer(Modifier.height(4.dp))
                        BasicText(
                            text = latest.notes.ifBlank { "这个版本没有填写更新说明。" },
                            style = AppleType.subheadline.copy(color = palette.secondaryLabel, lineHeight = 21.sp),
                        )
                        if (updateAvailable) {
                            Spacer(Modifier.height(14.dp))
                            if (latest.assetUrl != null) {
                                if (downloading || downloaded) {
                                    UpdateProgressBar(progress = progress, isApple = true)
                                    Spacer(Modifier.height(6.dp))
                                    BasicText(
                                        text = if (downloading) "正在下载 $progress%" else "下载完成，等待安装",
                                        style = AppleType.caption.copy(color = palette.secondaryLabel),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                                ApplePrimaryButton(
                                    text = when {
                                        downloading -> "正在下载… $progress%"
                                        downloaded -> "安装更新"
                                        else -> "下载并安装"
                                    },
                                    icon = Icons.Rounded.SystemUpdate,
                                    onClick = onDownload,
                                    enabled = !downloading && !checking,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                BasicText(
                                    text = "这个 Release 没有附带 APK 安装包，请前往发布页查看。",
                                    style = AppleType.footnote.copy(color = palette.orange),
                                )
                            }
                        }
                    }
                }
            } else if (checkedOnce && !checking && message.isNullOrBlank()) {
                item {
                    AppleCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(17.dp),
                        shape = RoundedCornerShape(26.dp),
                    ) {
                        BasicText(
                            text = "没有找到可用的 Release。",
                            style = AppleType.subheadline.copy(color = palette.secondaryLabel),
                        )
                    }
                }
            }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(17.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    BasicText(
                        text = "关于更新",
                        style = AppleType.headline.copy(color = palette.label),
                    )
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        text = "安装包来自 GitHub Releases（${GitHubUpdater.REPO_FULL_NAME}）。优先读取 Release 随附的 latest.json，不占用 GitHub API 配额；下载后校验长度、SHA-256、包名与 versionCode。",
                        style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(palette.blue.copy(alpha = 0.13f))
                            .updateCleanClickable(onClick = onOpenReleases),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "打开 GitHub 发布页",
                            style = AppleType.subheadline.copy(color = palette.blue, fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun MiuixUpdateScreen(
    installed: InstalledAppVersion,
    latest: UpdateRelease?,
    updateAvailable: Boolean,
    checking: Boolean,
    checkedOnce: Boolean,
    message: String?,
    messageIsError: Boolean,
    downloading: Boolean,
    progress: Int,
    downloaded: Boolean,
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onOpenReleases: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize().background(colors.surface)) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .updateCleanClickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "返回",
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(27.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    MiuixText(
                        text = "应用更新",
                        color = colors.onSurface,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.secondaryContainer)
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        MiuixText(
                            text = "v${installed.versionName}",
                            color = colors.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(17.dp),
                    cornerRadius = 22.dp,
                ) {
                    MiuixText(text = "当前版本", color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
                    Spacer(Modifier.height(2.dp))
                    MiuixText(text = "v${installed.versionName}", color = colors.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    MiuixText(
                        text = "通过 GitHub Release 更新清单检查 ${GitHubUpdater.REPO_FULL_NAME} 的最新版本。",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(13.dp))
                    MiuixButton(
                        onClick = onCheck,
                        enabled = !checking && !downloading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Image(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.onPrimary),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        MiuixText(
                            text = if (checking) "正在检查…" else "检查更新",
                            color = colors.onPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (!message.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        MiuixText(
                            text = message,
                            color = if (messageIsError) colors.error else colors.primary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            if (latest != null) {
                item {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(17.dp),
                        cornerRadius = 22.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                MiuixText(
                                    text = if (updateAvailable) "发现新版本" else "已是最新版本",
                                    color = colors.onSurfaceVariantSummary,
                                    fontSize = 12.sp,
                                )
                                Spacer(Modifier.height(2.dp))
                                MiuixText(
                                    text = if (updateAvailable) latest.title else "v${installed.versionName}",
                                    color = colors.onSurface,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (updateAvailable) Color(0xFF2A9D62).copy(alpha = 0.14f) else colors.secondaryContainer,
                                    )
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                MiuixText(
                                    text = if (updateAvailable) "可更新" else "最新",
                                    color = if (updateAvailable) Color(0xFF2A9D62) else colors.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Spacer(Modifier.height(11.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                        Spacer(Modifier.height(11.dp))
                        MiuixText(
                            text = buildString {
                                append("发布时间 ")
                                append(latest.publishedAtLabel)
                                if (latest.assetSize > 0) {
                                    append(" · 安装包 ")
                                    append(formatUpdateSize(latest.assetSize))
                                }
                            },
                            color = colors.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                        )
                        if (!latest.assetName.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            MiuixText(
                                text = latest.assetName,
                                color = colors.onSurfaceVariantSummary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(11.dp))
                        MiuixText(
                            text = "更新内容",
                            color = colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        MiuixText(
                            text = latest.notes.ifBlank { "这个版本没有填写更新说明。" },
                            color = colors.onSurfaceVariantSummary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                        )
                        if (updateAvailable) {
                            Spacer(Modifier.height(14.dp))
                            if (latest.assetUrl != null) {
                                if (downloading || downloaded) {
                                    UpdateProgressBar(progress = progress, isApple = false)
                                    Spacer(Modifier.height(6.dp))
                                    MiuixText(
                                        text = if (downloading) "正在下载 $progress%" else "下载完成，等待安装",
                                        color = colors.onSurfaceVariantSummary,
                                        fontSize = 11.sp,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                                MiuixButton(
                                    onClick = onDownload,
                                    enabled = !downloading && !checking,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
                                ) {
                                    Image(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colors.onPrimary),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    MiuixText(
                                        text = when {
                                            downloading -> "正在下载… $progress%"
                                            downloaded -> "安装更新"
                                            else -> "下载并安装"
                                        },
                                        color = colors.onPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            } else {
                                MiuixText(
                                    text = "这个 Release 没有附带 APK 安装包，请前往发布页查看。",
                                    color = colors.error,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            } else if (checkedOnce && !checking && message.isNullOrBlank()) {
                item {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(17.dp),
                        cornerRadius = 22.dp,
                    ) {
                        MiuixText(
                            text = "没有找到可用的 Release。",
                            color = colors.onSurfaceVariantSummary,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(17.dp),
                    cornerRadius = 22.dp,
                ) {
                    MiuixText(
                        text = "关于更新",
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    MiuixText(
                        text = "安装包来自 GitHub Releases（${GitHubUpdater.REPO_FULL_NAME}）。优先读取 Release 随附的 latest.json，不占用 GitHub API 配额；下载后校验长度、SHA-256、包名与 versionCode。",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.secondaryContainer)
                            .updateCleanClickable(onClick = onOpenReleases),
                        contentAlignment = Alignment.Center,
                    ) {
                        MiuixText(
                            text = "打开 GitHub 发布页",
                            color = colors.primary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateProgressBar(progress: Int, isApple: Boolean) {
    val fraction = (progress.coerceIn(0, 100) / 100f).coerceAtLeast(0.02f)
    val track = if (isApple) AppleTheme.palette.secondaryFill else MiuixTheme.colorScheme.surfaceContainer
    val fill = if (isApple) AppleTheme.palette.blue else MiuixTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .clip(CircleShape)
                .background(fill),
        )
    }
}

@Composable
private fun Modifier.updateCleanClickable(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interactionSource,
        indication = null,
        role = Role.Button,
        onClick = onClick,
    )
}

private fun formatUpdateSize(bytes: Long): String =
    if (bytes <= 0) "未知大小" else String.format(Locale.CHINA, "%.1f MB", bytes / 1048576.0)