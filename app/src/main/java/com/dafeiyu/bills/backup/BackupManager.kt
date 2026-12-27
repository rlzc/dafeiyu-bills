package com.dafeiyu.bills.backup

import android.content.Context
import android.util.Base64
import com.dafeiyu.bills.BuildConfig
import com.dafeiyu.bills.background.BackgroundRefreshScheduler
import com.dafeiyu.bills.background.NotificationSettingsStore
import com.dafeiyu.bills.data.AppPreferences
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.AppearanceSettings
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.session.SessionStore
import com.dafeiyu.bills.session.StoredSession
import com.dafeiyu.bills.ui.AppIconPack
import com.dafeiyu.bills.ui.AppIconSelection
import com.dafeiyu.bills.ui.CustomIconStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class BackupCategory(
    val key: String,
    val title: String,
    val description: String,
) {
    APPEARANCE(
        key = "appearance",
        title = "外观与显示",
        description = "iOS / Miuix 风格、浅色 / 深色，以及额度进度条显示方式",
    ),
    SESSIONS(
        key = "sessions",
        title = "登录账号与会话",
        description = "OpenCode 与 DeepSeek 的本机登录会话，属于敏感凭证",
    ),
    ANNOUNCEMENTS(
        key = "announcements",
        title = "公告与翻译缓存",
        description = "已缓存的官方公告和中文翻译结果，可减少下次重复请求",
    ),
    NOTIFICATIONS(
        key = "notifications",
        title = "通知与后台设置",
        description = "后台检查开关与间隔、各提醒开关和低余额 / 低额度 / 突增阈值",
    ),
}

data class LocalBackupStats(
    val sessionCount: Int,
    val announcementCount: Int,
    val translationCount: Int,
)

data class BackupSummary(
    val exportedAt: Long,
    val appVersion: String,
    val available: Set<BackupCategory>,
    val sessionCount: Int,
    val announcementCount: Int,
    val translationCount: Int,
)

class DecryptedBackup internal constructor(
    val summary: BackupSummary,
    internal val payload: JSONObject,
)

data class RestoreOutcome(
    val appearanceApplied: Boolean,
    val restoredSessionCount: Int,
    val restoredAnnouncementCache: Boolean,
    val restoredTranslations: Boolean,
    val notificationSettingsApplied: Boolean = false,
) {
    val appliedCount: Int
        get() = (if (appearanceApplied) 1 else 0) +
            (if (restoredSessionCount > 0) 1 else 0) +
            (if (restoredAnnouncementCache || restoredTranslations) 1 else 0) +
            (if (notificationSettingsApplied) 1 else 0)
}

class BackupFormatException(message: String) : IllegalArgumentException(message)
class BackupPasswordException(message: String) : IllegalArgumentException(message)

object BackupManager {
    private const val ENVELOPE_FORMAT = "dafeiyu-bills-backup"
    private const val PAYLOAD_FORMAT = "dafeiyu-backup-payload"
    private const val ENVELOPE_VERSION = 1
    private const val PAYLOAD_SCHEMA = 1
    private const val KDF_NAME = "PBKDF2WithHmacSHA256"
    private const val CIPHER_NAME = "AES-256-GCM"
    private const val DEFAULT_ITERATIONS = 310_000
    private const val MIN_ITERATIONS = 100_000
    private const val MAX_ITERATIONS = 2_000_000
    private const val MAX_CACHE_BYTES = 2 * 1024 * 1024

