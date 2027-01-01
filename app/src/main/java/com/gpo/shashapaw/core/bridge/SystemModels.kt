package com.gpo.shashapaw.core.bridge

enum class LeftPageMode(val label: String) {
    Stock("速览"),
    Google("Discover"),
    None("关闭"),
}

enum class RefreshTier(val code: Int, val label: String, val shortLabel: String) {
    Auto(0, "自动", "自动"),
    Hz60(1, "60 Hz", "60"),
    Hz90(2, "90 Hz", "90"),
    Hz120(3, "120 Hz", "120"),
    Hz144(4, "144+ Hz", "144+"),
    ;

    companion object {
        fun fromCode(code: Int): RefreshTier = entries.firstOrNull { it.code == code } ?: Auto
    }
}

enum class SystemGroup(val title: String, val summary: String) {
    Launcher("桌面与负一屏", "Discover、网格与小组件"),
    NotificationsPush("通知与推送", "开发者通知、单色图标与 FCM 稳定"),
    GoogleGlobal("Google 与国行解除", "画圈搜索、语音与国际版标记"),
    Purify("净化与去广告", "系统广告、OAID 与小额贷禁用"),
    DefaultApps("默认应用接管", "浏览器、WebView 防断网与 Play"),
    BackgroundSecurity("后台与隐私", "推送唤醒、隐藏 Root 与免密"),
    LocaleBackup("国际化与入口", "系统设置入口与韩语补全"),
}

data class PushHealthState(
    val fcmConnected: Boolean = false,
    val fcmEndpoint: String = "",
    val fcmHeartbeatSec: Int = 0,
    val fcmMaxOutageSec: Int = 0,
    val fcmOutageReason: String = "",
    val mcsAlive: Boolean = false,
    val deepSleepNetCut: Boolean = false,
    val gmsDozeWhitelisted: Boolean = false,
    val dozeWhitelistedPkgs: Set<String> = emptySet(),
)

enum class CleanCategory(val title: String, val summary: String) {
    Ads(
        "系统广告与追踪",
        "关闭个性化广告、限制 OAID 追踪，并冻结系统广告与推广组件（保留 OPPO 推送）",
    ),
    LoanBloat(
        "小额贷与预装毒瘤",
        "冻结欢太金融 / 钱包借贷导流、商城会员与国行预装商业化组件，可随时一键恢复",
    ),
}

data class CleanPackageItem(
    val packageName: String,
    val label: String,
    val category: CleanCategory,
    val installed: Boolean,
    val enabled: Boolean,
)

data class SystemCleanState(
    val adSettingsApplied: Boolean = false,
    val items: List<CleanPackageItem> = emptyList(),
) {
    fun detected(category: CleanCategory): List<CleanPackageItem> =
        items.filter { it.category == category && it.installed }

    fun activeCount(category: CleanCategory): Int =
        detected(category).count { it.enabled }

    fun disabledCount(category: CleanCategory): Int =
        detected(category).count { !it.enabled }
}

enum class HardwareGroup(val title: String, val summary: String) {
    DisplayPen("显示与手写笔", "手写笔低延迟、HDR 与字体"),
    AudioBluetooth("音频与蓝牙", "SSC / L2HC、LHDC 与设备图"),
    KeysPower("按键与电源", "软重启菜单、双击电源与音量键"),
    PerformancePeripherals("性能与外设", "GPU 频率、Wi-Fi 低延迟与手柄"),
}

data class KsuModuleState(
    val id: String,
    val name: String,
    val version: String,
    val enabled: Boolean,
    val pendingReboot: Boolean = false,
)

data class DeviceEnvironment(
    val model: String,
    val buildDisplay: String,
    val androidVersion: String,
    val rootGranted: Boolean,
    val ksuVersion: String,
    val vectorActive: Boolean,
    val widevineLevel: String,
    val discoverStatus: String,
    val crashGuardPaused: Boolean,
    val activeGeoTz: String,
    val modules: List<KsuModuleState> = emptyList(),
    val loading: Boolean = false,
    val lastError: String? = null,
) {
    val discoverAttached: Boolean get() = discoverStatus == "attached"
    fun module(id: String): KsuModuleState? = modules.firstOrNull { it.id == id }
}

data class SystemConfigState(
    val leftPage: LeftPageMode = LeftPageMode.Google,
    val panelWidgets: Boolean = false,
    val tabletGrid: Boolean = false,
    val dockSearchIcon: Boolean = true,
    val circleToSearch: Boolean = true,
    val wakeVoice: Boolean = true,
    val cornerAssist: Boolean = true,
    val powerKeyAssist: Boolean = true,
    val protectGoogleApps: Boolean = true,
    val spoofGlobal: Boolean = true,
    val googleSettingsEntry: Boolean = true,
    val defaultBrowser: Boolean = true,
    val googlePlayMarket: Boolean = true,
    val nativeFilePicker: Boolean = true,
    val pushWakeClosedApps: Boolean = true,
    val relaxMemoryTrim: Boolean = false,
    val keepServicesClearAll: Boolean = false,
    val hideRoot: Boolean = false,
    val blockOta: Boolean = false,
    val themeStoreUnlock: Boolean = false,
    val trustedWifiUnlock: Boolean = false,
    val settingsEntry: Boolean = false,
    val koreanOverlay: Boolean = false,
    val hideDevNotification: Boolean = false,
    val monoNotifIcon: Boolean = false,
    val hideColorSbIcon: Boolean = false,
    val shashaHookActive: Boolean = false,
    val shashaSysuiHookActive: Boolean = false,
    val browserWebViewKeepAlive: Boolean = false,
    val cnFallbackDnsFixed: Boolean = false,
    val privateDnsMode: String = "off",
    val privateDnsHost: String = "",
    val hansDropCount: Long = 0L,
    val aaaaRejectCount: Long = 0L,
)

data class HardwareConfigState(
    val penApps: Set<String> = emptySet(),
    val penBoost: Boolean = true,
    val netflixHdr: Boolean = false,
    val codecSsc: Boolean = true,
    val codecL2hc: Boolean = true,
    val customEarbudArt: Boolean = false,
    val btPhoneLink: Boolean = false,
    val powerMenuSoftReboot: Boolean = false,
    val powerDoubleTap: Boolean = false,
    val powerDoubleTapApp: String = "",
    val gpuBootId: String = "",
    val gpuFloorMhz: Int = -1,
    val gpuAvailableMhz: List<Int> = emptyList(),
    val gpuIfpcEnabled: Boolean? = null,
    val wifiLowLatency: Boolean = false,
)

data class AppPolicyEntry(
    val packageName: String,
    val label: String,
    val refreshTier: RefreshTier = RefreshTier.Auto,
    val keepAlive: Boolean = false,
    val hideRoot: Boolean = false,
    val penLowLatency: Boolean = false,
    val dozeWhitelisted: Boolean = false,
) {
    val isCustomized: Boolean
        get() = refreshTier != RefreshTier.Auto || keepAlive || hideRoot || penLowLatency || dozeWhitelisted
}

data class AppNotificationDiag(
    val packageName: String,
    val notificationsEnabled: Boolean,
    val batteryUnrestricted: Boolean,
    val backgroundAllowed: Boolean,
    val details: String,
)

data class DiagnosticsSnapshot(
    val summary: String,
    val mounts: String,
    val vectorLogTail: String,
)
