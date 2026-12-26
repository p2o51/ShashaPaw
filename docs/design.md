# ShashaPaw 设计主张

ShashaPaw 是面向 OPPO Pad Mini（ColorOS 17）的原生系统控制中心与 Root/Xposed 能力台，使用 **Jetpack Compose + Material 3 Expressive** 按 **Yoin 设计语言**重写（与 PiliPaw、CronPaw 同系）。上游底层能力参考并复用开源项目 [Spectrum](https://github.com/JngVedere/Spectrum)（`GPL-3.0-only`），UI 与交互架构全部按 Yoin 品味重新设计，不做换皮。

这份文档是 UI、信息架构与交互决策的真相源；代码与文档冲突时以文档为准。

---

## 0. 已定原则

- **协议与来源**：`GPL-3.0-only`，包名 `com.gpo.shashapaw`，仓库 `~/Developer/ShashaPaw`。完整保留 Spectrum、Ember、Coogle、ColorCTS、Rumblebridge、HiddenApiBypass、Yoin、PiliPaw、CronPaw 的著作权与许可声明（见 `NOTICE.md`）。
- **核心目标**：把原本拆散在 11 个平级标签页里的开发者工具箱，重组成轻盈、顺手、平板一等公民的 Paw 控制中心；同时预留干净的扩展位，方便后续按需接入个人常用模块（可变字体、海外自动地理时区等）。
- **不删上游功能（B6）**：Spectrum 原版每一项功能都有明确归宿，只按使用频率和重要性重排层级，不擅自裁切。
- **先看结构与截图，再装包（A1）**：UI 改动先出手机（Compact）与平板（Medium / Expanded）双尺寸评审图，经作者确认后再进入真机安装与实测。

---

## 1. 信息架构（4 主域 + 设置）

将 Spectrum 原版的 11 个平级 Tab 按**使用频率与心智归属**收拢为 4 个主域，加上右上角独立的「设置」入口（外观、备份、诊断日志、版本与开源许可）：

| 主域 | 定位 | 承接功能（含原 Spectrum 全量映射） |
|---|---|---|
| **概览** | 设备体检与高频动作台 | 设备与环境状态（Root / Vector / Widevine / 连续崩溃保护）· 高频快捷操作（软重启、重启桌面、负一屏快切、Wi-Fi 低延迟）· 扩展模块状态卡（预留：可变字体、自动地理时区）· 诊断日志快捷入口 |
| **系统** | 桌面、Google 与系统行为 | **桌面与负一屏**：桌面负一屏（Discover / 速览 / 关闭，含 AOT 反优化与 Direct Boot 修复）、负一屏应用小组件、平板桌面网格、任务栏搜索图标<br>**Google 与国行解除**：Circle to Search、语音唤醒（含息屏 Hey Google）、国行限制解除（保护 Google 应用 / 国际版声明 / 设置页入口）、Google 助手/搜索/服务快捷跳转<br>**默认应用**：默认浏览器接管、Google Play 商店接管、Android 原生文件选择器<br>**后台与安全**：内存与后台推送策略、隐藏 Root 总开关、屏蔽 OTA 更新、受信任 Wi-Fi 免密、主题商店限制解除、在系统设置中显示入口<br>**国际化（低频折叠）**：韩语补全（原版保留，默认折叠收纳） |
| **应用** | 单应用四维策略 | 原生 SearchBar 实时搜应用名/包名 · 筛选胶囊（全部 / 已配置）· 每应用支持四项策略：刷新率、低延迟音频、后台保活、隐藏 Root 覆写 · 点应用名弹出通知状态诊断底部面板 |
| **硬件** | 显示、音频、按键与性能 | **显示与笔**：手写笔低延迟（应用列表）、Netflix HDR、系统临时字体（以及后续真可变字体模块槽位）<br>**音频与蓝牙**：SSC / L2HC 编解码与槽位、LHDC v3 白名单、蓝牙设备图与图标、跨品牌通话与短信联动<br>**按键与电源**：电源菜单默认软重启、双击电源键启动应用、媒体音量步进与屏蔽音量上键<br>**性能与外设**：GPU 最低频率与 IFPC 帧间省电、Wi-Fi 低延迟模式、外接手柄震动测试 |

**设置页（独立推页 / 宽屏右侧展开）**：
- 外观：深浅模式、壁纸双种子表现力配色 / 系统动态色 / 自定义主色与强调色
- 备份与恢复：Spectrum 兼容配置导出/导入（导入前预览变更 + 一键撤回）
- 诊断与日志：Vector 模块日志、Discover 接入状态、一键复制诊断信息、应用崩溃日志（遵守 Pawify A4）
- 关于：版本号 + Git commit hash（遵守 Pawify A3）、更新检查、开源许可与第三方致谢

---

## 2. 响应式布局（第一天即一等公民）

按 Yoin 断点：
- **Compact（< 600dp，手机）**：底部悬浮胶囊导航栏（4 项），页面单列，详情使用 `ModalBottomSheet` 或独立推页（含预测性返回）。
- **Medium（600–840dp，OPPO Pad Mini 竖屏 800dp）**：左侧精简 `NavigationRail` + 居中阅读/卡片流（最大宽度 `720dp`），概览区用 2 列错落卡片。
- **Expanded（≥ 840dp，OPPO Pad Mini 横屏 1260dp）**：左侧 `NavigationRail` + **主从双栏**（左栏 `360–420dp` 放分组目录或应用列表，右栏原地展开控制面板/单应用策略详情，任何文本列不拉满 1260dp）。
- **横屏低高度（< 480dp）**：优先判断，自动压缩顶栏高度，避免导航挤占内容。

---

## 3. 视觉、组件与动效（继承 Yoin / PiliPaw / CronPaw）

- **色彩**：双种子 `ExpressiveColorSchemeFactory`（壁纸双种子 SPEC_2025 `SchemeExpressive`）+ 极轻度 `ExpressivePageBackground(intensity = 0.32f)` 顶部空气感晕染（相比封面页大幅调轻，避免浅色底发闷发暗）。所有色彩 token 走 `MaterialTheme.colorScheme.*`。
- **表面与层次**：完全扁平，**零描边、零分割线、零阴影、零模糊**；组内紧（`4dp–8dp`），组间松（`20dp–24dp` + 小标题）；卡片统一使用 `surfaceContainer*` + `YoinContainerShapes.Card`（连续圆角）。
- **错落节奏**：不用一排排千篇一律的等高列表行。概览页采用「主状态大卡 + 彩色圆/方快捷操作块 + 紧凑状态行」的错落层次；各控制页按频率把核心开关做在顶部 `connected ButtonGroup / ToggleButton`，次级项收纳在紧凑设置行中。
- **MD3 Expressive 组件映射**：
  - 单选档位（如负一屏三选一、主题模式、刷新率档位）→ `connected` 单选 `ButtonGroup` / `ToggleButton`
  - 一串并列开关（如后台三项策略、高频快捷开关）→ `connected` 多选 `ToggleButton` 组
  - 有当前值的设置项 → 紧凑列表行，右侧显示当前值（不重复显示两遍，不用药丸套行）
  - 唯一主操作（如「执行软重启」）→ `Filled` 按钮（同组最多一个）；危险/还原操作 → `Outlined` 放末尾
  - 加载状态 → `LoadingIndicator` / `ContainedLoadingIndicator`（不用传统圆圈 spinner）
- **顶栏与溶解**：列表页全部采用 `PawLargeTopBar`（`LargeFlexibleTopAppBar`）+ Yoin `seam` 顶栏溶解（默认 `tide` 样式）。
- **字体与图标**：正文与数字统一 `MaterialTheme.typography.*`（Google Sans Flex），数字采用加粗数值 + 安静标签；图标一律使用 `:yoin-symbols`（`YoinSymbols`），不引入 `material-icons`。
- **文案**：标签而非说教。不写「点击……可以……」引导句，不用「·」「•」「|」拼接元数据；详细技术说明折叠在行尾信息图标的底部面板中按需展开。
- **动效与触感**：全部使用 `YoinMotion` 弹簧（不用固定时长 `tween`），所有状态/位置/展开变化均有弹簧动画，弹窗必须走 `hide()` 退场；触感统一走 `RichHaptics`。
