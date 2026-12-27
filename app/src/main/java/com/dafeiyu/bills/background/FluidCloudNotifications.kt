package com.dafeiyu.bills.background

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import com.dafeiyu.bills.MainActivity
import com.dafeiyu.bills.R

/**
 * ColorOS 流体云（Android 16+ Live Updates / promoted ongoing notification）封装。
 *
 * 用途：在提醒触发的那一刻，把普通的额度/账号提醒以“流体云”胶囊的形式短暂弹出，
 * 约 1 分钟后由系统自动取消，不常驻、不持续刷新。
 *
 * 系统资格要求（Android 官方）：
 *  - Manifest 声明 POST_PROMOTED_NOTIFICATIONS
 *  - setRequestPromotedOngoing(true) 且 setOngoing(true)
 *  - 设置 contentTitle；不使用自定义 RemoteViews；不 setColorized(true)；渠道重要性不能是 IMPORTANCE_MIN
 * 最终是否以流体云显示由系统开关“流体云显示实时活动”决定（NotificationManagerCompat.canPostPromotedNotifications）。
 */
object FluidCloudNotifications {
    const val CHANNEL_ID = "dafeiyu_fluid_alerts_v1"
    const val TEST_TAG = "fluid_cloud_test"

    /** 流体云提醒的展示时长：触发后短暂显示，超时由系统自动取消。 */
    const val ALERT_TIMEOUT_MS = 60_000L
    const val TEST_TIMEOUT_MS = 60_000L

    private const val CHANNEL_NAME = "流体云即时提醒"
    private const val LEGACY_CHANNEL_ID = "dafeiyu_live_alerts"
    private const val CHANNEL_DESCRIPTION = "提醒触发时先弹出悬浮横幅，随后转为 ColorOS 流体云胶囊，约 1 分钟后自动取消"

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= 36

    fun canPost(context: Context): Boolean {
        if (!isSupported()) return false
        val compat = NotificationManagerCompat.from(context)
        return compat.areNotificationsEnabled() && compat.canPostPromotedNotifications()
    }

    /** 打开系统里本应用的“流体云显示实时活动”授权页；若该 ROM 未提供则退回应用通知设置。 */
    fun openSystemSettings(context: Context): Boolean {
        if (!isSupported()) return false
        val appContext = context.applicationContext
        val direct = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { appContext.startActivity(direct) }.isSuccess ||
            runCatching { appContext.startActivity(fallback) }.isSuccess
    }

    fun ensureChannel(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 清理开发过程中用过的旧渠道；正式渠道使用 IMPORTANCE_HIGH，提醒才可能先弹出悬浮横幅。
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = CHANNEL_DESCRIPTION
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * 发布一条“即时”流体云提醒：系统提升为流体云胶囊/卡片，同时在通知中心显示；
     * [timeoutMs] 后自动取消（默认 1 分钟），不保留常驻状态。
     * 返回 true 表示已成功提交给系统；系统不支持/未授权时返回 false，由调用方回退为普通通知。
     */
    @SuppressLint("MissingPermission")
    fun postAlert(
        context: Context,
        tag: String,
        title: String,
        body: String,
        shortText: String,
        timeoutMs: Long = ALERT_TIMEOUT_MS,
    ): Boolean {
        val appContext = context.applicationContext
        if (!canPost(appContext)) return false
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        ensureChannel(appContext)
        val manager = NotificationManagerCompat.from(appContext)
        val id = idFor(tag)
        val notification = baseBuilder(appContext, id, title, body, shortText)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setTimeoutAfter(timeoutMs)
            .build()
        return runCatching { manager.notify(tag, id, notification) }.isSuccess
    }

    /** 发送一条用于验证系统流体云开关的测试提醒，同样短暂显示后自动消失。 */
    fun postTest(context: Context): Boolean = postAlert(
        context = context,
        tag = TEST_TAG,
        title = "流体云提醒测试",
        body = "这是一条测试提醒：约 1 分钟后自动取消，不会常驻。",
        shortText = "测试提醒",
        timeoutMs = TEST_TIMEOUT_MS,
    )

    private fun idFor(tag: String): Int =
        (tag.hashCode() and 0x7FFFFFFF).let { if (it == 0) 2000 else it }

    private fun baseBuilder(
        context: Context,
        id: Int,
        title: String,
        body: String,
        shortText: String,
    ): NotificationCompat.Builder {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setColor(0xFF0A84FF.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setShortCriticalText(shortText)
            .setContentIntent(contentIntent)
            // 申请晋升为 Live Update 必须带 ongoing 标志；配合上面的 setTimeoutAfter，
            // 它只在提醒发生后的短时间内存在，随后由系统自动取消，不会常驻流体云。
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
    }
}