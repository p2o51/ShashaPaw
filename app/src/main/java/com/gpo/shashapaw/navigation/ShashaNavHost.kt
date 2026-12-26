package com.gpo.shashapaw.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.feature.apps.AppsScreen
import com.gpo.shashapaw.feature.hardware.HardwareScreen
import com.gpo.shashapaw.feature.overview.OverviewScreen
import com.gpo.shashapaw.feature.settings.SettingsScreen
import com.gpo.shashapaw.feature.system.SystemScreen
import com.gpo.shashapaw.ui.components.LocalBottomBarInset
import com.gpo.shashapaw.ui.components.WidthClass
import com.gpo.shashapaw.ui.components.widthClass
import com.gpo.shashapaw.ui.theme.YoinContainerShapes
import com.gpo.shashapaw.ui.theme.YoinMotion
import com.gpo.shashapaw.ui.theme.YoinShapeTokens
import com.gpo.shashapaw.ui.theme.rememberRichHaptics
import com.gpo.yoin.symbols.YoinSymbols

@Composable
fun ShashaNavHost() {
    var activeTab by rememberSaveable { mutableStateOf(MainTab.Overview) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val tier = widthClass()

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    val enterSpec = YoinMotion.defaultEffectsSpec<Float>()
    val exitSpec = YoinMotion.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = showSettings,
        transitionSpec = {
            fadeIn(enterSpec) togetherWith fadeOut(exitSpec)
        },
        label = "rootSettingsSwitch",
    ) { inSettings ->
        if (inSettings) {
            CompositionLocalProvider(LocalBottomBarInset provides 0.dp) {
                SettingsScreen(onBack = { showSettings = false })
            }
        } else {
            when (tier) {
                WidthClass.Compact -> CompactShell(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    onOpenSettings = { showSettings = true },
                )

                WidthClass.Medium, WidthClass.Expanded -> WideShell(
                    tier = tier,
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    onOpenSettings = { showSettings = true },
                )
            }
        }
    }
}

@Composable
private fun CompactShell(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    CompositionLocalProvider(LocalBottomBarInset provides 92.dp) {
        Box(Modifier.fillMaxSize()) {
            TabContent(
                activeTab = activeTab,
                tier = WidthClass.Compact,
                onSelectTab = onSelectTab,
                onOpenSettings = onOpenSettings,
            )
            FloatingBottomPill(
                activeTab = activeTab,
                onSelectTab = onSelectTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun WideShell(
    tier: WidthClass,
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    CompositionLocalProvider(LocalBottomBarInset provides 16.dp) {
        Row(Modifier.fillMaxSize()) {
            PawNavigationRail(
                activeTab = activeTab,
                onSelectTab = onSelectTab,
                onOpenSettings = onOpenSettings,
            )
            Box(Modifier.weight(1f).fillMaxHeight()) {
                TabContent(
                    activeTab = activeTab,
                    tier = tier,
                    onSelectTab = onSelectTab,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    activeTab: MainTab,
    tier: WidthClass,
    onSelectTab: (MainTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val enterSpec = YoinMotion.defaultEffectsSpec<Float>()
    val exitSpec = YoinMotion.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = activeTab,
        transitionSpec = {
            fadeIn(enterSpec) togetherWith fadeOut(exitSpec)
        },
        label = "mainTabContent",
    ) { tab ->
        when (tab) {
            MainTab.Overview -> OverviewScreen(
                tier = tier,
                onNavigateTab = onSelectTab,
                onOpenSettings = onOpenSettings,
            )

            MainTab.System -> SystemScreen(
                tier = tier,
                onOpenSettings = onOpenSettings,
            )

            MainTab.Apps -> AppsScreen(
                tier = tier,
                onOpenSettings = onOpenSettings,
            )

            MainTab.Hardware -> HardwareScreen(
                tier = tier,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
private fun FloatingBottomPill(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberRichHaptics()
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                animationSpec = YoinMotion.defaultEffectsSpec(),
                label = "pillBg",
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = YoinMotion.defaultEffectsSpec(),
                label = "pillFg",
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .clickable {
                        if (!selected) {
                            haptics.tick()
                            onSelectTab(tab)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                    contentDescription = tab.label,
                    modifier = Modifier.size(20.dp),
                    tint = fg,
                )
                if (selected) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                    )
                }
            }
        }
    }
}

@Composable
private fun PawNavigationRail(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val haptics = rememberRichHaptics()
    Column(
        modifier = Modifier
            .width(84.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(YoinShapeTokens.Medium)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = YoinSymbols.Tablet,
                contentDescription = "ShashaPaw",
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.height(24.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    animationSpec = YoinMotion.defaultEffectsSpec(),
                    label = "railBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = YoinMotion.defaultEffectsSpec(),
                    label = "railFg",
                )
                Column(
                    modifier = Modifier
                        .clip(YoinShapeTokens.Medium)
                        .clickable {
                            if (!selected) {
                                haptics.tick()
                                onSelectTab(tab)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(bg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                            contentDescription = tab.label,
                            modifier = Modifier.size(20.dp),
                            tint = fg,
                        )
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = fg,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = {
            haptics.tick()
            onOpenSettings()
        }) {
            Icon(
                imageVector = YoinSymbols.Settings,
                contentDescription = "设置",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
