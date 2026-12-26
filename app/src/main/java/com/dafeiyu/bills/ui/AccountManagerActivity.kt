package com.dafeiyu.bills.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleBadge
import com.dafeiyu.bills.design.apple.AppleCard
import com.dafeiyu.bills.design.apple.AppleEmptyState
import com.dafeiyu.bills.design.apple.AppleLiquidBackground
import com.dafeiyu.bills.design.apple.ApplePrimaryButton
import com.dafeiyu.bills.design.apple.AppleSegmentedControl
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import com.dafeiyu.bills.design.miuix.MiuixSegmentedControl
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.session.SessionStore
import com.dafeiyu.bills.session.StoredSession
import com.dafeiyu.bills.session.WebLoginActivity
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AccountManagerActivity : ComponentActivity() {
    private lateinit var sessionStore: SessionStore
    private var changed = false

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
            AccountManagerTheme(themePack = themePack, darkTheme = darkTheme) {
                AccountManagerRoute(
                    sessionStore = sessionStore,
                    themePack = themePack,
                    onClose = ::closeManager,
                    onSessionsChanged = { changed = true },
                )
            }
        }
    }

    private fun closeManager() {
        setResult(if (changed) RESULT_OK else RESULT_CANCELED)
        finish()
    }

    companion object {
        const val EXTRA_THEME_PACK = "theme_pack"
        const val EXTRA_DARK_THEME = "dark_theme"
    }
}

@Composable
private fun AccountManagerTheme(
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
private fun AccountManagerRoute(
    sessionStore: SessionStore,
    themePack: ThemePack,
    onClose: () -> Unit,
    onSessionsChanged: () -> Unit,
) {
    val context = LocalContext.current
    var sessions by remember { mutableStateOf(sessionStore.loadSessions()) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var showPlatformPicker by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<StoredSession?>(null) }
    var removeTarget by remember { mutableStateOf<StoredSession?>(null) }
    val dialogPalette = accountDialogPalette(themePack)
    val isApple = themePack == ThemePack.APPLE

    BackHandler(onBack = onClose)

    val loginLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val session = parseLoginResult(result.data) ?: return@rememberLauncherForActivityResult
            sessionStore.upsert(session)
            sessions = sessionStore.loadSessions()
            onSessionsChanged()
        }
    }

    val launchLogin: (Platform) -> Unit = { platform ->
        showPlatformPicker = false
        loginLauncher.launch(
            Intent(context, WebLoginActivity::class.java).apply {
                putExtra(WebLoginActivity.EXTRA_PLATFORM, platform.name)
            },
        )
    }

    val filtered = when (filter) {
        1 -> sessions.filter { it.platform == Platform.OPENCODE }
        2 -> sessions.filter { it.platform == Platform.DEEPSEEK }
        else -> sessions
    }

    when (themePack) {
        ThemePack.APPLE -> AppleAccountManagerScreen(
            sessions = sessions,
            filtered = filtered,
            filter = filter,
            onFilterChange = { filter = it },
            onBack = onClose,
            onAdd = { showPlatformPicker = true },
            onRename = { renameTarget = it },
            onRelogin = { launchLogin(it.platform) },
            onRemove = { removeTarget = it },
        )
        ThemePack.MIUIX -> MiuixAccountManagerScreen(
            sessions = sessions,
            filtered = filtered,
            filter = filter,
            onFilterChange = { filter = it },
            onBack = onClose,
            onAdd = { showPlatformPicker = true },
            onRename = { renameTarget = it },
            onRelogin = { launchLogin(it.platform) },
            onRemove = { removeTarget = it },
        )
    }

    if (showPlatformPicker) {
        PlatformPickerDialog(
            palette = dialogPalette,
            isApple = isApple,
            onDismiss = { showPlatformPicker = false },
            onSelect = launchLogin,
        )
    }

    renameTarget?.let { session ->
        RenameAccountDialog(
            session = session,
            palette = dialogPalette,
            isApple = isApple,
            onDismiss = { renameTarget = null },
            onConfirm = { nextName ->
                val trimmed = nextName.trim().take(24)
                if (trimmed.isNotEmpty()) {
                    sessionStore.upsert(session.copy(accountName = trimmed))
                    sessions = sessionStore.loadSessions()
                    onSessionsChanged()
                }
                renameTarget = null
            },
        )
    }

    removeTarget?.let { session ->
        RemoveAccountDialog(
            session = session,
            palette = dialogPalette,
            isApple = isApple,
            onDismiss = { removeTarget = null },
            onConfirm = {
                sessionStore.remove(session.id)
                sessions = sessionStore.loadSessions()
                onSessionsChanged()
                removeTarget = null
            },
        )
    }
}

