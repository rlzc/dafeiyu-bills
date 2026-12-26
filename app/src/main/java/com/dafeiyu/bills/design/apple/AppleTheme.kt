package com.dafeiyu.bills.design.apple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.R
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography

@Immutable
data class ApplePalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val card: Color,
    val cardStrong: Color,
    val cardBorder: Color,
    val elevated: Color,
    val secondaryFill: Color,
    val tertiaryFill: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val separator: Color,
    val blue: Color,
    val green: Color,
    val orange: Color,
    val red: Color,
    val purple: Color,
    val teal: Color,
    val pink: Color,
    val glassTint: Color,
    val glassTintStrong: Color,
    val glassStroke: Color,
    val navBackground: Color,
)

private val LightApplePalette = ApplePalette(
    isDark = false,
    background = Color(0xFFF2F2F7),
    backgroundTop = Color(0xFFF9F9FB),
    backgroundBottom = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardStrong = Color(0xFFFFFFFF),
    cardBorder = Color(0x12000000),
    elevated = Color(0xFFFFFFFF),
    secondaryFill = Color(0xFFF2F2F7),
    tertiaryFill = Color(0xFFE5E5EA),
    label = Color(0xFF000000),
    secondaryLabel = Color(0xFF6C6C70),
    tertiaryLabel = Color(0xFFA0A0A6),
    separator = Color(0xFFD1D1D6),
    blue = Color(0xFF007AFF),
    green = Color(0xFF34C759),
    orange = Color(0xFFFF9500),
    red = Color(0xFFFF3B30),
    purple = Color(0xFFAF52DE),
    teal = Color(0xFF30B0C7),
    pink = Color(0xFFFF2D55),
    glassTint = Color(0x8CFFFFFF),
    glassTintStrong = Color(0xB8FFFFFF),
    glassStroke = Color(0xD9FFFFFF),
    navBackground = Color(0xFFFFFFFF),
)

private val DarkApplePalette = ApplePalette(
    isDark = true,
    background = Color(0xFF000000),
    backgroundTop = Color(0xFF0C0C0E),
    backgroundBottom = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    cardStrong = Color(0xFF2C2C2E),
    cardBorder = Color(0x14FFFFFF),
    elevated = Color(0xFF2C2C2E),
    secondaryFill = Color(0xFF2C2C2E),
    tertiaryFill = Color(0xFF3A3A3C),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0xFFA1A1A6),
    tertiaryLabel = Color(0xFF707075),
    separator = Color(0xFF38383A),
    blue = Color(0xFF0A84FF),
    green = Color(0xFF30D158),
    orange = Color(0xFFFF9F0A),
    red = Color(0xFFFF453A),
    purple = Color(0xFFBF5AF2),
    teal = Color(0xFF40C8E0),
    pink = Color(0xFFFF375F),
    glassTint = Color(0x662C2C2E),
    glassTintStrong = Color(0xA62C2C2E),
    glassStroke = Color(0x3DFFFFFF),
    navBackground = Color(0xFF1C1C1E),
)

val LocalApplePalette = staticCompositionLocalOf { LightApplePalette }

object AppleTheme {
    val palette: ApplePalette
        @Composable @ReadOnlyComposable
        get() = LocalApplePalette.current
}

@Composable
fun AppleTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val accent = if (darkTheme) Color(0xFF0A84FF) else Color(0xFF007AFF)
    GlasmioTheme(
        isDark = darkTheme,
        colorScheme = glasmioColorScheme(isDark = darkTheme, accent = accent),
        typography = glasmioTypography(fontFamily = AppleFontFamily),
        colors = defaultGlassColors(isDark = darkTheme, accent = accent),
    ) {
        val glass = GlasmioTheme.colors
        val base = if (darkTheme) DarkApplePalette else LightApplePalette
        val palette = base.copy(
            background = glass.groupedBackground,
            backgroundTop = glass.groupedBackground,
            backgroundBottom = glass.groupedBackground,
            card = glass.elevatedBackground,
            elevated = glass.elevatedBackground,
            cardStrong = if (darkTheme) Color(0xFF2C2C2E) else Color(0xFFFFFFFF),
            secondaryFill = if (darkTheme) Color(0xFF2C2C2E) else Color(0xFFF2F2F7),
            tertiaryFill = if (darkTheme) Color(0xFF3A3A3C) else Color(0xFFE5E5EA),
            label = glass.content,
            secondaryLabel = glass.secondaryContent,
            tertiaryLabel = glass.tertiaryContent,
            separator = glass.separator,
            blue = glass.accent,
            red = glass.destructive,
        )
        CompositionLocalProvider(LocalApplePalette provides palette, content = content)
    }
}

private val AppleFontFamily = FontFamily(
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

object AppleType {
    // Inter（OFL）与 SF Pro 字形比例接近，中文由系统字体自动回退
    private val family = AppleFontFamily

    val largeTitle = TextStyle(
        fontFamily = family,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.45).sp,
    )
    val title1 = TextStyle(
        fontFamily = family,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    )
    val title2 = TextStyle(
        fontFamily = family,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    )
    val title3 = TextStyle(
        fontFamily = family,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val headline = TextStyle(
        fontFamily = family,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val body = TextStyle(
        fontFamily = family,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal,
    )
    val callout = TextStyle(
        fontFamily = family,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    )
    val subheadline = TextStyle(
        fontFamily = family,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Medium,
    )
    val footnote = TextStyle(
        fontFamily = family,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
    )
    val caption = TextStyle(
        fontFamily = family,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    )
    val moneyXL = TextStyle(
        fontFamily = family,
        fontSize = 36.sp,
        lineHeight = 41.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.8).sp,
    )
    val moneyL = TextStyle(
        fontFamily = family,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    )
    val moneyM = TextStyle(
        fontFamily = family,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp,
    )
}
