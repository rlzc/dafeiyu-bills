package com.dafeiyu.bills.design.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
import com.dafeiyu.bills.model.AnnouncementEntry
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.ui.ArticleReaderActivity

@Composable
internal fun AppleNewsScreen(
    data: DashboardData,
    expanded: Boolean,
    statusTop: Dp,
    bottomPadding: Dp,
) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val entries = when (filter) {
        1 -> data.announcements.filter { it.platform == Platform.DEEPSEEK }
        2 -> data.announcements.filter { it.platform == Platform.OPENCODE }
        else -> data.announcements
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (expanded) WideContentPadding else 18.dp,
            end = if (expanded) WideContentPadding else 18.dp,
            top = statusTop + 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(WideGridGap),
    ) {
        item { AppleScreenHeading(title = "公告") }
        item {
            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                ) {
                    AppleSegmentedControl(
                        options = listOf("全部", "DeepSeek", "OpenCode"),
                        selectedIndex = filter,
                        onSelected = { filter = it },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.weight(1f))
                }
            } else {
                AppleSegmentedControl(
                    options = listOf("全部", "DeepSeek", "OpenCode"),
                    selectedIndex = filter,
                    onSelected = { filter = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (entries.isEmpty()) {
            item {
                AppleEmptyState(
                    title = when {
                        data.isLoading -> "正在获取官方公告"
                        filter != 0 -> "该平台暂无公告"
                        else -> "暂无公告"
                    },
                    message = when {
                        data.isLoading -> "正在从 OpenCode 与 DeepSeek 官方站点获取最新动态，请稍候。"
                        filter != 0 -> "切换到“全部”查看其他公告，或点击右上角刷新按钮重试。"
                        else -> "暂时无法获取官方公告，点击右上角刷新按钮重试。"
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else if (expanded) {
            items(
                items = entries.chunked(2),
                key = { row -> row.joinToString("|") { it.id } },
            ) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                ) {
                    row.forEach { entry ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            AppleAnnouncementCard(
                                entry = entry,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(entries, key = { it.id }) { entry -> AppleAnnouncementCard(entry = entry) }
        }
    }
}

@Composable
private fun AppleAnnouncementCard(
    entry: AnnouncementEntry,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = AppleTheme.palette
    val accent = platformAccent(entry.platform, palette)
    val hasUrl = !entry.url.isNullOrBlank()
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(17.dp),
        shape = RoundedCornerShape(24.dp),
        onClick = { ArticleReaderActivity.open(context, entry) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppleBadge(
                text = if (entry.platform == Platform.DEEPSEEK) "DeepSeek" else "OpenCode",
                color = accent,
            )
            if (entry.isTranslated) {
                Spacer(Modifier.width(7.dp))
                AppleBadge(text = "机翻", color = palette.secondaryLabel)
            }
            if (entry.isImportant) {
                Spacer(Modifier.width(7.dp))
                AppleBadge(text = "重要", color = palette.orange)
            }
            Spacer(Modifier.weight(1f))
            BasicText(text = entry.dateLabel, style = AppleType.caption.copy(color = palette.tertiaryLabel))
        }
        Spacer(Modifier.height(11.dp))
        BasicText(text = entry.title, style = AppleType.title3.copy(color = palette.label))
        if (entry.summary.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            BasicText(text = entry.summary, style = AppleType.footnote.copy(color = palette.secondaryLabel))
        }
        Spacer(Modifier.height(12.dp))
        AppleHairline()
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = entry.sourceLabel,
                style = AppleType.caption.copy(color = palette.tertiaryLabel),
                modifier = Modifier.weight(1f),
            )
            if (hasUrl) {
                // iOS 着色胶囊按钮（tinted）：只用一层淡淡的平台色，不在内容层叠加玻璃高光
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = if (palette.isDark) 0.22f else 0.13f))
                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "查看原文",
                        style = AppleType.caption.copy(color = accent, fontWeight = FontWeight.SemiBold),
                    )
                    Spacer(Modifier.width(1.dp))
                    Image(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(accent),
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                BasicText(
                    text = "暂无原文",
                    style = AppleType.caption.copy(color = palette.tertiaryLabel),
                )
            }
        }
    }
}
