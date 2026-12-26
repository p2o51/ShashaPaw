package com.gpo.shashapaw.feature.system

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
import com.gpo.shashapaw.core.bridge.LeftPageMode
import com.gpo.shashapaw.core.bridge.ShashaRepository
import com.gpo.shashapaw.core.bridge.SystemConfigState
import com.gpo.shashapaw.core.bridge.SystemGroup
import com.gpo.shashapaw.ui.components.ConnectedChoiceGroup
import com.gpo.shashapaw.ui.components.ConnectedMultiToggleGroup
import com.gpo.shashapaw.ui.components.LocalBottomBarInset
import com.gpo.shashapaw.ui.components.PawLargeTopBar
import com.gpo.shashapaw.ui.components.SectionBlock
import com.gpo.shashapaw.ui.components.SettingToggleRow
import com.gpo.shashapaw.ui.components.SettingValueRow
import com.gpo.shashapaw.ui.components.WidthClass
import com.gpo.shashapaw.ui.components.readingWidth
import com.gpo.shashapaw.ui.components.seam.seamViewport
import com.gpo.shashapaw.ui.theme.YoinContainerShapes
import com.gpo.shashapaw.ui.theme.YoinMotion
import com.gpo.shashapaw.ui.theme.rememberRichHaptics
import com.gpo.yoin.symbols.YoinSymbols

