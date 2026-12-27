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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.core.bridge.CleanCategory
import com.gpo.shashapaw.core.bridge.LeftPageMode
import com.gpo.shashapaw.core.bridge.ShashaRepository
import com.gpo.shashapaw.navigation.MainTab
import com.gpo.shashapaw.ui.components.ConnectedChoiceGroup
import com.gpo.shashapaw.ui.components.LocalBottomBarInset
import com.gpo.shashapaw.ui.components.MetricCell
import com.gpo.shashapaw.ui.components.PawLargeTopBar
import com.gpo.shashapaw.ui.components.QuickActionTile
import com.gpo.shashapaw.ui.components.SectionBlock
import com.gpo.shashapaw.ui.components.SettingToggleRow
import com.gpo.shashapaw.ui.components.SettingValueRow
import com.gpo.shashapaw.ui.components.WidthClass
import com.gpo.shashapaw.ui.components.readingWidth
import com.gpo.shashapaw.ui.components.rememberToast
import com.gpo.shashapaw.ui.components.seam.seamGraphic
import com.gpo.shashapaw.ui.components.seam.seamText
import com.gpo.shashapaw.ui.components.seam.seamViewport
import com.gpo.shashapaw.ui.theme.ContinuousRoundedCornerShape
import com.gpo.yoin.symbols.YoinSymbols
import kotlinx.coroutines.launch

