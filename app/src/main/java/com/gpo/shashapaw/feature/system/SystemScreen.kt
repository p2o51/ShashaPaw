package com.gpo.shashapaw.feature.system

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.gpo.shashapaw.core.bridge.CleanCategory
import com.gpo.shashapaw.core.bridge.LeftPageMode
import com.gpo.shashapaw.core.bridge.PushHealthState
import com.gpo.shashapaw.core.bridge.ShashaRepository
import com.gpo.shashapaw.core.bridge.SystemCleanState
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
import com.gpo.shashapaw.ui.components.rememberToast
import com.gpo.shashapaw.ui.components.seam.seamViewport
import com.gpo.shashapaw.ui.theme.YoinContainerShapes
import com.gpo.shashapaw.ui.theme.YoinMotion
import com.gpo.shashapaw.ui.theme.rememberRichHaptics
import com.gpo.yoin.symbols.YoinSymbols
import kotlinx.coroutines.launch

@Composable
fun SystemScreen(
    tier: WidthClass,
    onOpenSettings: () -> Unit,
) {
    val state by ShashaRepository.system.collectAsState()
    val env by ShashaRepository.env.collectAsState()
    val clean by ShashaRepository.clean.collectAsState()
    val push by ShashaRepository.push.collectAsState()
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
                        contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 24.dp),
                    ) {
                        item {
                            SystemGroupDetail(
                                group = group,
                                state = state,
                                clean = clean,
                                push = push,
                                geoTz = env.activeGeoTz,
                                firstTopPadding = 0.dp,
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
                SystemGroup.entries.forEach { group ->
                    item(key = group.name) {
                        Column(Modifier.readingWidth(contentMax)) {
                            SystemGroupDetail(group = group, state = state, clean = clean, push = push, geoTz = env.activeGeoTz)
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
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
    clean: SystemCleanState,
    push: PushHealthState,
    geoTz: String,
    firstTopPadding: Dp = 20.dp,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toast = rememberToast()

    fun toggleProp(
        prop: String,
        value: Boolean,
        emptyOnOff: Boolean = true,
        restartPkg: String? = null,
        extra: String? = null,
        hint: String = "已更新",
        applyLocal: (SystemConfigState, Boolean) -> SystemConfigState,
    ) {
        val prev = !value
        scope.launch {
            ShashaRepository.setPropSwitch(
                prop = prop,
                enabled = value,
                emptyOnOff = emptyOnOff,
                restartPackage = restartPkg,
                extraCommand = extra,
                optimistic = { ShashaRepository.updateSystemLocal { applyLocal(it, value) } },
                rollback = { ShashaRepository.updateSystemLocal { applyLocal(it, prev) } },
            ).onSuccess { toast(hint) }
                .onFailure { toast(it.message ?: "写入失败") }
        }
    }

    when (group) {
        SystemGroup.Launcher -> {
            SectionBlock("桌面与负一屏", topPadding = firstTopPadding) {
                ConnectedChoiceGroup(
                    options = LeftPageMode.entries.map { it to it.label },
                    selected = state.leftPage,
                    onSelect = { mode ->
                        scope.launch {
                            ShashaRepository.setLeftPage(mode)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "切换失败") }
                        }
                    },
                )
                SettingToggleRow(
                    title = "负一屏添加应用小组件",
                    checked = state.panelWidgets,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.widgets", v, restartPkg = "com.coloros.assistantscreen", hint = "已更新并重启负一屏") { s, x ->
                            s.copy(panelWidgets = x)
                        }
                    },
                )
                SettingToggleRow(
                    title = "平板桌面网格",
                    badge = "最高 10×6",
                    checked = state.tabletGrid,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.grid", v, restartPkg = "com.android.launcher", hint = "已更新并重启桌面") { s, x ->
                            s.copy(tabletGrid = x)
                        }
                    },
                )
                SettingToggleRow(
                    title = "任务栏应用搜索图标",
                    checked = state.dockSearchIcon,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setDockSearchIcon(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "写入失败") }
                        }
                    },
                )
            }
        }

        SystemGroup.NotificationsPush -> {
            SectionBlock("状态栏与系统通知", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "隐藏「开发者选项已开启」通知",
                    badge = "保留 USB 调试 · 重启持久",
                    checked = state.hideDevNotification,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setHideDevNotification(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "操作失败") }
                        }
                    },
                    icon = YoinSymbols.VisibilityOff,
                )
                SettingToggleRow(
                    title = "通知栏单色小图标 (Monochrome)",
                    badge = if (state.shashaHookActive) {
                        "Vector Hook 已就绪 · 实时生效"
                    } else {
                        "需在 Vector 勾选 ShashaPaw（系统框架）并软重启一次"
                    },
                    checked = state.monoNotifIcon,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setMonoNotifIcon(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "操作失败") }
                        }
                    },
                    icon = YoinSymbols.Sparkle,
                )
                SettingToggleRow(
                    title = "隐藏未适配单色的彩色状态栏图标",
                    badge = if (state.shashaSysuiHookActive) {
                        "仅隐藏顶栏彩色图标 · 下拉通知正常保留"
                    } else {
                        "需在 Vector 勾选「系统界面」并软重启一次"
                    },
                    checked = state.hideColorSbIcon,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setHideColorSbIcon(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "操作失败") }
                        }
                    },
                    icon = YoinSymbols.VisibilityOff,
                )
            }
            SectionBlock("FCM 与 OPPO 推送稳定性") {
                val fcmSummary = when {
                    push.fcmConnected && push.fcmHeartbeatSec > 0 -> "已连接 · 心跳 ${push.fcmHeartbeatSec}s"
                    push.fcmConnected -> "已连接"
                    else -> "未连接"
                }
                SettingValueRow(
                    title = "Google FCM 长连接",
                    value = fcmSummary,
                    icon = YoinSymbols.Refresh,
                    showChevron = true,
                    onClick = {
                        scope.launch {
                            ShashaRepository.triggerFcmHeartbeat()
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "唤醒失败") }
                        }
                    },
                )
                SettingValueRow(
                    title = "OPPO 原生推送 (MCS)",
                    value = if (push.mcsAlive) "运行中" else "未运行",
                    icon = YoinSymbols.Info,
                )
                if (push.fcmMaxOutageSec >= 60) {
                    val mins = push.fcmMaxOutageSec / 60
                    val label = if (mins >= 60) "${mins / 60} 小时 ${mins % 60} 分" else "$mins 分钟"
                    SettingValueRow(
                        title = "近期最长断连",
                        value = "$label (${push.fcmOutageReason.ifBlank { "NET" }})",
                        icon = YoinSymbols.Error,
                    )
                }
                SettingToggleRow(
                    title = "禁止睡眠待机断网",
                    badge = "防 ColorOS 息屏切断 FCM 网络 · 保留 GMS/MCS 白名单",
                    checked = !push.deepSleepNetCut,
                    onCheckedChange = { keepAlive ->
                        scope.launch {
                            ShashaRepository.setDeepSleepNetCut(keepAlive)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "设置失败") }
                        }
                    },
                )
                SettingValueRow(
                    title = "立即发送 FCM 心跳",
                    value = "立刻唤醒",
                    icon = YoinSymbols.Send,
                    showChevron = true,
                    onClick = {
                        scope.launch {
                            ShashaRepository.triggerFcmHeartbeat()
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "唤醒失败") }
                        }
                    },
                )
            }
        }

        SystemGroup.GoogleGlobal -> {
            SectionBlock("Google 与国行解除", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "Circle to Search",
                    badge = "画圈搜索（开启需软重启）",
                    checked = state.circleToSearch,
                    onCheckedChange = { v ->
                        val opMode = if (v) "allow" else "default"
                        toggleProp(
                            prop = "persist.spectrum.google.cts",
                            value = v,
                            emptyOnOff = false,
                            extra = "cmd appops set com.google.android.googlequicksearchbox SYSTEM_APPLICATION_OVERLAY $opMode",
                            hint = if (v) "已开启，软重启生效" else "已关闭",
                        ) { s, x -> s.copy(circleToSearch = x) }
                    },
                    icon = YoinSymbols.Search,
                )
                SettingToggleRow(
                    title = "底角斜滑唤醒助手",
                    checked = state.cornerAssist,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.google.cornerassist", v, emptyOnOff = false, hint = "已更新（软重启生效）") { s, x ->
                            s.copy(cornerAssist = x)
                        }
                    },
                )
                SettingToggleRow(
                    title = "长按电源键唤起助手",
                    checked = state.powerKeyAssist,
                    onCheckedChange = { v ->
                        val extra = if (v) "settings put secure speech_assist_power_wakeup 1" else null
                        toggleProp("persist.spectrum.google.powerkey", v, emptyOnOff = false, extra = extra, hint = "已更新（软重启生效）") { s, x ->
                            s.copy(powerKeyAssist = x)
                        }
                    },
                )
                SettingToggleRow(
                    title = "保护 Google 应用",
                    checked = state.protectGoogleApps,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.google.guard", v, emptyOnOff = false) { s, x -> s.copy(protectGoogleApps = x) }
                    },
                )
                SettingToggleRow(
                    title = "向应用声明为国际版",
                    badge = "Quick Share / 相册 Lens / 侧边栏翻译",
                    checked = state.spoofGlobal,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.google.global", v, emptyOnOff = false, hint = "已更新（软重启生效）") { s, x ->
                            s.copy(spoofGlobal = x)
                        }
                    },
                )
                SettingToggleRow(
                    title = "设置首页显示 Google 服务",
                    checked = state.googleSettingsEntry,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.google.homepage", v, emptyOnOff = false, restartPkg = "com.android.settings", hint = "已更新并重启设置") { s, x ->
                            s.copy(googleSettingsEntry = x)
                        }
                    },
                )
                SettingValueRow(
                    title = "海外地理自动时区",
                    value = geoTz,
                    icon = YoinSymbols.LightMode,
                    showChevron = true,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                )
                SettingValueRow(
                    title = "默认语音助手设置",
                    value = "打开系统页",
                    icon = YoinSymbols.Launch,
                    showChevron = true,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                )
            }
        }

        SystemGroup.Purify -> {
            val adsItems = clean.detected(CleanCategory.Ads)
            val loanItems = clean.detected(CleanCategory.LoanBloat)
            SectionBlock("一键净化", topPadding = firstTopPadding) {
                SettingValueRow(
                    title = "一键关闭系统广告",
                    value = if (clean.activeCount(CleanCategory.Ads) == 0 && clean.adSettingsApplied) {
                        "已全净"
                    } else {
                        "执行"
                    },
                    icon = YoinSymbols.VisibilityOff,
                    showChevron = true,
                    onClick = {
                        scope.launch {
                            ShashaRepository.applyAdClean(disable = true)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "执行失败") }
                        }
                    },
                )
                SettingValueRow(
                    title = "一键禁用小额贷与预装",
                    value = when {
                        loanItems.isEmpty() -> "未检测到"
                        clean.activeCount(CleanCategory.LoanBloat) == 0 -> "已全禁"
                        else -> "禁用 ${clean.activeCount(CleanCategory.LoanBloat)} 项"
                    },
                    icon = YoinSymbols.Delete,
                    showChevron = true,
                    onClick = {
                        scope.launch {
                            ShashaRepository.applyLoanBloatClean(disable = true)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "执行失败") }
                        }
                    },
                )
                if (clean.disabledCount(CleanCategory.Ads) > 0 || clean.disabledCount(CleanCategory.LoanBloat) > 0) {
                    SettingValueRow(
                        title = "一键恢复全部已禁用组件",
                        value = "恢复 ${clean.disabledCount(CleanCategory.Ads) + clean.disabledCount(CleanCategory.LoanBloat)} 项",
                        icon = YoinSymbols.Refresh,
                        showChevron = true,
                        onClick = {
                            scope.launch {
                                val r1 = ShashaRepository.applyAdClean(disable = false)
                                val r2 = ShashaRepository.applyLoanBloatClean(disable = false)
                                if (r1.isSuccess && r2.isSuccess) {
                                    toast("已恢复全部广告与预装组件")
                                } else {
                                    toast(r1.exceptionOrNull()?.message ?: r2.exceptionOrNull()?.message ?: "恢复失败")
                                }
                            }
                        },
                    )
                }
            }
            if (adsItems.isNotEmpty()) {
                SectionBlock("本机广告与追踪组件（保留 OPPO 推送）") {
                    adsItems.forEach { item ->
                        SettingToggleRow(
                            title = item.label,
                            badge = item.packageName,
                            checked = !item.enabled,
                            onCheckedChange = { disablePkg ->
                                scope.launch {
                                    ShashaRepository.setCleanPackageEnabled(item.packageName, enabled = !disablePkg)
                                        .onSuccess { toast(it) }
                                        .onFailure { toast(it.message ?: "操作失败") }
                                }
                            },
                        )
                    }
                }
            }
            if (loanItems.isNotEmpty()) {
                SectionBlock("本机小额贷与预装推广（开关打开 = 已禁用）") {
                    loanItems.forEach { item ->
                        SettingToggleRow(
                            title = item.label,
                            badge = item.packageName,
                            checked = !item.enabled,
                            onCheckedChange = { disablePkg ->
                                scope.launch {
                                    ShashaRepository.setCleanPackageEnabled(item.packageName, enabled = !disablePkg)
                                        .onSuccess { toast(it) }
                                        .onFailure { toast(it.message ?: "操作失败") }
                                }
                            },
                        )
                    }
                }
            }
        }

        SystemGroup.DefaultApps -> {
            SectionBlock("默认应用接管", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "默认浏览器打开链接",
                    checked = state.defaultBrowser,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.browser", v) { s, x -> s.copy(defaultBrowser = x) }
                    },
                )
                SettingToggleRow(
                    title = "Google Play 打开应用链接",
                    checked = state.googlePlayMarket,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.market", v) { s, x -> s.copy(googlePlayMarket = x) }
                    },
                )
                SettingToggleRow(
                    title = "Android 原生文件选择器",
                    checked = state.nativeFilePicker,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.filepicker", v) { s, x -> s.copy(nativeFilePicker = x) }
                    },
                    icon = YoinSymbols.Folder,
                )
            }
            SectionBlock("浏览器与 WebView 防断网") {
                SettingToggleRow(
                    title = "Chrome / WebView 免墓碑断网",
                    badge = "防 ColorOS HANS BPF 丢包与后台断网 · 与自带浏览器同待遇",
                    checked = state.browserWebViewKeepAlive,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setBrowserWebViewKeepAlive(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "设置失败") }
                        }
                    },
                    icon = YoinSymbols.Sparkle,
                )
                SettingToggleRow(
                    title = "移除国行 114.114.114.114 备用 DNS",
                    badge = "替换 wifi_network_config.xml 为 1.1.1.1 / 8.8.8.8（重启持久）",
                    checked = state.cnFallbackDnsFixed,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setCnFallbackDnsFixed(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "操作失败") }
                        }
                    },
                    icon = YoinSymbols.Refresh,
                )
                val privateDnsOn = state.privateDnsMode == "hostname" && state.privateDnsHost.isNotBlank()
                SettingToggleRow(
                    title = "加密私人 DNS（dns.google）",
                    badge = if (privateDnsOn) {
                        "当前：${state.privateDnsHost} · 绕过 114 DNS 与 UDP:53 拦截"
                    } else {
                        "走 DoH / DoT 加密解析 · 连门户认证 Wi-Fi 时可随时关闭"
                    },
                    checked = privateDnsOn,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setPrivateDnsGoogle(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "设置失败") }
                        }
                    },
                    icon = YoinSymbols.Settings,
                )
                SettingValueRow(
                    title = "实时网络拦截计数",
                    value = "HANS 丢包 ${state.hansDropCount} · AAAA 拦截 ${state.aaaaRejectCount}",
                    icon = YoinSymbols.Info,
                    showChevron = true,
                    onClick = {
                        scope.launch {
                            ShashaRepository.refreshAll(context)
                                .onSuccess { toast("已刷新实时网络诊断") }
                                .onFailure { toast(it.message ?: "刷新失败") }
                        }
                    },
                )
            }
        }

        SystemGroup.BackgroundSecurity -> {
            SectionBlock("内存与后台", topPadding = firstTopPadding) {
                ConnectedMultiToggleGroup(
                    items = listOf(
                        Triple("推送唤醒", state.pushWakeClosedApps) { v ->
                            toggleProp("persist.spectrum.bg.push", v) { s, x -> s.copy(pushWakeClosedApps = x) }
                        },
                        Triple("放宽清理", state.relaxMemoryTrim) { v ->
                            toggleProp("persist.spectrum.bg.relax", v) { s, x -> s.copy(relaxMemoryTrim = x) }
                        },
                        Triple("保留服务", state.keepServicesClearAll) { v ->
                            toggleProp("persist.spectrum.bg.services", v) { s, x -> s.copy(keepServicesClearAll = x) }
                        },
                    ),
                )
            }
            SectionBlock("隐私与系统策略") {
                SettingToggleRow(
                    title = "隐藏 Root",
                    badge = "首次开启需软重启",
                    checked = state.hideRoot,
                    onCheckedChange = { v ->
                        toggleProp(
                            prop = "persist.spectrum.hideroot",
                            value = v,
                            hint = if (v) "已开启隐藏 Root（首次需软重启）" else "已关闭隐藏 Root",
                        ) { s, x -> s.copy(hideRoot = x) }
                    },
                )
                SettingToggleRow(
                    title = "屏蔽系统更新 (OTA)",
                    checked = state.blockOta,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setBlockOta(v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "操作失败") }
                        }
                    },
                )
                SettingValueRow(
                    title = "受信任 Wi-Fi 免密",
                    value = if (state.trustedWifiUnlock) "已登记" else "未设置",
                    showChevron = true,
                    onClick = { toast("可在 Spectrum 或后续版本中登记受信任 Wi-Fi") },
                )
                SettingValueRow(
                    title = "主题商店解除限制",
                    value = if (state.themeStoreUnlock) "已启用" else "未启用",
                    showChevron = true,
                    onClick = { toast("主题商店细项后续展开") },
                )
            }
        }

        SystemGroup.LocaleBackup -> {
            SectionBlock("入口与国际化", topPadding = firstTopPadding) {
                SettingToggleRow(
                    title = "在系统设置中显示入口",
                    checked = state.settingsEntry,
                    onCheckedChange = { v ->
                        toggleProp("persist.spectrum.entry", v, restartPkg = "com.android.settings") { s, x ->
                            s.copy(settingsEntry = x)
                        }
                    },
                )
                SettingValueRow(
                    title = "韩语补全",
                    value = if (state.koreanOverlay) "已开启" else "已关闭",
                    icon = YoinSymbols.Translate,
                    onClick = { toast("中文系统请保持关闭") },
                )
            }
        }
    }
}
