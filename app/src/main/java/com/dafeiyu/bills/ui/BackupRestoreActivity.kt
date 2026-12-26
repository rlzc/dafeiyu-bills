package com.dafeiyu.bills.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.backup.BackupCategory
import com.dafeiyu.bills.backup.BackupFormatException
import com.dafeiyu.bills.backup.BackupManager
import com.dafeiyu.bills.backup.BackupPasswordException
import com.dafeiyu.bills.backup.DecryptedBackup
import com.dafeiyu.bills.backup.LocalBackupStats
import com.dafeiyu.bills.backup.RestoreOutcome
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleBadge
import com.dafeiyu.bills.design.apple.AppleCard
import com.dafeiyu.bills.design.apple.AppleHairline
import com.dafeiyu.bills.design.apple.AppleLiquidBackground
import com.dafeiyu.bills.design.apple.ApplePrimaryButton
import com.dafeiyu.bills.design.apple.AppleSectionHeader
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupRestoreActivity : ComponentActivity() {
    private var changed = false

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
            BackupRestoreTheme(themePack = themePack, darkTheme = darkTheme) {
                BackupRestoreRoute(
                    themePack = themePack,
                    onClose = ::closeScreen,
                    onRestored = { changed = true },
                )
            }
        }
    }

    private fun closeScreen() {
        setResult(if (changed) RESULT_OK else RESULT_CANCELED)
        finish()
    }

    companion object {
        const val EXTRA_THEME_PACK = "theme_pack"
        const val EXTRA_DARK_THEME = "dark_theme"
    }
}

