package com.gpo.shashapaw.feature.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gpo.shashapaw.core.bridge.AppNotificationDiag
import com.gpo.shashapaw.core.bridge.AppPolicyEntry
import com.gpo.shashapaw.core.bridge.RefreshTier
import com.gpo.shashapaw.core.bridge.ShashaRepository
import com.gpo.shashapaw.ui.components.ConnectedChoiceGroup
import com.gpo.shashapaw.ui.components.LocalBottomBarInset
import com.gpo.shashapaw.ui.components.PawLargeTopBar
import com.gpo.shashapaw.ui.components.SectionBlock
import com.gpo.shashapaw.ui.components.SettingToggleRow
import com.gpo.shashapaw.ui.components.SettingValueRow
import com.gpo.shashapaw.ui.components.WidthClass
import com.gpo.shashapaw.ui.components.readingWidth
import com.gpo.shashapaw.ui.components.rememberToast
import com.gpo.shashapaw.ui.components.seam.seamText
import com.gpo.shashapaw.ui.components.seam.seamViewport
import com.gpo.shashapaw.ui.theme.ContinuousRoundedCornerShape
import com.gpo.shashapaw.ui.theme.YoinContainerShapes
import com.gpo.shashapaw.ui.theme.YoinMotion
import com.gpo.shashapaw.ui.theme.rememberRichHaptics
import com.gpo.yoin.symbols.YoinSymbols
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private val appIconCache = ConcurrentHashMap<String, ImageBitmap>()

@Composable
fun AppsScreen(
    tier: WidthClass,
    onOpenSettings: () -> Unit,
) {
    val apps by ShashaRepository.apps.collectAsState()
    val system by ShashaRepository.system.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var onlyConfigured by rememberSaveable { mutableStateOf(false) }
    var selectedPkg by rememberSaveable { mutableStateOf(apps.firstOrNull()?.packageName ?: "") }
    var sheetPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var notifDiag by remember { mutableStateOf<AppNotificationDiag?>(null) }
    val scope = rememberCoroutineScope()
    val toast = rememberToast()

    val filtered = remember(apps, query, onlyConfigured) {
        apps.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchesFilter = !onlyConfigured || app.isCustomized
            matchesQuery && matchesFilter
        }
    }
    val selectedApp = apps.firstOrNull { it.packageName == selectedPkg } ?: filtered.firstOrNull()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val bottomInset = LocalBottomBarInset.current
    val contentMax = if (tier == WidthClass.Expanded) 1080.dp else 720.dp

    fun inspectNotifications(pkg: String) {
        scope.launch {
            ShashaRepository.inspectAppNotifications(pkg)
                .onSuccess { notifDiag = it }
                .onFailure { toast(it.message ?: "读取失败") }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            PawLargeTopBar(
                title = "应用策略",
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
                Column(Modifier.weight(0.45f).fillMaxHeight()) {
                    AppFilterHeader(
                        query = query,
                        onQuery = { query = it },
                        onlyConfigured = onlyConfigured,
                        onFilter = { onlyConfigured = it },
                        countText = "${filtered.size} / ${apps.size}",
                    )
                    Spacer(Modifier.height(10.dp))
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().seamViewport(listState),
                        contentPadding = PaddingValues(
                            bottom = innerPadding.calculateBottomPadding() + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            AppListTile(
                                app = app,
                                selected = app.packageName == selectedApp?.packageName,
                                onClick = { selectedPkg = app.packageName },
                            )
                        }
                    }
                }
                val enterSpec = YoinMotion.defaultEffectsSpec<Float>()
                val exitSpec = YoinMotion.fastEffectsSpec<Float>()
                AnimatedContent(
                    targetState = selectedApp,
                    modifier = Modifier.weight(0.55f).fillMaxHeight(),
                    transitionSpec = {
                        fadeIn(enterSpec) togetherWith fadeOut(exitSpec)
                    },
                    label = "appDetailPane",
                ) { app ->
                    if (app != null) {
                        val detailState = rememberLazyListState()
                        LazyColumn(
                            state = detailState,
                            modifier = Modifier.fillMaxSize().seamViewport(detailState),
                            contentPadding = PaddingValues(
                                bottom = innerPadding.calculateBottomPadding() + 24.dp,
                            ),
                        ) {
                            item {
                                AppPolicyPanel(
                                    app = app,
                                    hideRootEnabled = system.hideRoot,
                                    onInspectNotifications = { inspectNotifications(app.packageName) },
                                )
                            }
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Column(Modifier.readingWidth(contentMax)) {
                        AppFilterHeader(
                            query = query,
                            onQuery = { query = it },
                            onlyConfigured = onlyConfigured,
                            onFilter = { onlyConfigured = it },
                            countText = "${filtered.size} / ${apps.size}",
                        )
                    }
                }
                items(filtered, key = { it.packageName }) { app ->
                    Column(Modifier.readingWidth(contentMax)) {
                        AppListTile(
                            app = app,
                            selected = false,
                            onClick = { sheetPkg = app.packageName },
                        )
                    }
                }
            }
        }
    }

    val activeSheetApp = apps.firstOrNull { it.packageName == sheetPkg }
    if (activeSheetApp != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheetPkg = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                AppPolicyPanel(
                    app = activeSheetApp,
                    hideRootEnabled = system.hideRoot,
                    onInspectNotifications = { inspectNotifications(activeSheetApp.packageName) },
                )
            }
        }
    }

    val diag = notifDiag
    if (diag != null) {
        AlertDialog(
            onDismissRequest = { notifDiag = null },
            title = { Text("通知状态诊断") },
            text = { Text("${diag.packageName}\n\n${diag.details}") },
            confirmButton = {
                TextButton(onClick = { notifDiag = null }) { Text("关闭") }
            },
        )
    }
}

