package com.dafeiyu.bills.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dafeiyu.bills.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/** 内置大肥鱼图标库。素材来自 PC2005-cloud/dsh-pet（MIT）并在本地裁切为应用图标。 */
enum class AppIconPack(
    val storageKey: String,
    val title: String,
    val drawableRes: Int,
    val aliasName: String,
) {
    CLASSIC("classic", "经典", R.drawable.ic_dafeiyu_icon_classic, "LauncherClassic"),
    RICE("rice", "干饭鱼", R.drawable.ic_dafeiyu_icon_rice, "LauncherRice"),
    CUTE("cute", "可爱鱼", R.drawable.ic_dafeiyu_icon_cute, "LauncherCute"),
    CIALLO("ciallo", "Ciallo", R.drawable.ic_dafeiyu_icon_ciallo, "LauncherCiallo"),
    FULL("full", "吃饱鱼", R.drawable.ic_dafeiyu_icon_full, "LauncherFull"),
    PRESSURE("pressure", "压力鱼", R.drawable.ic_dafeiyu_icon_pressure, "LauncherPressure"),
    SLEEP("sleep", "深睡鱼", R.drawable.ic_dafeiyu_icon_sleep, "LauncherSleep"),
    TOKEN("token", "存钱鱼", R.drawable.ic_dafeiyu_icon_token, "LauncherToken"),
    MULTIMODAL("multimodal", "多模态鱼", R.drawable.ic_dafeiyu_icon_multimodal, "LauncherMultimodal"),
    THUMB("thumb", "点赞鱼", R.drawable.ic_dafeiyu_icon_thumb, "LauncherThumb"),
    WHALE("whale", "哦鲸鲸", R.drawable.ic_dafeiyu_icon_whale, "LauncherWhale"),
    NEWS("news", "预告鱼", R.drawable.ic_dafeiyu_icon_news, "LauncherNews"),
    RAISE("raise", "养鱼吧", R.drawable.ic_dafeiyu_icon_raise, "LauncherRaise"),
    BOWL("bowl", "一碗鱼", R.drawable.ic_dafeiyu_icon_bowl, "LauncherBowl"),
    OSS("oss", "开源鱼", R.drawable.ic_dafeiyu_icon_oss, "LauncherOss"),
    ;

    companion object {
        fun fromKey(key: String?): AppIconPack? = entries.firstOrNull { it.storageKey == key }
    }
}

data class AppIconSelection(
    val pack: AppIconPack = AppIconPack.CLASSIC,
    val useCustom: Boolean = false,
)

val LocalAppIconSelection = staticCompositionLocalOf { AppIconSelection() }

@Composable
fun DafeiyuBrandIcon(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "大肥鱼账单图标",
    selectionOverride: AppIconSelection? = null,
) {
    val selection = selectionOverride ?: LocalAppIconSelection.current
    val context = LocalContext.current
    val customFile = rememberCustomIconFile(context)
    val hasCustom = selection.useCustom && customFile.exists()
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, hasCustom, customFile.lastModified()) {
        value = if (hasCustom) {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(customFile.absolutePath)?.asImageBitmap() }.getOrNull()
            }
        } else {
            null
        }
    }
    val shape = RoundedCornerShape(size * 0.27f)
    Box(
        modifier = modifier.size(size).clip(shape).background(Color(0xFFF5F7FB)),
        contentAlignment = Alignment.Center,
    ) {
        if (selection.useCustom && customBitmap != null) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(selection.pack.drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun rememberCustomIconFile(context: Context): File =
    androidx.compose.runtime.remember(context) { CustomIconStore.file(context) }

object CustomIconStore {
    private const val FILE_NAME = "custom_app_icon.png"
    private const val MAX_IMPORT_SIDE = 1024
    private const val OUTPUT_SIDE = 512

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun importFromUri(context: Context, uri: Uri): Boolean {
        val appContext = context.applicationContext
        val target = file(appContext)
        val temp = File(appContext.filesDir, "$FILE_NAME.tmp")
        return try {
            val source = ImageDecoder.createSource(appContext.contentResolver, uri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val side = max(info.size.width, info.size.height)
                if (side > MAX_IMPORT_SIDE) {
                    val scale = MAX_IMPORT_SIDE.toFloat() / side.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
            val square = centerSquare(decoded)
            val output = if (square.width == OUTPUT_SIDE && square.height == OUTPUT_SIDE) {
                square
            } else {
                Bitmap.createScaledBitmap(square, OUTPUT_SIDE, OUTPUT_SIDE, true)
            }
            FileOutputStream(temp).use { stream ->
                if (!output.compress(Bitmap.CompressFormat.PNG, 100, stream)) return false
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            true
        } catch (_: Exception) {
            temp.delete()
            false
        }
    }

    fun encodeForBackup(context: Context): String? {
        val source = file(context)
        if (!source.isFile || source.length() > 2 * 1024 * 1024) return null
        return runCatching {
            Base64.encodeToString(source.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun restoreFromBackup(context: Context, encoded: String): Boolean {
        val bytes = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull() ?: return false
        if (bytes.isEmpty() || bytes.size > 2 * 1024 * 1024) return false
        return runCatching {
            val target = file(context.applicationContext)
            val temp = File(target.parentFile, "${target.name}.restore")
            temp.writeBytes(bytes)
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            true
        }.getOrDefault(false)
    }

    private fun centerSquare(bitmap: Bitmap): Bitmap {
        val side = min(bitmap.width, bitmap.height).coerceAtLeast(1)
        val left = ((bitmap.width - side) / 2).coerceAtLeast(0)
        val top = ((bitmap.height - side) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(bitmap, left, top, side, side)
    }
}

/** 内置图标通过 manifest 的 activity-alias 切换桌面入口；自定义图片只改变应用内展示。 */
object LauncherIconAlias {
    fun activePack(context: Context): AppIconPack {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        return AppIconPack.entries.firstOrNull { pack ->
            val component = ComponentName(appContext.packageName, "${appContext.packageName}.ui.${pack.aliasName}")
            when (pm.getComponentEnabledSetting(component)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                else -> pack == AppIconPack.CLASSIC
            }
        } ?: AppIconPack.CLASSIC
    }

    fun apply(context: Context, selection: AppIconSelection) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val packageName = appContext.packageName
        AppIconPack.entries.forEach { pack ->
            val component = ComponentName(packageName, "$packageName.ui.${pack.aliasName}")
            val desired = if (pack == selection.pack) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(component) != desired) {
                pm.setComponentEnabledSetting(component, desired, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
