# Folia 桌面级背景与动效对齐实战手册（基于「隐现」优化沉淀）

本文档沉淀了在 **PICO OS 6 (`PXR-HWUI` / `#Uni-Render#`)** 上将 `folia-major v0.8.4` 桌面端 **「隐现 (Latent)」** 像素流体背景对齐至原版质感时验证有效的 6 条工程准则，供后续对齐 **「莫奈 (Monet)」「漫游 (Nomand)」「空 (Sora)」「通用 (Common)」** 与各歌词动效引擎时统一遵循。

## 1. 源码优先，逐字提取（Source-First Verbatim Extraction）
- 所有算法、配色、混合模式与配置枚举必须直接从内置的 `folia-major` 构建产物提取，**禁止凭感觉手写近似效果**：
  - 背景主渲染与参数：`app/src/main/assets/folia/assets/playerOverlayLayout-bffIJlS4.js`
  - 歌词动效组件与运行时：`app/src/main/assets/folia/assets/Visualizer*.js`、`create*PixiRuntime-*.js`
  - `ObsBrowserSourceConfig` 序列化与默认参数：`bootstrap-BVptJ3hJ.js`、`registry-Cq4-3C-x.js`
- 检查枚举字段名是否与原版完全一致（例如 `monet.tuning.backgroundSource` 必须是 `"cover-derived"` 而非 `"cover"`）。

## 2. 混合原生渲染路径（`EGL14 + GLES30` PBuffer + 全分辨率 `Canvas`）
- **像素/折射/光学类着色器（`隐现`、`莫奈`、`漫游`）**：使用单上下文离屏 `EGL14 + OpenGL ES 3.0`（`#version 300 es`，`640×360` 双缓冲 `Bitmap`），通过 `#Uni-Render#` 稳定通路 `Canvas.drawImage` 绘制。避免 `RuntimeShader` 跨进程 IPC 异常，也避免 WebView 内双 WebGL 上下文在模拟器 Intel Vulkan 上触发 `VK_ERROR_DEVICE_LOST`。
- **矢量/星空/几何粒子类背景（`空`、`通用`）**：直接使用全分辨率 Compose `Canvas` DrawScope 绘制（无需 GL readback），星点边缘锐利、几何线框无锯齿且开销更低。

## 3. 连续相位积分，拒绝直接叠加能量抖动
- 音频响应驱动动画速度时必须采用**连续积分时钟**：
  ```kotlin
  phase += dtSec * (baseSpeed + smoothedEnergy * audioSpeed)
  ```
- **不要**写成 `time + energy * k`（会在鼓点处引起画面前后抽搐抖动）。
- 能量包络采用非对称起音/释音平滑（快起慢落：attack `0.42` / release `0.14`）。

## 4. 双分辨率封面管线 + 亮度保底 + 同源 CORS 代理
- 切歌时在 `Dispatchers.IO` 并行生成两份软件封面纹理：
  - **`GL_TEXTURE0`（柔焦 `128×128`）**：多轮盒式模糊（半径 `5, 3, 2`），供 `莫奈` 印象派渐变 wash 使用，消除低分块状感。
  - **`GL_TEXTURE1`（锐利 `256×256`）**：等比中心裁剪，供 `漫游` 各类光学/纸纹/长虹玻璃/网点/色散透镜 Paper 着色器使用。
- 涉及 W3C CSS `soft-light` 混合的前景色（如 `隐现` 抖动层）需保证亮度下限 `>= 0.84`，否则暗封面会令像素颗粒完全隐形。
- WebView 内所有外部封面 URL 统一经 `https://appassets.androidplatform.net/proxy-cover?u=...` 同源拦截并返回 `Access-Control-Allow-Origin: *`，防止切歌后跨源封面污染导致背景退化。

## 5. 舞台视口不变性（Stage Viewport Invariance）
- 歌词舞台的 `stageTopPad = 72.dp`、`stageBottomPad = 84.dp` 必须在临时 UI 显隐（`showChrome`）和状态气泡弹出期间**保持严格恒定**。
- 禁止随 `showChrome` 缩小/放大舞台边距，否则 Chromium `WebView` 会触发 `ResizeObserver` 重新排布画布，导致隐藏界面瞬间出现明显画面跳变。

## 6. XR 空间中景层（Layer 1）纪律
- 20 Hz `audioFft` 与连续时钟只在 `Canvas` DrawScope 内读取，保证**零 Compose 重组**。
- 中景层几何锚点必须与 Web 歌词层（Layer 2）严格对齐（例如 `Pendolo 时计` 对齐左侧 `wheelCenterX = 0.0, wheelCenterY = 0.5`）。
- 避免在氛围型引擎（如 `Lumiere 流光`）上方叠加生硬矩形瞄准框；保留原版 `fogDensity` 体积雾光。
- 主歌词舞台（有圆角边界）上关闭 `edgeFeatherMask = false`，仅在无边框 `CompanionLyricsWindow` 悬浮歌词窗口开启宽边缘羽化遮罩，防止贴边引擎（`时计`、`莫奈`、`群唱`）被误淡出。
