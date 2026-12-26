package com.gpo.shashapaw.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.gpo.yoin.symbols.YoinSymbols

enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    Overview("概览", YoinSymbols.Home, YoinSymbols.HomeFilled),
    System("系统", YoinSymbols.Sparkle, YoinSymbols.SparkleFilled),
    Apps("应用", YoinSymbols.Library, YoinSymbols.LibraryFilled),
    Hardware("硬件", YoinSymbols.Devices, YoinSymbols.Devices),
}
