package com.gpo.shashapaw.core.bridge

import android.content.Context
import android.content.Intent
import android.media.MediaDrm
import android.os.Build
import com.gpo.shashapaw.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * Live ColorOS 17 / KernelSU / Spectrum-compatible system repository.
 * Preview composables still get clean initial defaults without executing `su`.
 */
object ShashaRepository {
    private const val OPLUS_FRAMEWORK_SHA256 =
        "823ce79962ef81ba2599fa48be97322e2f917a0c36a3735f85874cbdb685546a"
    private val WIDEVINE_UUID = UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed")

    private val _env = MutableStateFlow(
        DeviceEnvironment(
            model = Build.MODEL.ifBlank { "OPD2515" },
            buildDisplay = Build.DISPLAY.ifBlank { "17.0.1.201 (CN01)" },
            androidVersion = Build.VERSION.RELEASE.ifBlank { "17" },
            rootGranted = false,
            ksuVersion = "检测中",
            vectorActive = false,
            widevineLevel = "…",
            discoverStatus = "unknown",
            crashGuardPaused = false,
            activeGeoTz = "…",
            modules = listOf(
                KsuModuleState("opd2515_font_gsf_harmony", "Google Sans Flex + 鸿蒙 2.040", "v1.0", true),
                KsuModuleState("opd2515_geotz_fix", "海外地理自动时区", "v1.0", true),
                KsuModuleState("opd2515_widevine_l3", "Widevine L3 回落", "v1.0", true),
            ),
        ),
    )
    val env: StateFlow<DeviceEnvironment> = _env.asStateFlow()

    private val _system = MutableStateFlow(SystemConfigState())
    val system: StateFlow<SystemConfigState> = _system.asStateFlow()

    private val _hardware = MutableStateFlow(HardwareConfigState())
    val hardware: StateFlow<HardwareConfigState> = _hardware.asStateFlow()

    private val _apps = MutableStateFlow(
        listOf(
            AppPolicyEntry("com.gpo.yoin", "Yoin", RefreshTier.Hz144, keepAlive = true),
            AppPolicyEntry("com.gpo.pilipala", "PiliPaw", RefreshTier.Hz120),
            AppPolicyEntry("com.gpo.cronpaw", "CronPaw", RefreshTier.Auto, keepAlive = true),
            AppPolicyEntry("com.apple.android.music", "Apple Music", RefreshTier.Auto),
            AppPolicyEntry("com.google.android.googlequicksearchbox", "Google", RefreshTier.Auto, keepAlive = true),
        ),
    )
    val apps: StateFlow<List<AppPolicyEntry>> = _apps.asStateFlow()

    private val _clean = MutableStateFlow(SystemCleanState())
    val clean: StateFlow<SystemCleanState> = _clean.asStateFlow()

    private val _push = MutableStateFlow(PushHealthState())
    val push: StateFlow<PushHealthState> = _push.asStateFlow()

    private val cleanCatalog: List<Triple<String, String, CleanCategory>> = listOf(
        // 系统广告与追踪（明确排除 com.heytap.mcs，绝不破坏 OPPO 原生推送）
        Triple("com.opos.ads", "OPPO 广告服务", CleanCategory.Ads),
        Triple("com.oplus.commercial", "欧加商业化服务", CleanCategory.Ads),
        Triple("com.heytap.pictorial", "乐划锁屏广告", CleanCategory.Ads),
        Triple("com.oplus.statistics.rom", "系统遥测上报", CleanCategory.Ads),
        Triple("com.oplus.onetrace", "行为链路追踪", CleanCategory.Ads),
        Triple("com.heytap.openid", "欢太广告标识 (OAID)", CleanCategory.Ads),
        Triple("com.nearme.instant.platform", "快应用引擎", CleanCategory.Ads),
        Triple("com.nearme.instant.card", "快应用推广卡片", CleanCategory.Ads),
        Triple("com.oppo.instant.local.service", "快应用本地服务", CleanCategory.Ads),
        Triple("com.oplus.tips", "系统推广提示", CleanCategory.Ads),
        Triple("com.oplus.upgradeguide", "升级引导推广", CleanCategory.Ads),
        Triple("com.heytap.quicksearchbox", "全局搜索热搜", CleanCategory.Ads),
        Triple("com.oplus.game.empowerment.folder", "游戏推广文件夹", CleanCategory.Ads),
        // 小额贷、借贷导流与预装商业化组件（明确排除 NFC / 安全支付）
        Triple("com.finshell.fin", "欢太金融（小额贷）", CleanCategory.LoanBloat),
        Triple("com.finshell.wallet", "欢太钱包 / 借贷入口", CleanCategory.LoanBloat),
        Triple("com.oplus.wallet", "OPPO 钱包 / 借贷导流", CleanCategory.LoanBloat),
        Triple("com.heytap.htms", "欢太商业化服务", CleanCategory.LoanBloat),
        Triple("com.oppo.store", "OPPO 商城", CleanCategory.LoanBloat),
        Triple("com.oplus.member", "OPPO 会员推广", CleanCategory.LoanBloat),
        Triple("com.nearme.gamecenter", "游戏中心", CleanCategory.LoanBloat),
        Triple("com.heytap.browser", "自带浏览器", CleanCategory.LoanBloat),
        Triple("com.heytap.market", "自带软件商店", CleanCategory.LoanBloat),
        Triple("com.heytap.reader", "欢太阅读", CleanCategory.LoanBloat),
        Triple("com.heytap.yoli", "欢太视频", CleanCategory.LoanBloat),
        Triple("com.coloros.video", "自带视频", CleanCategory.LoanBloat),
        Triple("com.heytap.music", "自带音乐", CleanCategory.LoanBloat),
        Triple("com.heytap.themestore", "欢太主题商店", CleanCategory.LoanBloat),
        Triple("com.oplus.themestore", "自带主题商店", CleanCategory.LoanBloat),
        Triple("com.qiyi.video.pad", "预装爱奇艺 Pad", CleanCategory.LoanBloat),
    )

    fun readWidevineLevel(): String = runCatching {
        MediaDrm(WIDEVINE_UUID).use { drm ->
            drm.getPropertyString("securityLevel").ifBlank { "未知" }
        }
    }.getOrDefault("未知")