@Composable
fun SystemScreen(
    tier: WidthClass,
    onOpenSettings: () -> Unit,
) {
    val state by ShashaRepository.system.collectAsState()
    val env by ShashaRepository.env.collectAsState()
    var selectedGroup by rememberSaveable { mutableStateOf(SystemGroup.Launcher) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val bottomInset = LocalBottomBarInset.current
    val contentMax = if (tier == WidthClass.Expanded) 1080.dp else 720.dp

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            PawLargeTopBar(
                title = "系统与 Google",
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
                SystemMasterList(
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
                    label = "systemDetailPane",
                ) { group ->
                    val detailState = rememberLazyListState()
                    LazyColumn(
                        state = detailState,
                        modifier = Modifier.fillMaxSize().seamViewport(detailState),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        item {
                            SystemGroupDetail(group = group, state = state, geoTz = env.activeGeoTz, firstTopPadding = 0.dp)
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
                SystemGroup.entries.forEach { group ->
                    item(key = group.name) {
                        Column(Modifier.readingWidth(contentMax)) {
                            SystemGroupDetail(group = group, state = state, geoTz = env.activeGeoTz)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemMasterList(
    selected: SystemGroup,
    onSelect: (SystemGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberRichHaptics()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SystemGroup.entries.forEach { group ->
            val active = group == selected
            val bg by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                animationSpec = YoinMotion.defaultEffectsSpec(),
                label = "sysMasterBg",
            )
            val titleColor by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                animationSpec = YoinMotion.defaultEffectsSpec(),
                label = "sysMasterFg",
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
private fun SystemGroupDetail(
    group: SystemGroup,
    state: SystemConfigState,
    geoTz: String,
    firstTopPadding: androidx.compose.ui.unit.Dp = 20.dp,
) {
    when (group) {
        SystemGroup.Launcher -> {
            SectionBlock("桌面与负一屏", topPadding = firstTopPadding) {
                ConnectedChoiceGroup(
                    options = LeftPageMode.entries.map { it to it.label },
                    selected = state.leftPage,
                    onSelect = { mode -> ShashaRepository.updateSystem { it.copy(leftPage = mode) } },
                )
                SettingToggleRow(
                    title = "负一屏添加应用小组件",
                    checked = state.panelWidgets,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(panelWidgets = v) } },
                )
                SettingToggleRow(
                    title = "平板桌面网格",
                    badge = "最高 10×6",
                    checked = state.tabletGrid,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(tabletGrid = v) } },
                )
                SettingToggleRow(
                    title = "任务栏应用搜索图标",
                    checked = state.dockSearchIcon,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(dockSearchIcon = v) } },
                )
            }
        }

        SystemGroup.GoogleGlobal -> {
            SectionBlock("Google 与国行解除", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "Circle to Search",
                    badge = "画圈搜索",
                    checked = state.circleToSearch,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(circleToSearch = v) } },
                    icon = YoinSymbols.Search,
                )
                SettingToggleRow(
                    title = "唤醒语音助手",
                    badge = "底角斜滑 / 息屏唤醒",
                    checked = state.wakeVoice,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(wakeVoice = v) } },
                )
                SettingToggleRow(
                    title = "保护 Google 应用",
                    checked = state.protectGoogleApps,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(protectGoogleApps = v) } },
                )
                SettingToggleRow(
                    title = "向应用声明为国际版",
                    badge = "Quick Share / 相册 Lens / 侧边栏翻译",
                    checked = state.spoofGlobal,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(spoofGlobal = v) } },
                )
                SettingToggleRow(
                    title = "设置首页显示 Google 服务",
                    checked = state.googleSettingsEntry,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(googleSettingsEntry = v) } },
                )
                SettingValueRow(
                    title = "海外地理自动时区",
                    value = geoTz,
                    icon = YoinSymbols.LightMode,
                    showChevron = true,
                )
                SettingValueRow(
                    title = "Google 服务快捷入口",
                    value = "语音 / Lens / 查找设备",
                    icon = YoinSymbols.Launch,
                    showChevron = true,
                )
            }
        }

        SystemGroup.DefaultApps -> {
            SectionBlock("默认应用接管", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "默认浏览器打开链接",
                    checked = state.defaultBrowser,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(defaultBrowser = v) } },
                )
                SettingToggleRow(
                    title = "Google Play 打开应用链接",
                    checked = state.googlePlayMarket,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(googlePlayMarket = v) } },
                )
                SettingToggleRow(
                    title = "Android 原生文件选择器",
                    checked = state.nativeFilePicker,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(nativeFilePicker = v) } },
                    icon = YoinSymbols.Folder,
                )
            }
        }

        SystemGroup.BackgroundSecurity -> {
            SectionBlock("内存与后台", topPadding = firstTopPadding) {
                ConnectedMultiToggleGroup(
                    items = listOf(
                        Triple("推送唤醒", state.pushWakeClosedApps) { v ->
                            ShashaRepository.updateSystem { it.copy(pushWakeClosedApps = v) }
                        },
                        Triple("放宽清理", state.relaxMemoryTrim) { v ->
                            ShashaRepository.updateSystem { it.copy(relaxMemoryTrim = v) }
                        },
                        Triple("保留服务", state.keepServicesClearAll) { v ->
                            ShashaRepository.updateSystem { it.copy(keepServicesClearAll = v) }
                        },
                    ),
                )
            }
            SectionBlock("隐私与系统策略") {
                SettingToggleRow(
                    title = "隐藏 Root",
                    checked = state.hideRoot,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(hideRoot = v) } },
                )
                SettingToggleRow(
                    title = "屏蔽系统更新",
                    checked = state.blockOta,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(blockOta = v) } },
                )
                SettingToggleRow(
                    title = "受信任 Wi-Fi 免密解锁",
                    checked = state.trustedWifiUnlock,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(trustedWifiUnlock = v) } },
                )
                SettingToggleRow(
                    title = "主题商店解除限制",
                    checked = state.themeStoreUnlock,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(themeStoreUnlock = v) } },
                )
            }
        }

        SystemGroup.LocaleBackup -> {
            SectionBlock("入口与国际化", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "在系统设置中显示入口",
                    checked = state.settingsEntry,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(settingsEntry = v) } },
                )
                SettingToggleRow(
                    title = "韩语补全",
                    badge = "中文环境保持关闭",
                    checked = state.koreanOverlay,
                    onCheckedChange = { v -> ShashaRepository.updateSystem { it.copy(koreanOverlay = v) } },
                    icon = YoinSymbols.Translate,
                )
            }
        }
    }
}
