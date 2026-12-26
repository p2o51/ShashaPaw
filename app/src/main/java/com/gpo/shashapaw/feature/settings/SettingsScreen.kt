package com.gpo.shashapaw.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.BuildConfig
import com.gpo.shashapaw.core.bridge.ShashaRepository
import com.gpo.shashapaw.core.debug.CrashLog
import com.gpo.shashapaw.core.settings.AppSettings
import com.gpo.shashapaw.ui.components.ConnectedChoiceGroup
import com.gpo.shashapaw.ui.components.PawLargeTopBar
import com.gpo.shashapaw.ui.components.SectionBlock
import com.gpo.shashapaw.ui.components.SettingToggleRow
import com.gpo.shashapaw.ui.components.SettingValueRow
import com.gpo.shashapaw.ui.components.readingWidth
import com.gpo.shashapaw.ui.components.rememberToast
import com.gpo.shashapaw.ui.components.seam.seamViewport
import com.gpo.shashapaw.ui.theme.ThemeSettings
import com.gpo.yoin.symbols.YoinSymbols

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val toast = rememberToast()
    val themeMode by AppSettings.themeMode.state.collectAsState()
    val dynamicColor by AppSettings.dynamicColor.state.collectAsState()
    val colorStyle by ThemeSettings.colorStyle.state.collectAsState()
    val env by ShashaRepository.env.collectAsState()
    val lastCrash by CrashLog.last.collectAsState()

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val contentMax = 680.dp

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            PawLargeTopBar(
                title = "设置",
                scrollBehavior = scrollBehavior,
                onBack = onBack,
                showBack = true,
                contentMaxWidth = contentMax,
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
                bottom = 32.dp,
                start = 16.dp,
                end = 16.dp,
            ),
        ) {
            item {
                Column(Modifier.readingWidth(contentMax)) {
                    SectionBlock("外观") {
                        ConnectedChoiceGroup(
                            options = listOf(0 to "跟随系统", 1 to "浅色", 2 to "深色"),
                            selected = themeMode,
                            onSelect = { AppSettings.set(AppSettings.themeMode, it) },
                        )
                        SettingToggleRow(
                            title = "壁纸动态取色",
                            checked = dynamicColor,
                            onCheckedChange = { AppSettings.set(AppSettings.dynamicColor, it) },
                        )
                        if (dynamicColor) {
                            ConnectedChoiceGroup(
                                options = listOf(
                                    ThemeSettings.StyleExpressive to "表现力双种子",
                                    ThemeSettings.StyleSystem to "系统配色",
                                ),
                                selected = colorStyle,
                                onSelect = { AppSettings.set(ThemeSettings.colorStyle, it) },
                            )
                        }
                    }

                    SectionBlock("备份与诊断") {
                        SettingValueRow(
                            title = "配置备份与恢复",
                            value = "Spectrum 兼容",
                            icon = YoinSymbols.Storage,
                            showChevron = true,
                            onClick = { toast("Phase 1 接入配置导入/导出") },
                        )
                        SettingValueRow(
                            title = "复制诊断信息",
                            value = "环境 / Hook",
                            icon = YoinSymbols.Copy,
                            onClick = {
                                val diag = buildString {
                                    appendLine("ShashaPaw ${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_HASH})")
                                    appendLine("Device: ${env.model} ${env.buildDisplay} Android ${env.androidVersion}")
                                    appendLine("Root: ${env.ksuVersion} Vector: ${env.vectorActive} Widevine: ${env.widevineLevel}")
                                    appendLine("Discover: ${env.discoverAttached} Font: ${env.activeFontModule} TZ: ${env.activeGeoTz}")
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("ShashaPaw Diagnostics", diag))
                                toast("已复制诊断信息")
                            },
                        )
                        SettingValueRow(
                            title = "崩溃日志",
                            value = if (lastCrash == null) "无记录" else "有记录",
                            icon = YoinSymbols.Code,
                            showChevron = true,
                            onClick = {
                                val text = lastCrash?.text
                                if (text == null) {
                                    toast("暂无崩溃记录")
                                } else {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("ShashaPaw Crash", text))
                                    toast("已复制上次崩溃日志")
                                }
                            },
                        )
                    }

                    SectionBlock("关于") {
                        SettingValueRow(
                            title = "版本",
                            value = "${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_HASH})",
                        )
                        SettingValueRow(
                            title = "开源许可",
                            value = "GPL-3.0-only",
                            icon = YoinSymbols.Info,
                            showChevron = true,
                            onClick = { toast("GPL-3.0-only · 致谢 Spectrum / Yoin / PiliPaw / CronPaw") },
                        )
                    }
                }
            }
        }
    }
}
