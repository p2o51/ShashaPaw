# ShashaPaw — Agent Brief

ShashaPaw is a Jetpack Compose + Material 3 Expressive control center for OPPO Pad Mini (ColorOS 17), built in the **Yoin design language** (`~/Developer/Yoin`, sibling to PiliPaw and CronPaw) on top of the open-source [Spectrum](https://github.com/JngVedere/Spectrum) (`GPL-3.0-only`) hook and root capability model.

## Build & Verify

```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
export ANDROID_HOME="/Users/gpo/Library/Android/sdk"
./gradlew :app:compileDebugKotlin --console=plain -q
```

- Do NOT install test APKs on device before UI review screenshots (Compact phone + Medium/Expanded tablet) are approved by 51 (`pawify` Boundary A1).
- Every release build embeds version + git short hash in `BuildConfig.GIT_HASH` and Settings > 关于 (`pawify` Boundary A3).

## Package Ownership & Architecture

```text
app/src/main/java/com/gpo/shashapaw/
├── ShashaPawApp.kt              # Application init (AppSettings, CrashLog)
├── MainActivity.kt              # Edge-to-edge host, PawTheme, SnackbarHost
├── core/
│   ├── settings/AppSettings.kt  # Observable SharedPreferences keys (register-per-feature)
│   ├── debug/CrashLog.kt        # Local crash log & copyable diagnostics (Boundary A4)
│   └── bridge/                  # Future Root / KernelSU / Vector / Spectrum engine adapters
│       ├── SystemModels.kt      # Domain models for Overview, System, Apps, Hardware
│       └── ShashaRepository.kt  # Read/write boundary (fake/preview stub in Phase 0, wired later)
├── navigation/
│   ├── Routes.kt                # Top-level 4 domains + Settings / Detail routes
│   └── ShashaNavHost.kt         # Adaptive shell (Compact bottom pill, Medium/Expanded rail + 2-pane)
├── feature/
│   ├── overview/                # 概览仪表盘与高频快捷动作台
│   ├── system/                  # 桌面与负一屏、Google 与国行解除、默认应用、后台、国际化
│   ├── apps/                    # 单应用四维策略（刷新率 / 低延迟音频 / 保活 / 隐藏 Root）与通知诊断
│   ├── hardware/                # 显示与笔、音频与蓝牙、按键与电源、性能与外设
│   └── settings/                # 外观、备份恢复、诊断日志、版本与开源许可
└── ui/
    ├── theme/                   # Ported Yoin/Paw kit (PawTheme, ExpressiveColorSchemeFactory, Motion, Shape, Type, RichHaptics)
    └── components/              # Adaptive, ExpressivePageBackground, TopBars, seam/ (tide dissolve), ExpressiveRows
```

### Upstream Spectrum Integration Boundary
- Upstream Spectrum hooks (`dev.opd.spectrum.google.hook.*`, `BtCodecs`, `tools.sh`) stay isolated behind `core/bridge/` when wired in Phase 1+.
- Never leak `tools.sh` exit codes, raw property names (`persist.spectrum.*`), or package IDs into user-facing UI labels (keep technical diagnostics strictly inside `feature/settings/Diagnostics` or info sheets).

## Non-Negotiable Yoin / Pawify Guardrails

1. **Paw kit only**: reuse `ui/theme/*`, `ui/components/seam/*`, `ExpressivePageBackground`, `PawLargeTopBar`, `RichHaptics`, and `:yoin-symbols`. Do not add `material-icons-extended`.
2. **Flat expressive blocks**: zero `HorizontalDivider`, zero outlined cards, zero drop shadows, zero blur. Use `surfaceContainer*` + `YoinContainerShapes.Card` + spacing (4–8dp inside groups, 20–24dp between groups).
3. **Springs only**: use `YoinMotion.*Spec()` / `MaterialTheme.motionScheme`. No fixed-duration `tween()` for state/layout changes.
4. **Copy = labels**: no instructional sentences ("点击…可以…"), no bullet/dot metadata concatenation (`·`, `•`, `|`).
5. **Adaptive first**: Compact (< 600dp), Medium (600–840dp), Expanded (≥ 840dp), and short landscape (< 480dp height). Expanded uses two-pane master-detail; never stretch lists across 1260dp.
6. **License compliance**: GPL-3.0-only. Keep `LICENSE.md` and `NOTICE.md` accurate whenever upstream code is imported or modified.
