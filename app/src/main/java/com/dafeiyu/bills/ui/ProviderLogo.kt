package com.dafeiyu.bills.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dafeiyu.bills.R
import com.dafeiyu.bills.model.Platform

@Composable
fun ProviderLogo(
    platform: Platform,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val resource = when (platform) {
        Platform.OPENCODE -> R.drawable.ic_brand_opencode
        Platform.DEEPSEEK -> R.drawable.ic_brand_deepseek
    }
    val shape = RoundedCornerShape(size * 0.24f)
    Image(
        painter = painterResource(resource),
        contentDescription = if (platform == Platform.OPENCODE) "OpenCode" else "DeepSeek",
        modifier = modifier
            .size(size)
            .then(if (platform == Platform.OPENCODE) Modifier.clip(shape) else Modifier),
        contentScale = ContentScale.Fit,
    )
}