@Composable
private fun AppleAccountManagerScreen(
    sessions: List<StoredSession>,
    filtered: List<StoredSession>,
    filter: Int,
    onFilterChange: (Int) -> Unit,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRename: (StoredSession) -> Unit,
    onRelogin: (StoredSession) -> Unit,
    onRemove: (StoredSession) -> Unit,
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
                            .cleanClickable(onClick = onBack),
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
                        text = "账号管理",
                        style = AppleType.title1.copy(color = palette.label),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    AppleBadge(text = "${sessions.size} 个账号", color = palette.blue)
                }
            }
            item {
                AppleSegmentedControl(
                    options = listOf("全部", "OpenCode", "DeepSeek"),
                    selectedIndex = filter,
                    onSelected = onFilterChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (filtered.isEmpty()) {
                item {
                    AppleCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(8.dp),
                        shape = RoundedCornerShape(26.dp),
                    ) {
                        AppleEmptyState(
                            title = if (sessions.isEmpty()) "还没有已连接账号" else "这个平台还没有账号",
                            message = if (sessions.isEmpty()) {
                                "添加 OpenCode 或 DeepSeek 账号后，会在这里单独管理登录会话。"
                            } else {
                                "切换到其他筛选项查看已有账号，或继续添加一个新账号。"
                            },
                            actionLabel = "添加账号",
                            onAction = onAdd,
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { session ->
                    AppleAccountCard(
                        session = session,
                        onRename = { onRename(session) },
                        onRelogin = { onRelogin(session) },
                        onRemove = { onRemove(session) },
                    )
                }
                item {
                    ApplePrimaryButton(
                        text = "添加账号",
                        icon = Icons.Rounded.Add,
                        onClick = onAdd,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleAccountCard(
    session: StoredSession,
    onRename: () -> Unit,
    onRelogin: () -> Unit,
    onRemove: () -> Unit,
) {
    val palette = AppleTheme.palette
    val accent = if (session.platform == Platform.OPENCODE) palette.teal else palette.blue
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderLogo(platform = session.platform, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = displayAccountName(session),
                    style = AppleType.headline.copy(color = palette.label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                BasicText(
                    text = sessionSubtitle(session),
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            AppleBadge(text = "已连接", color = palette.green)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppleCompactAction(
                text = "重命名",
                background = palette.secondaryFill,
                contentColor = palette.label,
                modifier = Modifier.weight(1f),
                onClick = onRename,
            )
            AppleCompactAction(
                text = "重新登录",
                background = accent.copy(alpha = 0.13f),
                contentColor = accent,
                modifier = Modifier.weight(1f),
                onClick = onRelogin,
            )
            AppleCompactAction(
                text = "移除",
                background = palette.red.copy(alpha = 0.12f),
                contentColor = palette.red,
                modifier = Modifier.weight(1f),
                onClick = onRemove,
            )
        }
    }
}

@Composable
private fun AppleCompactAction(
    text: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(background)
            .cleanClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = AppleType.footnote.copy(
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun MiuixAccountManagerScreen(
    sessions: List<StoredSession>,
    filtered: List<StoredSession>,
    filter: Int,
    onFilterChange: (Int) -> Unit,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRename: (StoredSession) -> Unit,
    onRelogin: (StoredSession) -> Unit,
    onRemove: (StoredSession) -> Unit,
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
                            .cleanClickable(onClick = onBack),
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
                        text = "账号管理",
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
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        MiuixText(
                            text = "${sessions.size} 个账号",
                            color = colors.onSecondaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            item {
                MiuixSegmentedControl(
                    options = listOf("全部", "OpenCode", "DeepSeek"),
                    selectedIndex = filter,
                    onSelected = onFilterChange,
                )
            }
            if (filtered.isEmpty()) {
                item {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(20.dp),
                        cornerRadius = 22.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            MiuixText(
                                text = if (sessions.isEmpty()) "还没有已连接账号" else "这个平台还没有账号",
                                color = colors.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(7.dp))
                            MiuixText(
                                text = if (sessions.isEmpty()) {
                                    "添加 OpenCode 或 DeepSeek 账号后，会在这里单独管理登录会话。"
                                } else {
                                    "切换到其他筛选项查看已有账号，或继续添加一个新账号。"
                                },
                                color = colors.onSurfaceVariantSummary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                            )
                            Spacer(Modifier.height(16.dp))
                            MiuixButton(
                                onClick = onAdd,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
                            ) {
                                Image(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colors.onPrimary),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                MiuixText(
                                    text = "添加账号",
                                    color = colors.onPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { session ->
                    MiuixAccountCard(
                        session = session,
                        onRename = { onRename(session) },
                        onRelogin = { onRelogin(session) },
                        onRemove = { onRemove(session) },
                    )
                }
                item {
                    MiuixButton(
                        onClick = onAdd,
                        modifier = Modifier.fillMaxWidth(),
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Image(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.onPrimary),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        MiuixText(
                            text = "添加账号",
                            color = colors.onPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiuixAccountCard(
    session: StoredSession,
    onRename: () -> Unit,
    onRelogin: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accent = if (session.platform == Platform.OPENCODE) Color(0xFF19A7A7) else Color(0xFF4D8DFF)
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(17.dp),
        cornerRadius = 22.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderLogo(platform = session.platform, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(
                    text = displayAccountName(session),
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                MiuixText(
                    text = sessionSubtitle(session),
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                MiuixText(
                    text = "已连接",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(13.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiuixCompactAction(
                text = "重命名",
                background = colors.secondaryContainer,
                contentColor = colors.onSurface,
                modifier = Modifier.weight(1f),
                onClick = onRename,
            )
            MiuixCompactAction(
                text = "重新登录",
                background = accent.copy(alpha = 0.14f),
                contentColor = accent,
                modifier = Modifier.weight(1f),
                onClick = onRelogin,
            )
            MiuixCompactAction(
                text = "移除",
                background = colors.errorContainer,
                contentColor = colors.error,
                modifier = Modifier.weight(1f),
                onClick = onRemove,
            )
        }
    }
}

@Composable
private fun MiuixCompactAction(
    text: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .cleanClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MiuixText(
            text = text,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun accountDialogPalette(themePack: ThemePack): AccountDialogPalette {
    return if (themePack == ThemePack.APPLE) {
        val palette = AppleTheme.palette
        AccountDialogPalette(
            card = palette.cardStrong,
            field = palette.secondaryFill,
            text = palette.label,
            secondary = palette.secondaryLabel,
            accent = palette.blue,
            onAccent = Color.White,
            danger = palette.red,
            border = palette.cardBorder,
        )
    } else {
        val colors = MiuixTheme.colorScheme
        AccountDialogPalette(
            card = colors.surfaceContainerHigh,
            field = colors.surfaceContainer,
            text = colors.onSurface,
            secondary = colors.onSurfaceVariantSummary,
            accent = colors.primary,
            onAccent = colors.onPrimary,
            danger = colors.error,
            border = colors.dividerLine,
        )
    }
}

private data class AccountDialogPalette(
    val card: Color,
    val field: Color,
    val text: Color,
    val secondary: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val border: Color,
)

@Composable
private fun RenameAccountDialog(
    session: StoredSession,
    palette: AccountDialogPalette,
    isApple: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val initialName = displayAccountName(session)
    var value by rememberSaveable(initialName) { mutableStateOf(initialName) }
    val focusRequester = remember { FocusRequester() }
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 30.dp else 24.dp)
    val canSave = value.trim().isNotEmpty() && value.trim() != initialName

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Dialog(
        onDismissRequest = onDismiss,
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
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(0.8.dp, palette.border, shape)
                    .padding(20.dp),
            ) {
                BasicText(
                    text = "重命名账号",
                    style = TextStyle(
                        color = palette.text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "只修改 App 内显示的名称，不会改动${platformDisplayName(session.platform)}官方资料。",
                    style = TextStyle(
                        color = palette.secondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(16.dp))
                BasicTextField(
                    value = value,
                    onValueChange = { next -> value = next.replace("\n", "").take(24) },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { if (canSave) onConfirm(value.trim()) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(if (isApple) 16.dp else 13.dp))
                                .background(palette.field)
                                .border(0.8.dp, palette.border, RoundedCornerShape(if (isApple) 16.dp else 13.dp))
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                        ) {
                            if (value.isEmpty()) {
                                BasicText(
                                    text = "输入账号名称",
                                    style = TextStyle(color = palette.secondary, fontSize = 16.sp, fontFamily = fontFamily),
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "${value.length}/24",
                    style = TextStyle(color = palette.secondary, fontSize = 11.sp, fontFamily = fontFamily),
                    modifier = Modifier.align(Alignment.End),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DialogActionButton(
                        text = "取消",
                        background = palette.field,
                        contentColor = palette.text,
                        fontFamily = fontFamily,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                    )
                    DialogActionButton(
                        text = "保存",
                        background = if (canSave) palette.accent else palette.accent.copy(alpha = 0.35f),
                        contentColor = palette.onAccent.copy(alpha = if (canSave) 1f else 0.75f),
                        fontFamily = fontFamily,
                        enabled = canSave,
                        modifier = Modifier.weight(1f),
                        onClick = { onConfirm(value.trim()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoveAccountDialog(
    session: StoredSession,
    palette: AccountDialogPalette,
    isApple: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 30.dp else 24.dp)
    Dialog(
        onDismissRequest = onDismiss,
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
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(0.8.dp, palette.border, shape)
                    .padding(20.dp),
            ) {
                BasicText(
                    text = "移除这个账号？",
                    style = TextStyle(
                        color = palette.text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                BasicText(
                    text = "“${displayAccountName(session)}”的加密登录会话将从本机删除。不会影响官方账号本身，之后可以在 App 内重新登录。",
                    style = TextStyle(
                        color = palette.secondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DialogActionButton(
                        text = "取消",
                        background = palette.field,
                        contentColor = palette.text,
                        fontFamily = fontFamily,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                    )
                    DialogActionButton(
                        text = "移除账号",
                        background = palette.danger,
                        contentColor = Color.White,
                        fontFamily = fontFamily,
                        modifier = Modifier.weight(1f),
                        onClick = onConfirm,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformPickerDialog(
    palette: AccountDialogPalette,
    isApple: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Platform) -> Unit,
) {
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 30.dp else 24.dp)
    Dialog(
        onDismissRequest = onDismiss,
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
                BasicText(
                    text = "添加账号",
                    style = TextStyle(
                        color = palette.text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(5.dp))
                BasicText(
                    text = "选择要连接的控制台。验证码和授权步骤仍由官方登录页完成。",
                    style = TextStyle(
                        color = palette.secondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(16.dp))
                PlatformChoiceRow(
                    platform = Platform.OPENCODE,
                    title = "OpenCode Go",
                    subtitle = "GitHub 授权 · 工作区、额度、用量与模型",
                    palette = palette,
                    isApple = isApple,
                    onClick = { onSelect(Platform.OPENCODE) },
                )
                Spacer(Modifier.height(10.dp))
                PlatformChoiceRow(
                    platform = Platform.DEEPSEEK,
                    title = "DeepSeek 开放平台",
                    subtitle = "手机号 + 验证码 · 余额、消费与用量",
                    palette = palette,
                    isApple = isApple,
                    onClick = { onSelect(Platform.DEEPSEEK) },
                )
                Spacer(Modifier.height(16.dp))
                DialogActionButton(
                    text = "取消",
                    background = palette.field,
                    contentColor = palette.text,
                    fontFamily = fontFamily,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun PlatformChoiceRow(
    platform: Platform,
    title: String,
    subtitle: String,
    palette: AccountDialogPalette,
    isApple: Boolean,
    onClick: () -> Unit,
) {
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 20.dp else 16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.field)
            .border(0.7.dp, palette.border, shape)
            .cleanClickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProviderLogo(platform = platform, size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = palette.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                ),
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = subtitle,
                style = TextStyle(
                    color = palette.secondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = fontFamily,
                ),
            )
        }
    }
}

@Composable
private fun DialogActionButton(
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
            .then(if (enabled) Modifier.cleanClickable(onClick = onClick) else Modifier),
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
        )
    }
}

@Composable
private fun Modifier.cleanClickable(
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interactionSource,
        indication = null,
        role = role,
        onClick = onClick,
    )
}

private fun displayAccountName(session: StoredSession): String {
    return session.accountName.trim().ifBlank {
        if (session.platform == Platform.OPENCODE) "OpenCode 账号" else "DeepSeek 账号"
    }
}

private fun platformDisplayName(platform: Platform): String = when (platform) {
    Platform.OPENCODE -> "OpenCode"
    Platform.DEEPSEEK -> "DeepSeek"
}

private fun sessionSubtitle(session: StoredSession): String {
    val detail = session.detail.trim().ifBlank {
        if (session.platform == Platform.OPENCODE) "GitHub 授权会话" else "手机号验证码会话"
    }
    val capturedAt = runCatching { JSONObject(session.payloadJson).optLong("capturedAt", 0L) }.getOrDefault(0L)
    if (capturedAt <= 0L) return detail
    val time = SimpleDateFormat("MM月dd日 HH:mm", Locale.SIMPLIFIED_CHINESE).format(Date(capturedAt))
    return "$detail\n$time 授权"
}

private fun parseLoginResult(data: Intent?): StoredSession? {
    if (data == null) return null
    val platform = runCatching { Platform.valueOf(data.getStringExtra(WebLoginActivity.EXTRA_PLATFORM).orEmpty()) }.getOrNull()
        ?: return null
    val sessionId = data.getStringExtra(WebLoginActivity.EXTRA_SESSION_ID).orEmpty()
    val payload = data.getStringExtra(WebLoginActivity.EXTRA_PAYLOAD_JSON).orEmpty()
    if (sessionId.isBlank() || payload.isBlank()) return null
    return StoredSession(
        id = sessionId,
        platform = platform,
        accountName = data.getStringExtra(WebLoginActivity.EXTRA_ACCOUNT_NAME).orEmpty(),
        detail = data.getStringExtra(WebLoginActivity.EXTRA_DETAIL).orEmpty(),
        payloadJson = payload,
    )
}
