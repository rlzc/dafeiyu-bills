package com.dafeiyu.bills.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleConsoleToolsScreen
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.miuix.MiuixConsoleToolsScreen
import com.dafeiyu.bills.integration.ApiActionException
import com.dafeiyu.bills.integration.AutoRechargeUpdate
import com.dafeiyu.bills.integration.DeepSeekApiKey
import com.dafeiyu.bills.integration.DeepSeekApiKeyClient
import com.dafeiyu.bills.integration.OpenCodeConsoleClient
import com.dafeiyu.bills.integration.SessionExpiredException
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.session.SessionStore
import com.dafeiyu.bills.session.StoredSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.io.IOException

class ConsoleToolsActivity : ComponentActivity() {
    private lateinit var sessionStore: SessionStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionStore = SessionStore(this)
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
            ConsoleToolsTheme(themePack = themePack, darkTheme = darkTheme) {
                ConsoleToolsRoute(
                    sessionStore = sessionStore,
                    themePack = themePack,
                    onClose = ::finish,
                )
            }
        }
    }

    companion object {
        const val EXTRA_THEME_PACK = "theme_pack"
        const val EXTRA_DARK_THEME = "dark_theme"
    }
}

@Composable
private fun ConsoleToolsTheme(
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

private data class PromptRequest(
    val title: String,
    val label: String,
    val initial: String,
    val helper: String?,
    val confirmLabel: String,
    val onConfirm: (String) -> Unit,
)

private data class TypedConfirmRequest(
    val title: String,
    val message: String,
    val requiredText: String,
    val confirmLabel: String,
    val danger: Boolean,
    val onConfirm: () -> Unit,
)

private data class SecretRequest(
    val keyName: String,
    val secret: String,
)

@Composable
private fun ConsoleToolsRoute(
    sessionStore: SessionStore,
    themePack: ThemePack,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allSessions = remember { sessionStore.loadSessions() }
    val openCodeAccounts = remember(allSessions) { allSessions.filter { it.platform == Platform.OPENCODE } }
    val deepSeekAccounts = remember(allSessions) { allSessions.filter { it.platform == Platform.DEEPSEEK } }
    val openCodeClient = remember { OpenCodeConsoleClient(context.applicationContext) }
    val deepSeekClient = remember { DeepSeekApiKeyClient(context.applicationContext) }

    var section by rememberSaveable {
        mutableIntStateOf(if (openCodeAccounts.isNotEmpty()) 0 else 1)
    }
    var selectedOpenIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedDeepIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedOpen = openCodeAccounts.getOrNull(selectedOpenIndex.coerceIn(0, maxOf(0, openCodeAccounts.lastIndex)))
    val selectedDeep = deepSeekAccounts.getOrNull(selectedDeepIndex.coerceIn(0, maxOf(0, deepSeekAccounts.lastIndex)))

    val autoStateHolder = remember { mutableStateOf(AutoRechargeUiState()) }
    var autoState by autoStateHolder
    val keysStateHolder = remember { mutableStateOf(DeepSeekKeysUiState()) }
    var keysState by keysStateHolder
    var promptRequest by remember { mutableStateOf<PromptRequest?>(null) }
    var confirmRequest by remember { mutableStateOf<TypedConfirmRequest?>(null) }
    var secretRequest by remember { mutableStateOf<SecretRequest?>(null) }

    BackHandler(onBack = onClose)

    LaunchedEffect(section, selectedOpen?.id) {
        if (section == 0) {
            if (selectedOpen == null) {
                autoState = AutoRechargeUiState()
            } else {
                refreshAutoRecharge(scope, selectedOpen, openCodeClient, autoStateHolder)
            }
        }
    }

    LaunchedEffect(section, selectedDeep?.id) {
        if (section == 1) {
            if (selectedDeep == null) {
                keysState = DeepSeekKeysUiState()
            } else {
                refreshDeepSeekKeys(scope, selectedDeep, deepSeekClient, keysStateHolder)
            }
        }
    }

    val refreshCurrent: () -> Unit = {
        if (section == 0) {
            selectedOpen?.let { refreshAutoRecharge(scope, it, openCodeClient, autoStateHolder) }
        } else {
            selectedDeep?.let { refreshDeepSeekKeys(scope, it, deepSeekClient, keysStateHolder) }
        }
    }

    val saveAutoRecharge: (AutoRechargeUpdate) -> Unit = { update ->
        val session = selectedOpen
        if (session == null) {
            autoState = autoState.copy(error = "尚未添加 OpenCode 账号")
        } else {
            val action = if (update.enabled) "开启" else "关闭"
            confirmRequest = TypedConfirmRequest(
                title = if (update.enabled) "确认自动充值设置" else "确认关闭自动充值",
                message = if (update.enabled) {
                    "开启后，当余额低于 $${update.thresholdDollars} 时，将自动充值 $${update.rechargeAmountDollars}，并从默认支付方式扣款（可能另收处理费）。\n\n请确认金额与触发条件无误。"
                } else {
                    "关闭后将不再自动充值。请确认这是你要执行的操作。"
                },
                requiredText = "确认",
                confirmLabel = "${action}自动充值",
                danger = !update.enabled,
                onConfirm = {
                    scope.launch {
                        autoState = autoState.copy(busy = true, error = null)
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) {
                                openCodeClient.updateAutoRecharge(session, update)
                            }
                        }
                        autoState = outcome.fold(
                            onSuccess = { AutoRechargeUiState(config = it) },
                            onFailure = { autoState.copy(busy = false, error = consoleErrorText(it)) },
                        )
                    }
                },
            )
        }
    }

    val createKey: () -> Unit = {
        val session = selectedDeep
        if (session != null) {
            promptRequest = PromptRequest(
                title = "新建 API Key",
                label = "名称",
                initial = "",
                helper = "最多 120 个字符，创建后密钥仅显示一次",
                confirmLabel = "创建",
                onConfirm = { rawName ->
                    scope.launch {
                        keysState = keysState.copy(busy = true, error = null)
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.create(session, rawName) }
                        }
                        outcome.onSuccess { created ->
                            secretRequest = SecretRequest(created.key.name, created.secret)
                            keysState = keysState.copy(busy = false)
                            refreshDeepSeekKeys(scope, session, deepSeekClient, keysStateHolder)
                        }.onFailure { error ->
                            keysState = keysState.copy(busy = false, error = consoleErrorText(error))
                        }
                    }
                },
            )
        }
    }

    val requestRename: (DeepSeekApiKey) -> Unit = { key ->
        val session = selectedDeep
        if (session != null && !key.isBuiltInHarness) {
            promptRequest = PromptRequest(
                title = "重命名 API Key",
                label = "名称",
                initial = key.name,
                helper = "最多 120 个字符",
                confirmLabel = "保存",
                onConfirm = { rawName ->
                    scope.launch {
                        keysState = keysState.copy(busy = true, error = null)
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.rename(session, key, rawName) }
                        }
                        keysState = if (outcome.isSuccess) {
                            keysState.copy(busy = false)
                        } else {
                            keysState.copy(busy = false, error = consoleErrorText(outcome.exceptionOrNull()))
                        }
                        if (outcome.isSuccess) {
                            refreshDeepSeekKeys(scope, session, deepSeekClient, keysStateHolder)
                        }
                    }
                },
            )
        }
    }

    val requestDelete: (DeepSeekApiKey) -> Unit = { key ->
        val session = selectedDeep
        if (session != null && !key.isBuiltInHarness) {
            confirmRequest = TypedConfirmRequest(
                title = "删除 API Key",
                message = "删除后，使用「${key.name}」的应用会立即失效，且无法恢复。",
                requiredText = key.name,
                confirmLabel = "删除 API Key",
                danger = true,
                onConfirm = {
                    scope.launch {
                        keysState = keysState.copy(busy = true, error = null)
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.delete(session, key) }
                        }
                        keysState = if (outcome.isSuccess) {
                            keysState.copy(busy = false)
                        } else {
                            keysState.copy(busy = false, error = consoleErrorText(outcome.exceptionOrNull()))
                        }
                        if (outcome.isSuccess) {
                            refreshDeepSeekKeys(scope, session, deepSeekClient, keysStateHolder)
                        }
                    }
                },
            )
        }
    }

    if (themePack == ThemePack.APPLE) {
        AppleConsoleToolsScreen(
            section = section,
            openCodeAccounts = openCodeAccounts,
            deepSeekAccounts = deepSeekAccounts,
            selectedOpenCodeIndex = selectedOpenIndex,
            selectedDeepSeekIndex = selectedDeepIndex,
            autoState = autoState,
            keysState = keysState,
            onBack = onClose,
            onSectionChange = { section = it },
            onSelectOpenCode = { selectedOpenIndex = it },
            onSelectDeepSeek = { selectedDeepIndex = it },
            onRefresh = refreshCurrent,
            onSaveAutoRecharge = saveAutoRecharge,
            onCreateKey = createKey,
            onRenameKey = requestRename,
            onDeleteKey = requestDelete,
        )
    } else {
        MiuixConsoleToolsScreen(
            section = section,
            openCodeAccounts = openCodeAccounts,
            deepSeekAccounts = deepSeekAccounts,
            selectedOpenCodeIndex = selectedOpenIndex,
            selectedDeepSeekIndex = selectedDeepIndex,
            autoState = autoState,
            keysState = keysState,
            onBack = onClose,
            onSectionChange = { section = it },
            onSelectOpenCode = { selectedOpenIndex = it },
            onSelectDeepSeek = { selectedDeepIndex = it },
            onRefresh = refreshCurrent,
            onSaveAutoRecharge = saveAutoRecharge,
            onCreateKey = createKey,
            onRenameKey = requestRename,
            onDeleteKey = requestDelete,
        )
    }

    promptRequest?.let { request ->
        ConsolePromptDialog(
            request = request,
            palette = consoleDialogPalette(themePack),
            onDismiss = { promptRequest = null },
            onConfirm = request.onConfirm,
        )
    }

    confirmRequest?.let { request ->
        ConsoleTypedConfirmDialog(
            request = request,
            palette = consoleDialogPalette(themePack),
            onDismiss = { confirmRequest = null },
            onConfirm = request.onConfirm,
        )
    }

    secretRequest?.let { request ->
        ConsoleSecretDialog(
            request = request,
            palette = consoleDialogPalette(themePack),
            onClose = { secretRequest = null },
        )
    }
}

