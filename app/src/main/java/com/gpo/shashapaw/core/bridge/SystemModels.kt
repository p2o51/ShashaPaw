package com.gpo.shashapaw.core.bridge

enum class LeftPageMode(val label: String) {
    Stock("速览"),
    Google("Discover"),
    None("关闭"),
}

enum class RefreshTier(val label: String) {
    Auto("自动"),
    Hz60("60 Hz"),
    Hz90("90 Hz"),
    Hz120("120 Hz"),
    Hz144("144 Hz"),
    Hz165("165 Hz"),
}

enum class SystemGroup(val title: String, val summary: String) {
    Launcher("桌面与负一屏", "Discover、网格与小组件"),
    GoogleGlobal("Google 与国行解除", "画圈搜索、语音与国际版标记"),
    DefaultApps("默认应用接管", "浏览器、Play 与文件选择器"),
    BackgroundSecurity("后台与隐私", "推送唤醒、隐藏 Root 与免密"),
    LocaleBackup("国际化与入口", "系统设置入口与韩语补全"),
}

enum class HardwareGroup(val title: String, val summary: String) {
    DisplayPen("显示与手写笔", "手写笔低延迟、HDR 与字体"),
    AudioBluetooth("音频与蓝牙", "SSC / L2HC、LHDC 与设备图"),
    KeysPower("按键与电源", "软重启菜单、双击电源与音量键"),
    PerformancePeripherals("性能与外设", "GPU 频率、Wi-Fi 低延迟与手柄"),
}

data class DeviceEnvironment(
    val model: String,
    val buildDisplay: String,
    val androidVersion: String,
    val rootGranted: Boolean,
    val ksuVersion: String,
    val vectorActive: Boolean,
    val widevineLevel: String,
    val discoverAttached: Boolean,
    val crashGuardArmed: Boolean,
    val activeFontModule: String,
    val activeGeoTz: String,
)

data class SystemConfigState(
    val leftPage: LeftPageMode = LeftPageMode.Google,
    val panelWidgets: Boolean = true,
    val tabletGrid: Boolean = true,
    val dockSearchIcon: Boolean = false,
    val circleToSearch: Boolean = true,
    val wakeVoice: Boolean = true,
    val protectGoogleApps: Boolean = true,
    val spoofGlobal: Boolean = true,
    val googleSettingsEntry: Boolean = true,
    val defaultBrowser: Boolean = true,
    val googlePlayMarket: Boolean = true,
    val nativeFilePicker: Boolean = true,
    val pushWakeClosedApps: Boolean = true,
    val relaxMemoryTrim: Boolean = true,
    val keepServicesClearAll: Boolean = true,
    val hideRoot: Boolean = true,
    val blockOta: Boolean = false,
    val themeStoreUnlock: Boolean = false,
    val trustedWifiUnlock: Boolean = false,
    val settingsEntry: Boolean = true,
    val koreanOverlay: Boolean = false,
)

data class HardwareConfigState(
    val penLowLatencyCount: Int = 2,
    val netflixHdr: Boolean = false,
    val fontWeight: Int = 400,
    val codecSsc: Boolean = true,
    val codecL2hc: Boolean = true,
    val lhdcWhitelistCount: Int = 0,
    val customEarbudArt: Boolean = true,
    val btPhoneLink: Boolean = false,
    val powerMenuSoftReboot: Boolean = true,
    val powerDoubleTapApp: String = "未设置",
    val mediaVolumeCustom: Boolean = false,
    val blockVolumeUp: Boolean = false,
    val gpuFloorPreset: String = "系统自动",
    val gpuIfpcEnabled: Boolean = true,
    val wifiLowLatency: Boolean = false,
)

data class AppPolicyEntry(
    val packageName: String,
    val label: String,
    val refreshTier: RefreshTier = RefreshTier.Auto,
    val lowLatencyAudio: Boolean = false,
    val keepAlive: Boolean = false,
    val hideRoot: Boolean = false,
    val notificationHealthy: Boolean = true,
) {
    val isCustomized: Boolean
        get() = refreshTier != RefreshTier.Auto || lowLatencyAudio || keepAlive || hideRoot
}
