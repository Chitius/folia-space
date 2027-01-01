<div align="center">

<img src="docs/images/app_icon.png" alt="Folia Space App Icon" width="128" height="128" />

# Folia Space

**悬浮于现实空间的无界唱片墙、立体逐字歌词舞台与开放视觉模组生态**

为 **PICO Space Pro（PICO OS 6）** 原生打造的混合现实空间音乐伴侣

[![Version](https://img.shields.io/badge/version-V0.2.0-2563EB?style=flat-square)](#版本历程)
[![Platform](https://img.shields.io/badge/platform-PICO%20OS%206%20%7C%20Spatial%20SDK%206.3.4-0EA5E9?style=flat-square)](#系统要求与快速开始)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.20%20%7C%20Compose%20SpatialUI-7F52FF?style=flat-square)](#空间架构与工程质量)
[![License](https://img.shields.io/badge/license-AGPL--3.0-10B981?style=flat-square)](#开源协议与致谢)

<br />

<img src="docs/images/01-stage-monet-hero.jpg" alt="Folia Space V0.2.0 主舞台莫奈立体歌词" width="960" />

</div>

---

## 为什么是 Folia Space？

**Folia Space** 源自优秀的桌面端开源音乐与歌词视觉项目 [**Folia (`folia-major`)**](https://github.com/chthollyphile/folia-major)，并非简单的平板移植，而是面向 **PICO OS 6 共享空间（Shared Space）** 重新设计的空间原生音乐应用：

- **真正尊重物理空间**：默认无黑框透明悬浮，所有原生控制条、二级效果面板与设置窗全部基于 **PICO SpatialUI** 液态玻璃（Liquid Glass）构建，与现实透视环境自然融为一体。
- **既忠于上游美学，又发挥 XR 纵深**：内嵌原生 18 套艺术逐字歌词引擎与 5 套封面流体背景，同时独创四平面空间立体分层、矩形/心形/圆形场景画布、透明悬浮歌词窗口以及 90 Hz GPU 唱片墙。
- **兼容并扩展社区生态**：内置 **Folium 社区视觉模组市场**，一份社区模组包即可同时运行在桌面端与头显端，并为社区作者提供面向 PICO 空间的专属能力声明规范。

---

## 核心特性一览

### 1. 无界 / 有限布拉维唱片墙（Bravais Poster Wall）

告别传统列表滚动——专辑封面以经典 4 组 `12×8` 蒙德里安网格无缝铺满空间，支持 90 Hz 惯性滑行、有限墙边界切换与亮/暗双套液态玻璃主题：

- **眼手凝视重排**：目光或手柄悬停片刻，当前唱片以物理吸附动效平滑展开为 `6×6` 聚焦大图并自动重排邻近卡片，直出播放与收藏快捷操作。
- **`-4°` 歌单编排竖脊**：点击歌单触发全墙同步翻面过渡，展开带有纹理质感与竖排自动换行的编排竖脊，支持页内筛选、播放全部与一键加入播放队列。
- **海报聚焦叠色 & `Inter + tnum` 排版**：内置轻量 `Inter` 字体与 OpenType 等宽数字（`tnum`），配合三端统一的液态玻璃底部播放胶囊与中性色实时歌词行，时钟与歌词切换零抖动。

<table>
  <tr>
    <td width="50%">
      <img src="docs/images/02-poster-wall-dark.jpg" alt="暗色液态玻璃无界唱片墙" />
      <p align="center"><sub>暗色无界唱片墙 · 统一液态玻璃底部播放胶囊</sub></p>
    </td>
    <td width="50%">
      <img src="docs/images/03-collection-editorial-spine.jpg" alt="-4度歌单编排竖脊" />
      <p align="center"><sub>-4° 歌单编排竖脊 · 竖排换行标题与翻转入场</sub></p>
    </td>
  </tr>
  <tr>
    <td colspan="2">
      <img src="docs/images/04-poster-wall-light.jpg" alt="亮色珠光液态玻璃唱片墙" />
      <p align="center"><sub>亮色珠光主题 · 海报聚焦叠色与中性色实时歌词</sub></p>
    </td>
  </tr>
</table>

---

### 2. 四平面立体歌词舞台与三大场景画布

内置 **18 种艺术歌词视觉引擎**（莫奈、绘光、时计、回环、云阶、浮名、商籁、群唱、调律、花火、町景、雾筏、隐喻、经典等）与 **5 种封面驱动动态流体背景**（隐现、莫奈、穹空、漫游、常景），配合 **2048 点实时音频 FFT** 驱动精准逐字节拍同步：

- **四平面 XR 立体分层**：底层原生流体背景 → 中景画框 / 星轨 / 钟表 / 柔焦景深 → 前景透明逐字歌词核心 → 悬浮液态玻璃控制层，可自由调节立体景深。
- **三大场景画布**：在**矩形**、**心形**与**圆形**画布间一键切换，支持开启**节拍搏动联动**、**轮廓边缘流光**与**背景可读性叠色**，让歌词与封面在空间中呈现独特的舞台形态。

<div align="center">
  <img src="docs/images/05-stage-vinyl-partita.jpg" alt="圆形场景画布与云阶逐字歌词" width="880" />
  <p><sub>圆形场景画布 × 云阶逐字阶梯歌词 × 封面动态流体背景</sub></p>
</div>

---

### 3. 共享空间透明悬浮歌词（Companion Floating Lyrics）

在共享空间中一键切出**独立无边框透明悬浮窗口**，让歌词直接飘浮在浏览器、文档或桌面串流窗口旁：

- **莫奈背靠背双列定制**：悬浮状态下自动呈现「左专辑圆角方画/竖框 + 右光学对齐逐字歌词」的紧致构图，并自动隐去冗余底部波形条。
- **立体中景 & 轻量控制**：支持时计钟表盘与回环水平星轨立体悬浮；底部播放栏与主舞台完全同源，闲置 3.2 秒后自动隐匿，点击悬浮图标即可无缝切回完整舞台。

<div align="center">
  <img src="docs/images/06-companion-monet-floating.jpg" alt="共享空间透明悬浮歌词莫奈背靠背布局" width="880" />
  <p><sub>共享空间透明悬浮歌词 · 莫奈背靠背定制布局与无边框自动隐匿控制条</sub></p>
</div>

---

### 4. 二级折叠效果面板、10 段音频均衡器与个性化体验

- **克制的二级折叠效果面板**：一级面板聚合音量、播放顺序、每首随机、场景/歌词样式/背景类型高频开关与快速微调胶囊；点击展开二级缩略图画廊与单样式「更多设置」详情页。
- **专业 10 段均衡器与 3×3 效果链**：内置水平 / Lo-Fi / 收音机 / 大厅 / 人声 / 低音增强与 2 组自定义槽位，配备低/高频截止、饱和失真、比特降质、抖晃、黑胶噪声、立体声宽度、空间混响与动态压缩 9 项实时效果链调节。
- **音质信号链、AI 双主题与单曲笔记**：查看当前音频采样率/码率与完整信号链；支持基于曲目封面与情绪一键生成亮/暗双套 AI 视觉主题，并为喜爱曲目记录专属单曲笔记。

<div align="center">
  <img src="docs/images/07-effects-and-audio-eq.jpg" alt="二级折叠效果面板与10段音频均衡器" width="880" />
  <p><sub>二级折叠效果面板 × 侧挂 10 段参数均衡器与 3×3 音频效果链（Inter + tnum 数值排版）</sub></p>
</div>

---

## 开放社区模组生态（Folium Mods）

`V0.2.0` 将上游 Folia 的 **Folium 开放模组生态**完整引入 PICO 空间计算平台，同时支持**社区视觉模组**与**可选社区音源模组**：

<div align="center">
  <img src="docs/images/08-folium-mods-marketplace.jpg" alt="Folium 官方社区模组市场" width="880" />
  <p><sub>内置官方社区视觉模组市场 · 兼容性自动分级、一键安装与实时预览图</sub></p>
</div>

### 面向用户的社区模组能力
- **内置官方模组市场**：在 `设置 → 模组市场` 直接浏览、搜索、按兼容性筛选并一键安装/卸载社区歌词样式、动态背景与深度精调模组（自动校验 SHA-256 与清单兼容性）。
- **画布与空间无缝兼容**：所有社区视觉模组均受**矩形 / 心形 / 圆形**场景画布裁切约束，并自动在效果面板中以「`社区`」/「`社区 · PICO`」徽标清晰区分来源。
- **三档性能画质调节**：针对高负载 2D/WebGL 社区模组提供 **原生 `2.0×` / 均衡 `1.5×` / 流畅 `1.0×`** 动态渲染分辨率（DPR）调节，在 PICO Space Pro 上兼顾丝滑帧率与清晰度。
- **空间能力自动判定与手动覆写**：自动识别模组属于透明可分层词效还是全屏独享舞台（从而决定是否启用立体景深与悬浮歌词支持），也允许用户在模组详情中随时切换「自动 / 强制透明 / 强制不透明」。
- **中立内核 + 可选社区音源模组**：遵循桌面版中立合规解耦原则，社区音源模组（如 `folium-netease` 或自定义 `.json` 音源清单）均由用户在 `设置 → 音源与模组` 中按需显式启用与挂载。

### 面向开发者的 PICO 空间适配清单（`mod.json`）

桌面端上游 Folia 会自动忽略 `mod.json` 中的未知顶层字段，因此开发者只需在原有 `mod.json` 中追加可选的 `foliaSpace` 块，即可让**同一份 `.zip` 模组包**同时兼容桌面端，并在 PICO 头显上获得 `PICO` 认证标识、精准空间分层与性能保护：

```json
{
  "id": "my-spatial-lyrics",
  "name": "My Spatial Lyrics",
  "version": "1.0.0",
  "foliumVersion": 1,
  "clientEntry": "dist/client.js",
  "foliaSpace": {
    "specVersion": 1,
    "picoOptimized": true,
    "spatialMode": "transparent-layer",
    "companionSupported": true,
    "recommendedPerfTier": "balanced",
    "maxDpr": 1.5,
    "safeMarginPct": 8
  }
}
```

> 完整的模组能力接口、`spatialMode` 四种模式语义（`transparent-layer` / `opaque-stage` / `dual-plane` / `volumetric-3d`）与渲染性能建议，请查阅专项技术规范：[**`docs/pico-mod-extension-spec.md`**](docs/pico-mod-extension-spec.md)。

---

## 多音源融合矩阵

顶部导航栏遵循桌面版克制原则，默认仅展示已就绪或已登录的音源入口，点击右侧 `+` 按钮即可随时管理全部音源：

| 音源 | 接入形态 | 歌词与封面能力 | 说明 |
|---|---|---|---|
| **本地头显音乐** | 开箱内置 | 内嵌 ID3/FLAC 封面 + `.ttml/.krc/.yrc/.qrc/.lrc` 侧车歌词 | 扫描头显 `Music/FoliaSpace` 等音频目录 |
| **酷狗音乐** | 开箱内置 | 公共检索/歌单 + 原生 KRC 逐字歌词 | 免登可浏览试听，支持登录同步 |
| **QQ 音乐** | 开箱内置 | `ptlogin2` 网页/扫码登录 + 原生 3DES QRC 逐字歌词 | 支持歌单、音质切换与跨源逐字歌词补全 |
| **波点音乐** | 开箱内置 | 扫码 / Cookie 登录 + 歌单检索与播控 | 轻量流行曲库接入 |
| **YouTube Music** | 开箱内置 | 网页登录 / 匿名检索 + 国际曲库封面 | 适合海外与日韩/欧美曲库 |
| **飞牛音乐（fnOS）** | 开箱内置 | 自托管 NAS 地址与账号直连 | 家庭局域网私人无损曲库 |
| **Navidrome / OpenSubsonic** | 开箱内置 | 标准 OpenSubsonic API 直连 | 兼容 Navidrome / Gonic / Subsonic |
| **LX 洛雪音源脚本** | 开箱内置 | 支持导入与沙箱执行自定义音源脚本 | 扩展自定义解析能力 |
| **PC Folia 桥接** | 开箱内置 | 通过 USB 反向代理或局域网接管桌面端播控与逐字歌词 | 配合仓库内 `tools/folia-lan-bridge.mjs` 使用 |
| **社区音源模组（Folium）** | 可选挂载 | 如 `folium-netease`（扫码/网页登录 + YRC 逐字歌词） | 默认关闭，需在设置中显式启用 |
| **匿名歌词补全** | 可选开启 | AMLLDB TTML + 跨源逐字歌词 / LRCLIB 兜底 | 自动为本地与自托管曲目补齐精美逐字歌词 |

---

## 系统要求与快速开始

### 运行环境
- **目标设备**：PICO Space Pro（**PICO OS 6**，Android API 35+，`arm64-v8a`）或 PICO Emulator 6.3+（`x86_64`）
- **本地音乐目录**：将音频（`.flac` / `.mp3` / `.m4a` / `.wav` / `.ogg`）与同名歌词侧车放入头显 `/sdcard/Music/FoliaSpace/`

### 从源码构建与运行

环境要求：**JDK 17**（编译目标 JVM 11/17）、**Android SDK API 35**、**Gradle 8.13**（仓库内置 Wrapper，外部依赖全部来自公开 HTTPS Maven 源，无需 Node 构建步骤）。

```powershell
# 1. 运行全量 JVM 单元测试（含 169 项架构防呆、歌词解析、音源与持久化单测）
.\gradlew.bat testDebugUnitTest --no-daemon

# 2. 构建双 ABI 调试安装包（arm64-v8a + x86_64）
.\gradlew.bat assembleDebug --no-daemon

# 3. 构建发布包（未签名，适用于 PICO VibeLab 云端签名）
.\gradlew.bat assembleRelease --no-daemon

# 4. 安装并启动到已连接的 PICO 设备或模拟器
pico-cli app install "app/build/outputs/apk/debug/app-debug.apk" --device <DEVICE_ID> --replace
pico-cli app launch io.github.chitius.foliaspace --device <DEVICE_ID>
```

### 连接桌面端 Folia（可选）

```powershell
# 方式 A：USB 直连隧道（有线连接头显时）
adb -s <DEVICE_ID> reverse tcp:32107 tcp:32107
adb -s <DEVICE_ID> reverse tcp:32109 tcp:32109

# 方式 B：无线局域网桥接（拔掉数据线后在同一 Wi-Fi 下使用）
node tools/folia-lan-bridge.mjs
```

---

## 空间架构与工程质量

- **双容器共享空间与 WebGL 互斥交接**：主工作室（`FoliaMainStudio`）与悬浮歌词窗口（`CompanionLyrics`）采用挂载后卸载的单例 WebGL 交接协议，避免多上下文抢占导致的 `VK_ERROR_DEVICE_LOST`。
- **统一 UI 与空间几何防呆体系**：
  - `XrZLayers` 单调深度注册表确保放大卡片永不遮挡顶部/底部控制条、抽屉与弹窗；
  - `FoliaNowPlayingCapsule` 三端统一播放栏、`SpatialOverlayDismiss` 统一外部点击关闭、`VisualConfigPrefsStore` 60 键对称持久化；
  - `FoliaHttpClients.shared` 全局共享单一 OkHttp `ConnectionPool` 与 `Dispatcher`，全仓 15+ 网络客户端零线程池泄漏；
  - 169 项自动化 JVM 单测（含 `ArchitectureGuardrailsTest` 校验 Z 轴单调序、60 键读写对称、导航事件编解码与上游 Web CSS 钩子存在性）。

---

## 版本历程

### `V0.2.0`（当前版本）
- **全新视觉与排版升级**：启用新版 2 层 3D/SDF 应用图标；全仓接入轻量 `Inter`（400–800）+ OpenType `tnum` 等宽数字排版；播放栏实时歌词与全仓悬浮消息气泡全面统一为克制的中性液态玻璃配色。
- **场景画布与舞台进化**：新增**矩形 / 心形 / 圆形**三大场景画布、节拍搏动联动、轮廓边缘流光与背景可读性叠色；精调回环 3D 椭圆轨道与莫奈/云阶/群唱渲染精度。
- **悬浮歌词全面打磨**：莫奈新增悬浮专属「左专辑砖块 + 右光学对齐歌词」背靠背布局并自动隐藏底部波形条；主舞台与悬浮歌词样式跨窗同步并自动提示兼容切换；统一纯图标返回与悬浮模式激活态切换键。
- **专业音频与面板重构**：效果面板重构为桌面同款二级折叠架构；新增完整 10 段参数均衡器 + 3×3 效果链侧挂处理器、音质档位与信号链展示。
- **多音源与社区模组生态**：扩充**波点音乐、YouTube Music、飞牛音乐、LX 洛雪脚本**四大音源；上线 **Folium 社区视觉模组市场**、三档性能 DPR 调节、`PICO` 空间能力声明规范与手控覆写。
- **深度架构加固**：修复主舞台 30 Hz 重组、倍速时钟平滑、粘性提示气泡等 7 项核心隐患，统一三端播放胶囊与全局 HTTP 连接池，补齐 169 项防呆单测。

### `V0.1.0`
- 首个 PICO VibeLab 公开版本：实现无界/有限布拉维唱片墙、`-4°` 歌单竖脊、18 套歌词引擎与 5 套流体背景四平面立体舞台、透明悬浮歌词窗口及基础多音源支持。

---

## 开源协议与致谢

- 本项目内嵌构建自 [**`folia-major`**](https://github.com/chthollyphile/folia-major) 的视觉引擎，整体遵循 **GNU Affero General Public License v3.0（AGPL-3.0）** 开源协议。个人学习与使用不受限制；公开发行或修改再分发请遵守 AGPL-3.0 条款。
- 衷心致谢 [**Folia (`folia-major`)**](https://github.com/chthollyphile/folia-major) 原作者团队打造的非凡视觉美学与 Folium 模组生态，以及 **PICO Spatial SDK / SpatialUI** 团队提供的空间计算能力支持。
