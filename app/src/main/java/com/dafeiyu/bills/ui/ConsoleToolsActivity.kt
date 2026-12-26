package com.dafeiyu.bills.ui

import android.content.ClipData
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.integration.OpenCodePaymentMethod
import com.dafeiyu.bills.integration.OpenCodeCreditRefundResult
import com.dafeiyu.bills.integration.DeepSeekProject
import com.dafeiyu.bills.integration.DeepSeekFapiaoRecord
import com.dafeiyu.bills.integration.DeepSeekFapiaoApplyRequest
import com.dafeiyu.bills.integration.DeepSeekBalanceAlerts
import com.dafeiyu.bills.integration.DeepSeekBalanceAlertRule
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Intent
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
                    darkTheme = darkTheme,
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
    val allowEmpty: Boolean = false,
    val maxLength: Int = 120,
    val onConfirm: (String) -> Unit,
)

private data class DossierRequest(
    val title: String,
    val nameLabel: String,
    val descriptionLabel: String,
    val initialName: String,
    val initialDescription: String,
    val helper: String?,
    val confirmLabel: String,
    val onConfirm: (String, String) -> Unit,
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
    darkTheme: Boolean,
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

    val stateHolder = remember { mutableStateOf(ConsoleToolsScreenState()) }
    var screenState by stateHolder
    var promptRequest by remember { mutableStateOf<PromptRequest?>(null) }
    var dossierRequest by remember { mutableStateOf<DossierRequest?>(null) }
    var confirmRequest by remember { mutableStateOf<TypedConfirmRequest?>(null) }
    var secretRequest by remember { mutableStateOf<SecretRequest?>(null) }
    var webRefreshTarget by remember { mutableStateOf<String?>(null) }
    val webLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        when (webRefreshTarget) {
            "opencode" -> selectedOpen?.let { refreshOpenCodeAll(scope, it, openCodeClient, stateHolder) }
            "deepseek" -> selectedDeep?.let { refreshDeepSeekAll(scope, it, deepSeekClient, stateHolder) }
            "deepseek-fapiao" -> selectedDeep?.let { refreshDeepSeekFapiao(scope, it, deepSeekClient, stateHolder) }
        }
        webRefreshTarget = null
    }

    val openWeb: (String, String, String, String, String) -> Unit = { url, cookie, token, title, target ->
        val safeUrl = url.trim()
        if (safeUrl.startsWith("https://", ignoreCase = true)) {
            webRefreshTarget = target
            webLauncher.launch(
                Intent(context, ConsoleWebActivity::class.java).apply {
                    putExtra(ConsoleWebActivity.EXTRA_URL, safeUrl)
                    putExtra(ConsoleWebActivity.EXTRA_COOKIE, cookie)
                    putExtra(ConsoleWebActivity.EXTRA_TOKEN, token)
                    putExtra(ConsoleWebActivity.EXTRA_TITLE, title)
                    putExtra(ConsoleWebActivity.EXTRA_THEME_PACK, themePack.storageKey)
                    putExtra(ConsoleWebActivity.EXTRA_DARK_THEME, darkTheme)
                },
            )
        } else {
            when {
                target.startsWith("opencode") -> {
                    stateHolder.value = stateHolder.value.copy(
                        openCodeRefund = stateHolder.value.openCodeRefund.copy(error = "官方页面地址不安全，已阻止打开"),
                    )
                }
                else -> {
                    stateHolder.value = stateHolder.value.copy(
                        deepSeekFapiao = stateHolder.value.deepSeekFapiao.copy(error = "官方页面地址不安全，已阻止打开"),
                    )
                }
            }
        }
    }

    BackHandler(onBack = onClose)

    LaunchedEffect(section, selectedOpen?.id) {
        if (section == 0) {
            if (selectedOpen == null) {
                stateHolder.value = stateHolder.value.copy(
                    autoRecharge = AutoRechargeUiState(),
                    paymentMethods = PaymentMethodsUiState(),
                    openCodeRefund = OpenCodeRefundUiState(),
                )
            } else {
                refreshOpenCodeAll(scope, selectedOpen, openCodeClient, stateHolder)
            }
        }
    }

    LaunchedEffect(section, selectedDeep?.id) {
        if (section == 1) {
            if (selectedDeep == null) {
                stateHolder.value = stateHolder.value.copy(
                    deepSeekKeys = DeepSeekKeysUiState(),
                    deepSeekAlerts = DeepSeekAlertsUiState(),
                    deepSeekProjects = DeepSeekProjectsUiState(),
                    deepSeekFapiao = DeepSeekFapiaoUiState(),
                    deepSeekRefund = DeepSeekRefundUiState(),
                )
            } else {
                refreshDeepSeekAll(scope, selectedDeep, deepSeekClient, stateHolder)
            }
        }
    }

    val refreshCurrent: () -> Unit = {
        if (section == 0) {
            selectedOpen?.let { refreshOpenCodeAll(scope, it, openCodeClient, stateHolder) }
        } else {
            selectedDeep?.let { refreshDeepSeekAll(scope, it, deepSeekClient, stateHolder) }
        }
    }

    val saveAutoRecharge: (AutoRechargeUpdate) -> Unit = { update ->
        val session = selectedOpen
        if (session == null) {
            stateHolder.value = stateHolder.value.copy(
                autoRecharge = stateHolder.value.autoRecharge.copy(error = "尚未添加 OpenCode 账号"),
            )
        } else {
            confirmRequest = TypedConfirmRequest(
                title = if (update.enabled) "确认自动充值设置" else "确认关闭自动充值",
                message = if (update.enabled) {
                    "开启后，当余额低于 $${update.thresholdDollars} 时，将自动充值 $${update.rechargeAmountDollars}，并从默认支付方式扣款（可能另收处理费）。\n\n请确认金额与触发条件无误。"
                } else {
                    "关闭后将不再自动充值。请确认这是你要执行的操作。"
                },
                requiredText = "确认",
                confirmLabel = if (update.enabled) "开启自动充值" else "关闭自动充值",
                danger = !update.enabled,
                onConfirm = {
                    scope.launch {
                        stateHolder.value = stateHolder.value.copy(
                            autoRecharge = stateHolder.value.autoRecharge.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { openCodeClient.updateAutoRecharge(session, update) }
                        }
                        val latest = stateHolder.value
                        stateHolder.value = latest.copy(
                            autoRecharge = outcome.fold(
                                onSuccess = { AutoRechargeUiState(config = it) },
                                onFailure = {
                                    latest.autoRecharge.copy(busy = false, error = consoleErrorText(it))
                                },
                            ),
                        )
                    }
                },
            )
        }
    }

    val setDefaultPayment: (OpenCodePaymentMethod) -> Unit = { method ->
        val session = selectedOpen
        if (session != null) {
            confirmRequest = TypedConfirmRequest(
                title = "设为默认支付方式",
                message = "将「${method.displayName}」设为默认后，自动充值及其他续费会优先从该方式扣款。",
                requiredText = "确认",
                confirmLabel = "设为默认",
                danger = false,
                onConfirm = {
                    scope.launch {
                        stateHolder.value = stateHolder.value.copy(
                            paymentMethods = stateHolder.value.paymentMethods.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { openCodeClient.setDefaultPaymentMethod(session, method.id) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            val methods = outcome.getOrDefault(emptyList())
                            stateHolder.value = latest.copy(
                                paymentMethods = latest.paymentMethods.copy(
                                    busy = false,
                                    methods = methods,
                                    error = null,
                                ),
                            )
                            refreshPaymentMethods(scope, session, openCodeClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                paymentMethods = latest.paymentMethods.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val removePayment: (OpenCodePaymentMethod) -> Unit = { method ->
        val session = selectedOpen
        if (session != null) {
            val required = method.displayName.ifBlank { "确认" }
            confirmRequest = TypedConfirmRequest(
                title = "移除支付方式",
                message = "移除「${method.displayName}」后，该支付方式将无法继续用于自动充值或续费；如果它是默认方式，需要先设置另一个默认方式。此操作可能无法恢复。",
                requiredText = required,
                confirmLabel = "移除支付方式",
                danger = true,
                onConfirm = {
                    scope.launch {
                        stateHolder.value = stateHolder.value.copy(
                            paymentMethods = stateHolder.value.paymentMethods.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { openCodeClient.removePaymentMethod(session, method.id) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                paymentMethods = latest.paymentMethods.copy(
                                    busy = false,
                                    methods = outcome.getOrDefault(emptyList()),
                                    error = null,
                                ),
                            )
                            refreshPaymentMethods(scope, session, openCodeClient, stateHolder)
                            refreshAutoRecharge(scope, session, openCodeClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                paymentMethods = latest.paymentMethods.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val requestCreditRefund: () -> Unit = {
        val session = selectedOpen
        val preview = stateHolder.value.openCodeRefund.preview
        if (session == null || preview == null || !preview.directRefundEligible) {
            stateHolder.value = stateHolder.value.copy(
                openCodeRefund = stateHolder.value.openCodeRefund.copy(
                    error = "当前没有可直接退款的充值额度",
                ),
            )
        } else {
            val amountText = preview.refundableAmount?.let { formatMoney(it, preview.currency) } ?: "当前可退金额"
            val warning = if (preview.autoRecharge) "\n\n提交退款后会自动关闭自动充值。" else ""
            confirmRequest = TypedConfirmRequest(
                title = "确认申请额度退款",
                message = "将申请退款 $amountText，退款会按原支付方式退回。\n\n请确认金额无误；退款处理期间可能暂时无法继续充值或开票。$warning",
                requiredText = "确认",
                confirmLabel = "申请退款",
                danger = true,
                onConfirm = {
                    scope.launch {
                        stateHolder.value = stateHolder.value.copy(
                            openCodeRefund = stateHolder.value.openCodeRefund.copy(
                                busy = true,
                                notice = null,
                                error = null,
                            ),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { openCodeClient.requestCreditRefund(session) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            val result = outcome.getOrThrow()
                            stateHolder.value = latest.copy(
                                openCodeRefund = latest.openCodeRefund.copy(
                                    busy = false,
                                    notice = openCodeRefundResultMessage(result),
                                    error = null,
                                ),
                            )
                            refreshOpenCodeRefund(scope, session, openCodeClient, stateHolder)
                            refreshAutoRecharge(scope, session, openCodeClient, stateHolder)
                            refreshPaymentMethods(scope, session, openCodeClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                openCodeRefund = latest.openCodeRefund.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val openBillingWeb: () -> Unit = {
        selectedOpen?.let { session ->
            val cookie = sessionCookie(session)
            openWeb(openCodeClient.billingPageUrl(session), cookie, "", "OpenCode 账单", "opencode")
        }
    }

    val openApiKeysWeb: () -> Unit = {
        selectedOpen?.let { session ->
            val cookie = sessionCookie(session)
            openWeb(openCodeClient.apiKeysPageUrl(session), cookie, "", "OpenCode API Key", "opencode")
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
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekKeys = before.deepSeekKeys.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.create(session, rawName) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            val created = outcome.getOrThrow()
                            secretRequest = SecretRequest(created.key.name, created.secret)
                            stateHolder.value = latest.copy(
                                deepSeekKeys = latest.deepSeekKeys.copy(busy = false, error = null),
                            )
                            refreshDeepSeekKeys(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekKeys = latest.deepSeekKeys.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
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
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekKeys = before.deepSeekKeys.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.rename(session, key, rawName) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekKeys = latest.deepSeekKeys.copy(busy = false, error = null),
                            )
                            refreshDeepSeekKeys(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekKeys = latest.deepSeekKeys.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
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
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekKeys = before.deepSeekKeys.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.delete(session, key) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekKeys = latest.deepSeekKeys.copy(busy = false, error = null),
                            )
                            refreshDeepSeekKeys(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekKeys = latest.deepSeekKeys.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val saveBalanceAlerts: (DeepSeekBalanceAlerts) -> Unit = { alerts ->
        val session = selectedDeep
        if (session != null) {
            fun ruleText(label: String, rule: DeepSeekBalanceAlertRule): String =
                if (rule.enabled) "$label：低于 ${rule.bound}" else "$label：关闭"
            confirmRequest = TypedConfirmRequest(
                title = "保存余额提醒",
                message = "${ruleText("人民币", alerts.cny)}\n${ruleText("美元", alerts.usd)}\n\n保存后会同步到 DeepSeek 平台余额提醒设置。",
                requiredText = "确认",
                confirmLabel = "保存提醒",
                danger = false,
                onConfirm = {
                    scope.launch {
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekAlerts = before.deepSeekAlerts.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.updateBalanceAlerts(session, alerts) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekAlerts = latest.deepSeekAlerts.copy(busy = false, error = null),
                            )
                            refreshDeepSeekAlerts(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekAlerts = latest.deepSeekAlerts.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val createProject: () -> Unit = {
        val session = selectedDeep
        if (session != null) {
            dossierRequest = DossierRequest(
                title = "新建项目",
                nameLabel = "项目名称",
                descriptionLabel = "项目描述（可选）",
                initialName = "",
                initialDescription = "",
                helper = "名称最多 64 个字符，描述最多 256 个字符",
                confirmLabel = "创建项目",
                onConfirm = { name, description ->
                    scope.launch {
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekProjects = before.deepSeekProjects.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.createProject(session, name, description) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(busy = false, error = null),
                            )
                            refreshDeepSeekProjects(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val renameProject: (DeepSeekProject) -> Unit = { project ->
        val session = selectedDeep
        if (session != null && project.editableName) {
            promptRequest = PromptRequest(
                title = "重命名项目",
                label = "项目名称",
                initial = project.name,
                helper = "最多 64 个字符",
                confirmLabel = "保存",
                maxLength = 64,
                onConfirm = { name ->
                    scope.launch {
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekProjects = before.deepSeekProjects.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) {
                                deepSeekClient.updateProject(session, project.id, name, project.description)
                            }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(busy = false, error = null),
                            )
                            refreshDeepSeekProjects(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val editProjectDescription: (DeepSeekProject) -> Unit = { project ->
        val session = selectedDeep
        if (session != null && project.editableName) {
            promptRequest = PromptRequest(
                title = "修改项目描述",
                label = "项目描述",
                initial = project.description,
                helper = "最多 256 个字符，可留空",
                confirmLabel = "保存",
                allowEmpty = true,
                maxLength = 256,
                onConfirm = { description ->
                    scope.launch {
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekProjects = before.deepSeekProjects.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) {
                                deepSeekClient.updateProject(session, project.id, project.name, description)
                            }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(busy = false, error = null),
                            )
                            refreshDeepSeekProjects(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val archiveProject: (DeepSeekProject) -> Unit = { project ->
        val session = selectedDeep
        if (session != null && project.editableName) {
            confirmRequest = TypedConfirmRequest(
                title = "归档项目",
                message = "归档「${project.name}」后，该项目将不能再用于新建 API Key；已有密钥的使用情况请以平台为准。",
                requiredText = project.name,
                confirmLabel = "归档项目",
                danger = true,
                onConfirm = {
                    scope.launch {
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekProjects = before.deepSeekProjects.copy(busy = true, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.archiveProject(session, project.id) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(busy = false, error = null),
                            )
                            refreshDeepSeekProjects(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekProjects = latest.deepSeekProjects.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val applyFapiao: (DeepSeekFapiaoApplyRequest) -> Unit = { request ->
        val session = selectedDeep
        if (session != null) {
            val validation = fapiaoRequestError(request)
            if (validation != null) {
                stateHolder.value = stateHolder.value.copy(
                    deepSeekFapiao = stateHolder.value.deepSeekFapiao.copy(error = validation),
                )
            } else {
                val kind = if (request.incomeType.equals("CONSUME", true)) "消费开票" else "充值开票"
                val titleText = if (request.titleType.equals("BUSSINESS", true)) {
                    "企业 · ${request.fapiaoType.let { if (it == "SPECIAL") "专用发票" else "普通发票" }}"
                } else {
                    "个人 · 普通发票"
                }
                confirmRequest = TypedConfirmRequest(
                    title = "确认申请发票",
                    message = "$kind ${request.amount.trim()} 元\n$titleText\n接收邮箱：${request.email.trim()}\n\n提交后发票信息将发送至该邮箱，请确认抬头、税号和邮箱无误。",
                    requiredText = "确认",
                    confirmLabel = "申请发票",
                    danger = false,
                    onConfirm = {
                        scope.launch {
                            val before = stateHolder.value
                            stateHolder.value = before.copy(
                                deepSeekFapiao = before.deepSeekFapiao.copy(busy = true, notice = null, error = null),
                            )
                            val outcome = runCatching {
                                withContext(Dispatchers.IO) { deepSeekClient.applyFapiao(session, request) }
                            }
                            val latest = stateHolder.value
                            if (outcome.isSuccess) {
                                stateHolder.value = latest.copy(
                                    deepSeekFapiao = latest.deepSeekFapiao.copy(
                                        busy = false,
                                        notice = "发票申请已提交，可稍后在开票记录中查看状态。",
                                        error = null,
                                    ),
                                )
                                refreshDeepSeekFapiao(scope, session, deepSeekClient, stateHolder)
                            } else {
                                stateHolder.value = latest.copy(
                                    deepSeekFapiao = latest.deepSeekFapiao.copy(
                                        busy = false,
                                        error = consoleErrorText(outcome.exceptionOrNull()),
                                    ),
                                )
                            }
                        }
                    },
                )
            }
        }
    }

    val voidFapiao: (DeepSeekFapiaoRecord) -> Unit = { record ->
        val session = selectedDeep
        val serialNo = record.serialNo?.trim().orEmpty()
        if (session != null && serialNo.isNotBlank() && (record.status.equals("ISSUED", true) || record.status.equals("CREATED", true))) {
            confirmRequest = TypedConfirmRequest(
                title = "作废发票",
                message = "将作废发票 ${record.serialNo}（${formatMoney(record.amount, record.currency)}）。作废后无法恢复，可能需要重新申请。",
                requiredText = "确认",
                confirmLabel = "作废发票",
                danger = true,
                onConfirm = {
                    scope.launch {
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekFapiao = before.deepSeekFapiao.copy(busy = true, notice = null, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) { deepSeekClient.voidFapiao(session, serialNo) }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekFapiao = latest.deepSeekFapiao.copy(
                                    busy = false,
                                    notice = "发票作废申请已提交。",
                                    error = null,
                                ),
                            )
                            refreshDeepSeekFapiao(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekFapiao = latest.deepSeekFapiao.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val openFapiaoUrl: (String) -> Unit = { url ->
        selectedDeep?.let { session ->
            val resolved = when {
                url.startsWith("https://", ignoreCase = true) -> url
                url.startsWith("/") -> "https://platform.deepseek.com$url"
                else -> url
            }
            openWeb(resolved, sessionCookie(session), sessionToken(session), "发票文件", "deepseek-fapiao")
        }
    }

    val requestRefund: (Currency, String) -> Unit = { currency, description ->
        val session = selectedDeep
        val quota = stateHolder.value.deepSeekRefund.quotas[currency]
        if (session == null || quota == null || !quota.refundable || quota.refundableAmount <= java.math.BigDecimal.ZERO) {
            stateHolder.value = stateHolder.value.copy(
                deepSeekRefund = stateHolder.value.deepSeekRefund.copy(
                    error = "当前币种没有可申请的充值余额退款",
                ),
            )
        } else {
            val currencyLabel = if (currency == Currency.CNY) "人民币" else "美元"
            val amountText = formatMoney(quota.refundableAmount, currency)
            confirmRequest = TypedConfirmRequest(
                title = "确认申请充值余额退款",
                message = "将申请退回 $currencyLabel $amountText。\n\n退款处理周期约 3–5 个工作日；如果存在已开具或开票中的发票，退款可能失败。${if (description.isBlank()) "" else "\n退款说明：$description"}",
                requiredText = "确认",
                confirmLabel = "申请退款",
                danger = true,
                onConfirm = {
                    scope.launch {
                        val before = stateHolder.value
                        stateHolder.value = before.copy(
                            deepSeekRefund = before.deepSeekRefund.copy(busy = true, notice = null, error = null),
                        )
                        val outcome = runCatching {
                            withContext(Dispatchers.IO) {
                                deepSeekClient.applyRefund(session, currency, description)
                            }
                        }
                        val latest = stateHolder.value
                        if (outcome.isSuccess) {
                            stateHolder.value = latest.copy(
                                deepSeekRefund = latest.deepSeekRefund.copy(
                                    busy = false,
                                    notice = "退款申请已提交，请留意平台退款进度。",
                                    error = null,
                                ),
                            )
                            refreshDeepSeekRefund(scope, session, deepSeekClient, stateHolder)
                        } else {
                            stateHolder.value = latest.copy(
                                deepSeekRefund = latest.deepSeekRefund.copy(
                                    busy = false,
                                    error = consoleErrorText(outcome.exceptionOrNull()),
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    val openTopUpWeb: () -> Unit = {
        selectedDeep?.let { session ->
            openWeb(
                deepSeekClient.topUpPageUrl(),
                sessionCookie(session),
                sessionToken(session),
                "DeepSeek 充值",
                "deepseek",
            )
        }
    }

    val openVerificationWeb: () -> Unit = {
        selectedDeep?.let { session ->
            openWeb(
                deepSeekClient.verificationPageUrl(),
                sessionCookie(session),
                sessionToken(session),
                "身份与模型申请",
                "deepseek",
            )
        }
    }

    val callbacks = ConsoleToolsCallbacks(
        onBack = onClose,
        onSectionChange = { section = it },
        onSelectOpenCode = { selectedOpenIndex = it },
        onSelectDeepSeek = { selectedDeepIndex = it },
        onRefresh = refreshCurrent,
        onSaveAutoRecharge = saveAutoRecharge,
        onSetDefaultPayment = setDefaultPayment,
        onRemovePayment = removePayment,
        onRequestCreditRefund = requestCreditRefund,
        onOpenBillingWeb = openBillingWeb,
        onOpenApiKeysWeb = openApiKeysWeb,
        onCreateKey = createKey,
        onRenameKey = requestRename,
        onDeleteKey = requestDelete,
        onSaveBalanceAlerts = saveBalanceAlerts,
        onCreateProject = createProject,
        onRenameProject = renameProject,
        onEditProjectDescription = editProjectDescription,
        onArchiveProject = archiveProject,
        onApplyFapiao = applyFapiao,
        onVoidFapiao = voidFapiao,
        onOpenFapiaoUrl = openFapiaoUrl,
        onRequestRefund = requestRefund,
        onOpenTopUpWeb = openTopUpWeb,
        onOpenVerificationWeb = openVerificationWeb,
    )

    if (themePack == ThemePack.APPLE) {
        AppleConsoleToolsScreen(
            section = section,
            openCodeAccounts = openCodeAccounts,
            deepSeekAccounts = deepSeekAccounts,
            selectedOpenCodeIndex = selectedOpenIndex,
            selectedDeepSeekIndex = selectedDeepIndex,
            state = screenState,
            callbacks = callbacks,
        )
    } else {
        MiuixConsoleToolsScreen(
            section = section,
            openCodeAccounts = openCodeAccounts,
            deepSeekAccounts = deepSeekAccounts,
            selectedOpenCodeIndex = selectedOpenIndex,
            selectedDeepSeekIndex = selectedDeepIndex,
            state = screenState,
            callbacks = callbacks,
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

    dossierRequest?.let { request ->
        ConsoleDossierDialog(
            request = request,
            palette = consoleDialogPalette(themePack),
            onDismiss = { dossierRequest = null },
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

private fun refreshOpenCodeAll(
    scope: CoroutineScope,
    session: StoredSession,
    client: OpenCodeConsoleClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    refreshAutoRecharge(scope, session, client, holder)
    refreshPaymentMethods(scope, session, client, holder)
    refreshOpenCodeRefund(scope, session, client, holder)
}

private fun refreshAutoRecharge(
    scope: CoroutineScope,
    session: StoredSession,
    client: OpenCodeConsoleClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.autoRecharge.config
    holder.value = holder.value.copy(
        autoRecharge = holder.value.autoRecharge.copy(loading = true, error = null),
    )
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.fetchAutoRecharge(session) }
        }
        val current = holder.value.autoRecharge
        val next = outcome.fold(
            onSuccess = { AutoRechargeUiState(config = it) },
            onFailure = {
                AutoRechargeUiState(
                    config = previous ?: current.config,
                    error = consoleErrorText(it),
                )
            },
        )
        holder.value = holder.value.copy(autoRecharge = next)
    }
}

private fun refreshPaymentMethods(
    scope: CoroutineScope,
    session: StoredSession,
    client: OpenCodeConsoleClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.paymentMethods.methods
    holder.value = holder.value.copy(
        paymentMethods = holder.value.paymentMethods.copy(loading = true, error = null),
    )
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.fetchPaymentMethods(session) }
        }
        val current = holder.value.paymentMethods
        val next = outcome.fold(
            onSuccess = { PaymentMethodsUiState(methods = it) },
            onFailure = {
                PaymentMethodsUiState(
                    methods = previous ?: current.methods,
                    error = consoleErrorText(it),
                )
            },
        )
        holder.value = holder.value.copy(paymentMethods = next)
    }
}

private fun refreshOpenCodeRefund(
    scope: CoroutineScope,
    session: StoredSession,
    client: OpenCodeConsoleClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.openCodeRefund.preview
    holder.value = holder.value.copy(
        openCodeRefund = holder.value.openCodeRefund.copy(loading = true, error = null),
    )
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.fetchCreditRefundPreview(session) }
        }
        val current = holder.value.openCodeRefund
        holder.value = holder.value.copy(
            openCodeRefund = outcome.fold(
                onSuccess = { current.copy(loading = false, preview = it, error = null) },
                onFailure = {
                    current.copy(
                        loading = false,
                        preview = previous ?: current.preview,
                        error = consoleErrorText(it),
                    )
                },
            ),
        )
    }
}

private fun refreshDeepSeekAll(
    scope: CoroutineScope,
    session: StoredSession,
    client: DeepSeekApiKeyClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    refreshDeepSeekKeys(scope, session, client, holder)
    refreshDeepSeekAlerts(scope, session, client, holder)
    refreshDeepSeekProjects(scope, session, client, holder)
    refreshDeepSeekFapiao(scope, session, client, holder)
    refreshDeepSeekRefund(scope, session, client, holder)
}

private fun refreshDeepSeekKeys(
    scope: CoroutineScope,
    session: StoredSession,
    client: DeepSeekApiKeyClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.deepSeekKeys.result
    holder.value = holder.value.copy(
        deepSeekKeys = holder.value.deepSeekKeys.copy(loading = true, error = null),
    )
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.list(session) }
        }
        val current = holder.value.deepSeekKeys
        val next = outcome.fold(
            onSuccess = { DeepSeekKeysUiState(result = it) },
            onFailure = {
                DeepSeekKeysUiState(
                    result = previous ?: current.result,
                    error = consoleErrorText(it),
                )
            },
        )
        holder.value = holder.value.copy(deepSeekKeys = next)
    }
}

private fun refreshDeepSeekAlerts(
    scope: CoroutineScope,
    session: StoredSession,
    client: DeepSeekApiKeyClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.deepSeekAlerts.alerts
    holder.value = holder.value.copy(
        deepSeekAlerts = holder.value.deepSeekAlerts.copy(loading = true, error = null),
    )
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.fetchBalanceAlerts(session) }
        }
        val current = holder.value.deepSeekAlerts
        val next = outcome.fold(
            onSuccess = { DeepSeekAlertsUiState(alerts = it) },
            onFailure = {
                DeepSeekAlertsUiState(
                    alerts = previous ?: current.alerts,
                    error = consoleErrorText(it),
                )
            },
        )
        holder.value = holder.value.copy(deepSeekAlerts = next)
    }
}

private fun refreshDeepSeekProjects(
    scope: CoroutineScope,
    session: StoredSession,
    client: DeepSeekApiKeyClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.deepSeekProjects.result
    holder.value = holder.value.copy(
        deepSeekProjects = holder.value.deepSeekProjects.copy(loading = true, error = null),
    )
    scope.launch {
        val outcome = runCatching {
            withContext(Dispatchers.IO) { client.listProjects(session) }
        }
        val current = holder.value.deepSeekProjects
        val next = outcome.fold(
            onSuccess = { DeepSeekProjectsUiState(result = it) },
            onFailure = {
                DeepSeekProjectsUiState(
                    result = previous ?: current.result,
                    error = consoleErrorText(it),
                )
            },
        )
        holder.value = holder.value.copy(deepSeekProjects = next)
    }
}

private fun refreshDeepSeekFapiao(
    scope: CoroutineScope,
    session: StoredSession,
    client: DeepSeekApiKeyClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.deepSeekFapiao
    holder.value = holder.value.copy(
        deepSeekFapiao = previous.copy(loading = true, error = null),
    )
    scope.launch {
        val topup = runCatching {
            withContext(Dispatchers.IO) { client.fetchFapiaoQuota(session, "TOPUP") }
        }
        val consume = runCatching {
            withContext(Dispatchers.IO) { client.fetchFapiaoQuota(session, "CONSUME") }
        }
        val history = runCatching {
            withContext(Dispatchers.IO) { client.listFapiaoHistory(session) }
        }
        val quotas = previous.quotas.toMutableMap()
        topup.getOrNull()?.let { quotas["TOPUP"] = it }
        consume.getOrNull()?.let { quotas["CONSUME"] = it }
        val records = history.getOrNull() ?: previous.records
        val firstError = listOf(topup, consume, history)
            .firstOrNull { it.isFailure }
            ?.exceptionOrNull()
        val latest = holder.value.deepSeekFapiao
        holder.value = holder.value.copy(
            deepSeekFapiao = latest.copy(
                loading = false,
                quotas = quotas,
                records = records,
                error = firstError?.let(::consoleErrorText),
            ),
        )
    }
}

private fun refreshDeepSeekRefund(
    scope: CoroutineScope,
    session: StoredSession,
    client: DeepSeekApiKeyClient,
    holder: androidx.compose.runtime.MutableState<ConsoleToolsScreenState>,
) {
    val previous = holder.value.deepSeekRefund
    holder.value = holder.value.copy(
        deepSeekRefund = previous.copy(loading = true, error = null),
    )
    scope.launch {
        val cny = runCatching {
            withContext(Dispatchers.IO) { client.fetchRefundQuota(session, Currency.CNY) }
        }
        val usd = runCatching {
            withContext(Dispatchers.IO) { client.fetchRefundQuota(session, Currency.USD) }
        }
        val history = runCatching {
            withContext(Dispatchers.IO) { client.listRefundHistory(session) }
        }
        val quotas = previous.quotas.toMutableMap()
        cny.getOrNull()?.let { quotas[Currency.CNY] = it }
        usd.getOrNull()?.let { quotas[Currency.USD] = it }
        val records = history.getOrNull() ?: previous.records
        val firstError = listOf(cny, usd, history)
            .firstOrNull { it.isFailure }
            ?.exceptionOrNull()
        val latest = holder.value.deepSeekRefund
        holder.value = holder.value.copy(
            deepSeekRefund = latest.copy(
                loading = false,
                quotas = quotas,
                records = records,
                error = firstError?.let(::consoleErrorText),
            ),
        )
    }
}

private fun openCodeRefundResultMessage(result: OpenCodeCreditRefundResult): String {
    val amount = result.refundedAmount?.let { formatMoney(it, result.currency) }
    val head = when (result.outcome.lowercase()) {
        "refunded" -> "退款已提交${amount?.let { "：$it" }.orEmpty()}"
        "requested" -> "退款申请已提交${amount?.let { "：$it" }.orEmpty()}"
        "unconfirmed" -> "退款结果待确认，请稍后刷新账单"
        else -> "退款请求已受理（${result.outcome}）"
    }
    val tail = buildList {
        if (result.pending) add("平台仍在处理中")
        if (result.autoRechargeDisabled) add("自动充值已关闭")
        if (!result.email.isNullOrBlank()) add("结果将发送至 ${result.email}")
    }.joinToString("；")
    return if (tail.isBlank()) head else "$head；$tail"
}

private fun fapiaoRequestError(request: DeepSeekFapiaoApplyRequest): String? {
    val amount = request.amount.trim().toBigDecimalOrNull()
        ?: return "请输入正确的开票金额"
    if (amount <= java.math.BigDecimal.ZERO) return "开票金额必须大于 0"
    val email = request.email.trim()
    if (email.length > 254 || !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email) || '+' in email) {
        return "请输入不含 + 号的有效邮箱地址"
    }
    if (request.titleType == "BUSSINESS" && (request.title.isNullOrBlank() || request.creditNo.isNullOrBlank())) {
        return "请填写企业抬头和纳税人识别号"
    }
    if (request.remarks.length > 500) return "发票备注不能超过 500 个字符"
    return null
}

private fun sessionCookie(session: StoredSession): String =
    runCatching { org.json.JSONObject(session.payloadJson).optString("cookie").trim() }.getOrDefault("")

private fun sessionToken(session: StoredSession): String =
    runCatching { org.json.JSONObject(session.payloadJson).optString("token").trim() }.getOrDefault("")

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
    val unchanged = trimmed == request.initial.trim()
    val canSubmit = (request.allowEmpty || trimmed.isNotBlank()) && !unchanged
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
                onValueChange = { next -> value = next.take(request.maxLength) },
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
private fun ConsoleDossierDialog(
    request: DossierRequest,
    palette: ConsoleDialogPalette,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember(request) { mutableStateOf(request.initialName) }
    var description by remember(request) { mutableStateOf(request.initialDescription) }
    val cleanName = name.trim()
    val cleanDescription = description.trim()
    val unchanged = cleanName == request.initialName.trim() && cleanDescription == request.initialDescription.trim()
    val validation = when {
        cleanName.isBlank() -> "项目名称不能为空"
        cleanName.length > 64 -> "项目名称不能超过 64 个字符"
        cleanDescription.length > 256 -> "项目描述不能超过 256 个字符"
        else -> null
    }
    val canSubmit = validation == null && !unchanged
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
                text = request.nameLabel,
                style = TextStyle(color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                singleLine = true,
                textStyle = TextStyle(color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.field)
                    .border(0.7.dp, palette.border, RoundedCornerShape(14.dp)),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) { inner() }
                },
            )
            Spacer(Modifier.height(12.dp))
            BasicText(
                text = request.descriptionLabel,
                style = TextStyle(color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = description,
                onValueChange = { description = it.take(300) },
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
            if (validation != null && name.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                BasicText(text = validation, style = TextStyle(color = palette.danger, fontSize = 12.sp))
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
                            onConfirm(cleanName, cleanDescription)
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
