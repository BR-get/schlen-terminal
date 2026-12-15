# Winlator v11.3.0 审计（阶段 A 草稿）

审计日期：2026-12-15
上游：https://github.com/brunodev85/winlator
基线：最新 release tag `v11.3.0`（Winlator 11.3，2026-12-10）
上游许可证：LGPL-2.1

## 1. 上游仓库结构与子模块

根仓 `v11.3.0` 下 `.gitmodules`：

| 子模块 | 路径 | 上游 URL | tag 指向提交（审计记录） | 许可证 |
|---|---|---|---|---|
| app | `app` | https://github.com/brunodev85/winlator-app | `a030f552f452158a2db64fdb32b490fa19c0b48d` | LGPL-2.1 |
| vortek | `vortek` | https://github.com/brunodev85/vortek | `b1730c5def9b575672e671aee11d79ae7adc63d1` | LGPL-2.1 |
| gladio | `gladio` | https://github.com/brunodev85/gladio | `116c0d14dedbea3bd057f98f1db138bb1efe225e` | LGPL-2.1 |

根仓目录：`android_alsa/`、`glibc_patches/`、`input_controls/`、`installable_components/`、`wine_addons/`、`app/`、`vortek/`、`gladio/`、`.github/`、`logo.png`、`README.md`、`LICENSE` 等喵。

## 2. 图形功能裁剪候选清单（基于 winlator-app 树扫描）

以下路径来自 `winlator-app` main 树（阶段 D 需按 `v11.3.0` 实际子模块 commit 再逐项扫描引用）：

| 类别 | 对象/路径 | 扫描数量/备注 | 处理建议 |
|---|---|---|---|
| XServer | `app/src/main/java/com/winlator/xserver/**`（116 个路径含目录/文件） | X11 服务端与核心类 | 删除 |
| XServer UI/组件 | `XServerDisplayActivity.java`、`widget/XServerView.java`、`xenvironment/components/XServerComponent.java`、`xserver/DesktopHelper.java`、`widget/*` 等 | 与 XServer/虚拟桌面相关，需按引用清理 | 删除或替换为 Console-only 组件 |
| DXVK/VKD3D | `app/src/main/assets/dxwrapper/*`（20 个路径，含 `dxvk-1.10.3.tzst`、`dxvk-2.4.1.tzst`、`vkd3d-2.14.1.tzst`、`cnc-ddraw-7.1/`） | 图形包装器与着色器资源 | 删除 |
| DXVK/VKD3D UI | `contentdialog/DXVKConfigDialog.java`、`VKD3DConfigDialog.java` 及对应 layout | 图形配置对话框 | 删除 |
| Turnip/Gallium 配置 | `contentdialog/TurnipConfigDialog.java` + layout；`assets/graphics_driver/turnip-26.2.0.tzst`、`zink-22.2.5.tzst`、`virgl-23.1.9.tzst` | 图形驱动资源/配置 | 删除 |
| Vortek | `app/src/main/cpp/vortekrenderer/**`（53 个路径）+ `assets/graphics_driver/vortek-3.0.tzst` + 子模块 `vortek/` | 图形渲染器 | 删除 |
| Gladio | `app/src/main/cpp/gladiorenderer/**`（45 个路径）+ `assets/graphics_driver/gladio-1.2.tzst` + 子模块 `gladio/` | 图形渲染器 | 删除 |
| VirGL | `app/src/main/cpp/virglrenderer/**`（131 个路径）+ `assets/graphics_driver/virgl-23.1.9.tzst` | VirGL 服务端 | 删除 |
| 游戏控制 | `app/src/main/assets/inputcontrols/**`（46 个路径）及对应 controls/overlay 类（阶段 D 全量扫描） | 游戏虚拟按键/图标 | 删除 |
| 虚拟桌面 | `xserver/DesktopHelper.java`、桌面/显示相关 Activity/窗口布局 | 无独立 `virtual` 路径；与 XServer 一同审计 | 删除 |
| 图形相关原生库 | `libadrenotools/`（含 LICENSE）、`midihandler/fluidsynth` 等待审计 | 图形驱动加载/音频；按 Console Runtime 需要决定 MIDI 是否保留 | 阶段 D 逐项核对 |

### 明确保留候选

