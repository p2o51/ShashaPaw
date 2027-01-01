# ShashaPaw

OPPO Pad Mini（`OPD2515` / ColorOS 17）专属系统控制中心，以 **Jetpack Compose + Material 3 Expressive** 按 **Yoin / Paw 设计语言**重构。

- 设计主张：[docs/design.md](docs/design.md)
- 架构与开发说明：[docs/AGENT_BRIEF.md](docs/AGENT_BRIEF.md)
- 开源许可与致谢：[LICENSE.md](LICENSE.md) · [NOTICE.md](NOTICE.md)

## 核心能力

- **概览与快捷控制**：实时检测机型、系统版本、KernelSU 版本、Widevine 安全级别、Google Discover 负一屏状态与已挂载的专属 KernelSU 模块，支持安全软重启与桌面快速重启。
- **通知与推送加固**：
  - **隐藏「开发者选项已开启」通知**：移除 ColorOS `com.android.systemui.send_developer_mode_notification` 特性开关并持久化到 KernelSU `post-fs-data.d`，立即隐藏且重启不复现，同时完整保留开发者选项与 USB 调试。
  - **通知栏单色小图标 (Monochrome)**：内置轻量 Vector (`libxposed` API 102) 模块（作用域为 `system` 与 `com.android.systemui`，不与 Spectrum 冲突），拦截 ColorOS `OplusNotificationFixHelper.fixSmallIcon` 强替彩色图标行为，内置 67 个常见中国 App 包名（54 套单色矢量图标）自动适配，并支持在顶栏状态栏自动隐藏未适配的彩色通知图标（下拉通知栏正常保留），开启后开关实时生效。
  - **FCM 与 OPPO 推送稳定性**：实时监测 `GcmService` 长连接、心跳周期、历史断连时长与 OPPO 原生推送（`com.heytap.mcs`），支持一键关闭 ColorOS「睡眠待机断网」（防夜间 FCM 掉线）、一键发送 FCM 心跳唤醒，以及在应用策略中为指定应用单独加白 Doze。
- **净化与去广告（全部可逆）**：
  - **一键关闭系统广告**：关闭 ColorOS 个性化广告、用户体验改进计划与 OAID 追踪，并按本机实测冻结广告与商业化推广组件（明确保留 `com.heytap.mcs` 原生推送）。
  - **一键禁用小额贷与预装**：按本机检测一键冻结欢太金融 / 钱包借贷导流、商城会员及国行预装商业化组件（保留 NFC / 安全支付），支持逐项开关与一键恢复。
- **系统与 Google**：负一屏模式切换（速览 / Google Discover / 关闭）、桌面网格、画圈搜索、语音与助手、国际版标记、默认应用接管、后台保活与屏蔽 OTA。
- **应用策略**：手机单栏 / 平板双栏自适应，按应用配置刷新率（自动 / 60 / 90 / 120 / 144+ Hz）、后台保活、隐藏 Root，以及实时通知权限与待机分组诊断。
- **硬件与诊断**：SM8845P GPU 最低频率与帧间省电（IFPC）、Wi-Fi 低延迟、手写笔加速、蓝牙编码（SSC / L2HC）、字体与 Widevine L3 模块管理，以及一键复制系统挂载与 Vector 模块诊断日志。

## 环境要求

- Android 12+（主要面向 OPPO Pad Mini / ColorOS 17，兼容主流 ColorOS 14–17 设备）
- 已获取 Root 权限（推荐 KernelSU）
- Hook 类能力需配合已激活的 [Spectrum](https://github.com/JngVedere/Spectrum)（Vector / LSPosed 模块）

## 构建

```bash
./gradlew :app:assembleDebug
```

## 开源许可

本项目以 **GNU General Public License v3.0 only (`GPL-3.0-only`)** 开源，详见 [LICENSE.md](LICENSE.md) 与 [NOTICE.md](NOTICE.md)。