@Composable
private fun BackupRestoreTheme(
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

@Composable
private fun BackupRestoreRoute(
    themePack: ThemePack,
    onClose: () -> Unit,
    onRestored: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isApple = themePack == ThemePack.APPLE
    val dialogPalette = backupDialogPalette(themePack)
    var selectedExport by remember { mutableStateOf(BackupCategory.entries.toSet()) }
    var stats by remember { mutableStateOf(BackupManager.localStats(context)) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var showExportPassword by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<String?>(null) }
    var showImportPassword by remember { mutableStateOf(false) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var importPasswordError by remember { mutableStateOf<String?>(null) }
    var decryptedBackup by remember { mutableStateOf<DecryptedBackup?>(null) }
    var selectedRestore by remember { mutableStateOf(emptySet<BackupCategory>()) }
    var showRestoreSummary by remember { mutableStateOf(false) }
    var restoreOutcome by remember { mutableStateOf<RestoreOutcome?>(null) }
    var showRestoreSuccess by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val content = pendingExport
        pendingExport = null
        if (uri == null || content == null) {
            if (uri == null) {
                busyMessage = null
                statusMessage = "已取消导出"
                statusIsError = false
            }
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            busyMessage = "正在写入备份文件…"
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(content.toByteArray(Charsets.UTF_8))
                        output.flush()
                    } ?: error("无法打开目标文件")
                }
            }
            busyMessage = null
            result.onSuccess {
                statusMessage = "加密备份已保存，可用于跨设备恢复"
                statusIsError = false
                Toast.makeText(context, "备份已保存", Toast.LENGTH_SHORT).show()
            }.onFailure { error ->
                statusMessage = "保存失败：${error.message ?: "请更换保存位置后重试"}"
                statusIsError = true
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            importUri = uri
            importPasswordError = null
            showImportPassword = true
        }
    }

    fun startExport(password: String) {
        showExportPassword = false
        statusMessage = null
        statusIsError = false
        scope.launch {
            busyMessage = "正在生成加密备份…"
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    BackupManager.createBackup(context, selectedExport, password.toCharArray())
                }
            }
            result.onSuccess { encrypted ->
                pendingExport = encrypted
                busyMessage = null
                createDocumentLauncher.launch(BackupManager.suggestFileName())
            }.onFailure { error ->
                busyMessage = null
                statusMessage = error.message ?: "无法生成备份"
                statusIsError = true
            }
        }
    }

    fun startDecrypt(password: String) {
        val uri = importUri ?: return
        importPasswordError = null
        scope.launch {
            busyMessage = "正在校验并解密备份…"
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val raw = readBackupText(context, uri)
                    BackupManager.decryptBackup(raw, password.toCharArray())
                }
            }
            busyMessage = null
            result.onSuccess { backup ->
                showImportPassword = false
                decryptedBackup = backup
                selectedRestore = backup.summary.available
                showRestoreSummary = true
            }.onFailure { error ->
                importPasswordError = when (error) {
                    is BackupPasswordException, is BackupFormatException -> error.message ?: "备份文件无效"
                    else -> "读取备份失败：${error.message ?: "请重新选择文件"}"
                }
            }
        }
    }

    fun applyRestore() {
        val backup = decryptedBackup ?: return
        showRestoreSummary = false
        scope.launch {
            busyMessage = "正在恢复所选内容…"
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    BackupManager.applyBackup(context, backup, selectedRestore)
                }
            }
            busyMessage = null
            result.onSuccess { outcome ->
                stats = BackupManager.localStats(context)
                restoreOutcome = outcome
                showRestoreSuccess = true
                if (outcome.appliedCount > 0) onRestored()
            }.onFailure { error ->
                statusMessage = "恢复失败：${error.message ?: "请检查备份文件"}"
                statusIsError = true
            }
        }
    }

    if (isApple) {
        AppleBackupRestoreScreen(
            selected = selectedExport,
            onSelectedChange = { selectedExport = it },
            stats = stats,
            busyMessage = busyMessage,
            statusMessage = statusMessage,
            statusIsError = statusIsError,
            onBack = onClose,
            onExport = {
                if (selectedExport.isEmpty()) {
                    statusMessage = "请至少选择一项要备份的内容"
                    statusIsError = true
                } else {
                    showExportPassword = true
                }
            },
            onPickFile = { openDocumentLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) },
        )
    } else {
        MiuixBackupRestoreScreen(
            selected = selectedExport,
            onSelectedChange = { selectedExport = it },
            stats = stats,
            busyMessage = busyMessage,
            statusMessage = statusMessage,
            statusIsError = statusIsError,
            onBack = onClose,
            onExport = {
                if (selectedExport.isEmpty()) {
                    statusMessage = "请至少选择一项要备份的内容"
                    statusIsError = true
                } else {
                    showExportPassword = true
                }
            },
            onPickFile = { openDocumentLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) },
        )
    }

    if (showExportPassword) {
        BackupPasswordDialog(
            mode = BackupPasswordMode.EXPORT,
            palette = dialogPalette,
            isApple = isApple,
            busy = busyMessage != null,
            errorMessage = null,
            onDismiss = { showExportPassword = false },
            onConfirm = ::startExport,
        )
    }

    if (showImportPassword) {
        BackupPasswordDialog(
            mode = BackupPasswordMode.IMPORT,
            palette = dialogPalette,
            isApple = isApple,
            busy = busyMessage != null,
            errorMessage = importPasswordError,
            onDismiss = {
                if (busyMessage == null) {
                    showImportPassword = false
                    importPasswordError = null
                }
            },
            onConfirm = ::startDecrypt,
        )
    }

    decryptedBackup?.let { backup ->
        if (showRestoreSummary) {
            RestoreSummaryDialog(
                backup = backup,
                selected = selectedRestore,
                onSelectedChange = { selectedRestore = it },
                palette = dialogPalette,
                isApple = isApple,
                busy = busyMessage != null,
                onDismiss = { if (busyMessage == null) showRestoreSummary = false },
                onConfirm = ::applyRestore,
            )
        }
    }

    restoreOutcome?.let { outcome ->
        if (showRestoreSuccess) {
            RestoreSuccessDialog(
                outcome = outcome,
                palette = dialogPalette,
                isApple = isApple,
                onDone = {
                    showRestoreSuccess = false
                    onClose()
                },
            )
        }
    }
}