private fun refreshAutoRecharge(
    scope: CoroutineScope,
    session: StoredSession,
    client: OpenCodeConsoleClient,
    state: androidx.compose.runtime.MutableState<AutoRechargeUiState>,
) {
    val previous = state.value.config
    state.value = state.value.copy(loading = true, error = null)
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.fetchAutoRecharge(session) }
        }
        state.value = outcome.fold(
            onSuccess = { AutoRechargeUiState(config = it) },
            onFailure = { AutoRechargeUiState(config = previous, error = consoleErrorText(it)) },
        )
    }
}

private fun refreshDeepSeekKeys(
    scope: CoroutineScope,
    session: StoredSession,
    client: DeepSeekApiKeyClient,
    state: androidx.compose.runtime.MutableState<DeepSeekKeysUiState>,
) {
    val previous = state.value.result
    state.value = state.value.copy(loading = true, error = null)
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.list(session) }
        }
        state.value = outcome.fold(
            onSuccess = { DeepSeekKeysUiState(result = it) },
            onFailure = { DeepSeekKeysUiState(result = previous, error = consoleErrorText(it)) },
        )
    }
}

private fun consoleErrorText(error: Throwable?): String {
    if (error == null) return "操作失败"
    return when (error) {
        is SessionExpiredException -> error.message ?: "登录已失效，请重新登录"
        is ApiActionException -> error.message ?: "操作失败"
        is IOException -> "网络连接失败，请稍后重试"
        is IllegalArgumentException -> error.message ?: "输入内容不正确"
        else -> error.message?.takeIf { it.isNotBlank() }?.take(180) ?: "操作失败"
    }
}

