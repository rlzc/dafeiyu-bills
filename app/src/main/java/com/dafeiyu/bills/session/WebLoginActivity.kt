package com.dafeiyu.bills.session

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import com.dafeiyu.bills.BuildConfig
import com.dafeiyu.bills.model.Platform
import org.json.JSONObject
import java.security.MessageDigest

class WebLoginActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private lateinit var statusView: TextView
    private lateinit var progressBar: ProgressBar
    private val handler = Handler(Looper.getMainLooper())
    private var platform: Platform = Platform.OPENCODE
    private var completed = false
    private var probeScheduled = false
    private var deepSeekSummaryPending = false

    private val probeRunnable = Runnable { probeCurrentPage() }

    private val heartbeatRunnable = object : Runnable {
        override fun run() {
            if (completed || isFinishing || isDestroyed) return
            probeCurrentPage()
            handler.postDelayed(this, 1200)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        platform = when (intent.getStringExtra(EXTRA_PLATFORM)) {
            Platform.DEEPSEEK.name -> Platform.DEEPSEEK
            else -> Platform.OPENCODE
        }
        buildLayout()
        configureWebView()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (this@WebLoginActivity::webView.isInitialized && webView.canGoBack()) {
                    webView.goBack()
                } else {
                    setResult(RESULT_CANCELED)
                    finish()
                }
            }
        })
        webView.loadUrl(
            when (platform) {
                Platform.OPENCODE -> "https://opencode.ai/console/login"
                Platform.DEEPSEEK -> "https://platform.deepseek.com/sign_in"
            },
        )
        handler.postDelayed(heartbeatRunnable, 1400)
    }

    private fun buildLayout() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            fitsSystemWindows = true
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), 0, dp(10), 0)
            setBackgroundColor(Color.rgb(248, 249, 251))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58))
        }
        val title = TextView(this).apply {
            text = if (platform == Platform.OPENCODE) "登录 OpenCode" else "登录 DeepSeek"
            textSize = 18f
            setTextColor(Color.rgb(18, 21, 28))
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }
        val close = TextView(this).apply {
            text = "关闭"
            textSize = 15f
            setTextColor(Color.rgb(52, 130, 255))
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener {
                setResult(RESULT_CANCELED)
                finish()
            }
        }
        header.addView(title)
        header.addView(close)
        root.addView(header)

        statusView = TextView(this).apply {
            text = "请在官方页面完成登录，成功后会自动返回大肥鱼账单"
            textSize = 13f
            setTextColor(Color.rgb(93, 102, 118))
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(Color.rgb(248, 249, 251))
        }
        root.addView(statusView)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            visibility = View.VISIBLE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3))
        }
        root.addView(progressBar)

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(webView)
        setContentView(root)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            userAgentString = userAgentString
        }
        webView.addJavascriptInterface(AuthBridge(), "DafeiYuAuthBridge")
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                return uri.scheme != "http" && uri.scheme != "https"
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                scheduleProbe(delayMs = 1200)
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame == true) {
                    statusView.text = "页面加载失败：${error?.description ?: "网络错误"}，可返回重试"
                }
            }
        }
    }

    private fun scheduleProbe(delayMs: Long = 250) {
        if (completed) return
        handler.removeCallbacks(probeRunnable)
        handler.postDelayed(probeRunnable, delayMs)
    }

    private fun probeCurrentPage() {
        if (completed) return
        val url = webView.url.orEmpty()
        val host = runCatching { android.net.Uri.parse(url).host.orEmpty() }.getOrDefault("")
        when (platform) {
            Platform.OPENCODE -> {
                if (!host.endsWith("opencode.ai")) return
                webView.evaluateJavascript(
                    """
                    (async () => {
                      try {
                        let orgId = '';
                        try {
                          const pathMatch = location.pathname.match(/\/console\/((?:wrk|org)_[^/]+)/);
                          if (pathMatch && pathMatch[1]) orgId = pathMatch[1];
                          if (!orgId) {
                            const stored = localStorage.getItem('opencode-console.org-id');
                            if (stored) {
                              try {
                                const parsed = JSON.parse(stored);
                                orgId = typeof parsed === 'string' ? parsed : (parsed && (parsed.value || parsed.id)) || '';
                              } catch (_) {
                                orgId = stored;
                              }
                            }
                          }
                        } catch (_) {}
                        const response = await fetch('/console/auth/session', { credentials: 'include', headers: { accept: 'application/json' } });
                        const body = await response.text();
                        window.DafeiYuAuthBridge.onOpenCodeProbe(JSON.stringify({
                          status: response.status,
                          contentType: response.headers.get('content-type') || '',
                          orgId: orgId,
                          body: body
                        }));
                      } catch (error) {
                        window.DafeiYuAuthBridge.onOpenCodeProbe(JSON.stringify({ status: 0, error: String(error) }));
                      }
                    })();
                    """.trimIndent(),
                    null,
                )
            }
            Platform.DEEPSEEK -> {
                if (!host.endsWith("deepseek.com")) return
                webView.evaluateJavascript(
                    """
                    (() => {
                      try {
                        const raw = localStorage.getItem('userToken');
                        if (!raw) return;
                        let token = null;
                        try {
                          const parsed = JSON.parse(raw);
                          token = typeof parsed === 'string' ? parsed : (parsed && (parsed.value || parsed.token));
                        } catch (_) {
                          token = raw;
                        }
                        if (token && typeof token === 'string' && token.length > 10) {
                          window.DafeiYuAuthBridge.onDeepSeekToken(token);
                        }
                      } catch (_) {}
                    })();
                    """.trimIndent(),
                    null,
                )
            }
        }
    }

    private inner class AuthBridge {
        @JavascriptInterface
        fun onOpenCodeProbe(raw: String) {
            runOnUiThread {
                if (platform != Platform.OPENCODE || completed) return@runOnUiThread
                val host = runCatching { android.net.Uri.parse(webView.url.orEmpty()).host.orEmpty() }.getOrDefault("")
                if (!host.endsWith("opencode.ai")) return@runOnUiThread
                val probe = runCatching { JSONObject(raw) }.getOrNull() ?: return@runOnUiThread
                val status = probe.optInt("status", 0)
                val contentType = probe.optString("contentType")
                val body = probe.optString("body")
                if (status == 200 && contentType.contains("json", ignoreCase = true)) {
                    val session = runCatching { JSONObject(body) }.getOrNull() ?: return@runOnUiThread
                    finishOpenCode(session, body, probe.optString("orgId"))
                } else {
                    scheduleProbe(900)
                }
            }
        }

        @JavascriptInterface
        fun onDeepSeekToken(token: String) {
            runOnUiThread {
                if (platform != Platform.DEEPSEEK || completed) return@runOnUiThread
                val host = runCatching { android.net.Uri.parse(webView.url.orEmpty()).host.orEmpty() }.getOrDefault("")
                if (!host.endsWith("deepseek.com")) return@runOnUiThread
                if (token.length < 10) return@runOnUiThread
                if (!deepSeekSummaryPending) {
                    deepSeekSummaryPending = true
                    probeDeepSeekSummary(token)
                }
            }
        }

        @JavascriptInterface
        fun onDeepSeekSummary(raw: String) {
            runOnUiThread {
                if (platform != Platform.DEEPSEEK || completed) return@runOnUiThread
                val host = runCatching { android.net.Uri.parse(webView.url.orEmpty()).host.orEmpty() }.getOrDefault("")
                if (!host.endsWith("deepseek.com")) return@runOnUiThread
                deepSeekSummaryPending = false
                val probe = runCatching { JSONObject(raw) }.getOrNull() ?: return@runOnUiThread
                if (probe.optInt("status", 0) != 200) {
                    scheduleProbe(1000)
                    return@runOnUiThread
                }
                val body = probe.optString("body")
                val payload = runCatching { JSONObject(body) }.getOrNull() ?: return@runOnUiThread
                val root = payload.optJSONObject("data") ?: payload
                if (payload.optInt("code", 0) != 0) {
                    scheduleProbe(1000)
                    return@runOnUiThread
                }
                finishDeepSeek(root, body, probe.optString("token"))
            }
        }
    }

    private fun probeDeepSeekSummary(token: String) {
        webView.evaluateJavascript(
            """
            (async () => {
              try {
                const response = await fetch('/api/v0/users/get_user_summary', {
                  credentials: 'include',
                  headers: { accept: 'application/json', authorization: 'Bearer ' + ${jsonString(token)} }
                });
                const body = await response.text();
                window.DafeiYuAuthBridge.onDeepSeekSummary(JSON.stringify({
                  status: response.status,
                  body: body,
                  token: ${jsonString(token)}
                }));
              } catch (error) {
                window.DafeiYuAuthBridge.onDeepSeekSummary(JSON.stringify({ status: 0, error: String(error), token: ${jsonString(token)} }));
              }
            })();
            """.trimIndent(),
            null,
        )
    }

    private fun finishOpenCode(session: JSONObject, raw: String, orgId: String) {
        if (completed) return
        completed = true
        CookieManager.getInstance().flush()
        val cookie = collectCookies(
            "https://opencode.ai",
            "https://opencode.ai/console",
            "https://opencode.ai/console/auth",
        )
        val identity = findIdentity(session)
        val stableId = stableAccountId("opencode", identity.second.ifBlank { identity.first.ifBlank { raw } })
        val name = identity.first.ifBlank { "OpenCode 账号" }
        val payload = JSONObject()
            .put("cookie", cookie)
            .put("sessionJson", raw)
            .put("orgId", orgId.ifBlank { session.optString("org_id") })
            .put("capturedAt", System.currentTimeMillis())
            .toString()
        respond(StoredSession(stableId, Platform.OPENCODE, name, "GitHub 授权会话", payload))
    }

    private fun finishDeepSeek(root: JSONObject, raw: String, token: String) {
        if (completed) return
        completed = true
        CookieManager.getInstance().flush()
        val cookie = collectCookies(
            "https://platform.deepseek.com",
            "https://platform.deepseek.com/usage",
            "https://platform.deepseek.com/api",
        )
        val biz = root.optJSONObject("biz_data") ?: root
        val name = firstNonBlank(
            biz.optString("name"),
            biz.optString("user_name"),
            biz.optString("mobile"),
            biz.optString("email"),
            "DeepSeek 账号",
        )
        val identifier = firstNonBlank(
            biz.optString("id"),
            biz.optString("user_id"),
            biz.optString("email"),
            biz.optString("mobile"),
            name,
        )
        val stableId = stableAccountId("deepseek", identifier)
        val payload = JSONObject()
            .put("token", token)
            .put("cookie", cookie)
            .put("summaryJson", raw)
            .put("capturedAt", System.currentTimeMillis())
            .toString()
        respond(StoredSession(stableId, Platform.DEEPSEEK, name, "手机号验证码会话", payload))
    }

    private fun respond(session: StoredSession) {
        val data = Intent()
            .putExtra(EXTRA_SESSION_ID, session.id)
            .putExtra(EXTRA_PLATFORM, session.platform.name)
            .putExtra(EXTRA_ACCOUNT_NAME, session.accountName)
            .putExtra(EXTRA_DETAIL, session.detail)
            .putExtra(EXTRA_PAYLOAD_JSON, session.payloadJson)
        setResult(RESULT_OK, data)
        finish()
    }

    private fun collectCookies(vararg urls: String): String {
        val merged = linkedMapOf<String, String>()
        val manager = CookieManager.getInstance()
        urls.forEach { url ->
            manager.getCookie(url).orEmpty().split(';').forEach { part ->
                val trimmed = part.trim()
                val splitAt = trimmed.indexOf('=')
                if (splitAt > 0) {
                    merged[trimmed.substring(0, splitAt)] = trimmed.substring(splitAt + 1)
                }
            }
        }
        return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    private fun findIdentity(session: JSONObject): Pair<String, String> {
        val candidates = listOf(
            session.optJSONObject("user"),
            session.optJSONObject("me"),
            session.optJSONObject("account"),
            session,
        ).filterNotNull()
        var name = ""
        var id = ""
        candidates.forEach { obj ->
            if (name.isBlank()) name = firstNonBlank(obj.optString("name"), obj.optString("displayName"), obj.optString("login"), obj.optString("email"))
            if (id.isBlank()) id = firstNonBlank(obj.optString("id"), obj.optString("userId"), obj.optString("email"), obj.optString("login"))
        }
        return name to id
    }

    private fun firstNonBlank(vararg values: String): String = values.firstOrNull { it.isNotBlank() && it != "null" }.orEmpty()

    private fun stableAccountId(prefix: String, seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        return prefix + "-" + digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun jsonString(value: String): String = JSONObject.quote(value)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (this::webView.isInitialized) {
            webView.removeJavascriptInterface("DafeiYuAuthBridge")
            webView.destroy()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PLATFORM = "platform"
        const val EXTRA_SESSION_ID = "session_id"
        const val EXTRA_ACCOUNT_NAME = "account_name"
        const val EXTRA_DETAIL = "detail"
        const val EXTRA_PAYLOAD_JSON = "payload_json"
    }
}
