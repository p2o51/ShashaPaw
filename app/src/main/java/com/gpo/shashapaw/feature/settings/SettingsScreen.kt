package com.gpo.shashapaw.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.BuildConfig
import com.gpo.shashapaw.core.bridge.DiagnosticsSnapshot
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
import com.gpo.shashapaw.ui.theme.YoinContainerShapes
import com.gpo.yoin.symbols.YoinSymbols
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toast = rememberToast()
    val themeMode by AppSettings.themeMode.state.collectAsState()
    val dynamicColor by AppSettings.dynamicColor.state.collectAsState()
    val colorStyle by ThemeSettings.colorStyle.state.collectAsState()
    val env by ShashaRepository.env.collectAsState()
    val lastCrash by CrashLog.last.collectAsState()
    var diagDialog by remember { mutableStateOf<DiagnosticsSnapshot?>(null) }
    var showLicense by remember { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val contentMax = 680.dp

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        toast("已复制到剪贴板")
    }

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
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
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

                    SectionBlock("诊断与日志") {
                        SettingValueRow(
                            title = "查看实时诊断报告",
                            value = if (env.rootGranted) "挂载 / Vector" else "需 Root",
                            icon = YoinSymbols.Code,
                            showChevron = true,
                            onClick = {
                                scope.launch {
                                    ShashaRepository.loadDiagnostics()
                                        .onSuccess { diagDialog = it }
                                        .onFailure { toast(it.message ?: "读取失败") }
                                }
                            },
                        )
                        SettingValueRow(
                            title = "一键复制诊断信息",
                            value = "环境与模块",
                            icon = YoinSymbols.Copy,
                            onClick = {
                                scope.launch {
                                    ShashaRepository.loadDiagnostics().onSuccess { snap ->
                                        val full = buildString {
                                            appendLine("ShashaPaw ${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_HASH})")
                                            appendLine(snap.summary)
                                            appendLine("\n[Mounts]\n${snap.mounts}")
                                            appendLine("\n[Vector]\n${snap.vectorLogTail}")
                                        }
                                        copyText("ShashaPaw Diagnostics", full)
                                    }
                                }
                            },
                        )
                        SettingValueRow(
                            title = "崩溃日志",
                            value = if (lastCrash == null) "无记录" else "有记录",
                            icon = YoinSymbols.Info,
                            showChevron = true,
                            onClick = {
                                val text = lastCrash?.text
                                if (text == null) toast("暂无崩溃记录")
                                else copyText("ShashaPaw Crash", text)
                            },
                        )
                    }

                    SectionBlock("关于") {
                        SettingValueRow(
                            title = "版本",
                            value = "${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_HASH})",
                        )
                        SettingValueRow(
                            title = "开源许可与致谢",
                            value = "GPL-3.0-only",
                            icon = YoinSymbols.Info,
                            showChevron = true,
                            onClick = { showLicense = true },
                        )
                    }
                }
            }
        }
    }

    val snap = diagDialog
    if (snap != null) {
        AlertDialog(
            onDismissRequest = { diagDialog = null },
            title = { Text("实时诊断报告") },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(snap.summary, style = MaterialTheme.typography.bodySmall)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(YoinContainerShapes.Card)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = snap.vectorLogTail,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val full = "${snap.summary}\n\n[Mounts]\n${snap.mounts}\n\n[Vector]\n${snap.vectorLogTail}"
                    copyText("ShashaPaw Diagnostics", full)
                    diagDialog = null
                }) { Text("复制全部") }
            },
            dismissButton = {
                TextButton(onClick = { diagDialog = null }) { Text("关闭") }
            },
        )
    }

    if (showLicense) {
        AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text("开源许可与致谢") },
            text = {
                Text(
                    "ShashaPaw 采用 GNU GPL-3.0-only 开源许可。\n\n" +
                        "设计语言与 Paw kit：Yoin、PiliPaw、CronPaw、yoin-symbols。\n" +
                        "底层系统控制模型与软重启脚本参考并致谢：Spectrum (GPL-3.0-only)、Ember (GPL-3.0-only)、Coogle (GPL-3.0)、ColorCTS (MIT)。",
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) { Text("确定") }
            },
        )
    }
}