    suspend fun refreshAll(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        _env.update { it.copy(loading = true, lastError = null) }
        val wv = readWidevineLevel()

        val probe = RootShell.exec(INSPECT_SCRIPT, timeoutSec = 15L)
        if (!probe.ok || !probe.stdout.contains("UID=0")) {
            _env.update {
                it.copy(
                    rootGranted = false,
                    ksuVersion = "未授权",
                    widevineLevel = wv,
                    loading = false,
                    lastError = probe.stderr.ifBlank { "未获取到 Root 权限" },
                )
            }
            return@withContext Result.failure(IllegalStateException(probe.stderr.ifBlank { "Root denied" }))
        }

        val sections = parseSections(probe.stdout)
        val meta = parseKv(sections["META"].orEmpty())
        val props = parseProps(sections["PROPS"].orEmpty())
        val modules = parseModules(sections["MODULES"].orEmpty())
        val gpuLine = sections["GPU"].orEmpty().trim()
        val gpuParts = gpuLine.split(Regex("\\s+")).filter { it.isNotEmpty() }

        val ksuRaw = meta["KSU"].orEmpty().trim()
        val ksuShort = Regex("""(\d+\.\d+\.\d+)""").find(ksuRaw)?.groupValues?.get(1) ?: ksuRaw.ifBlank { "KernelSU" }
        val vectorOn = modules.any { it.id == "zygisk_vector" && it.enabled }
        val leftRaw = meta["LEFT_CHOICE"].orEmpty().trim()
        val leftOff = meta["LEFT_OFF"].orEmpty().trim()
        val leftPage = when {
            leftOff == "1" -> LeftPageMode.None
            leftRaw == "google" -> LeftPageMode.Google
            else -> LeftPageMode.Stock
        }
        val discoverLine = meta["DISCOVER"].orEmpty().trim()
        val discoverStatus = when {
            leftPage == LeftPageMode.None -> "off"
            discoverLine.endsWith("attached") -> "attached"
            discoverLine.endsWith("google") -> "google"
            discoverLine.endsWith("stock") -> "stock"
            leftPage == LeftPageMode.Google -> "google"
            else -> "stock"
        }

        _env.value = DeviceEnvironment(
            model = Build.MODEL,
            buildDisplay = Build.DISPLAY,
            androidVersion = Build.VERSION.RELEASE,
            rootGranted = true,
            ksuVersion = ksuShort,
            vectorActive = vectorOn,
            widevineLevel = wv,
            discoverStatus = discoverStatus,
            crashGuardPaused = meta["GUARD"] == "paused",
            activeGeoTz = meta["TZ"].orEmpty().ifBlank { "未知" },
            modules = modules,
            loading = false,
        )

        val dozePkgs = sections["DOZE_WL"].orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.trim().split(',')
                parts.getOrNull(1)?.takeIf { it.isNotBlank() }
            }
            .toSet()

        val chromeKeep = props["persist.spectrum.keep.com.android.chrome"] == "1"
        val webViewKeep = props["persist.spectrum.keep.com.google.android.webview"] == "1"
        val chromeDoze = "com.android.chrome" in dozePkgs
        val webViewDoze = "com.google.android.webview" in dozePkgs

        _system.value = SystemConfigState(
            leftPage = leftPage,
            panelWidgets = props["persist.spectrum.widgets"] == "1",
            tabletGrid = props["persist.spectrum.grid"] == "1",
            dockSearchIcon = meta["DOCK"] != "0",
            circleToSearch = props["persist.spectrum.google.cts"] == "1",
            wakeVoice = props["persist.spectrum.google.hotword"] == "1",
            cornerAssist = props["persist.spectrum.google.cornerassist"] == "1",
            powerKeyAssist = props["persist.spectrum.google.powerkey"] == "1",
            protectGoogleApps = props["persist.spectrum.google.guard"] == "1",
            spoofGlobal = props["persist.spectrum.google.global"] == "1",
            googleSettingsEntry = props["persist.spectrum.google.homepage"] == "1",
            defaultBrowser = props["persist.spectrum.browser"] == "1",
            googlePlayMarket = props["persist.spectrum.market"] == "1",
            nativeFilePicker = props["persist.spectrum.filepicker"] == "1",
            pushWakeClosedApps = props["persist.spectrum.bg.push"] == "1",
            relaxMemoryTrim = props["persist.spectrum.bg.relax"] == "1",
            keepServicesClearAll = props["persist.spectrum.bg.services"] == "1",
            hideRoot = props["persist.spectrum.hideroot"] == "1",
            blockOta = meta["OTA_DISABLED"] == "1",
            themeStoreUnlock = props["persist.spectrum.theme.region"] == "1" || props["persist.spectrum.theme.trial"] == "1",
            trustedWifiUnlock = !props["persist.spectrum.wifi.unlock"].isNullOrBlank(),
            settingsEntry = props["persist.spectrum.entry"] == "1",
            koreanOverlay = props["persist.spectrum.searchbox"] == "1",
            hideDevNotification = meta["DEV_NOTIF_HIDDEN"] == "1",
            monoNotifIcon = meta["MONO_ICON"] == "1",
            hideColorSbIcon = meta["HIDE_COLOR_SB"] == "1",
            shashaHookActive = meta["SHASHA_HOOK"] == "1",
            shashaSysuiHookActive = meta["SHASHA_SYSUI_HOOK"] == "1",
            browserWebViewKeepAlive = chromeKeep && webViewKeep && chromeDoze && webViewDoze,
            cnFallbackDnsFixed = meta["CN_DNS_FIXED"] == "1",
            privateDnsMode = meta["PRIV_DNS_MODE"].orEmpty().takeIf { it.isNotBlank() && it != "null" } ?: "off",
            privateDnsHost = meta["PRIV_DNS_HOST"].orEmpty().takeIf { it.isNotBlank() && it != "null" } ?: "",
            hansDropCount = meta["HANS_DROP"]?.toLongOrNull() ?: 0L,
            aaaaRejectCount = meta["AAAA_REJ"]?.toLongOrNull() ?: 0L,
        )

        val fcmLine = meta["FCM_CONN"].orEmpty()
        val fcmConnected = fcmLine.contains("mtalk.google.com") || meta["FCM_CLIENT_OK"] == "true"
        val fcmEndpoint = Regex("""connected=([^,\s]+)""").find(fcmLine)?.groupValues?.get(1).orEmpty()
        val fcmHbSec = (meta["FCM_HB_MS"]?.toLongOrNull() ?: 0L).div(1000L).toInt()
        val fcmMaxOutageSec = meta["FCM_OUTAGE_SEC"]?.toIntOrNull() ?: 0

        _push.value = PushHealthState(
            fcmConnected = fcmConnected,
            fcmEndpoint = fcmEndpoint,
            fcmHeartbeatSec = fcmHbSec,
            fcmMaxOutageSec = fcmMaxOutageSec,
            fcmOutageReason = meta["FCM_OUTAGE_ERR"].orEmpty(),
            mcsAlive = meta["MCS_ALIVE"] == "1",
            deepSleepNetCut = meta["DEEPSLEEP_NET"] == "1",
            gmsDozeWhitelisted = "com.google.android.gms" in dozePkgs,
            dozeWhitelistedPkgs = dozePkgs,
        )

        val penSet = props.entries
            .filter { it.key.startsWith("persist.spectrum.pen.") && (it.value == "1" || it.value == "2") }
            .map { it.key.removePrefix("persist.spectrum.pen.") }
            .toSet()

        val gpuBoot = gpuParts.getOrNull(1).orEmpty()
        val gpuFloor = gpuParts.getOrNull(2)?.toIntOrNull() ?: -1
        val gpuIfpc = when (gpuParts.getOrNull(3)) {
            "1" -> true
            "0" -> false
            else -> null
        }
        val gpuRates = gpuParts.drop(4).mapNotNull { it.toIntOrNull() }.sorted()

