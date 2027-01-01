<div align="center">

<img src="docs/images/app_icon.png" alt="Folia Space App Icon" width="120" height="120" />

# Folia Space

**为 PICO Space Pro（PICO OS 6）打造的混合现实空间音乐伴侣**

[![Version](https://img.shields.io/badge/version-V0.2.0-2563EB?style=flat-square)](#更新日志)
[![Platform](https://img.shields.io/badge/platform-PICO%20OS%206-0EA5E9?style=flat-square)](#构建与安装)
[![License](https://img.shields.io/badge/license-AGPL--3.0-10B981?style=flat-square)](#开源协议与致谢)

<br />

<img src="docs/images/01-hero-cadenza-bibbidiba.jpg" alt="Folia Space 心象 × 隐现 立体逐字歌词舞台" width="960" />

</div>

<p align="center">
源自开源桌面音乐项目 <a href="https://github.com/chthollyphile/folia-major"><b>Folia</b></a>，面向 PICO OS 6 共享空间深度重构。<br />
以无边框液态玻璃悬浮于现实视野，让唱片墙、立体逐字歌词与社区视觉模组自然融入身边的空间。
</p>

---

## 核心体验

### 无界唱片墙

用整面铺开的专辑封面墙取代传统歌单列表——自由拖拽滑行、一键切换有限/无限边界，目光或手柄停留即可平滑放大当前唱片并顺势重排邻近封面；点开歌单时，整面唱片墙同步翻面并展开 `-4°` 竖排编排书脊，亮暗双套液态玻璃主题随心切换。

<table>
  <tr>
    <td width="50%">
      <img src="docs/images/02-poster-wall-dark.jpg" alt="暗色无界唱片墙" />
      <p align="center"><sub>暗色无界唱片墙</sub></p>
    </td>
    <td width="50%">
      <img src="docs/images/03-collection-editorial-spine.jpg" alt="-4度歌单编排竖脊" />
      <p align="center"><sub>-4° 歌单编排竖脊</sub></p>
    </td>
  </tr>
  <tr>
    <td colspan="2">
      <img src="docs/images/04-poster-wall-light.jpg" alt="亮色珠光主题唱片墙" />
      <p align="center"><sub>亮色珠光主题 · 海报聚焦叠色</sub></p>
    </td>
  </tr>
</table>

### 立体歌词舞台与多形态画布

内置 **18 种艺术逐字歌词样式**（心象、云阶、回环、绘光、莫奈、时计、商籁、群唱、浮名、调律、花火、町景、雾筏、隐喻、经典等）与 **5 种封面驱动动态背景**（隐现、莫奈、穹空、漫游、常景），支持**空间立体景深分层**、**矩形 / 心形 / 圆形画布**、节拍搏动、轮廓流光与背景可读性叠色。

<table>
  <tr>
    <td width="50%">
      <img src="docs/images/05-stage-vinyl-partita.jpg" alt="圆形画布与云阶逐字歌词" />
      <p align="center"><sub>圆形画布 × 云阶逐字歌词</sub></p>
    </td>
    <td width="50%">
      <img src="docs/images/05b-stage-claddagh-orbit.jpg" alt="回环立体星轨歌词" />
      <p align="center"><sub>回环立体星轨 · 双语逐字同步</sub></p>
    </td>
  </tr>
</table>

### 透明悬浮歌词

在共享空间中一键切出无边框透明悬浮窗，让歌词直接飘浮在浏览器、文档或桌面串流画面旁；底部播放控制条闲置自动隐匿，随时无缝切回完整舞台。莫奈样式在悬浮窗下还提供「左专辑砖块 + 右对齐歌词」的专属背靠背排版。

<div align="center">
  <img src="docs/images/06-companion-monet-floating.jpg" alt="共享空间透明悬浮歌词" width="880" />
  <p><sub>透明悬浮歌词 · 莫奈背靠背定制布局</sub></p>
</div>

### 调音台与个性化定制

内置 **10 段均衡器与 9 项实时音效链**（多套预设 + 自定义槽位）、音质信号链查看、封面驱动 AI 双主题与单曲笔记，播放栏右侧随时呼出微调。

<div align="center">
  <img src="docs/images/07-effects-and-audio-eq.jpg" alt="10段均衡器与音效链" width="880" />
  <p><sub>10 段均衡器、实时音效链与清爽效果面板（背景：绘光）</sub></p>
</div>

---

## 社区模组生态（Folium Mods）

Folia Space 兼容上游 Folia 的 **Folium 开放模组生态**，让社区创作的歌词样式与动态背景也能在头显空间中运行：

<div align="center">
  <img src="docs/images/08-folium-mods-marketplace.jpg" alt="Folium 社区视觉模组市场" width="880" />
  <p><sub>内置官方社区视觉模组市场 · 兼容性分级与一键安装</sub></p>
</div>

- **开箱即用**：在 `设置 → 模组市场` 直接搜索、筛选并一键安装社区歌词样式与背景，自动以「`社区`」/「`社区 · PICO`」徽标区分来源。
- **空间与流畅度兼顾**：自动适配矩形/心形/圆形画布裁切、立体景深分层与悬浮歌词，并提供多档渲染画质调节，流畅运行复杂 2D/WebGL 模组。
- **一份模组，双端通用**：桌面端会自动忽略 `mod.json` 中的扩展字段，开发者只需追加可选的 `foliaSpace` 声明即可为头显提供专属立体模式、悬浮适配与性能上限（详见 [**`docs/pico-mod-extension-spec.md`**](docs/pico-mod-extension-spec.md)）：

```json
{
  "folium": 2,
  "id": "my-pico-spatial-lyrics",
  "name": "星轨诗篇",
  "version": "1.0.0",
  "client": "client.mjs",
  "preview": "preview.jpg",
  "foliaSpace": {
    "specVersion": 1,
    "picoOptimized": true,
    "spatialMode": "transparent-layer",
    "companionSupported": true,
    "recommendedPerfTier": "balanced",
    "maxDpr": 1.5
  }
}
```

---

## 支持的音源

顶部导航栏仅展示已就绪或已登录的音源，点击右侧 `+` 可随时添加与管理：

- **内置在线曲库**：酷狗音乐、QQ 音乐、波点音乐、YouTube Music、LX 洛雪音源脚本
- **本地与自托管**：头显本地音乐（`/sdcard/Music/FoliaSpace/`，支持内嵌封面与 `.ttml/.krc/.yrc/.qrc/.lrc` 侧车歌词）、飞牛音乐（fnOS）、Navidrome / OpenSubsonic
- **桥接与扩展**：PC 桌面端 Folia 桥接（USB / 局域网）、可选社区音源模组（默认不启用，按需在设置中手动挂载）及匿名逐字歌词补全

---

## 构建与安装

- **运行环境**：PICO Space Pro（PICO OS 6 / Android API 35+）或 PICO Emulator 6.3+
- **构建环境**：JDK 17、Android SDK API 35（仓库内置 Gradle Wrapper）

```powershell
# 构建双 ABI 调试包（arm64-v8a + x86_64）
.\gradlew.bat assembleDebug --no-daemon

# 安装并启动到已连接的 PICO 设备或模拟器
pico-cli app install "app/build/outputs/apk/debug/app-debug.apk" --device <DEVICE_ID> --replace
pico-cli app launch io.github.chitius.foliaspace --device <DEVICE_ID>
```

> 可选连接桌面端 Folia：有线模式运行 `adb reverse tcp:32107 tcp:32107` 与 `adb reverse tcp:32109 tcp:32109`；无线局域网运行 `node tools/folia-lan-bridge.mjs`。

---

## 更新日志

- **`V0.2.0`**
  - 全新 2 层 3D/SDF 应用图标与轻量 `Inter` 等宽数字排版，界面视觉与实时歌词配色更统一克制
  - 新增矩形 / 心形 / 圆形三大场景画布、节拍搏动、轮廓流光与背景可读性叠色
  - 悬浮歌词莫奈升级背靠背双列布局，主舞台与悬浮歌词样式跨窗同步
  - 新增 10 段均衡器与 9 项实时音效链、音质信息及精简效果面板
  - 扩充波点音乐、YouTube Music、飞牛音乐与 LX 脚本音源，上线 Folium 社区视觉模组市场与 PICO 空间模组规范
- **`V0.1.0`**
  - 首个公开版本：无界布拉维唱片墙、`-4°` 歌单竖脊、18 套逐字歌词引擎四平面立体舞台与透明悬浮歌词

---

## 开源协议与致谢

- 本项目内嵌构建自 [**`folia-major`**](https://github.com/chthollyphile/folia-major) 的视觉引擎，遵循 **GNU Affero General Public License v3.0（AGPL-3.0）** 开源协议。
- 衷心致谢 [**Folia (`folia-major`)**](https://github.com/chthollyphile/folia-major) 团队打造的视觉美学与 Folium 生态，以及 **PICO Spatial SDK / SpatialUI** 的空间能力支持。
