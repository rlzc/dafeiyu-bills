package com.dafeiyu.bills.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.dafeiyu.bills.model.Platform
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredSession(
    val id: String,
    val platform: Platform,
    val accountName: String,
    val detail: String,
    val payloadJson: String,
)

class SessionStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun loadSessions(): List<StoredSession> {
        val encrypted = preferences.getString(KEY_SESSIONS, null) ?: return emptyList()
        return runCatching {
            val plain = decrypt(encrypted)
            val array = JSONArray(plain)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val platform = runCatching { Platform.valueOf(item.getString("platform")) }.getOrNull() ?: continue
                    add(
                        StoredSession(
                            id = item.getString("id"),
                            platform = platform,
                            accountName = item.getString("accountName"),
                            detail = item.optString("detail"),
                            payloadJson = item.getString("payloadJson"),
                        ),
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    @Synchronized
    fun upsert(session: StoredSession) {
        val sessions = loadSessions().toMutableList()
        val existingIndex = sessions.indexOfFirst { it.id == session.id }
        if (existingIndex >= 0) {
            // 重命名 / 重新登录只替换原条目，保持账号列表顺序稳定。
            sessions[existingIndex] = session
        } else {
            sessions.add(session)
        }
        persist(sessions)
    }

    @Synchronized
    fun remove(id: String) {
        persist(loadSessions().filterNot { it.id == id })
    }

    @Synchronized
    fun replaceAll(sessions: List<StoredSession>) {
        persist(sessions.distinctBy { it.id })
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(KEY_SESSIONS).apply()
    }

    private fun persist(sessions: List<StoredSession>) {
        val array = JSONArray()
        sessions.forEach { session ->
            array.put(
                JSONObject()
                    .put("id", session.id)
                    .put("platform", session.platform.name)
                    .put("accountName", session.accountName)
                    .put("detail", session.detail)
                    .put("payloadJson", session.payloadJson),
            )
        }
        preferences.edit().putString(KEY_SESSIONS, encrypt(array.toString())).apply()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val body = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$iv.$body"
    }

    private fun decrypt(value: String): String {
        val parts = value.split('.', limit = 2)
        require(parts.size == 2) { "Invalid encrypted session payload" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "dafeiyu_secure_sessions"
        const val KEY_SESSIONS = "sessions_v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "dafeiyu_session_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
