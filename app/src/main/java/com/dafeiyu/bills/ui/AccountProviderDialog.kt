package com.dafeiyu.bills.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dafeiyu.bills.design.apple.AppleCard
import com.dafeiyu.bills.design.apple.ApplePressableCard
import com.dafeiyu.bills.design.apple.AppleSecondaryButton
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import com.dafeiyu.bills.model.Platform

@Composable
fun AccountProviderDialog(
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Platform) -> Unit,
) {
    AppleTheme(darkTheme = darkTheme) {
        val palette = AppleTheme.palette
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            AppleCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                padding = PaddingValues(20.dp),
                shape = RoundedCornerShape(30.dp),
                color = palette.cardStrong,
            ) {
                BasicText(
                    text = "添加账号",
                    style = AppleType.title2.copy(color = palette.label),
                )
                Spacer(Modifier.height(5.dp))
                BasicText(
                    text = "选择要连接的控制台。官方登录会话只会加密保存在本机。",
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                )
                Spacer(Modifier.height(18.dp))
                ApplePressableCard(
                    onClick = { onSelect(Platform.OPENCODE) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = palette.secondaryFill,
                    contentPadding = PaddingValues(15.dp),
                ) {
                    ProviderLogo(platform = Platform.OPENCODE, size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "OpenCode Console",
                            style = AppleType.headline.copy(color = palette.label),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "GitHub 授权登录 · 余额、Go 套餐、用量与预算",
                            style = AppleType.caption.copy(color = palette.secondaryLabel),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                ApplePressableCard(
                    onClick = { onSelect(Platform.DEEPSEEK) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = palette.secondaryFill,
                    contentPadding = PaddingValues(15.dp),
                ) {
                    ProviderLogo(platform = Platform.DEEPSEEK, size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "DeepSeek 开放平台",
                            style = AppleType.headline.copy(color = palette.label),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "手机号 + 验证码登录 · 余额、消费与 API Key",
                            style = AppleType.caption.copy(color = palette.secondaryLabel),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    AppleSecondaryButton(
                        text = "取消",
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}
