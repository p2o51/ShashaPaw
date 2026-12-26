package com.gpo.shashapaw.feature.hardware

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.core.bridge.HardwareConfigState
import com.gpo.shashapaw.core.bridge.HardwareGroup
import com.gpo.shashapaw.core.bridge.ShashaRepository
import com.gpo.shashapaw.ui.components.ConnectedMultiToggleGroup
import com.gpo.shashapaw.ui.components.LocalBottomBarInset
import com.gpo.shashapaw.ui.components.PawLargeTopBar
import com.gpo.shashapaw.ui.components.SectionBlock
import com.gpo.shashapaw.ui.components.SettingToggleRow
import com.gpo.shashapaw.ui.components.SettingValueRow
import com.gpo.shashapaw.ui.components.WidthClass
import com.gpo.shashapaw.ui.components.readingWidth
import com.gpo.shashapaw.ui.components.rememberToast
import com.gpo.shashapaw.ui.components.seam.seamViewport
import com.gpo.shashapaw.ui.theme.YoinContainerShapes
import com.gpo.shashapaw.ui.theme.YoinMotion
import com.gpo.shashapaw.ui.theme.rememberRichHaptics
import com.gpo.yoin.symbols.YoinSymbols

@Composable
fun HardwareScreen(
    tier: WidthClass,
    onOpenSettings: () -> Unit,
) {
    val state by ShashaRepository.hardware.collectAsState()
    val env by ShashaRepository.env.collectAsState()
    var selectedGroup by rememberSaveable { mutableStateOf(HardwareGroup.DisplayPen) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val bottomInset = LocalBottomBarInset.current
    val contentMax = if (tier == WidthClass.Expanded) 1080.dp else 720.dp

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            PawLargeTopBar(
                title = "硬件与工具",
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
        if (tier == WidthClass.Expanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .readingWidth(contentMax)
                    .padding(
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = bottomInset + 16.dp,
                        start = 16.dp,
                        end = 16.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                HardwareMasterList(
                    selected = selectedGroup,
                    onSelect = { selectedGroup = it },
                    modifier = Modifier.weight(0.4f).fillMaxHeight(),
                )
                val enterSpec = YoinMotion.defaultEffectsSpec<Float>()
                val exitSpec = YoinMotion.fastEffectsSpec<Float>()
                AnimatedContent(
                    targetState = selectedGroup,
                    modifier = Modifier.weight(0.6f).fillMaxHeight(),
                    transitionSpec = {
                        fadeIn(enterSpec) togetherWith fadeOut(exitSpec)
                    },
                    label = "hardwareDetailPane",
                ) { group ->
                    val detailState = rememberLazyListState()
                    LazyColumn(
                        state = detailState,
                        modifier = Modifier.fillMaxSize().seamViewport(detailState),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        item {
                            HardwareGroupDetail(group = group, state = state, activeFont = env.activeFontModule, firstTopPadding = 0.dp)
                        }
                    }
                }
            }
        } else {
            val listState = rememberLazyListState()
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
            ) {
                HardwareGroup.entries.forEach { group ->
                    item(key = group.name) {
                        Column(Modifier.readingWidth(contentMax)) {
                            HardwareGroupDetail(group = group, state = state, activeFont = env.activeFontModule)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareMasterList(
    selected: HardwareGroup,
    onSelect: (HardwareGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberRichHaptics()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HardwareGroup.entries.forEach { group ->
            val active = group == selected
            val bg by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                animationSpec = YoinMotion.defaultEffectsSpec(),
                label = "hwMasterBg",
            )
            val titleColor by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                animationSpec = YoinMotion.defaultEffectsSpec(),
                label = "hwMasterFg",
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YoinContainerShapes.Card)
                    .background(bg)
                    .clickable {
                        if (!active) {
                            haptics.tick()
                            onSelect(group)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = titleColor,
                )
                Text(
                    text = group.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = titleColor.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun HardwareGroupDetail(
    group: HardwareGroup,
    state: HardwareConfigState,
    activeFont: String,
    firstTopPadding: androidx.compose.ui.unit.Dp = 20.dp,
) {
    val toast = rememberToast()
    when (group) {
        HardwareGroup.DisplayPen -> {
            SectionBlock("显示与手写笔", topPadding = firstTopPadding) {
                SettingValueRow(
                    title = "手写笔低延迟",
                    value = "${state.penLowLatencyCount} 个应用",
                    icon = YoinSymbols.Edit,
                    showChevron = true,
                )
                SettingToggleRow(
                    title = "Netflix HDR",
                    checked = state.netflixHdr,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(netflixHdr = v) } },
                )
                SettingValueRow(
                    title = "可变字体模块",
                    value = activeFont,
                    showChevron = true,
                )
                SettingValueRow(
                    title = "临时字体替换",
                    value = "未启用",
                    showChevron = true,
                )
            }
        }

        HardwareGroup.AudioBluetooth -> {
            SectionBlock("蓝牙编码", topPadding = firstTopPadding) {
                ConnectedMultiToggleGroup(
                    items = listOf(
                        Triple("SSC", state.codecSsc) { v ->
                            ShashaRepository.updateHardware { it.copy(codecSsc = v) }
                        },
                        Triple("L2HC", state.codecL2hc) { v ->
                            ShashaRepository.updateHardware { it.copy(codecL2hc = v) }
                        },
                    ),
                )
                SettingValueRow(
                    title = "LHDC v3 白名单",
                    value = "${state.lhdcWhitelistCount} 台设备",
                    icon = YoinSymbols.Headphones,
                    showChevron = true,
                )
                SettingToggleRow(
                    title = "蓝牙设备图片与图标",
                    checked = state.customEarbudArt,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(customEarbudArt = v) } },
                )
                SettingToggleRow(
                    title = "跨品牌通话与短信联动",
                    checked = state.btPhoneLink,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(btPhoneLink = v) } },
                )
            }
        }

        HardwareGroup.KeysPower -> {
            SectionBlock("按键与电源", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "电源菜单默认软重启",
                    checked = state.powerMenuSoftReboot,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(powerMenuSoftReboot = v) } },
                )
                SettingValueRow(
                    title = "双击电源键",
                    value = state.powerDoubleTapApp,
                    showChevron = true,
                )
                SettingToggleRow(
                    title = "媒体音量步进",
                    checked = state.mediaVolumeCustom,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(mediaVolumeCustom = v) } },
                    icon = YoinSymbols.VolumeUp,
                )
                SettingToggleRow(
                    title = "屏蔽音量上键",
                    checked = state.blockVolumeUp,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(blockVolumeUp = v) } },
                )
            }
        }

        HardwareGroup.PerformancePeripherals -> {
            SectionBlock("性能与外设", topPadding = firstTopPadding) {
                SettingValueRow(
                    title = "GPU 最低频率",
                    value = state.gpuFloorPreset,
                    icon = YoinSymbols.Speed,
                    showChevron = true,
                )
                SettingToggleRow(
                    title = "帧间省电 (IFPC)",
                    checked = state.gpuIfpcEnabled,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(gpuIfpcEnabled = v) } },
                )
                SettingToggleRow(
                    title = "Wi-Fi 低延迟模式",
                    checked = state.wifiLowLatency,
                    onCheckedChange = { v -> ShashaRepository.updateHardware { it.copy(wifiLowLatency = v) } },
                )
                SettingValueRow(
                    title = "外接手柄震动测试",
                    value = "USB HID",
                    icon = YoinSymbols.Gamepad,
                    showChevron = true,
                    onClick = { toast("已预留手柄震动测试入口") },
                )
            }
        }
    }
}
