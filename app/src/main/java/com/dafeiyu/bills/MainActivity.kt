package com.dafeiyu.bills

import android.app.KeyguardManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.dafeiyu.bills.data.AppPreferences
import com.dafeiyu.bills.ui.AppIconSelection
import com.dafeiyu.bills.ui.DaFeiYuApp
import com.dafeiyu.bills.ui.LauncherIconAlias

class MainActivity : FragmentActivity() {
    private val appPreferences by lazy { AppPreferences(applicationContext) }
    private var appLockEnabled by mutableStateOf(false)
    private var appUnlocked by mutableStateOf(true)
    private var promptInFlight = false
    private var foregroundTick by mutableIntStateOf(0)

    private val allowedAuthenticators =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appLockEnabled = appPreferences.loadAppLockEnabled()
        appUnlocked = if (appLockEnabled) {
            savedInstanceState?.getBoolean(KEY_APP_UNLOCKED, false) ?: false
        } else {
            true
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            DaFeiYuApp(
                preferences = appPreferences,
                appLockEnabled = appLockEnabled,
                appLockUnlocked = appUnlocked,
                foregroundTick = foregroundTick,
                onUnlockRequest = ::requestUnlock,
                onToggleAppLock = ::requestToggleAppLock,
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_APP_UNLOCKED, appUnlocked)
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        foregroundTick++
    }

    override fun onResume() {
        super.onResume()
        if (appLockEnabled && !appUnlocked) {
            window.decorView.post {
                if (appLockEnabled && !appUnlocked && !promptInFlight && !isFinishing) {
                    requestUnlock()
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // 真正离开 App 后重新上锁；系统配置变化不重复上锁。
        if (!isChangingConfigurations) {
            // ColorOS 在切换 launcher alias 时可能结束当前任务，因此只在应用进入后台后落盘桌面图标。
            val pending = appPreferences.loadPendingLauncherIconPack()
            if (pending != null) {
                LauncherIconAlias.apply(applicationContext, AppIconSelection(pack = pending, useCustom = false))
                appPreferences.savePendingLauncherIconPack(null)
            }
            if (appLockEnabled) appUnlocked = false
        }
    }

    private fun requestUnlock() {
        // 系统安全锁屏被完全移除时，旧应用锁已无法提供保护，自动解除避免永久锁死。
        if (!getSystemService(KeyguardManager::class.java).isDeviceSecure) {
            appLockEnabled = false
            appUnlocked = true
            appPreferences.saveAppLockEnabled(false)
            Toast.makeText(
                this,
                "系统未设置安全锁屏，已自动解除失效的应用锁",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        showSystemPrompt(
            title = "解锁大肥鱼账单",
            subtitle = "使用系统指纹、面容或锁屏密码继续",
        ) {
            appUnlocked = true
        }
    }

    private fun requestToggleAppLock() {
        val enable = !appLockEnabled
        showSystemPrompt(
            title = if (enable) "开启应用锁" else "关闭应用锁",
            subtitle = if (enable) {
                "验证系统身份，之后每次离开 App 再回来都需要解锁"
            } else {
                "验证系统身份后关闭应用锁"
            },
        ) {
            appLockEnabled = enable
            appUnlocked = true
            appPreferences.saveAppLockEnabled(enable)
            Toast.makeText(
                this,
                if (enable) "应用锁已开启" else "应用锁已关闭",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun showSystemPrompt(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
    ) {
        if (promptInFlight) return
        val status = BiometricManager.from(this).canAuthenticate(allowedAuthenticators)
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, unavailableMessage(status), Toast.LENGTH_LONG).show()
            return
        }
        promptInFlight = true
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    promptInFlight = false
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    promptInFlight = false
                }

                override fun onAuthenticationFailed() {
                    // 系统弹窗会留在前台，允许用户再次尝试。
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(allowedAuthenticators)
            .setConfirmationRequired(false)
            .build()
        try {
            prompt.authenticate(promptInfo)
        } catch (_: Throwable) {
            promptInFlight = false
            Toast.makeText(this, "暂时无法调起系统身份验证，请稍后重试", Toast.LENGTH_LONG).show()
        }
    }

    private fun unavailableMessage(status: Int): String = when (status) {
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
            "请先在系统设置中录入指纹或面容，或设置锁屏密码"
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
            "此设备不支持指纹或面容，请先设置锁屏密码"
        else ->
            "请先在系统设置中设置锁屏密码、指纹或面容"
    }

    private companion object {
        const val KEY_APP_UNLOCKED = "app_lock_unlocked"
    }
}