private data class ConsoleDialogPalette(
    val card: Color,
    val field: Color,
    val text: Color,
    val secondaryText: Color,
    val accent: Color,
    val danger: Color,
    val border: Color,
    val scrim: Color,
)

@Composable
private fun consoleDialogPalette(themePack: ThemePack): ConsoleDialogPalette {
    return if (themePack == ThemePack.APPLE) {
        val palette = AppleTheme.palette
        ConsoleDialogPalette(
            card = palette.elevated,
            field = palette.secondaryFill,
            text = palette.label,
            secondaryText = palette.secondaryLabel,
            accent = palette.blue,
            danger = palette.red,
            border = palette.cardBorder,
            scrim = Color.Black.copy(alpha = 0.38f),
        )
    } else {
        val colors = MiuixTheme.colorScheme
        ConsoleDialogPalette(
            card = colors.surfaceContainer,
            field = colors.surfaceContainerHigh,
            text = colors.onSurface,
            secondaryText = colors.onSurfaceVariantSummary,
            accent = colors.primary,
            danger = colors.error,
            border = colors.dividerLine,
            scrim = Color.Black.copy(alpha = 0.42f),
        )
    }
}

@Composable
private fun ConsolePromptDialog(
    request: PromptRequest,
    palette: ConsoleDialogPalette,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(request) { mutableStateOf(request.initial) }
    val trimmed = value.trim()
    val unchanged = request.initial.isNotBlank() && trimmed == request.initial.trim()
    val canSubmit = trimmed.isNotBlank() && !unchanged
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(palette.card)
                .border(0.7.dp, palette.border, RoundedCornerShape(26.dp))
                .padding(20.dp),
        ) {
            BasicText(
                text = request.title,
                style = TextStyle(color = palette.text, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.height(14.dp))
            BasicText(
                text = request.label,
                style = TextStyle(color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = value,
                onValueChange = { next -> value = next.take(120) },
                singleLine = true,
                textStyle = TextStyle(color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.field)
                    .border(0.7.dp, palette.border, RoundedCornerShape(14.dp)),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) { inner() }
                },
            )
            request.helper?.let { helper ->
                Spacer(Modifier.height(6.dp))
                BasicText(text = helper, style = TextStyle(color = palette.secondaryText, fontSize = 12.sp))
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                ConsoleDialogButton(
                    text = "取消",
                    background = palette.field,
                    foreground = palette.text,
                    onClick = onDismiss,
                )
                ConsoleDialogButton(
                    text = request.confirmLabel,
                    background = if (canSubmit) palette.accent else palette.field,
                    foreground = if (canSubmit) Color.White else palette.secondaryText,
                    enabled = canSubmit,
                    onClick = {
                        if (canSubmit) {
                            onDismiss()
                            onConfirm(trimmed)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ConsoleTypedConfirmDialog(
    request: TypedConfirmRequest,
    palette: ConsoleDialogPalette,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var value by remember(request) { mutableStateOf("") }
    val matched = value == request.requiredText
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(palette.card)
                .border(0.7.dp, palette.border, RoundedCornerShape(26.dp))
                .padding(20.dp),
        ) {
            BasicText(
                text = request.title,
                style = TextStyle(color = palette.text, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.height(10.dp))
            BasicText(
                text = request.message,
                style = TextStyle(color = palette.secondaryText, fontSize = 14.sp, lineHeight = 21.sp),
            )
            Spacer(Modifier.height(14.dp))
            BasicText(
                text = "请输入「${request.requiredText}」以继续",
                style = TextStyle(color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = value,
                onValueChange = { value = it.take(120) },
                singleLine = true,
                textStyle = TextStyle(color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(if (request.danger) palette.danger else palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.field)
                    .border(0.7.dp, palette.border, RoundedCornerShape(14.dp)),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) { inner() }
                },
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                ConsoleDialogButton(
                    text = "取消",
                    background = palette.field,
                    foreground = palette.text,
                    onClick = onDismiss,
                )
                ConsoleDialogButton(
                    text = request.confirmLabel,
                    background = if (matched) (if (request.danger) palette.danger else palette.accent) else palette.field,
                    foreground = if (matched) Color.White else palette.secondaryText,
                    enabled = matched,
                    onClick = {
                        onDismiss()
                        onConfirm()
                    },
                )
            }
        }
    }
}

@Composable
private fun ConsoleSecretDialog(
    request: SecretRequest,
    palette: ConsoleDialogPalette,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var copied by remember(request) { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(palette.card)
                .border(0.7.dp, palette.border, RoundedCornerShape(26.dp))
                .padding(20.dp),
        ) {
            BasicText(
                text = "API Key 已创建",
                style = TextStyle(color = palette.text, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.height(6.dp))
            BasicText(
                text = request.keyName,
                style = TextStyle(color = palette.secondaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(12.dp))
            BasicText(
                text = "此密钥只显示一次，关闭后无法再次查看。请立即复制并妥善保存。",
                style = TextStyle(color = palette.danger, fontSize = 13.sp, lineHeight = 19.sp),
            )
            Spacer(Modifier.height(12.dp))
            SelectionContainer {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.field)
                        .border(0.7.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(13.dp),
                ) {
                    BasicText(
                        text = request.secret,
                        style = TextStyle(
                            color = palette.text,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                ConsoleDialogButton(
                    text = if (copied) "已复制" else "复制密钥",
                    background = palette.field,
                    foreground = if (copied) palette.accent else palette.text,
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(ClipData.newPlainText("DeepSeek API Key", request.secret))
                        copied = true
                    },
                )
                ConsoleDialogButton(
                    text = "我已保存，关闭",
                    background = palette.accent,
                    foreground = Color.White,
                    onClick = onClose,
                )
            }
        }
    }
}

@Composable
private fun ConsoleDialogButton(
    text: String,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = foreground,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