@Composable
private fun AppFilterHeader(
    query: String,
    onQuery: (String) -> Unit,
    onlyConfigured: Boolean,
    onFilter: (Boolean) -> Unit,
    countText: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索应用或包名") },
            leadingIcon = { Icon(YoinSymbols.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(YoinSymbols.Close, contentDescription = "清除", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ConnectedChoiceGroup(
                options = listOf(false to "全部", true to "已配置"),
                selected = onlyConfigured,
                onSelect = onFilter,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}

@Composable
private fun AppIconThumb(packageName: String, fallbackLetter: String) {
    val context = LocalContext.current
    var bitmap by remember(packageName) { mutableStateOf(appIconCache[packageName]) }
    LaunchedEffect(packageName) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val drawable = context.packageManager.getApplicationIcon(packageName)
                    drawableToBitmap(drawable, 96).asImageBitmap().also { appIconCache[packageName] = it }
                }.getOrNull()
            }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = Modifier
                .size(38.dp)
                .clip(ContinuousRoundedCornerShape(10.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = fallbackLetter,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    return bmp
}

@Composable
private fun AppListTile(
    app: AppPolicyEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val haptics = rememberRichHaptics()
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = YoinMotion.defaultEffectsSpec(),
        label = "appTileBg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YoinContainerShapes.Card)
            .background(bg)
            .clickable {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconThumb(app.packageName, app.label.take(1))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).seamText()) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (app.refreshTier != RefreshTier.Auto) {
            Text(
                text = app.refreshTier.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AppPolicyPanel(
    app: AppPolicyEntry,
    hideRootEnabled: Boolean,
    onInspectNotifications: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val toast = rememberToast()
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SectionBlock("刷新率") {
            ConnectedChoiceGroup(
                options = RefreshTier.entries.map { it to it.shortLabel },
                selected = app.refreshTier,
                onSelect = { tier ->
                    scope.launch {
                        ShashaRepository.setAppRefreshRate(app.packageName, tier)
                            .onSuccess { toast(it) }
                            .onFailure { toast(it.message ?: "刷新率设置失败") }
                    }
                },
            )
        }
        SectionBlock("运行策略") {
            SettingToggleRow(
                title = "后台保活",
                checked = app.keepAlive,
                onCheckedChange = { v ->
                    scope.launch {
                        ShashaRepository.setAppKeepAlive(app.packageName, v)
                            .onSuccess { toast(it) }
                            .onFailure { toast(it.message ?: "写入失败") }
                    }
                },
                icon = YoinSymbols.Memory,
            )
            SettingToggleRow(
                title = "免 Doze 延迟 (FCM 加白)",
                badge = "防止息屏推迟 NORMAL 优先级推送",
                checked = app.dozeWhitelisted,
                onCheckedChange = { v ->
                    scope.launch {
                        ShashaRepository.setAppDozeWhitelist(app.packageName, v)
                            .onSuccess { toast(it) }
                            .onFailure { toast(it.message ?: "设置失败") }
                    }
                },
                icon = YoinSymbols.Send,
            )
            if (hideRootEnabled) {
                SettingToggleRow(
                    title = "隐藏 Root",
                    checked = app.hideRoot,
                    onCheckedChange = { v ->
                        scope.launch {
                            ShashaRepository.setAppHideRoot(app.packageName, v)
                                .onSuccess { toast(it) }
                                .onFailure { toast(it.message ?: "写入失败") }
                        }
                    },
                )
            }
            SettingValueRow(
                title = "通知状态诊断",
                value = "实时检查",
                icon = YoinSymbols.Info,
                showChevron = true,
                onClick = onInspectNotifications,
            )
        }
    }
}