        _hardware.value = HardwareConfigState(
            penApps = penSet,
            penBoost = props["persist.spectrum.penboost"] == "1",
            netflixHdr = !props["persist.spectrum.netflix"].isNullOrBlank(),
            codecSsc = props["persist.spectrum.bt.ssc"] != "0",
            codecL2hc = props["persist.spectrum.bt.l2hc"] != "0",
            customEarbudArt = props["persist.spectrum.earbuds"] == "1",
            btPhoneLink = !props["persist.spectrum.bt.phone"].isNullOrBlank(),
            powerMenuSoftReboot = props["persist.spectrum.power.menu"] == "1",
            powerDoubleTap = props["persist.spectrum.power.double"] == "1",
            powerDoubleTapApp = props["persist.spectrum.power.app"].orEmpty(),
            gpuBootId = gpuBoot,
            gpuFloorMhz = gpuFloor,
            gpuAvailableMhz = gpuRates,
            gpuIfpcEnabled = gpuIfpc,
            wifiLowLatency = meta["WIFI_LL"] == "3" || meta["WIFI_LL"] == "4",
        )

        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .distinct()
            .filter { it != context.packageName }
            .map { pkg ->
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)
                val rr = props["persist.spectrum.rr.$pkg"]?.toIntOrNull() ?: 0
                AppPolicyEntry(
                    packageName = pkg,
                    label = label,
                    refreshTier = RefreshTier.fromCode(rr),
                    keepAlive = props["persist.spectrum.keep.$pkg"] == "1",
                    hideRoot = props["persist.spectrum.hide.$pkg"] == "1",
                    penLowLatency = pkg in penSet,
                    dozeWhitelisted = pkg in dozePkgs,
                )
            }
            .sortedWith(compareByDescending<AppPolicyEntry> { it.isCustomized }.thenBy { it.label.lowercase() })

        if (installed.isNotEmpty()) {
            _apps.value = installed
        }

        val enabledPkgs = parsePackageSet(sections["PKGS_EN"].orEmpty())
        val disabledPkgs = parsePackageSet(sections["PKGS_DIS"].orEmpty())
        val adApplied = meta["AD_OAID"] == "1" && meta["AD_PERS"] == "0" && meta["AD_CTA"] == "0"
        _clean.value = SystemCleanState(
            adSettingsApplied = adApplied,
            items = cleanCatalog.map { (pkg, label, category) ->
                val isEn = pkg in enabledPkgs
                val isDis = pkg in disabledPkgs
                CleanPackageItem(
                    packageName = pkg,
                    label = label,
                    category = category,
                    installed = isEn || isDis,
                    enabled = isEn,
                )
            },
        )
        Result.success(Unit)
    }

    suspend fun applyAdClean(disable: Boolean): Result<String> {
        val targets = _clean.value.detected(CleanCategory.Ads)
        val cmd = buildString {
            if (disable) {
                appendLine("settings put system oplus_customize_cta_user_experience 0")
                appendLine("settings put global oplus_customize_cta_user_experience 0")
                appendLine("settings put system stdid_oaid_switch 0")
                appendLine("settings put secure oaid_switch 0")
                appendLine("settings put global limit_ad_tracking 1")
                appendLine("settings put secure oplus_ad_personalized_switch 0")
                appendLine("settings put system oplus_ad_personalized_switch 0")
                appendLine("settings put secure key_display_recommend_app 0")
                targets.filter { it.enabled }.forEach { item ->
                    appendLine("pm disable-user --user 0 ${item.packageName} >/dev/null 2>&1 || true")
                }
            } else {
                appendLine("settings put system oplus_customize_cta_user_experience 1")
                appendLine("settings put global oplus_customize_cta_user_experience 1")
                appendLine("settings put system stdid_oaid_switch 1")
                appendLine("settings put secure oaid_switch 1")
                appendLine("settings put global limit_ad_tracking 0")
                appendLine("settings put secure oplus_ad_personalized_switch 1")
                appendLine("settings put system oplus_ad_personalized_switch 1")
                appendLine("settings put secure key_display_recommend_app 1")
                targets.filter { !it.enabled }.forEach { item ->
                    appendLine("pm enable ${item.packageName} >/dev/null 2>&1 || true")
                }
            }
        }
        val res = RootShell.exec(cmd, timeoutSec = 25L)
        if (!res.ok) return Result.failure(IllegalStateException(res.stderr.ifBlank { "执行失败" }))
        _clean.update { st ->
            st.copy(
                adSettingsApplied = disable,
                items = st.items.map { item ->
                    if (item.category == CleanCategory.Ads && item.installed) item.copy(enabled = !disable) else item
                },
            )
        }
        val affected = targets.count { if (disable) it.enabled else !it.enabled }
        return Result.success(
            if (disable) "已关闭系统广告追踪，并冻结 $affected 个广告组件"
            else "已恢复系统广告设置与 $affected 个组件",
        )
    }

    suspend fun applyLoanBloatClean(disable: Boolean): Result<String> {
        val targets = _clean.value.detected(CleanCategory.LoanBloat)
        val toChange = targets.filter { if (disable) it.enabled else !it.enabled }
        if (toChange.isEmpty()) {
            return Result.success(if (disable) "本机已无运行中的小额贷/预装推广组件" else "没有需要恢复的组件")
        }
        val cmd = buildString {
            toChange.forEach { item ->
                if (disable) {
                    appendLine("pm disable-user --user 0 ${item.packageName} >/dev/null 2>&1 || true")
                } else {
                    appendLine("pm enable ${item.packageName} >/dev/null 2>&1 || true")
                }
            }
        }
        val res = RootShell.exec(cmd, timeoutSec = 25L)
        if (!res.ok) return Result.failure(IllegalStateException(res.stderr.ifBlank { "执行失败" }))
        _clean.update { st ->
            st.copy(
                items = st.items.map { item ->
                    if (item.category == CleanCategory.LoanBloat && item.installed) item.copy(enabled = !disable) else item
                },
            )
        }
        return Result.success(
            if (disable) "已禁用 ${toChange.size} 个小额贷与预装推广组件"
            else "已恢复 ${toChange.size} 个组件",
        )
    }

    suspend fun setCleanPackageEnabled(packageName: String, enabled: Boolean): Result<String> {
        if (!packageName.matches(Regex("[A-Za-z][A-Za-z0-9_.]*"))) {
            return Result.failure(IllegalArgumentException("非法包名"))
        }
        val cmd = if (enabled) "pm enable $packageName" else "pm disable-user --user 0 $packageName"
        val res = RootShell.exec(cmd)
        if (!res.ok) return Result.failure(IllegalStateException(res.stderr.ifBlank { "操作失败" }))
        _clean.update { st ->
            st.copy(
                items = st.items.map { item ->
                    if (item.packageName == packageName) item.copy(enabled = enabled) else item
                },
            )
        }
        return Result.success(if (enabled) "已恢复 $packageName" else "已禁用 $packageName")
    }

    suspend fun setHideDevNotification(hide: Boolean): Result<String> {
        val old = _system.value.hideDevNotification
        _system.update { it.copy(hideDevNotification = hide) }
        val scriptPath = "/data/adb/post-fs-data.d/shashapaw_hide_dev_notif.sh"
        val cmd = if (hide) {
            $$"""
                content delete --uri content://com.oplus.customize.coreapp.configmanager.configprovider.AppFeatureProvider/app_feature --where "featurename='com.android.systemui.send_developer_mode_notification'" >/dev/null 2>&1 || true
                cmd notification snooze --for 31536000000 "0|com.android.systemui|10002|null|10151" >/dev/null 2>&1 || true
                mkdir -p /data/adb/post-fs-data.d /data/adb/shashapaw
                cat <<'SHASHAEOF' > /data/adb/post-fs-data.d/shashapaw_hide_dev_notif.sh
#!/system/bin/sh
SRC="/my_region/etc/extension/com.oplus.app-features.xml"
DST="/data/adb/shashapaw/app-features.xml"
if [ -f "$SRC" ]; then
  mkdir -p /data/adb/shashapaw
  grep -v 'com\.android\.systemui\.send_developer_mode_notification' "$SRC" > "$DST"
  chmod 644 "$DST"
  chcon --reference="$SRC" "$DST" 2>/dev/null || chcon u:object_r:system_file:s0 "$DST" 2>/dev/null
  mount --bind "$DST" "$SRC"
fi
SHASHAEOF
                chmod 755 /data/adb/post-fs-data.d/shashapaw_hide_dev_notif.sh
            """.trimIndent()
        } else {
            """
                rm -f $scriptPath /data/adb/shashapaw/app-features.xml
                umount /my_region/etc/extension/com.oplus.app-features.xml >/dev/null 2>&1 || true
                content insert --uri content://com.oplus.customize.coreapp.configmanager.configprovider.AppFeatureProvider/app_feature --bind featurename:s:com.android.systemui.send_developer_mode_notification >/dev/null 2>&1 || true
                cmd notification unsnooze "0|com.android.systemui|10002|null|10151" >/dev/null 2>&1 || true
            """.trimIndent()
        }
        val res = RootShell.exec(cmd, timeoutSec = 15L)
        if (!res.ok) {
            _system.update { it.copy(hideDevNotification = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "操作失败" }))
        }
        return Result.success(
            if (hide) "已隐藏「开发者选项已开启」通知（开机自动保持，不影响 USB 调试）"
            else "已恢复系统默认开发者选项通知",
        )
    }

    suspend fun setMonoNotifIcon(enabled: Boolean): Result<String> {
        val old = _system.value.monoNotifIcon
        _system.update { it.copy(monoNotifIcon = enabled) }
        val v = if (enabled) "1" else "0"
        val res = RootShell.exec("setprop persist.shashapaw.mono_notif_icon $v")
        if (!res.ok) {
            _system.update { it.copy(monoNotifIcon = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "设置失败" }))
        }
        val active = _system.value.shashaHookActive
        return Result.success(
            when {
                enabled && active -> "已开启通知栏单色小图标（新通知实时生效）"
                enabled -> "已开启开关：请在 Vector 勾选 ShashaPaw（系统框架）并软重启一次"
                else -> "已恢复 ColorOS 彩色通知图标"
            },
        )
    }

    suspend fun setHideColorSbIcon(enabled: Boolean): Result<String> {
        val old = _system.value.hideColorSbIcon
        _system.update { it.copy(hideColorSbIcon = enabled) }
        val v = if (enabled) "1" else "0"
        val res = RootShell.exec("setprop persist.shashapaw.hide_color_sb_icon $v")
        if (!res.ok) {
            _system.update { it.copy(hideColorSbIcon = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "设置失败" }))
        }
        val active = _system.value.shashaSysuiHookActive
        return Result.success(
            when {
                enabled && active -> "已开启：未适配单色的彩色通知图标将不在状态栏显示"
                enabled -> "已开启开关：请在 Vector 为 ShashaPaw 勾选「系统界面」并软重启一次"
                else -> "已恢复在状态栏显示彩色通知图标"
            },
        )
    }

    suspend fun setBrowserWebViewKeepAlive(enabled: Boolean): Result<String> {
        val old = _system.value.browserWebViewKeepAlive
        _system.update { it.copy(browserWebViewKeepAlive = enabled) }
        val cmd = if (enabled) {
            """
                setprop persist.spectrum.keep.com.android.chrome 1
                setprop persist.spectrum.keep.com.google.android.webview 1
                dumpsys deviceidle whitelist +com.android.chrome >/dev/null 2>&1 || true
                dumpsys deviceidle whitelist +com.google.android.webview >/dev/null 2>&1 || true
                cmd appops set com.android.chrome RUN_IN_BACKGROUND allow >/dev/null 2>&1 || true
                cmd appops set com.android.chrome RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1 || true
                am set-standby-bucket com.android.chrome active >/dev/null 2>&1 || true
            """.trimIndent()
        } else {
            """
                setprop persist.spectrum.keep.com.android.chrome ''
                setprop persist.spectrum.keep.com.google.android.webview ''
                dumpsys deviceidle whitelist -com.android.chrome >/dev/null 2>&1 || true
                dumpsys deviceidle whitelist -com.google.android.webview >/dev/null 2>&1 || true
            """.trimIndent()
        }
        val res = RootShell.exec(cmd, timeoutSec = 15L)
        if (!res.ok) {
            _system.update { it.copy(browserWebViewKeepAlive = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "设置失败" }))
        }
        return Result.success(
            if (enabled) "已为 Chrome 与 WebView 免除 HANS 墓碑断网（即时生效）"
            else "已恢复系统默认 Chrome 与 WebView 后台策略",
        )
    }

    suspend fun setCnFallbackDnsFixed(fix: Boolean): Result<String> {
        val old = _system.value.cnFallbackDnsFixed
        _system.update { it.copy(cnFallbackDnsFixed = fix) }
        val cmd = if (fix) {
            $$"""
                SRC="/my_region/etc/wifi_network_config.xml"
                DST="/data/adb/shashapaw/wifi_network_config.xml"
                if [ -f "$SRC" ]; then
                  mkdir -p /data/adb/shashapaw /data/adb/post-fs-data.d
                  sed -e 's/114\.114\.114\.114/1.1.1.1/g' \
                      -e 's/180\.76\.76\.76,223\.5\.5\.5/8.8.8.8,1.0.0.1/g' \
                      "$SRC" > "$DST"
                  chmod 644 "$DST"
                  chcon --reference="$SRC" "$DST" 2>/dev/null || chcon u:object_r:system_file:s0 "$DST" 2>/dev/null
                  grep -q "$SRC" /proc/mounts 2>/dev/null || mount --bind "$DST" "$SRC" 2>/dev/null || true
                  cat <<'SHASHAEOF' > /data/adb/post-fs-data.d/shashapaw_fix_cn_dns.sh
#!/system/bin/sh
SRC="/data/adb/shashapaw/wifi_network_config.xml"
DST="/my_region/etc/wifi_network_config.xml"
if [ -f "$SRC" ] && [ -f "$DST" ]; then
  chcon --reference="$DST" "$SRC" 2>/dev/null || true
  mount --bind "$SRC" "$DST"
fi
SHASHAEOF
                  chmod 755 /data/adb/post-fs-data.d/shashapaw_fix_cn_dns.sh
                fi
            """.trimIndent()
        } else {
            """
                rm -f /data/adb/post-fs-data.d/shashapaw_fix_cn_dns.sh /data/adb/shashapaw/wifi_network_config.xml
                umount /my_region/etc/wifi_network_config.xml >/dev/null 2>&1 || true
            """.trimIndent()
        }
        val res = RootShell.exec(cmd, timeoutSec = 15L)
        if (!res.ok) {
            _system.update { it.copy(cnFallbackDnsFixed = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "操作失败" }))
        }
        return Result.success(
            if (fix) "已替换国行 114.114.114.114 备用 DNS 为 1.1.1.1 / 8.8.8.8（重启后持久生效）"
            else "已恢复系统默认 wifi_network_config.xml",
        )
    }

    suspend fun setPrivateDnsGoogle(enabled: Boolean): Result<String> {
        val oldMode = _system.value.privateDnsMode
        val oldHost = _system.value.privateDnsHost
        _system.update {
            it.copy(
                privateDnsMode = if (enabled) "hostname" else "off",
                privateDnsHost = if (enabled) "dns.google" else oldHost,
            )
        }
        val cmd = if (enabled) {
            """
                settings put global private_dns_mode hostname
                settings put global private_dns_specifier dns.google
            """.trimIndent()
        } else {
            "settings put global private_dns_mode off"
        }
        val res = RootShell.exec(cmd)
        if (!res.ok) {
            _system.update { it.copy(privateDnsMode = oldMode, privateDnsHost = oldHost) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "私人 DNS 设置失败" }))
        }
        return Result.success(
            if (enabled) "已开启加密私人 DNS（dns.google · 自动走 DoH/DoT）"
            else "已关闭私人 DNS（需连门户认证 Wi-Fi 时可保持关闭）",
        )
    }

    suspend fun setDeepSleepNetCut(keepNetworkAlive: Boolean): Result<String> {
        val old = _push.value.deepSleepNetCut
        _push.update { it.copy(deepSleepNetCut = !keepNetworkAlive) }
        val swVal = if (keepNetworkAlive) "0" else "1"
        val allowVal = if (keepNetworkAlive) "false" else "true"
        val cmd = """
            su -mm -c '
              FILE="/data/user_de/0/com.oplus.battery/shared_prefs/DeepSleepSharepref.xml"
              if [ -f "${'$'}FILE" ]; then
                sed -i "s/name=\"deepsleep_network_switch\" value=\"[0-9]*\"/name=\"deepsleep_network_switch\" value=\"$swVal\"/" "${'$'}FILE"
                sed -i "s/name=\"deep_sleep_is_disable_net_allowed\" value=\"[a-z]*\"/name=\"deep_sleep_is_disable_net_allowed\" value=\"$allowVal\"/" "${'$'}FILE"
                chown system:system "${'$'}FILE"
                chmod 660 "${'$'}FILE"
              fi
            '
            settings put global wifi_sleep_policy 2
            settings put system oplus_deepsleep_network_type 0
            dumpsys deviceidle whitelist +com.google.android.gms >/dev/null 2>&1 || true
            dumpsys deviceidle whitelist +com.google.android.gsf >/dev/null 2>&1 || true
            dumpsys deviceidle whitelist +com.heytap.mcs >/dev/null 2>&1 || true
            cmd appops set com.google.android.gms RUN_IN_BACKGROUND allow >/dev/null 2>&1 || true
            cmd appops set com.google.android.gms RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1 || true
            am set-standby-bucket com.google.android.gms active >/dev/null 2>&1 || true
            am force-stop com.oplus.battery >/dev/null 2>&1 || true
        """.trimIndent()
        val res = RootShell.exec(cmd, timeoutSec = 15L)
        if (!res.ok) {
            _push.update { it.copy(deepSleepNetCut = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "设置失败" }))
        }
        return Result.success(
            if (keepNetworkAlive) "已关闭睡眠待机断网，FCM 息屏期间不再被强制断网"
            else "已恢复 ColorOS 默认睡眠待机断网",
        )
    }

    suspend fun triggerFcmHeartbeat(): Result<String> {
        val cmd = """
            am broadcast -a com.google.android.intent.action.MCS_HEARTBEAT >/dev/null 2>&1 || true
            am broadcast -a com.google.android.intent.action.GTALK_HEARTBEAT >/dev/null 2>&1 || true
        """.trimIndent()
        val res = RootShell.exec(cmd)
        if (!res.ok) return Result.failure(IllegalStateException(res.stderr.ifBlank { "唤醒失败" }))
        return Result.success("已发送 FCM 心跳刷新广播")
    }

    suspend fun setAppDozeWhitelist(packageName: String, whitelisted: Boolean): Result<String> {
        if (!packageName.matches(Regex("[A-Za-z][A-Za-z0-9_.]*"))) {
            return Result.failure(IllegalArgumentException("非法包名"))
        }
        val old = _apps.value.firstOrNull { it.packageName == packageName }?.dozeWhitelisted ?: false
        updateAppLocal(packageName) { it.copy(dozeWhitelisted = whitelisted) }
        val cmd = if (whitelisted) {
            """
                dumpsys deviceidle whitelist +$packageName >/dev/null
                cmd appops set $packageName RUN_IN_BACKGROUND allow >/dev/null 2>&1 || true
                cmd appops set $packageName RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1 || true
                am set-standby-bucket $packageName active >/dev/null 2>&1 || true
            """.trimIndent()
        } else {
            "dumpsys deviceidle whitelist -$packageName >/dev/null"
        }
        val res = RootShell.exec(cmd)
        if (!res.ok) {
            updateAppLocal(packageName) { it.copy(dozeWhitelisted = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "设置失败" }))
        }
        return Result.success(if (whitelisted) "已加入 Doze 白名单（FCM 推送不再被延迟）" else "已移出 Doze 白名单")
    }

    suspend fun setLeftPage(mode: LeftPageMode): Result<String> {
        val old = _system.value.leftPage
        _system.update { it.copy(leftPage = mode) }
        val (choice, off) = when (mode) {
            LeftPageMode.Stock -> "stock" to "0"
            LeftPageMode.Google -> "google" to "0"
            LeftPageMode.None -> (if (old == LeftPageMode.Google) "google" else "stock") to "1"
        }
        val needRestart = mode != LeftPageMode.None && old != mode
        val cmd = buildString {
            appendLine("settings --user 0 put secure spectrum_left_page $choice")
            appendLine("settings --user 0 put secure disable_assistant_screen $off")
            if (needRestart) appendLine("am force-stop --user 0 com.android.launcher")
        }
        val res = RootShell.exec(cmd)
        if (!res.ok) {
            _system.update { it.copy(leftPage = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "负一屏切换失败" }))
        }
        return Result.success(if (needRestart) "已切换为 ${mode.label} 并重启桌面" else "已切换为 ${mode.label}")
    }

    suspend fun restartLauncher(): Result<String> {
        val res = RootShell.exec("am force-stop --user 0 com.android.launcher")
        return if (res.ok) Result.success("已重启桌面") else Result.failure(IllegalStateException(res.stderr))
    }

    suspend fun softReboot(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val script = context.resources.openRawResource(R.raw.soft_reboot).use {
            it.readBytes().toString(StandardCharsets.UTF_8).replace("\r\n", "\n")
        }
        val res = RootShell.exec("set -- start\n$script", timeoutSec = 20L)
        if (res.ok && res.stdout.contains("started")) {
            Result.success("正在执行软重启")
        } else {
            Result.failure(IllegalStateException(res.stderr.ifBlank { "软重启启动失败" }))
        }
    }

    suspend fun toggleKsuModule(id: String, enable: Boolean): Result<String> {
        if (!id.matches(Regex("[A-Za-z0-9_.-]+"))) return Result.failure(IllegalArgumentException("非法模块 ID"))
        val dir = "/data/adb/modules/$id"
        val cmd = if (enable) "rm -f $dir/disable" else "touch $dir/disable"
        val res = RootShell.exec("[ -d $dir ] && $cmd")
        if (!res.ok) return Result.failure(IllegalStateException(res.stderr.ifBlank { "模块操作失败" }))
        _env.update { env ->
            env.copy(
                modules = env.modules.map {
                    if (it.id == id) it.copy(enabled = enable, pendingReboot = true) else it
                },
            )
        }
        return Result.success(if (enable) "已启用模块，重启后生效" else "已停用模块，重启后生效")
    }

    suspend fun setPropSwitch(
        prop: String,
        enabled: Boolean,
        emptyOnOff: Boolean = true,
        restartPackage: String? = null,
        extraCommand: String? = null,
        optimistic: () -> Unit,
        rollback: () -> Unit,
    ): Result<String> {
        optimistic()
        val value = if (enabled) "1" else if (emptyOnOff) "" else "0"
        val cmd = buildString {
            appendLine("setprop $prop ${RootShell.quote(value)}")
            if (extraCommand != null) appendLine(extraCommand)
            if (restartPackage != null) appendLine("am force-stop --user 0 $restartPackage")
        }
        val res = RootShell.exec(cmd)
        if (!res.ok) {
            rollback()
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "写入失败" }))
        }
        return Result.success("已更新")
    }

    suspend fun setDockSearchIcon(visible: Boolean): Result<String> {
        val old = _system.value.dockSearchIcon
        _system.update { it.copy(dockSearchIcon = visible) }
        val v = if (visible) "1" else "0"
        val res = RootShell.exec("settings put system enable_launcher_tools_allapps_entry $v && am force-stop --user 0 com.android.launcher")
        if (!res.ok) {
            _system.update { it.copy(dockSearchIcon = old) }
            return Result.failure(IllegalStateException(res.stderr))
        }
        return Result.success("已更新并重启桌面")
    }

    suspend fun setBlockOta(block: Boolean): Result<String> {
        val old = _system.value.blockOta
        _system.update { it.copy(blockOta = block) }
        val cmd = if (block) {
            "pm disable-user --user 0 com.oplus.ota && am force-stop com.android.settings"
        } else {
            "pm default-state --user 0 com.oplus.ota && am force-stop com.android.settings"
        }
        val res = RootShell.exec(cmd)
        if (!res.ok) {
            _system.update { it.copy(blockOta = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "OTA 开关修改失败" }))
        }
        return Result.success(if (block) "已屏蔽系统更新" else "已恢复系统更新")
    }

    suspend fun setWifiLowLatency(enabled: Boolean): Result<String> {
        val old = _hardware.value.wifiLowLatency
        _hardware.update { it.copy(wifiLowLatency = enabled) }
        val arg = if (enabled) "enabled" else "disabled"
        val res = RootShell.exec("cmd wifi force-low-latency-mode $arg")
        if (!res.ok) {
            _hardware.update { it.copy(wifiLowLatency = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "Wi-Fi 低延迟不支持" }))
        }
        return Result.success(if (enabled) "已开启 Wi-Fi 低延迟" else "已恢复自动 Wi-Fi 模式")
    }

    suspend fun setGpuFloor(mhz: Int): Result<String> {
        val old = _hardware.value.gpuFloorMhz
        _hardware.update { it.copy(gpuFloorMhz = mhz) }
        val cmd = "printf '%s\\n' $mhz > /sys/class/kgsl/kgsl-3d0/gmu/dcvs_tunables/min_freq_mhz"
        val res = RootShell.exec(cmd)
        if (!res.ok) {
            _hardware.update { it.copy(gpuFloorMhz = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "GPU 频率写入失败" }))
        }
        return Result.success(if (mhz < 0) "已恢复系统自动频率" else "GPU 最低频率已设为 $mhz MHz")
    }

    suspend fun setGpuIfpc(enabled: Boolean): Result<String> {
        val old = _hardware.value.gpuIfpcEnabled
        _hardware.update { it.copy(gpuIfpcEnabled = enabled) }
        val v = if (enabled) 1 else 0
        val res = RootShell.exec("printf '%s\\n' $v > /sys/class/kgsl/kgsl-3d0/ifpc")
        if (!res.ok) {
            _hardware.update { it.copy(gpuIfpcEnabled = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "IFPC 切换失败" }))
        }
        return Result.success(if (enabled) "已开启帧间省电 (IFPC)" else "已关闭帧间省电 (IFPC)")
    }

    suspend fun setAppRefreshRate(packageName: String, tier: RefreshTier): Result<String> {
        if (!packageName.matches(Regex("[A-Za-z][A-Za-z0-9_.]*"))) return Result.failure(IllegalArgumentException("非法包名"))
        val old = _apps.value.firstOrNull { it.packageName == packageName }?.refreshTier ?: RefreshTier.Auto
        updateAppLocal(packageName) { it.copy(refreshTier = tier) }
        val propVal = if (tier.code == 0) "" else tier.code.toString()
        val cmd = listOf(
            """[ "$(sha256sum /system/framework/oplus-framework.jar | cut -d' ' -f1)" = "$OPLUS_FRAMEWORK_SHA256" ] || exit 30""",
            "setprop persist.spectrum.rr.$packageName ${RootShell.quote(propVal)}",
            "service call oplusscreenmode 12 s16 $packageName i32 ${tier.code} >/dev/null",
        ).joinToString("\n")
        val res = RootShell.exec(cmd)
        if (!res.ok) {
            updateAppLocal(packageName) { it.copy(refreshTier = old) }
            return Result.failure(IllegalStateException(res.stderr.ifBlank { "刷新率设置失败（系统版本校验未通过）" }))
        }
        return Result.success("刷新率已设为 ${tier.label}")
    }

    suspend fun setAppKeepAlive(packageName: String, enabled: Boolean): Result<String> {
        if (!packageName.matches(Regex("[A-Za-z][A-Za-z0-9_.]*"))) return Result.failure(IllegalArgumentException("非法包名"))
        val old = _apps.value.firstOrNull { it.packageName == packageName }?.keepAlive ?: false
        updateAppLocal(packageName) { it.copy(keepAlive = enabled) }
        val propVal = if (enabled) "1" else ""
        val res = RootShell.exec("setprop persist.spectrum.keep.$packageName ${RootShell.quote(propVal)}")
        if (!res.ok) {
            updateAppLocal(packageName) { it.copy(keepAlive = old) }
            return Result.failure(IllegalStateException(res.stderr))
        }
        return Result.success(if (enabled) "已开启后台保活" else "已关闭后台保活")
    }

    suspend fun setAppHideRoot(packageName: String, enabled: Boolean): Result<String> {
        if (!packageName.matches(Regex("[A-Za-z][A-Za-z0-9_.]*"))) return Result.failure(IllegalArgumentException("非法包名"))
        val old = _apps.value.firstOrNull { it.packageName == packageName }?.hideRoot ?: false
        updateAppLocal(packageName) { it.copy(hideRoot = enabled) }
        val propVal = if (enabled) "1" else "0"
        val res = RootShell.exec("setprop persist.spectrum.hide.$packageName $propVal")
        if (!res.ok) {
            updateAppLocal(packageName) { it.copy(hideRoot = old) }
            return Result.failure(IllegalStateException(res.stderr))
        }
        return Result.success(if (enabled) "已对该应用隐藏 Root" else "已取消隐藏 Root")
    }

    suspend fun inspectAppNotifications(packageName: String): Result<AppNotificationDiag> {
        if (!packageName.matches(Regex("[A-Za-z][A-Za-z0-9_.]*"))) return Result.failure(IllegalArgumentException("非法包名"))
        val cmd = """
            echo "NOTIFY=$(cmd notification get_importance_summary 2>/dev/null | grep -m1 "$packageName" || true)"
            echo "OP_POST=$(cmd appops get $packageName POST_NOTIFICATION 2>/dev/null | tr '\n' ' ')"
            echo "OP_BG=$(cmd appops get $packageName RUN_IN_BACKGROUND 2>/dev/null | tr '\n' ' ')"
            echo "IDLE=$(dumpsys deviceidle whitelist | grep -Fx "user,$packageName" || true)"
            echo "STANDBY=$(am get-standby-bucket $packageName 2>/dev/null || true)"
        """.trimIndent()
        val res = RootShell.exec(cmd)
        if (!res.ok) return Result.failure(IllegalStateException(res.stderr.ifBlank { "读取失败" }))
        val kv = parseKv(res.stdout)
        val postOk = !kv["OP_POST"].orEmpty().contains("ignore", ignoreCase = true) &&
            !kv["OP_POST"].orEmpty().contains("deny", ignoreCase = true)
        val bgOk = !kv["OP_BG"].orEmpty().contains("ignore", ignoreCase = true)
        val batteryOk = kv["IDLE"].orEmpty().isNotBlank()
        val details = buildString {
            appendLine("通知权限：${if (postOk) "允许" else "受限"}")
            appendLine("后台运行：${if (bgOk) "允许" else "受限"}")
            appendLine("省电白名单：${if (batteryOk) "已加白" else "默认策略"}")
            val bucket = kv["STANDBY"].orEmpty().trim()
            if (bucket.isNotBlank()) appendLine("待机分组：$bucket")
        }.trim()
        return Result.success(AppNotificationDiag(packageName, postOk, batteryOk, bgOk, details))
    }

    suspend fun loadDiagnostics(): Result<DiagnosticsSnapshot> {
        val cmd = $$"""
            echo "===MOUNTS==="
            mount | grep -E 'fonts|font_fallback|oemcrypto|product/overlay' || true
            echo "===VECTOR==="
            LATEST=$(ls -t /data/adb/lspd/log/modules*.log 2>/dev/null | head -n 1)
            [ -n "$LATEST" ] && grep -iE 'spectrum|Left page|Google:|Bluetooth:|error|fail' "$LATEST" | tail -n 35 || echo "(无 Vector 日志)"
        """.trimIndent()
        val res = RootShell.exec(cmd)
        val sections = parseSections(res.stdout)
        val e = _env.value
        val summary = buildString {
            appendLine("设备：${e.model}  ${e.buildDisplay}  Android ${e.androidVersion}")
            appendLine("Root：${if (e.rootGranted) e.ksuVersion else "未授权"}  Vector：${if (e.vectorActive) "运行中" else "未启用"}")
            appendLine("Widevine：${e.widevineLevel}  Discover：${e.discoverStatus}  时区：${e.activeGeoTz}")
            appendLine("模块：${e.modules.joinToString("，") { "${it.id}(${if (it.enabled) "开" else "关"})" }}")
        }.trim()
        return Result.success(
            DiagnosticsSnapshot(
                summary = summary,
                mounts = sections["MOUNTS"].orEmpty().ifBlank { "(无活动挂载)" },
                vectorLogTail = sections["VECTOR"].orEmpty().ifBlank { "(无日志)" },
            ),
        )
    }

    private fun updateAppLocal(packageName: String, transform: (AppPolicyEntry) -> AppPolicyEntry) {
        _apps.update { list -> list.map { if (it.packageName == packageName) transform(it) else it } }
    }

    fun updateSystemLocal(transform: (SystemConfigState) -> SystemConfigState) {
        _system.update(transform)
    }

    fun updateHardwareLocal(transform: (HardwareConfigState) -> HardwareConfigState) {
        _hardware.update(transform)
    }

    private fun parseSections(text: String): Map<String, String> {
        val map = linkedMapOf<String, StringBuilder>()
        var current = "ROOT"
        text.lineSequence().forEach { line ->
            val m = Regex("^===([A-Z0-9_]+)===$").matchEntire(line.trim())
            if (m != null) {
                current = m.groupValues[1]
                map.getOrPut(current) { StringBuilder() }
            } else {
                map.getOrPut(current) { StringBuilder() }.appendLine(line)
            }
        }
        return map.mapValues { it.value.toString().trim() }
    }

    private fun parseKv(block: String): Map<String, String> =
        block.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) null else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
            }
            .toMap()

    private fun parseProps(block: String): Map<String, String> {
        val pat = Regex("""^\[([^\]]+)]: \[(.*)]$""")
        return block.lineSequence()
            .mapNotNull { line -> pat.matchEntire(line.trim())?.let { it.groupValues[1] to it.groupValues[2] } }
            .toMap()
    }

    private fun parseModules(block: String): List<KsuModuleState> =
        block.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size < 4) null
                else KsuModuleState(
                    id = parts[0],
                    name = parts[1].ifBlank { parts[0] },
                    version = parts[2].ifBlank { "1.0" },
                    enabled = parts[3] == "1",
                )
            }
            .toList()

    private fun parsePackageSet(block: String): Set<String> =
        block.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:") }
            .toSet()

    private val INSPECT_SCRIPT = $$"""
        echo "===META==="
        echo "UID=$(id -u)"
        echo "KSU=$(/data/adb/ksud -V 2>/dev/null || echo unknown)"
        echo "TZ=$(getprop persist.sys.timezone)"
        echo "LEFT_CHOICE=$(settings --user 0 get secure spectrum_left_page 2>/dev/null)"
        echo "LEFT_OFF=$(settings --user 0 get secure disable_assistant_screen 2>/dev/null)"
        echo "DOCK=$(settings get system enable_launcher_tools_allapps_entry 2>/dev/null)"
        echo "AD_CTA=$(settings get system oplus_customize_cta_user_experience 2>/dev/null)"
        echo "AD_OAID=$(settings get global limit_ad_tracking 2>/dev/null)"
        echo "AD_PERS=$(settings get secure oplus_ad_personalized_switch 2>/dev/null)"
        OTA_D=0
        pm list packages -d 2>/dev/null | grep -qx 'package:com.oplus.ota' && OTA_D=1
        echo "OTA_DISABLED=$OTA_D"
        WIFI_MODE=$(dumpsys wifi 2>/dev/null | awk '/^Dump of WifiLockManager/ {seen=1} seen && /^Current operation mode: [0-9]+$/ {print $4; exit}')
        echo "WIFI_LL=$WIFI_MODE"
        GUARD=ok
        grep -qE '^/[^ ]+ [0-9]+$' /data/user_de/0/com.android.systemui/spectrum_guard 2>/dev/null && GUARD=paused
        echo "GUARD=$GUARD"
        LPID=$(pidof com.android.launcher 2>/dev/null | awk '{print $1}')
        LATEST=$(ls -t /data/adb/lspd/log/modules*.log 2>/dev/null | head -n 1)
        DISC=
        if [ -n "$LPID" ] && [ -n "$LATEST" ]; then
          DISC=$(sed -n "s/^.*: *$LPID: .*dev\.opd\.spectrum: Google: \(Left page [a-z]*\)$/\1/p" "$LATEST" | tail -n 1)
        fi
        echo "DISCOVER=$DISC"
        SHASHA_H=0
        if [ -n "$LATEST" ] && grep -q 'ShashaPaw: monochrome notification icon hook ready' "$LATEST" 2>/dev/null; then
          SHASHA_H=1
        fi
        echo "SHASHA_HOOK=$SHASHA_H"
        SHASHA_SU=0
        if [ -n "$LATEST" ] && grep -q 'ShashaPaw: hide colored statusbar icon hook ready' "$LATEST" 2>/dev/null; then
          SHASHA_SU=1
        fi
        echo "SHASHA_SYSUI_HOOK=$SHASHA_SU"
        echo "MONO_ICON=$(getprop persist.shashapaw.mono_notif_icon)"
        echo "HIDE_COLOR_SB=$(getprop persist.shashapaw.hide_color_sb_icon)"
        DEV_HIDDEN=0
        if [ -f /data/adb/post-fs-data.d/shashapaw_hide_dev_notif.sh ]; then
          DEV_HIDDEN=1
        else
          DEV_Q=$(content query --uri content://com.oplus.customize.coreapp.configmanager.configprovider.AppFeatureProvider/app_feature --where "featurename='com.android.systemui.send_developer_mode_notification'" 2>/dev/null)
          echo "$DEV_Q" | grep -q 'send_developer_mode_notification' || DEV_HIDDEN=1
        fi
        echo "DEV_NOTIF_HIDDEN=$DEV_HIDDEN"
        CN_DNS=0
        [ -f /data/adb/post-fs-data.d/shashapaw_fix_cn_dns.sh ] && CN_DNS=1
        echo "CN_DNS_FIXED=$CN_DNS"
        echo "PRIV_DNS_MODE=$(settings get global private_dns_mode 2>/dev/null)"
        echo "PRIV_DNS_HOST=$(settings get global private_dns_specifier 2>/dev/null)"
        echo "HANS_DROP=$(iptables -xnvL oplus_fw_OUTPUT 2>/dev/null | awk '/prog_oplus-netd_skfilter_egress_hans/ {print $1; exit}')"
        echo "AAAA_REJ=$(iptables -xnvL OUTPUT 2>/dev/null | awk '/001c0001/ {print $1; exit}')"
        MCS_ON=0
        pidof com.heytap.mcs >/dev/null 2>&1 && MCS_ON=1
        echo "MCS_ALIVE=$MCS_ON"
        DS_NET=0
        su -mm -c 'grep -q "name=\"deepsleep_network_switch\" value=\"1\"" /data/user_de/0/com.oplus.battery/shared_prefs/DeepSleepSharepref.xml 2>/dev/null' && DS_NET=1
        echo "DEEPSLEEP_NET=$DS_NET"
        GCM_DUMP=$(dumpsys activity service com.google.android.gms/.gcm.GcmService 2>/dev/null)
        echo "FCM_CONN=$(printf '%s\n' "$GCM_DUMP" | grep -m1 'connected=' | tr '\r\n' '  ')"
        echo "FCM_CLIENT_OK=$(printf '%s\n' "$GCM_DUMP" | sed -n 's/.*Is client connected: \([a-z]*\).*/\1/p' | head -n 1)"
        echo "FCM_HB_MS=$(printf '%s\n' "$GCM_DUMP" | sed -n 's/.*heartbeat_interval: \([0-9]*\).*/\1/p' | head -n 1)"
        echo "FCM_OUTAGE_SEC=$(printf '%s\n' "$GCM_DUMP" | sed -n 's/.*Duration: \([0-9]*\)s.*/\1/p' | sort -rn | head -n 1)"
        echo "FCM_OUTAGE_ERR=$(printf '%s\n' "$GCM_DUMP" | sed -n 's/.*Root Failure: \([A-Z0-9_]*\).*/\1/p' | tail -n 1)"
        echo "===MODULES==="
        for d in /data/adb/modules/*; do
          [ -d "$d" ] || continue
          [ -f "$d/remove" ] && continue
          id=$(basename "$d")
          name=$(sed -n 's/^name=//p' "$d/module.prop" 2>/dev/null | head -n 1 | tr '\t\r\n' '   ')
          ver=$(sed -n 's/^version=//p' "$d/module.prop" 2>/dev/null | head -n 1 | tr '\t\r\n' '   ')
          en=1; [ -f "$d/disable" ] && en=0
          printf '%s\t%s\t%s\t%s\n' "$id" "$name" "$ver" "$en"
        done
        echo "===GPU==="
        GPU=/sys/class/kgsl/kgsl-3d0
        if [ -r "$GPU/freq_table_mhz" ] && [ -r "$GPU/gmu/dcvs_tunables/min_freq_mhz" ]; then
          BOOT=$(cat /proc/sys/kernel/random/boot_id 2>/dev/null)
          FLOOR=$(cat "$GPU/gmu/dcvs_tunables/min_freq_mhz" 2>/dev/null)
          IFPC=$(cat "$GPU/ifpc" 2>/dev/null || echo unknown)
          RATES=$(cat "$GPU/freq_table_mhz" 2>/dev/null | tr '\n' ' ')
          echo "GPU $BOOT $FLOOR $IFPC $RATES"
        fi
        echo "===PROPS==="
        getprop | grep '^\[persist\.spectrum\.' || true
        echo "===PKGS_EN==="
        pm list packages -e --user 0 2>/dev/null || true
        echo "===PKGS_DIS==="
        pm list packages -d --user 0 2>/dev/null || true
        echo "===DOZE_WL==="
        dumpsys deviceidle whitelist 2>/dev/null || true
    """.trimIndent()
}