| 类别 | 路径/组件 | 说明 |
|---|---|---|
| Wine 核心 | `app/src/main/java/com/winlator/core/WineInfo.java`、`WineInstaller.java`、`WineRegistryEditor.java`、`WineStartMenuCreator.java`、`wine_startmenu.json`、`wine_debug_channels.json` 等 | 保留 Wine 安装、Prefix、注册表基础 |
| Box64 | `assets/box64/box64-0.4.4.tzst`、`default.box64rc`、`env_vars.json`、`java/com/winlator/box64/**` | 保留用于 x86/x86-64 WoW64；二进制资产迁移至 `schlen-assets` |
| glibc ARM64 RootFS | `assets/rootfs.tzst`、`assets/rootfs_patches.tzst`、`java/com/winlator/xenvironment/RootFS.java`、`RootFSInstaller.java` | 保留并迁移至 `schlen-assets` |
| glibc 补丁 | 根仓 `glibc_patches/**` | 保留并纳入许可证审计与源码归档 |
| 安装组件 | `installable_components/**`、`wine_addons/**` | 需逐项审计许可与体积；迁移到资产 Manifest |
| ALSA | `android_alsa/**` | 阶段 D 确认 Console 音频/运行是否需要，必要时保留或精简 |
| Android 兼容补丁 | winlator-app 的 `cpp/winlator`、box64 包装、环境配置基础 | 保留并改造为 Console Runtime |
| 系统/构建基础 | Gradle、Manifest、资源中非图形部分 | 保留重写为 ST Windows Runtime 管理界面 |

## 3. 图形裁剪执行注意

1. 阶段 D 应先在 `BR-get/winlator-app` `schlen/main` 上建立基线提交，再按类别批量删除，并用编译错误/引用扫描清理残留（`XServerDisplayActivity`、`XServerView`、`XServerComponent`、图形 Dialog、Vortek/Gladio/VirGL native CMake 目标与 JNI 入口等）喵。
2. `app/src/main/cpp/CMakeLists.txt`、AndroidManifest、布局 XML、strings、preferences、安装流程中需同步移除 XServer/graphics 选项，避免残留资源或构建失败喵。
3. 所有 `assets/dxwrapper`、`assets/graphics_driver`、`inputcontrols` 在确认不再引用后从 fork 当前 HEAD 删除；资产若需保留作历史审计，不进入 APK/Release喵。
4. 裁剪完成后检查 APK 体积与运行时依赖，确认 Wine + Box64 + Console/CMD 路径无图形库强依赖喵。

## 4. LGPL-2.1 义务与集成边界

- Winlator 根仓、winlator-app、vortek、gladio 均为 LGPL-2.1；fork 到 BR-get 时保留上游 LICENSE、版权声明与 Git 历史喵。
- 计划将 Winlator 衍生代码作为独立 LGPL-2.1 模块仓库集成进 ST APK；ST 自研 Apache-2.0 代码与 LGPL 模块保持文件/模块级边界，不把 LGPL 代码混入 Apache-2.0 文件喵。
- 公开分发时需提供：
  - LGPL-2.1 许可证全文与 NOTICE；
  - Winlator fork 对应源码（含 `schlen/main` 修改提交与构建脚本）；
  - 修改声明（相对上游 v11.3.0 的变更概述）；
  - 满足 LGPL-2.1 可重链接/替换要求的材料（阶段 A 建议在正式实现时生成对应源码/构建/对象文件方案，并随 Release 提供）；
  - 第三方 Wine/Box64/glibc 等组件各自的许可证与源码链接喵。
- `wine_addons`、`installable_components`、`rootfs.tzst` 内二进制需要解包逐一核对许可证（包括 Wine Mono/Gecko、MinGW runtime、字体等），未核对前不进入公开资产 Release喵。

## 5. 后续 fork 操作清单（阶段 D）

- [ ] `BR-get/winlator`：从上游 `v11.3.0` 创建 fork，保留 main/tags，建立 `schlen/main`，同步上游历史喵。
- [ ] `BR-get/winlator-app`：从 `winlator-app` 创建 fork，建立 `schlen/main`；将根仓 `app` 子模块改指向它喵。
- [ ] 移除 `vortek`、`gladio` 子模块与工作树引用喵。
- [ ] 按上表裁剪图形/游戏组件并验证 Console Runtime 构建喵。
- [ ] 保留 Wine + Box64 WoW64 + glibc ARM64 RootFS + Wine Prefix 基础喵。
- [ ] 改造 ST Windows Runtime 管理界面、PTY Console Bridge 与资产 Manifest 集成喵。
