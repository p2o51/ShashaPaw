package com.gpo.shashapaw.feature.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.core.bridge.LeftPageMode
import com.gpo.shashapaw.core.bridge.ShashaRepository
import com.gpo.shashapaw.navigation.MainTab
import com.gpo.shashapaw.ui.components.ConnectedChoiceGroup
import com.gpo.shashapaw.ui.components.LocalBottomBarInset
import com.gpo.shashapaw.ui.components.MetricCell
import com.gpo.shashapaw.ui.components.PawLargeTopBar
import com.gpo.shashapaw.ui.components.QuickActionTile
import com.gpo.shashapaw.ui.components.SectionBlock
import com.gpo.shashapaw.ui.components.SettingValueRow
import com.gpo.shashapaw.ui.components.WidthClass
import com.gpo.shashapaw.ui.components.readingWidth
import com.gpo.shashapaw.ui.components.rememberToast
import com.gpo.shashapaw.ui.components.seam.seamGraphic
import com.gpo.shashapaw.ui.components.seam.seamText
import com.gpo.shashapaw.ui.components.seam.seamViewport
import com.gpo.shashapaw.ui.theme.ContinuousRoundedCornerShape
import com.gpo.shashapaw.ui.theme.YoinContainerShapes
import com.gpo.yoin.symbols.YoinSymbols

@Composable
fun OverviewScreen(
    tier: WidthClass,
    onNavigateTab: (MainTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val env by ShashaRepository.env.collectAsState()
    val system by ShashaRepository.system.collectAsState()
    val hardware by ShashaRepository.hardware.collectAsState()
    val apps by ShashaRepository.apps.collectAsState()
    val toast = rememberToast()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val bottomInset = LocalBottomBarInset.current
    val contentMax = if (tier == WidthClass.Expanded) 1040.dp else 720.dp

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            PawLargeTopBar(
                title = "ShashaPaw",
                scrollBehavior = scrollBehavior,
                showBack = false,
                contentMaxWidth = contentMax,
                actions = {
                    if (tier == WidthClass.Compact) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(YoinSymbols.Settings, contentDescription = "设置")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .seamViewport(listState, topChrome = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = bottomInset + 24.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val wide = tier != WidthClass.Compact
                Column(Modifier.readingWidth(contentMax)) {
                    if (wide) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DeviceHeroCard(
                                model = env.model,
                                build = env.buildDisplay,
                                ksu = env.ksuVersion,
                                widevine = env.widevineLevel,
                                discoverOk = env.discoverAttached,
                                onSoftReboot = { toast("已预留软重启入口") },
                                modifier = Modifier.weight(1.15f),
                            )
                            QuickActionsGrid(
                                wifiLowLatency = hardware.wifiLowLatency,
                                onToggleWifi = { ShashaRepository.updateHardware { it.copy(wifiLowLatency = !it.wifiLowLatency) } },
                                onRestartLauncher = { toast("已预留桌面重启入口") },
                                onOpenApps = { onNavigateTab(MainTab.Apps) },
                                onOpenDiagnostics = onOpenSettings,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        DeviceHeroCard(
                            model = env.model,
                            build = env.buildDisplay,
                            ksu = env.ksuVersion,
                            widevine = env.widevineLevel,
                            discoverOk = env.discoverAttached,
                            onSoftReboot = { toast("已预留软重启入口") },
                        )
                        Spacer(Modifier.height(12.dp))
                        QuickActionsGrid(
                            wifiLowLatency = hardware.wifiLowLatency,
                            onToggleWifi = { ShashaRepository.updateHardware { it.copy(wifiLowLatency = !it.wifiLowLatency) } },
                            onRestartLauncher = { toast("已预留桌面重启入口") },
                            onOpenApps = { onNavigateTab(MainTab.Apps) },
                            onOpenDiagnostics = onOpenSettings,
                        )
                    }
                }
            }

            item {
                Column(Modifier.readingWidth(contentMax)) {
                    SectionBlock("负一屏") {
                        ConnectedChoiceGroup(
                            options = LeftPageMode.entries.map { it to it.label },
                            selected = system.leftPage,
                            onSelect = { mode -> ShashaRepository.updateSystem { it.copy(leftPage = mode) } },
                        )
                        SettingValueRow(
                            title = "接入状态",
                            value = if (env.discoverAttached) "已接入" else "等待接入",
                            icon = YoinSymbols.Sparkle,
                            showChevron = true,
                            onClick = { onNavigateTab(MainTab.System) },
                        )
                    }
                }
            }

            item {
                Column(Modifier.readingWidth(contentMax)) {
                    SectionBlock("模块与扩展槽") {
                        SettingValueRow(
                            title = "可变字体",
                            value = env.activeFontModule,
                            icon = YoinSymbols.Edit,
                            showChevron = true,
                            onClick = { onNavigateTab(MainTab.Hardware) },
                        )
                        SettingValueRow(
                            title = "地理自动时区",
                            value = env.activeGeoTz,
                            icon = YoinSymbols.LightMode,
                            showChevron = true,
                            onClick = { onNavigateTab(MainTab.System) },
                        )
                        SettingValueRow(
                            title = "应用策略",
                            value = "${apps.count { it.isCustomized }} 项已配置",
                            icon = YoinSymbols.Library,
                            showChevron = true,
                            onClick = { onNavigateTab(MainTab.Apps) },
                        )
                        SettingValueRow(
                            title = "连续崩溃保护",
                            value = if (env.crashGuardArmed) "就绪" else "已暂停",
                            icon = YoinSymbols.Info,
                            showChevron = true,
                            onClick = onOpenSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceHeroCard(
    model: String,
    build: String,
    ksu: String,
    widevine: String,
    discoverOk: Boolean,
    onSoftReboot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ContinuousRoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .seamGraphic()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.seamText()) {
                Text(
                    text = model,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = build,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                )
            }
            Button(onClick = onSoftReboot) {
                Text("软重启")
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MetricCell(
                value = ksu.removePrefix("KernelSU "),
                label = "KernelSU",
                modifier = Modifier.weight(1f),
                accent = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            MetricCell(
                value = widevine,
                label = "Widevine",
                modifier = Modifier.weight(1f),
                accent = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            MetricCell(
                value = if (discoverOk) "正常" else "离线",
                label = "Discover",
                modifier = Modifier.weight(1f),
                accent = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun QuickActionsGrid(
    wifiLowLatency: Boolean,
    onToggleWifi: () -> Unit,
    onRestartLauncher: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
                label = "重启桌面",
                icon = YoinSymbols.Refresh,
                active = false,
                onClick = onRestartLauncher,
                modifier = Modifier.weight(1f),
            )
            QuickActionTile(
                label = "Wi-Fi 低延迟",
                icon = YoinSymbols.Speed,
                active = wifiLowLatency,
                onClick = onToggleWifi,
                modifier = Modifier.weight(1f),
                activeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                activeContent = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
                label = "应用策略",
                icon = YoinSymbols.Library,
                active = false,
                onClick = onOpenApps,
                modifier = Modifier.weight(1f),
            )
            QuickActionTile(
                label = "诊断与日志",
                icon = YoinSymbols.Code,
                active = false,
                onClick = onOpenDiagnostics,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
