package com.gpo.shashapaw.core.bridge

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Phase 0 structural state holder.
 * Phase 1 will plug Spectrum's RootControl / tools.sh / Vector status reader behind this interface
 * without changing any Compose UI layer.
 */
object ShashaRepository {
    private val _env = MutableStateFlow(
        DeviceEnvironment(
            model = "OPD2515",
            buildDisplay = "17.0.1.201 (CN01)",
            androidVersion = "17",
            rootGranted = true,
            ksuVersion = "KernelSU 3.3.2",
            vectorActive = true,
            widevineLevel = "L1",
            discoverAttached = true,
            crashGuardArmed = true,
            activeFontModule = "Google Sans Flex + 鸿蒙 2.040",
            activeGeoTz = "Asia/Tokyo",
        ),
    )
    val env: StateFlow<DeviceEnvironment> = _env.asStateFlow()

    private val _system = MutableStateFlow(SystemConfigState())
    val system: StateFlow<SystemConfigState> = _system.asStateFlow()

    private val _hardware = MutableStateFlow(HardwareConfigState())
    val hardware: StateFlow<HardwareConfigState> = _hardware.asStateFlow()

    private val _apps = MutableStateFlow(
        listOf(
            AppPolicyEntry("com.gpo.yoin", "Yoin", RefreshTier.Hz165, lowLatencyAudio = true, keepAlive = true),
            AppPolicyEntry("com.gpo.pilipala", "PiliPaw", RefreshTier.Hz120, keepAlive = false),
            AppPolicyEntry("com.gpo.cronpaw", "CronPaw", RefreshTier.Auto, keepAlive = true),
            AppPolicyEntry("com.google.android.googlequicksearchbox", "Google", RefreshTier.Auto, keepAlive = true),
            AppPolicyEntry("com.android.vending", "Google Play 商店", RefreshTier.Auto, hideRoot = false),
            AppPolicyEntry("com.tencent.mm", "微信", RefreshTier.Hz120, keepAlive = true, hideRoot = true),
            AppPolicyEntry("com.netflix.mediaclient", "Netflix", RefreshTier.Hz120, hideRoot = true),
            AppPolicyEntry("com.nearme.note", "便签", RefreshTier.Hz120),
        ),
    )
    val apps: StateFlow<List<AppPolicyEntry>> = _apps.asStateFlow()

    fun updateSystem(transform: (SystemConfigState) -> SystemConfigState) {
        _system.update(transform)
    }

    fun updateHardware(transform: (HardwareConfigState) -> HardwareConfigState) {
        _hardware.update(transform)
    }

    fun updateApp(packageName: String, transform: (AppPolicyEntry) -> AppPolicyEntry) {
        _apps.update { list -> list.map { if (it.packageName == packageName) transform(it) else it } }
    }
}
