package com.gpo.shashapaw.feature.hardware

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.core.bridge.DeviceEnvironment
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
import kotlinx.coroutines.launch

@Composable
fun HardwareScreen(
    tier: WidthClass,
    onOpenSettings: () -> Unit,
) {
    val state by ShashaRepository.hardware.collectAsState()
    val env by ShashaRepository.env.collectAsState()
    var selectedGroup by rememberSaveable { mutableStateOf(HardwareGroup.DisplayPen) }
    var showGpuPicker by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val toast = rememberToast()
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
                        contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 24.dp),
                    ) {
                        item {
                            HardwareGroupDetail(
                                group = group,
                                state = state,
                                env = env,
                                firstTopPadding = 0.dp,
                                onOpenGpuPicker = { showGpuPicker = true },
                            )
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
                    bottom = innerPadding.calculateBottomPadding() + bottomInset + 24.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            ) {
                HardwareGroup.entries.forEach { group ->
                    item(key = group.name) {
                        Column(Modifier.readingWidth(contentMax)) {
                            HardwareGroupDetail(
                                group = group,
                                state = state,
                                env = env,
                                onOpenGpuPicker = { showGpuPicker = true },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGpuPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showGpuPicker = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                SectionBlock("选择 GPU 最低频率", topPadding = 0.dp) {
                    SettingValueRow(
                        title = "系统自动",
                        value = if (state.gpuFloorMhz < 0) "当前" else null,
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                showGpuPicker = false
                                ShashaRepository.setGpuFloor(-1)
                                    .onSuccess { toast(it) }
                                    .onFailure { toast(it.message ?: "设置失败") }
                            }
                        },
                    )
                    state.gpuAvailableMhz.forEach { mhz ->
                        SettingValueRow(
                            title = "$mhz MHz",
                            value = if (state.gpuFloorMhz == mhz) "当前" else null,
                            onClick = {
                                scope.launch {
                                    sheetState.hide()
                                    showGpuPicker = false
                                    ShashaRepository.setGpuFloor(mhz)
                                        .onSuccess { toast(it) }
                                        .onFailure { toast(it.message ?: "设置失败") }
                                }
                            },
                        )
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
    env: DeviceEnvironment,
    firstTopPadding: Dp = 20.dp,
    onOpenGpuPicker: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toast = rememberToast()

    when (group) {
        HardwareGroup.DisplayPen -> {
            val fontMod = env.module("opd2515_font_gsf_harmony")
            val l3Mod = env.module("opd2515_widevine_l3")
            SectionBlock("显示、字体与 DRM", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "手写笔触控加速",
                    badge = if (state.penApps.isEmpty()) "全局笔触优化" else "${state.penApps.size} 个应用",
                    checked = state.penBoost,
                    onCheckedChange = { v ->
                        val old = state.penBoost
                        scope.launch {
                            ShashaRepository.setPropSwitch(
                                prop = "persist.spectrum.penboost",
                                enabled = v,
                                optimistic = { ShashaRepository.updateHardwareLocal { it.copy(penBoost = v) } },
                                rollback = { ShashaRepository.updateHardwareLocal { it.copy(penBoost = old) } },
                            ).onSuccess { toast("已更新") }
                                .onFailure { toast(it.message ?: "写入失败") }
                        }
                    },
                    icon = YoinSymbols.Edit,
                )
                if (fontMod != null) {
                    SettingToggleRow(
                        title = "Google Sans Flex + 鸿蒙字体",
                        badge = if (fontMod.pendingReboot) "重启生效" else "真可变字体模块",
                        checked = fontMod.enabled,
                        onCheckedChange = { on ->
                            scope.launch {
                                ShashaRepository.toggleKsuModule(fontMod.id, on)
                                    .onSuccess { toast(it) }
                                    .onFailure { toast(it.message ?: "操作失败") }
                            }
                        },
                    )
                }
                SettingValueRow(
                    title = "调节系统字体粗细",
                    value = "显示与亮度",
                    showChevron = true,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                )
                if (l3Mod != null) {
                    SettingToggleRow(
                        title = "Widevine L3 回落",
                        badge = "当前 ${env.widevineLevel}（Apple Music 推荐开启）",
                        checked = l3Mod.enabled,
                        onCheckedChange = { on ->
                            scope.launch {
                                ShashaRepository.toggleKsuModule(l3Mod.id, on)
                                    .onSuccess { toast(it) }
                                    .onFailure { toast(it.message ?: "操作失败") }
                            }
                        },
                    )
                }
                SettingValueRow(
                    title = "Netflix HDR 机型伪装",
                    value = if (state.netflixHdr) "已启用" else "未启用",
                )
            }
        }

        HardwareGroup.AudioBluetooth -> {
            SectionBlock("蓝牙编码与设备", topPadding = firstTopPadding) {
                ConnectedMultiToggleGroup(
                    items = listOf(
                        Triple("SSC", state.codecSsc) { v ->
                            val old = state.codecSsc
                            scope.launch {
                                ShashaRepository.setPropSwitch(
                                    prop = "persist.spectrum.bt.ssc",
                                    enabled = v,
                                    emptyOnOff = false,
                                    optimistic = { ShashaRepository.updateHardwareLocal { it.copy(codecSsc = v) } },
                                    rollback = { ShashaRepository.updateHardwareLocal { it.copy(codecSsc = old) } },
                                ).onSuccess { toast("重新开关蓝牙后生效") }
                                    .onFailure { toast(it.message ?: "写入失败") }
                            }
                        },
                        Triple("L2HC", state.codecL2hc) { v ->
                            val old = state.codecL2hc
                            scope.launch {
                                ShashaRepository.setPropSwitch(
                                    prop = "persist.spectrum.bt.l2hc",
                                    enabled = v,
                                    emptyOnOff = false,
                                    optimistic = { ShashaRepository.updateHardwareLocal { it.copy(codecL2hc = v) } },
                                    rollback = { ShashaRepository.updateHardwareLocal { it.copy(codecL2hc = old) } },
                                ).onSuccess { toast("重新开关蓝牙后生效") }
                                    .onFailure { toast(it.message ?: "写入失败") }
                            }
                        },
                    ),
                )
                SettingToggleRow(
                    title = "蓝牙设备图片与图标",
                    checked = state.customEarbudArt,
                    onCheckedChange = { v ->
                        val old = state.customEarbudArt
                        scope.launch {
                            ShashaRepository.setPropSwitch(
                                prop = "persist.spectrum.earbuds",
                                enabled = v,
                                optimistic = { ShashaRepository.updateHardwareLocal { it.copy(customEarbudArt = v) } },
                                rollback = { ShashaRepository.updateHardwareLocal { it.copy(customEarbudArt = old) } },
                            ).onSuccess { toast("已更新") }
                                .onFailure { toast(it.message ?: "写入失败") }
                        }
                    },
                    icon = YoinSymbols.Headphones,
                )
                SettingValueRow(
                    title = "跨品牌通话与短信联动",
                    value = if (state.btPhoneLink) "已启用" else "未配置",
                )
            }
        }

        HardwareGroup.KeysPower -> {
            SectionBlock("按键与电源", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "电源菜单默认软重启",
                    badge = "首次开启需软重启",
                    checked = state.powerMenuSoftReboot,
                    onCheckedChange = { v ->
                        val old = state.powerMenuSoftReboot
                        scope.launch {
                            ShashaRepository.setPropSwitch(
                                prop = "persist.spectrum.power.menu",
                                enabled = v,
                                optimistic = { ShashaRepository.updateHardwareLocal { it.copy(powerMenuSoftReboot = v) } },
                                rollback = { ShashaRepository.updateHardwareLocal { it.copy(powerMenuSoftReboot = old) } },
                            ).onSuccess { toast("已更新（首次开启需软重启）") }
                                .onFailure { toast(it.message ?: "写入失败") }
                        }
                    },
                )
                SettingValueRow(
                    title = "双击电源键启动",
                    value = if (state.powerDoubleTap && state.powerDoubleTapApp.isNotBlank()) state.powerDoubleTapApp else "未设置",
                )
                SettingValueRow(
                    title = "媒体音量与无障碍按键",
                    value = "打开无障碍设置",
                    icon = YoinSymbols.VolumeUp,
                    showChevron = true,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                )
            }
        }

        HardwareGroup.PerformancePeripherals -> {
            SectionBlock("性能与无线", topPadding = firstTopPadding) {
                SettingValueRow(
                    title = "GPU 最低频率",
                    value = if (state.gpuFloorMhz < 0) "系统自动" else "${state.gpuFloorMhz} MHz",
                    icon = YoinSymbols.Speed,
                    showChevron = state.gpuAvailableMhz.isNotEmpty(),
                    onClick = {
                        if (state.gpuAvailableMhz.isNotEmpty()) onOpenGpuPicker()
                        else toast("未读取到 GPU 频率表")
                    },
                )
                val ifpc = state.gpuIfpcEnabled
                if (ifpc != null) {
                    SettingToggleRow(
                        title = "帧间省电 (IFPC)",
                        checked = ifpc,
                        onCheckedChange = { v ->
                            scope.launch {
                                ShashaRepository.setGpuIfpc(v)
                                    .onSuccess { toast(it) }
                                    .onFailure { toast(it.message ?: "切换失败") }
                            }
                        },
                    )
                }
                SettingToggleRow(
                    title = "Wi-Fi 低延迟模式",
                    checked = state.wifiLowLatency,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setWifiLowLatency(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "操作失败") }
                        }
                    },
                )
                SettingValueRow(
                    title = "外接手柄震动",
                    value = "USB HID",
                    icon = YoinSymbols.Gamepad,
                    onClick = { toast("插入 USB 手柄后可触发测试") },
                )
            }
        }
    }
}
