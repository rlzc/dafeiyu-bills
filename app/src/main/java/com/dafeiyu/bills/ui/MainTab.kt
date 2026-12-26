package com.dafeiyu.bills.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(val label: String) {
    OVERVIEW("总览"),
    USAGE("用量"),
    BILLS("账单"),
    NEWS("公告"),
    ME("我的"),
    ;

    val icon: ImageVector
        get() = when (this) {
            OVERVIEW -> Icons.Rounded.Home
            USAGE -> Icons.Rounded.BarChart
            BILLS -> Icons.Rounded.ReceiptLong
            NEWS -> Icons.Rounded.Campaign
            ME -> Icons.Rounded.Person
        }
}