    fun createBackup(
        context: Context,
        selected: Set<BackupCategory>,
        password: CharArray,
    ): String {
        if (selected.isEmpty()) throw IllegalArgumentException("请至少选择一项要备份的内容")
        if (password.size < 8) throw IllegalArgumentException("备份密码至少需要 8 个字符")

        val appContext = context.applicationContext
        val data = JSONObject()
        if (BackupCategory.APPEARANCE in selected) {
            data.put(BackupCategory.APPEARANCE.key, exportAppearance(appContext))
        }
        if (BackupCategory.SESSIONS in selected) {
            data.put(BackupCategory.SESSIONS.key, exportSessions(appContext))
        }
        if (BackupCategory.ANNOUNCEMENTS in selected) {
            data.put(BackupCategory.ANNOUNCEMENTS.key, exportAnnouncementCaches(appContext))
        }
        if (BackupCategory.NOTIFICATIONS in selected) {
            data.put(BackupCategory.NOTIFICATIONS.key, NotificationSettingsStore(appContext).toJson())
        }
        val categoryArray = JSONArray()
        BackupCategory.entries.filter { it in selected }.forEach { categoryArray.put(it.key) }
        val payload = JSONObject()
            .put("format", PAYLOAD_FORMAT)
            .put("schema", PAYLOAD_SCHEMA)
            .put("exportedAt", System.currentTimeMillis())
            .put("appVersion", BuildConfig.VERSION_NAME)
            .put("categories", categoryArray)
            .put("data", data)

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt, DEFAULT_ITERATIONS)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(aad(DEFAULT_ITERATIONS))
            val ciphertext = cipher.doFinal(payload.toString().toByteArray(StandardCharsets.UTF_8))
            return JSONObject()
                .put("format", ENVELOPE_FORMAT)
                .put("version", ENVELOPE_VERSION)
                .put("kdf", KDF_NAME)
                .put("iterations", DEFAULT_ITERATIONS)
                .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .put("cipher", CIPHER_NAME)
                .put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                .put("ciphertext", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .toString(2)
        } finally {
            key.fill(0)
        }
    }

    fun decryptBackup(
        raw: String,
        password: CharArray,
    ): DecryptedBackup {
        if (raw.length > 5 * 1024 * 1024) {
            throw BackupFormatException("备份文件内容过大，无法读取")
        }
        val envelope = runCatching { JSONObject(raw) }.getOrElse {
            throw BackupFormatException("这不是有效的加密备份文件")
        }
        if (envelope.optString("format") != ENVELOPE_FORMAT) {
            throw BackupFormatException("这不是大肥鱼账单的加密备份文件")
        }
        if (envelope.optInt("version", 0) != ENVELOPE_VERSION) {
            throw BackupFormatException("备份文件版本不受支持，请升级 App 后再试")
        }
        if (envelope.optString("kdf") != KDF_NAME || envelope.optString("cipher") != CIPHER_NAME) {
            throw BackupFormatException("备份文件使用了不受支持的加密参数")
        }
        val iterations = envelope.optInt("iterations", 0)
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) {
            throw BackupFormatException("备份文件的密钥参数无效")
        }
        val salt = decodeBase64(envelope.optString("salt"), "盐值")
        val iv = decodeBase64(envelope.optString("iv"), "初始化向量")
        val ciphertext = decodeBase64(envelope.optString("ciphertext"), "密文")
        if (salt.size < 16 || iv.size != 12 || ciphertext.size < 16) {
            throw BackupFormatException("备份文件内容不完整")
        }
        val key = deriveKey(password, salt, iterations)
        val plainBytes = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(aad(iterations))
            cipher.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            throw BackupPasswordException("备份密码不正确，或文件已损坏")
        } catch (_: Exception) {
            throw BackupPasswordException("备份密码不正确，或文件已损坏")
        } finally {
            key.fill(0)
        }
        val payload = runCatching { JSONObject(String(plainBytes, StandardCharsets.UTF_8)) }.getOrElse {
            throw BackupFormatException("解密后的备份内容格式无效")
        }
        if (payload.optString("format") != PAYLOAD_FORMAT || payload.optInt("schema", 0) != PAYLOAD_SCHEMA) {
            throw BackupFormatException("备份内容版本不受支持")
        }
        val data = payload.optJSONObject("data") ?: throw BackupFormatException("备份中没有可恢复的数据")
        val available = parseAvailableCategories(payload.optJSONArray("categories"), data)
        if (available.isEmpty()) throw BackupFormatException("备份中没有可识别的数据项目")
        return DecryptedBackup(
            summary = BackupSummary(
                exportedAt = payload.optLong("exportedAt", 0L),
                appVersion = payload.optString("appVersion").ifBlank { "未知版本" },
                available = available,
                sessionCount = if (BackupCategory.SESSIONS in available) {
                    data.optJSONArray(BackupCategory.SESSIONS.key)?.length() ?: 0
                } else {
                    0
                },
                announcementCount = if (BackupCategory.ANNOUNCEMENTS in available) {
                    data.optJSONObject(BackupCategory.ANNOUNCEMENTS.key)
                        ?.optJSONObject("announcementsCache")
                        ?.optJSONArray("items")
                        ?.length() ?: 0
                } else {
                    0
                },
                translationCount = if (BackupCategory.ANNOUNCEMENTS in available) {
                    data.optJSONObject(BackupCategory.ANNOUNCEMENTS.key)
                        ?.optJSONObject("translations")
                        ?.length() ?: 0
                } else {
                    0
                },
            ),
            payload = payload,
        )
    }

    fun applyBackup(
        context: Context,
        backup: DecryptedBackup,
        selected: Set<BackupCategory>,
    ): RestoreOutcome {
        val appContext = context.applicationContext
        val data = backup.payload.optJSONObject("data") ?: JSONObject()
        var appearanceApplied = false
        var restoredSessions = 0
        var restoredAnnouncements = false
        var restoredTranslations = false
        var notificationSettingsApplied = false

        if (BackupCategory.APPEARANCE in selected && BackupCategory.APPEARANCE in backup.summary.available) {
            val appearanceJson = data.optJSONObject(BackupCategory.APPEARANCE.key)
            if (appearanceJson != null) {
                val preferences = AppPreferences(appContext)
                val pack = ThemePack.fromKey(appearanceJson.optString("themePack"))
                if (pack != null) {
                    val mode = AppearanceMode.fromKey(appearanceJson.optString("appearanceMode"))
                    preferences.saveAppearance(AppearanceSettings(themePack = pack, mode = mode))
                    appearanceApplied = true
                }
                if (appearanceJson.has("quotaShowsRemaining")) {
                    preferences.saveQuotaProgressShowsRemaining(
                        appearanceJson.optBoolean("quotaShowsRemaining", true),
                    )
                    appearanceApplied = true
                }
                val customIconEncoded = appearanceJson.optString("customIconPngBase64")
                if (customIconEncoded.isNotBlank()) {
                    CustomIconStore.restoreFromBackup(appContext, customIconEncoded)
                }
                if (appearanceJson.has("appIconPack") || appearanceJson.has("useCustomIcon")) {
                    val previousIcon = preferences.loadAppIconSelection()
                    val pack = AppIconPack.fromKey(appearanceJson.optString("appIconPack")) ?: previousIcon.pack
                    val wantsCustom = appearanceJson.optBoolean("useCustomIcon", false)
                    preferences.saveAppIconSelection(
                        AppIconSelection(
                            pack = pack,
                            useCustom = wantsCustom && CustomIconStore.file(appContext).isFile,
                        ),
                    )
                    appearanceApplied = true
                }
            }
        }

        if (BackupCategory.SESSIONS in selected && BackupCategory.SESSIONS in backup.summary.available) {
            val sessions = parseSessions(data.optJSONArray(BackupCategory.SESSIONS.key))
            SessionStore(appContext).replaceAll(sessions)
            restoredSessions = sessions.size
        }

        if (BackupCategory.ANNOUNCEMENTS in selected && BackupCategory.ANNOUNCEMENTS in backup.summary.available) {
            val cacheJson = data.optJSONObject(BackupCategory.ANNOUNCEMENTS.key)
            if (cacheJson != null) {
                restoredAnnouncements = writeCache(
                    File(appContext.filesDir, "announcements_cache.json"),
                    cacheJson.opt("announcementsCache"),
                    requireAnnouncementsShape = true,
                )
                restoredTranslations = writeCache(
                    File(appContext.filesDir, "announcement_translations.json"),
                    cacheJson.opt("translations"),
                    requireAnnouncementsShape = false,
                )
            }
        }

        if (BackupCategory.NOTIFICATIONS in selected && BackupCategory.NOTIFICATIONS in backup.summary.available) {
            val notificationJson = data.optJSONObject(BackupCategory.NOTIFICATIONS.key)
            if (notificationJson != null) {
                val settings = NotificationSettingsStore(appContext).importJson(notificationJson)
                BackgroundRefreshScheduler.sync(appContext, settings)
                notificationSettingsApplied = true
            }
        }

        return RestoreOutcome(
            appearanceApplied = appearanceApplied,
            restoredSessionCount = restoredSessions,
            restoredAnnouncementCache = restoredAnnouncements,
            restoredTranslations = restoredTranslations,
            notificationSettingsApplied = notificationSettingsApplied,
        )
    }

    fun localStats(context: Context): LocalBackupStats {
        val appContext = context.applicationContext
        val announcement = readCacheFile(File(appContext.filesDir, "announcements_cache.json"))
        val translations = readCacheFile(File(appContext.filesDir, "announcement_translations.json"))
        return LocalBackupStats(
            sessionCount = SessionStore(appContext).loadSessions().size,
            announcementCount = announcement?.optJSONArray("items")?.length() ?: 0,
            translationCount = translations?.length() ?: 0,
        )
    }

    fun suggestFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        return "dafeiyu-backup-$stamp.json"
    }

    private fun exportAppearance(context: Context): JSONObject {
        val preferences = AppPreferences(context)
        val appearance = preferences.loadAppearance()
        return JSONObject().apply {
            if (appearance != null) {
                put("themePack", appearance.themePack.storageKey)
                put("appearanceMode", appearance.mode.storageKey)
            }
            put("quotaShowsRemaining", preferences.loadQuotaProgressShowsRemaining())
            val icon = preferences.loadAppIconSelection()
            put("appIconPack", icon.pack.storageKey)
            put("useCustomIcon", icon.useCustom)
            CustomIconStore.encodeForBackup(context)?.let { put("customIconPngBase64", it) }
        }
    }

    private fun exportSessions(context: Context): JSONArray {
        val array = JSONArray()
        SessionStore(context).loadSessions().forEach { session ->
            array.put(
                JSONObject()
                    .put("id", session.id)
                    .put("platform", session.platform.name)
                    .put("accountName", session.accountName)
                    .put("detail", session.detail)
                    .put("payloadJson", session.payloadJson),
            )
        }
        return array
    }

    private fun exportAnnouncementCaches(context: Context): JSONObject {
        val result = JSONObject()
        readCacheFile(File(context.filesDir, "announcements_cache.json"))?.let {
            result.put("announcementsCache", it)
        }
        readCacheFile(File(context.filesDir, "announcement_translations.json"))?.let {
            result.put("translations", it)
        }
        return result
    }

    private fun parseAvailableCategories(array: JSONArray?, data: JSONObject): Set<BackupCategory> {
        val declared = mutableSetOf<String>()
        if (array != null) {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf { it.isNotBlank() }?.let(declared::add)
            }
        }
        return BackupCategory.entries.filterTo(linkedSetOf()) { category ->
            category.key in declared && data.has(category.key)
        }
    }

    private fun parseSessions(array: JSONArray?): List<StoredSession> {
        if (array == null) return emptyList()
        val result = mutableListOf<StoredSession>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id")
            val payload = item.optString("payloadJson")
            val platform = runCatching { Platform.valueOf(item.optString("platform")) }.getOrNull()
            if (id.isBlank() || payload.isBlank() || platform == null) continue
            result += StoredSession(
                id = id,
                platform = platform,
                accountName = item.optString("accountName"),
                detail = item.optString("detail"),
                payloadJson = payload,
            )
        }
        return result.distinctBy { it.id }
    }

    private fun writeCache(
        file: File,
        value: Any?,
        requireAnnouncementsShape: Boolean,
    ): Boolean {
        val json = when (value) {
            is JSONObject -> value
            is JSONArray -> value
            else -> return false
        }
        if (requireAnnouncementsShape && json !is JSONObject) {
            throw BackupFormatException("公告缓存格式无效")
        }
        if (requireAnnouncementsShape && json is JSONObject && !json.has("items")) {
            throw BackupFormatException("公告缓存内容不完整")
        }
        val text = json.toString()
        if (text.toByteArray(StandardCharsets.UTF_8).size > MAX_CACHE_BYTES) {
            throw BackupFormatException("公告缓存内容过大，无法恢复")
        }
        val temp = File(file.parentFile, "${file.name}.restore.tmp")
        temp.writeText(text)
        if (!temp.renameTo(file)) {
            file.writeText(text)
            temp.delete()
        }
        return true
    }

    private fun readCacheFile(file: File): JSONObject? {
        if (!file.exists() || file.length() > MAX_CACHE_BYTES) return null
        return runCatching { JSONObject(file.readText()) }.getOrNull()
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance(KDF_NAME).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            password.fill('\u0000')
        }
    }

    private fun decodeBase64(value: String, label: String): ByteArray {
        if (value.isBlank()) throw BackupFormatException("备份文件的${label}缺失")
        return runCatching { Base64.decode(value, Base64.NO_WRAP) }.getOrElse {
            throw BackupFormatException("备份文件的${label}已损坏")
        }
    }

    private fun aad(iterations: Int): ByteArray =
        "$ENVELOPE_FORMAT:v$ENVELOPE_VERSION:$KDF_NAME:$CIPHER_NAME:$iterations"
            .toByteArray(StandardCharsets.UTF_8)
}