@Composable
fun OverviewScreen(
    tier: WidthClass,
    onNavigateTab: (MainTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val env by ShashaRepository.env.collectAsState()
    val system by ShashaRepository.system.collectAsState()
    val hardware by ShashaRepository.hardware.collectAsState()
    val apps by ShashaRepository.apps.collectAsState()
    val clean by ShashaRepository.clean.collectAsState()
    val push by ShashaRepository.push.collectAsState()
    val toast = rememberToast()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val bottomInset = LocalBottomBarInset.current
    val contentMax = if (tier == WidthClass.Expanded) 1040.dp else 720.dp
    var confirmSoftReboot by remember { mutableStateOf(false) }
    var confirmCleanCategory by remember { mutableStateOf<CleanCategory?>(null) }

    val discoverLabel = when (env.discoverStatus) {
        "attached" -> "已接入"
        "google" -> "等待中"
        "stock" -> "原厂"
        else -> if (system.leftPage == LeftPageMode.None) "已关闭" else "原厂"
    }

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
                    if (env.loading) {
                        LoadingIndicator(Modifier.size(28.dp).padding(end = 6.dp))
                    } else {
                        IconButton(onClick = {
                            scope.launch {
                                ShashaRepository.refreshAll(context)
                                    .onSuccess { toast("已刷新设备状态") }
                                    .onFailure { toast(it.message ?: "刷新失败") }
                            }
                        }) {
                            Icon(YoinSymbols.Refresh, contentDescription = "刷新")
                        }
                    }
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
                bottom = innerPadding.calculateBottomPadding() + bottomInset + 24.dp,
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
                                discoverText = discoverLabel,
                                onSoftReboot = { confirmSoftReboot = true },
                                modifier = Modifier.weight(1.15f),
                            )
                            QuickActionsGrid(
                                wifiLowLatency = hardware.wifiLowLatency,
                                onToggleWifi = {
                                    scope.launch {
                                        ShashaRepository.setWifiLowLatency(!hardware.wifiLowLatency)
                                            .onSuccess { toast(it) }
                                            .onFailure { toast(it.message ?: "操作失败") }
                                    }
                                },
                                onRestartLauncher = {
                                    scope.launch {
                                        ShashaRepository.restartLauncher()
                                            .onSuccess { toast(it) }
                                            .onFailure { toast(it.message ?: "操作失败") }
                                    }
                                },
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
                            discoverText = discoverLabel,
                            onSoftReboot = { confirmSoftReboot = true },
                        )
                        Spacer(Modifier.height(12.dp))
                        QuickActionsGrid(
                            wifiLowLatency = hardware.wifiLowLatency,
                            onToggleWifi = {
                                scope.launch {
                                    ShashaRepository.setWifiLowLatency(!hardware.wifiLowLatency)
                                        .onSuccess { toast(it) }
                                        .onFailure { toast(it.message ?: "操作失败") }
                                }
                            },
                            onRestartLauncher = {
                                scope.launch {
                                    ShashaRepository.restartLauncher()
                                        .onSuccess { toast(it) }
                                        .onFailure { toast(it.message ?: "操作失败") }
                                }
                            },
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
                            onSelect = { mode ->
                                scope.launch {
                                    ShashaRepository.setLeftPage(mode)
                                        .onSuccess { toast(it) }
                                        .onFailure { toast(it.message ?: "切换失败") }
                                }
                            },
                        )
                        SettingValueRow(
                            title = "接入状态",
                            value = discoverLabel,
                            icon = YoinSymbols.Sparkle,
                            showChevron = true,
                            onClick = { onNavigateTab(MainTab.System) },
                        )
                    }
                }
            }

            item {
                Column(Modifier.readingWidth(contentMax)) {
                    SectionBlock("通知与推送") {
                        SettingToggleRow(
                            title = "隐藏「开发者选项已开启」通知",
                            badge = "保留 USB 调试 · 开机自动保持",
                            checked = system.hideDevNotification,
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
                            badge = if (system.shashaHookActive) "实时生效" else "需在 Vector 启用 ShashaPaw",
                            checked = system.monoNotifIcon,
                            onCheckedChange = { v ->
                                scope.launch {
                                    ShashaRepository.setMonoNotifIcon(v)
                                        .onSuccess { toast(it) }
                                        .onFailure { toast(it.message ?: "操作失败") }
                                }
                            },
                            icon = YoinSymbols.Sparkle,
                        )
                        SettingValueRow(
                            title = "FCM 推送与睡眠防断网",
                            value = when {
                                !env.rootGranted -> "需 Root"
                                push.deepSleepNetCut -> "睡眠会断网"
                                push.fcmConnected -> "已加固 · 在线"
                                else -> "已加固"
                            },
                            icon = YoinSymbols.Send,
                            showChevron = true,
                            onClick = { onNavigateTab(MainTab.System) },
                        )
                    }
                }
            }

            item {
                Column(Modifier.readingWidth(contentMax)) {
                    val adsActive = clean.activeCount(CleanCategory.Ads)
                    val adsTotal = clean.detected(CleanCategory.Ads).size
                    val loanActive = clean.activeCount(CleanCategory.LoanBloat)
                    val loanTotal = clean.detected(CleanCategory.LoanBloat).size
                    SectionBlock("净化与去广告") {
                        SettingValueRow(
                            title = "一键关闭系统广告",
                            value = when {
                                !env.rootGranted -> "需 Root"
                                adsActive == 0 && clean.adSettingsApplied -> "已全净"
                                adsActive > 0 -> "待关闭 $adsActive/$adsTotal 项"
                                else -> "待关闭追踪"
                            },
                            icon = YoinSymbols.VisibilityOff,
                            showChevron = true,
                            onClick = { confirmCleanCategory = CleanCategory.Ads },
                        )
                        SettingValueRow(
                            title = "一键禁用小额贷与预装",
                            value = when {
                                !env.rootGranted -> "需 Root"
                                loanTotal == 0 -> "本机未检测到"
                                loanActive == 0 -> "已全禁 ($loanTotal)"
                                else -> "待禁用 $loanActive/$loanTotal 项"
                            },
                            icon = YoinSymbols.Delete,
                            showChevron = true,
                            onClick = { confirmCleanCategory = CleanCategory.LoanBloat },
                        )
                    }
                }
            }

            item {
                Column(Modifier.readingWidth(contentMax)) {
                    val fontMod = env.module("opd2515_font_gsf_harmony")
                    val tzMod = env.module("opd2515_geotz_fix")
                    val l3Mod = env.module("opd2515_widevine_l3")
                    SectionBlock("KernelSU 专属模块") {
                        if (fontMod != null) {
                            SettingToggleRow(
                                title = "Google Sans Flex + 鸿蒙字体",
                                badge = if (fontMod.pendingReboot) "重启生效" else fontMod.version,
                                checked = fontMod.enabled,
                                onCheckedChange = { on ->
                                    scope.launch {
                                        ShashaRepository.toggleKsuModule(fontMod.id, on)
                                            .onSuccess { toast(it) }
                                            .onFailure { toast(it.message ?: "操作失败") }
                                    }
                                },
                                icon = YoinSymbols.Edit,
                            )
                        }
                        if (tzMod != null) {
                            SettingToggleRow(
                                title = "海外地理自动时区",
                                badge = if (tzMod.pendingReboot) "重启生效" else env.activeGeoTz,
                                checked = tzMod.enabled,
                                onCheckedChange = { on ->
                                    scope.launch {
                                        ShashaRepository.toggleKsuModule(tzMod.id, on)
                                            .onSuccess { toast(it) }
                                            .onFailure { toast(it.message ?: "操作失败") }
                                    }
                                },
                                icon = YoinSymbols.LightMode,
                            )
                        }
                        if (l3Mod != null) {
                            SettingToggleRow(
                                title = "Widevine L3 回落",
                                badge = if (l3Mod.pendingReboot) "重启生效" else "当前 ${env.widevineLevel}",
                                checked = l3Mod.enabled,
                                onCheckedChange = { on ->
                                    scope.launch {
                                        ShashaRepository.toggleKsuModule(l3Mod.id, on)
                                            .onSuccess { toast(it) }
                                            .onFailure { toast(it.message ?: "操作失败") }
                                    }
                                },
                                icon = YoinSymbols.MusicNote,
                            )
                        }
                        SettingValueRow(
                            title = "应用策略",
                            value = "${apps.count { it.isCustomized }} 项已配置",
                            icon = YoinSymbols.Library,
                            showChevron = true,
                            onClick = { onNavigateTab(MainTab.Apps) },
                        )
                        SettingValueRow(
                            title = "连续崩溃保护",
                            value = if (env.crashGuardPaused) "已保护暂停" else "就绪",
                            icon = YoinSymbols.Info,
                            showChevron = true,
                            onClick = onOpenSettings,
                        )
                    }
                }
            }
        }
    }

    val cleanCat = confirmCleanCategory
    if (cleanCat != null) {
        val detected = clean.detected(cleanCat)
        val active = detected.filter { it.enabled }
        val disabled = detected.filter { !it.enabled }
        val bodyText = buildString {
            appendLine(cleanCat.summary)
            if (detected.isNotEmpty()) {
                appendLine()
                appendLine("本机检测到 ${detected.size} 项（运行中 ${active.size}，已禁用 ${disabled.size}）：")
                detected.take(10).forEach { item ->
                    val status = if (item.enabled) "运行中" else "已禁用"
                    appendLine("• ${item.label}（$status）")
                }
                if (detected.size > 10) appendLine("……共 ${detected.size} 项，可在「系统 → 净化与去广告」逐项开关。")
            } else {
                appendLine()
                append("本机未检测到该类预装包${if (cleanCat == CleanCategory.Ads) "，仍可一键写入关闭系统广告/OAID追踪设置" else ""}。")
            }
        }
        AlertDialog(
            onDismissRequest = { confirmCleanCategory = null },
            title = { Text(if (cleanCat == CleanCategory.Ads) "一键关闭系统广告" else "一键禁用小额贷与预装") },
            text = { Text(bodyText) },
            confirmButton = {
                Button(onClick = {
                    confirmCleanCategory = null
                    scope.launch {
                        val res = if (cleanCat == CleanCategory.Ads) {
                            ShashaRepository.applyAdClean(disable = true)
                        } else {
                            ShashaRepository.applyLoanBloatClean(disable = true)
                        }
                        res.onSuccess { toast(it) }
                            .onFailure { toast(it.message ?: "执行失败") }
                    }
                }) {
                    Text(if (cleanCat == CleanCategory.Ads) "一键关闭" else "一键禁用")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (disabled.isNotEmpty() || (cleanCat == CleanCategory.Ads && clean.adSettingsApplied)) {
                        TextButton(onClick = {
                            confirmCleanCategory = null
                            scope.launch {
                                val res = if (cleanCat == CleanCategory.Ads) {
                                    ShashaRepository.applyAdClean(disable = false)
                                } else {
                                    ShashaRepository.applyLoanBloatClean(disable = false)
                                }
                                res.onSuccess { toast(it) }
                                    .onFailure { toast(it.message ?: "恢复失败") }
                            }
                        }) {
                            Text("一键恢复")
                        }
                    }
                    TextButton(onClick = { confirmCleanCategory = null }) {
                        Text("取消")
                    }
                }
            },
        )
    }

    if (confirmSoftReboot) {
        AlertDialog(
            onDismissRequest = { confirmSoftReboot = false },
            title = { Text("执行软重启") },
            text = { Text("仅重启 Android 框架与系统服务，保留内核与 Root。未保存的应用内容会丢失。") },
            confirmButton = {
                Button(onClick = {
                    confirmSoftReboot = false
                    scope.launch {
                        ShashaRepository.softReboot(context)
                            .onSuccess { toast(it) }
                            .onFailure { toast(it.message ?: "软重启失败") }
                    }
                }) {
                    Text("软重启")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSoftReboot = false }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun DeviceHeroCard(
    model: String,
    build: String,
    ksu: String,
    widevine: String,
    discoverText: String,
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
            Column(Modifier.weight(1f).seamText()) {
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
                value = discoverText,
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