@Composable
private fun AppleBackupRestoreScreen(
    selected: Set<BackupCategory>,
    onSelectedChange: (Set<BackupCategory>) -> Unit,
    stats: LocalBackupStats,
    busyMessage: String?,
    statusMessage: String?,
    statusIsError: Boolean,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onPickFile: () -> Unit,
) {
    val palette = AppleTheme.palette
    fun toggle(category: BackupCategory) {
        onSelectedChange(if (category in selected) selected - category else selected + category)
    }
    fun toggleAll() {
        onSelectedChange(
            if (selected.size == BackupCategory.entries.size) emptySet() else BackupCategory.entries.toSet(),
        )
    }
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
                            .backupCleanClickable(onClick = onBack),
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
                        text = "加密备份与恢复",
                        style = AppleType.title1.copy(color = palette.label),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    AppleBadge(text = "AES-256", color = palette.green)
                }
            }
            val notice = busyMessage ?: statusMessage
            if (!notice.isNullOrBlank()) {
                item {
                    BackupStatusBanner(
                        message = notice,
                        isError = busyMessage == null && statusIsError,
                        isBusy = busyMessage != null,
                        isApple = true,
                        lightTheme = !palette.isDark,
                    )
                }
            }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(17.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(palette.green.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(palette.green),
                                modifier = Modifier.size(23.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = "独立密码 · 本地加密",
                                style = AppleType.headline.copy(color = palette.label),
                            )
                            Spacer(Modifier.height(3.dp))
                            BasicText(
                                text = "使用 PBKDF2-SHA256（31 万次迭代）派生密钥，再由 AES-256-GCM 加密并校验完整性。",
                                style = AppleType.footnote.copy(color = palette.secondaryLabel),
                            )
                        }
                    }
                }
            }
            item { AppleSectionHeader(title = "导出内容") }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    BackupCategory.entries.forEachIndexed { index, category ->
                        CategoryToggleRow(
                            title = category.title,
                            subtitle = categoryDescription(category, stats),
                            checked = category in selected,
                            isApple = true,
                            accent = palette.blue,
                            textColor = palette.label,
                            secondaryColor = palette.secondaryLabel,
                            borderColor = palette.tertiaryLabel.copy(alpha = 0.45f),
                            onClick = { toggle(category) },
                        )
                        if (index != BackupCategory.entries.lastIndex) {
                            AppleHairline(Modifier.padding(start = 36.dp))
                        }
                    }
                    AppleHairline(Modifier.padding(start = 36.dp))
                    CategoryToggleRow(
                        title = "全选",
                        subtitle = "已选择 ${selected.size} / ${BackupCategory.entries.size} 项",
                        checked = selected.size == BackupCategory.entries.size,
                        isApple = true,
                        accent = palette.blue,
                        textColor = palette.label,
                        secondaryColor = palette.secondaryLabel,
                        borderColor = palette.tertiaryLabel.copy(alpha = 0.45f),
                        onClick = ::toggleAll,
                    )
                }
            }
            item {
                ApplePrimaryButton(
                    text = "导出加密备份",
                    icon = Icons.Rounded.Lock,
                    onClick = onExport,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item { AppleSectionHeader(title = "从备份恢复") }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(18.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    BasicText(
                        text = "选择加密备份文件",
                        style = AppleType.headline.copy(color = palette.label),
                    )
                    Spacer(Modifier.height(5.dp))
                    BasicText(
                        text = "先验证密码、版本和完整性，再选择要恢复的项目；未勾选的本机数据不会改变。",
                        style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    )
                    Spacer(Modifier.height(15.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryFill)
                            .backupCleanClickable(onClick = onPickFile),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "选择备份文件",
                            style = AppleType.subheadline.copy(
                                color = palette.blue,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
            item {
                BasicText(
                    text = "备份密码不会保存在 App 中，忘记后无法恢复；应用锁不会随备份迁移，需要在设备上重新开启。",
                    style = AppleType.caption.copy(
                        color = palette.secondaryLabel,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun MiuixBackupRestoreScreen(
    selected: Set<BackupCategory>,
    onSelectedChange: (Set<BackupCategory>) -> Unit,
    stats: LocalBackupStats,
    busyMessage: String?,
    statusMessage: String?,
    statusIsError: Boolean,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onPickFile: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    fun toggle(category: BackupCategory) {
        onSelectedChange(if (category in selected) selected - category else selected + category)
    }
    fun toggleAll() {
        onSelectedChange(
            if (selected.size == BackupCategory.entries.size) emptySet() else BackupCategory.entries.toSet(),
        )
    }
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
                            .backupCleanClickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "返回",
                            // 深色模式下避免“灰底灰箭头”：改用与卡片同级的容器色配高对比前景色。
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(27.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    MiuixText(
                        text = "加密备份与恢复",
                        color = colors.onSurface,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.tertiaryContainer)
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        MiuixText(
                            text = "AES-256",
                            color = colors.onTertiaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            val notice = busyMessage ?: statusMessage
            if (!notice.isNullOrBlank()) {
                item {
                    BackupStatusBanner(
                        message = notice,
                        isError = busyMessage == null && statusIsError,
                        isBusy = busyMessage != null,
                        isApple = false,
                        lightTheme = true,
                    )
                }
            }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(17.dp),
                    cornerRadius = 22.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(colors.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colors.primary),
                                modifier = Modifier.size(23.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            MiuixText(
                                text = "独立密码 · 本地加密",
                                color = colors.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(3.dp))
                            MiuixText(
                                text = "PBKDF2-SHA256（31 万次）+ AES-256-GCM，加密同时校验完整性。",
                                color = colors.onSurfaceVariantSummary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            )
                        }
                    }
                }
            }
            item { SmallTitle(text = "导出内容") }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    cornerRadius = 22.dp,
                ) {
                    BackupCategory.entries.forEachIndexed { index, category ->
                        CategoryToggleRow(
                            title = category.title,
                            subtitle = categoryDescription(category, stats),
                            checked = category in selected,
                            isApple = false,
                            accent = colors.primary,
                            textColor = colors.onSurface,
                            secondaryColor = colors.onSurfaceVariantSummary,
                            borderColor = colors.outline.copy(alpha = 0.7f),
                            onClick = { toggle(category) },
                        )
                        if (index != BackupCategory.entries.lastIndex) {
                            Box(Modifier.fillMaxWidth().padding(start = 36.dp).height(1.dp).background(colors.dividerLine))
                        }
                    }
                    Box(Modifier.fillMaxWidth().padding(start = 36.dp).height(1.dp).background(colors.dividerLine))
                    CategoryToggleRow(
                        title = "全选",
                        subtitle = "已选择 ${selected.size} / ${BackupCategory.entries.size} 项",
                        checked = selected.size == BackupCategory.entries.size,
                        isApple = false,
                        accent = colors.primary,
                        textColor = colors.onSurface,
                        secondaryColor = colors.onSurfaceVariantSummary,
                        borderColor = colors.outline.copy(alpha = 0.7f),
                        onClick = ::toggleAll,
                    )
                }
            }
            item {
                MiuixButton(
                    onClick = onExport,
                    modifier = Modifier.fillMaxWidth(),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Image(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.onPrimary),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    MiuixText(
                        text = "导出加密备份",
                        color = colors.onPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            item { SmallTitle(text = "从备份恢复") }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(17.dp),
                    cornerRadius = 22.dp,
                ) {
                    MiuixText(
                        text = "选择加密备份文件",
                        color = colors.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(5.dp))
                    MiuixText(
                        text = "先验证密码、版本和完整性，再选择要恢复的项目；未勾选的本机数据不会改变。",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.secondaryContainer)
                            .backupCleanClickable(onClick = onPickFile),
                        contentAlignment = Alignment.Center,
                    ) {
                        MiuixText(
                            text = "选择备份文件",
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            item {
                MiuixText(
                    text = "备份密码不会保存在 App 中，忘记后无法恢复；应用锁不会随备份迁移，需要在设备上重新开启。",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isApple: Boolean,
    accent: Color,
    textColor: Color,
    secondaryColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    val fontFamily = if (isApple) AppleType.body.fontFamily else null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .backupCleanClickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackupCheckMark(
            checked = checked,
            accent = accent,
            borderColor = borderColor,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                ),
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = subtitle,
                style = TextStyle(
                    color = secondaryColor,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = fontFamily,
                ),
            )
        }
    }
}

@Composable
private fun BackupCheckMark(
    checked: Boolean,
    accent: Color,
    borderColor: Color,
) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (checked) accent else Color.Transparent)
            .border(1.5.dp, if (checked) accent else borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Image(
                imageVector = Icons.Rounded.Check,
                contentDescription = "已选择",
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun BackupStatusBanner(
    message: String,
    isError: Boolean,
    isBusy: Boolean,
    isApple: Boolean,
    lightTheme: Boolean,
) {
    val accent = when {
        isError -> Color(0xFFE5484D)
        isBusy -> if (lightTheme) Color(0xFF0A6ED1) else Color(0xFF64B5FF)
        else -> Color(0xFF2A9D62)
    }
    val fontFamily = if (isApple) AppleType.footnote.fontFamily else null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isApple) 18.dp else 14.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(0.7.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(if (isApple) 18.dp else 14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(9.dp))
        BasicText(
            text = message,
            style = TextStyle(
                color = accent,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = fontFamily,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

private fun categoryDescription(category: BackupCategory, stats: LocalBackupStats): String = when (category) {
    BackupCategory.APPEARANCE -> category.description
    BackupCategory.SESSIONS -> "${category.description} · 当前 ${stats.sessionCount} 个账号"
    BackupCategory.ANNOUNCEMENTS -> "${category.description} · 当前 ${stats.announcementCount} 条公告 / ${stats.translationCount} 条翻译"
    BackupCategory.NOTIFICATIONS -> category.description
}

private enum class BackupPasswordMode {
    EXPORT,
    IMPORT,
}

@Composable
private fun backupDialogPalette(themePack: ThemePack): BackupDialogPalette {
    return if (themePack == ThemePack.APPLE) {
        val palette = AppleTheme.palette
        BackupDialogPalette(
            card = palette.cardStrong,
            field = palette.secondaryFill,
            text = palette.label,
            secondary = palette.secondaryLabel,
            accent = palette.blue,
            onAccent = Color.White,
            danger = palette.red,
            success = palette.green,
            border = palette.cardBorder,
        )
    } else {
        val colors = MiuixTheme.colorScheme
        BackupDialogPalette(
            card = colors.surfaceContainerHigh,
            field = colors.surfaceContainer,
            text = colors.onSurface,
            secondary = colors.onSurfaceVariantSummary,
            accent = colors.primary,
            onAccent = colors.onPrimary,
            danger = colors.error,
            success = Color(0xFF2A9D62),
            border = colors.dividerLine,
        )
    }
}

private data class BackupDialogPalette(
    val card: Color,
    val field: Color,
    val text: Color,
    val secondary: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val success: Color,
    val border: Color,
)

@Composable
private fun BackupPasswordDialog(
    mode: BackupPasswordMode,
    palette: BackupDialogPalette,
    isApple: Boolean,
    busy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 30.dp else 24.dp)
    val isExport = mode == BackupPasswordMode.EXPORT
    val mismatch = isExport && confirmation.isNotEmpty() && password != confirmation
    val canSubmit = !busy && password.length >= 8 && (!isExport || password == confirmation)

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(0.8.dp, palette.border, shape)
                    .padding(20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(if (isApple) 14.dp else 12.dp))
                        .background(palette.accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(palette.accent),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                BasicText(
                    text = if (isExport) "设置备份密码" else "输入备份密码",
                    style = TextStyle(
                        color = palette.text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = if (isExport) {
                        "为这次备份设置至少 8 个字符的独立密码。密码不会保存在 App 中，恢复时必须再次输入。"
                    } else {
                        "输入导出该备份时设置的密码。验证成功前不会读取或覆盖本机数据。"
                    },
                    style = TextStyle(
                        color = palette.secondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(16.dp))
                PasswordField(
                    label = if (isExport) "备份密码" else "备份密码",
                    value = password,
                    onValueChange = { password = it.replace("\n", "").take(128) },
                    palette = palette,
                    isApple = isApple,
                    fontFamily = fontFamily,
                    focusRequester = focusRequester,
                    imeAction = if (isExport) ImeAction.Next else ImeAction.Done,
                    onDone = { if (canSubmit) onConfirm(password) },
                )
                if (isExport) {
                    Spacer(Modifier.height(10.dp))
                    PasswordField(
                        label = "再输入一次",
                        value = confirmation,
                        onValueChange = { confirmation = it.replace("\n", "").take(128) },
                        palette = palette,
                        isApple = isApple,
                        fontFamily = fontFamily,
                        imeAction = ImeAction.Done,
                        onDone = { if (canSubmit) onConfirm(password) },
                    )
                    Spacer(Modifier.height(8.dp))
                    BasicText(
                        text = when {
                            password.isEmpty() -> "至少 8 个字符，建议混合字母、数字和符号"
                            password.length < 8 -> "密码至少需要 8 个字符"
                            mismatch -> "两次输入的密码不一致"
                            password.length < 12 -> "密码强度一般，建议使用 12 个字符以上"
                            else -> "密码长度充足"
                        },
                        style = TextStyle(
                            color = when {
                                password.isNotEmpty() && password.length < 8 -> palette.danger
                                mismatch -> palette.danger
                                password.length >= 12 -> palette.success
                                else -> palette.secondary
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily,
                        ),
                    )
                } else if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(9.dp))
                    BasicText(
                        text = errorMessage,
                        style = TextStyle(
                            color = palette.danger,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily,
                        ),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BackupDialogButton(
                        text = "取消",
                        background = palette.field,
                        contentColor = palette.text,
                        fontFamily = fontFamily,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                    )
                    BackupDialogButton(
                        text = when {
                            busy -> "处理中…"
                            isExport -> "继续导出"
                            else -> "解密备份"
                        },
                        background = if (canSubmit) palette.accent else palette.accent.copy(alpha = 0.35f),
                        contentColor = palette.onAccent.copy(alpha = if (canSubmit) 1f else 0.75f),
                        fontFamily = fontFamily,
                        enabled = canSubmit,
                        modifier = Modifier.weight(1f),
                        onClick = { onConfirm(password) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    palette: BackupDialogPalette,
    isApple: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    imeAction: ImeAction,
    focusRequester: FocusRequester? = null,
    onDone: () -> Unit = {},
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        textStyle = TextStyle(
            color = palette.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily,
        ),
        cursorBrush = SolidColor(palette.accent),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (isApple) 16.dp else 13.dp))
                    .background(palette.field)
                    .border(
                        0.8.dp,
                        palette.border,
                        RoundedCornerShape(if (isApple) 16.dp else 13.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp),
            ) {
                if (value.isEmpty()) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = palette.secondary,
                            fontSize = 16.sp,
                            fontFamily = fontFamily,
                        ),
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun RestoreSummaryDialog(
    backup: DecryptedBackup,
    selected: Set<BackupCategory>,
    onSelectedChange: (Set<BackupCategory>) -> Unit,
    palette: BackupDialogPalette,
    isApple: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 30.dp else 24.dp)
    val available = backup.summary.available
    fun toggle(category: BackupCategory) {
        onSelectedChange(if (category in selected) selected - category else selected + category)
    }
    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(0.8.dp, palette.border, shape)
                    .padding(20.dp),
            ) {
                BasicText(
                    text = "确认恢复内容",
                    style = TextStyle(
                        color = palette.text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "导出于 ${formatBackupDate(backup.summary.exportedAt)} · App ${backup.summary.appVersion}",
                    style = TextStyle(
                        color = palette.secondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(if (isApple) 18.dp else 14.dp))
                        .background(palette.field)
                        .border(
                            0.7.dp,
                            palette.border,
                            RoundedCornerShape(if (isApple) 18.dp else 14.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    BackupCategory.entries.filter { it in available }.forEachIndexed { index, category ->
                        CategoryToggleRow(
                            title = category.title,
                            subtitle = backupCategoryCountText(category, backup),
                            checked = category in selected,
                            isApple = isApple,
                            accent = palette.accent,
                            textColor = palette.text,
                            secondaryColor = palette.secondary,
                            borderColor = palette.secondary.copy(alpha = 0.55f),
                            onClick = { if (!busy) toggle(category) },
                        )
                        if (index != available.size - 1) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 36.dp)
                                    .height(1.dp)
                                    .background(palette.border),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(13.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(if (isApple) 15.dp else 12.dp))
                        .background(palette.danger.copy(alpha = 0.10f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    BasicText(
                        text = "所选内容会覆盖本机对应数据；未勾选的项目保持不变。恢复登录会话后，会自动重新同步两个平台的真实数据。",
                        style = TextStyle(
                            color = palette.danger,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily,
                        ),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BackupDialogButton(
                        text = "取消",
                        background = palette.field,
                        contentColor = palette.text,
                        fontFamily = fontFamily,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                    )
                    BackupDialogButton(
                        text = if (busy) "恢复中…" else "恢复所选 (${selected.size})",
                        background = if (selected.isNotEmpty() && !busy) palette.accent else palette.accent.copy(alpha = 0.35f),
                        contentColor = palette.onAccent.copy(alpha = if (selected.isNotEmpty() && !busy) 1f else 0.75f),
                        fontFamily = fontFamily,
                        enabled = selected.isNotEmpty() && !busy,
                        modifier = Modifier.weight(1f),
                        onClick = onConfirm,
                    )
                }
            }
        }
    }
}

@Composable
private fun RestoreSuccessDialog(
    outcome: RestoreOutcome,
    palette: BackupDialogPalette,
    isApple: Boolean,
    onDone: () -> Unit,
) {
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 30.dp else 24.dp)
    Dialog(
        onDismissRequest = onDone,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(0.8.dp, palette.border, shape)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(palette.success.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(palette.success),
                        modifier = Modifier.size(29.dp),
                    )
                }
                Spacer(Modifier.height(13.dp))
                BasicText(
                    text = "恢复完成",
                    style = TextStyle(
                        color = palette.text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(9.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    RestoreResultLine(
                        text = if (outcome.appearanceApplied) "外观与显示设置已恢复" else "未修改外观与显示",
                        active = outcome.appearanceApplied,
                        palette = palette,
                        fontFamily = fontFamily,
                    )
                    RestoreResultLine(
                        text = if (outcome.restoredSessionCount > 0) {
                            "已恢复 ${outcome.restoredSessionCount} 个登录会话"
                        } else {
                            "未修改登录会话"
                        },
                        active = outcome.restoredSessionCount > 0,
                        palette = palette,
                        fontFamily = fontFamily,
                    )
                    val cacheRestored = outcome.restoredAnnouncementCache || outcome.restoredTranslations
                    RestoreResultLine(
                        text = if (cacheRestored) "公告与翻译缓存已恢复" else "未修改公告缓存",
                        active = cacheRestored,
                        palette = palette,
                        fontFamily = fontFamily,
                    )
                    RestoreResultLine(
                        text = if (outcome.notificationSettingsApplied) {
                            "通知与后台设置已恢复"
                        } else {
                            "未修改通知与后台设置"
                        },
                        active = outcome.notificationSettingsApplied,
                        palette = palette,
                        fontFamily = fontFamily,
                    )
                }
                Spacer(Modifier.height(16.dp))
                BackupDialogButton(
                    text = "完成",
                    background = palette.accent,
                    contentColor = palette.onAccent,
                    fontFamily = fontFamily,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onDone,
                )
            }
        }
    }
}

@Composable
private fun RestoreResultLine(
    text: String,
    active: Boolean,
    palette: BackupDialogPalette,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) palette.success else palette.secondary.copy(alpha = 0.45f)),
        )
        Spacer(Modifier.width(8.dp))
        BasicText(
            text = text,
            style = TextStyle(
                color = if (active) palette.text else palette.secondary,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                fontFamily = fontFamily,
            ),
        )
    }
}

@Composable
private fun BackupDialogButton(
    text: String,
    background: Color,
    contentColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(background)
            .then(if (enabled) Modifier.backupCleanClickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = contentColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Modifier.backupCleanClickable(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interactionSource,
        indication = null,
        role = Role.Button,
        onClick = onClick,
    )
}

private fun backupCategoryCountText(category: BackupCategory, backup: DecryptedBackup): String = when (category) {
    BackupCategory.APPEARANCE -> "恢复 iOS / Miuix 风格、明暗模式和额度进度条方向"
    BackupCategory.SESSIONS -> "包含 ${backup.summary.sessionCount} 个账号的加密登录会话"
    BackupCategory.ANNOUNCEMENTS -> "包含 ${backup.summary.announcementCount} 条公告缓存和 ${backup.summary.translationCount} 条翻译"
    BackupCategory.NOTIFICATIONS -> "恢复后台检查间隔、各提醒开关和阈值配置"
}

private fun formatBackupDate(epochMillis: Long): String {
    if (epochMillis <= 0L) return "未知时间"
    return SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.SIMPLIFIED_CHINESE).format(Date(epochMillis))
}

private fun readBackupText(context: Context, uri: Uri): String {
    val maxBytes = 5 * 1024 * 1024
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw BackupFormatException("备份文件超过 5 MB，无法读取")
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    } ?: throw BackupFormatException("无法打开所选备份文件")
    if (bytes.isEmpty()) throw BackupFormatException("所选备份文件为空")
    return bytes.toString(Charsets.UTF_8)
}
