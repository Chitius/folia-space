# Folia Space（PICO OS 6）社区模组扩展规范与开发指南 (`foliaSpace` v1)

本文档定义面向 **Folia Space（PICO Space Pro / PICO OS 6）** 的 Folium 社区视觉模组扩展协议（`specVersion = 1`）、宿主运行时契约、强制性接口要求与 XR 性能最佳实践。

> **核心设计原则：100% 向后兼容上游桌面端 Folia**
> 上游桌面版 [`chthollyphile/folia-major`](https://github.com/chthollyphile/folia-major) 会自动忽略 `mod.json` 中的未知顶层字段。
> 因此，所有 PICO OS 6 空间扩展声明统一收敛在可选顶层对象 `"foliaSpace"` 内——**同一份 `.zip` 模组包可同时安装运行在桌面端 Folia 与头显端 Folia Space**，无需维护两套分支。

---

## 1. `mod.json` 扩展字段：`"foliaSpace"`

在标准 Folium `mod.json` 基础上，新增可选顶层字段 `"foliaSpace"`：

```json
{
  "folium": 2,
  "id": "my-pico-spatial-lyrics",
  "name": "星轨诗篇",
  "version": "1.0.0",
  "author": "YourName",
  "description": "专为 PICO OS 6 空间舞台与悬浮歌词优化的透明景深词效模组",
  "client": "client.mjs",
  "preview": "preview.jpg",
  "permissions": ["stageLayers"],
  "foliaSpace": {
    "specVersion": 1,
    "picoOptimized": true,
    "spatialMode": "transparent-layer",
    "companionSupported": true,
    "recommendedPerfTier": "balanced",
    "maxDpr": 1.5,
    "safeMarginPct": 8,
    "sceneAsset": null
  }
}
```

### 字段定义表

| 字段 | 类型 | 必填 | 默认值 | 说明与宿主行为 |
| --- | --- | --- | --- | --- |
| `specVersion` | `integer` | 否 | `1` | 规范主版本号，当前固定为 `1`。 |
| `picoOptimized` | `boolean` | 否 | `false` | 声明该模组已针对 PICO OS 6 头显性能、透明通道与异形画布安全边距完成专项适配。为 `true` 时，宿主在效果面板缩略图、已安装列表及社区市场（若 `catalog.json` 透传该对象）会在 **`社区`** 标签后追加专属 **`PICO`** 徽标。 |
| `spatialMode` | `string` | 否 | `null`（自动回退） | 声明模组的空间图层形态，可选枚举见下表。省略时回退至运行时注册的 `hostLayers.background !== false`。 |
| `companionSupported` | `boolean` | 否 | 按 `spatialMode` 推导 | 显式声明是否允许在透明无边框「悬浮歌词」窗口启用。省略时：`opaque-stage` / `volumetric-3d` 或 `hostLayers.background === false` 默认 `false`，其余默认 `true`。 |
| `recommendedPerfTier` | `string` | 否 | `null` | 推荐的社区模组性能优化档位：`"performance"`（0.6× / 36fps）、`"balanced"`（1.0× / 60fps）、`"crisp"`（1.35×）或 `"native"`（2.0×）。 |
| `maxDpr` | `number` | 否 | `null` | 该模组声明的内部渲染 DPR 上限（有效范围 `0.5 .. 2.0`）。加载运行时宿主会将实际 `devicePixelRatio` 钳制在 `min(用户性能档位 DPR, maxDpr)`，避免高分头显屏幕造成片元过载。 |
| `safeMarginPct` | `number` | 否 | `8` | 建议四周留白百分比（`0 .. 20`），可通过 `ctx.foliaSpace.safeMarginPct` 读取，用于防止文字贴边或在心形/圆形画布下被裁切。 |
| `sceneAsset` | `string \| null` | 否 | `null` | 面向未来 `volumetric-3d` 模式的相对资源路径（如 `"assets/stage.usdz"` 或 `"assets/stage.glb"`），严禁绝对路径或 `..` 路径穿越。 |

### `spatialMode` 四种空间模式契约

| 枚举值 | 宿主展示标签 | 立体景深分层（主舞台） | 悬浮歌词可用性（默认） | 适用场景 |
| --- | --- | --- | --- | --- |
| `"transparent-layer"` | `透明立体` | **支持**（底幕沉在 `0dp`，模组前景歌词浮于前方景深层） | **支持** | 绝大多数透明背景词效（DOM / Canvas2D / 透明 WebGL 粒子文字）。 |
| `"opaque-stage"` | `全屏独享` | **禁用**（整屏一体舞台，避免与宿主底幕叠加产生双背景） | **禁用（仅主舞台）** | 自带完整不透明 3D 场景、天空盒或全屏 Shader 底图的词效。 |
| `"dual-plane"` | `双层景深` | **支持**（开启立体或悬浮时自动隐藏自定义底幕，仅浮现透明前景；关闭立体时挂载自定义 `mountBackdrop`） | **支持（仅挂载前景）** | 同时提供自定义背景与透明前景歌词的进阶模组（配合 `mountBackdrop` 钩子）。 |
| `"volumetric-3d"` | `3D 舞台` | 预留（未来对接 PICO Spatial ECS / OpenUSD 原生体积容器） | 预留 | 未来原生 3D 资产舞台扩展预留字段。 |

> **优先级说明**：用户仍可在「设置 → 音源与模组 → 舞台视觉模组」或效果面板详情页对单个已安装模组手动切换「自动 / 强制透明 / 强制不透明」覆盖项。最终生效优先级为：
> **`用户手动覆盖` > `mod.json -> foliaSpace` > `运行时 hostLayers.background` > `默认透明 (true)`**。

---

## 2. 宿主运行时扩展 API

除了兼容标准 Folium Tier 2 纯前端 API（`registries.visualizers` / `backgrounds` / `stageLayers` / `tunings`、`theme`、`lyrics`、`audio`、`storage`、`assets`、`visualizer.getRenderQuality()`），Folia Space 额外提供以下可安全特性检测的只读信息：

### 2.1 入口特性检测（`activate(folium)`）

```js
export default function activate(folium) {
  const isPico = folium.env?.platform === 'pico-os-6' || Boolean(folium.foliaSpace);
  if (isPico) {
    folium.log.info('Running on Folia Space (PICO OS 6), spec v' + folium.foliaSpace.specVersion);
  }
}
```

`folium.foliaSpace` 结构：
```ts
interface FoliumHostFoliaSpaceInfo {
  readonly specVersion: 1;
  readonly platform: 'pico-os-6';
  readonly supportedSpatialModes: readonly ['transparent-layer', 'opaque-stage', 'dual-plane', 'volumetric-3d'];
}
```

### 2.2 挂载上下文扩展（`ctx.foliaSpace`）

在 `visualizer`、`background` 与 `stageLayer` 的 `mount(container, ctx)`（以及可选 `mountBackdrop(container, ctx)`）中，均可通过 `ctx.foliaSpace` 读取当前头显舞台状态：

```ts
interface FoliumMountFoliaSpaceContext {
  readonly host: 'folia-space-pico';
  readonly specVersion: 1;
  readonly picoOptimized: boolean;
  readonly spatialMode: 'transparent-layer' | 'opaque-stage' | 'dual-plane' | 'volumetric-3d' | null;
  readonly isCompanion: boolean;        // 是否运行在透明无边框「悬浮歌词」小窗
  readonly spatialSplitActive: boolean; // 主舞台是否处于 XR 立体景深分层模式
  readonly stageSceneMode: 'none' | 'heart' | 'circle'; // 当前画布外框形状
  readonly maxDpr: number | null;       // mod.json 声明的 maxDpr
  readonly safeMarginPct: number;       // 生效的安全留白百分比（默认 8）
  readonly perfMode: 'performance' | 'balanced' | 'crisp' | 'native';
  readonly effectiveDpr: number;        // 结合用户性能档位与 maxDpr 后的实际 DPR
}
```

> 同时保留上游标准的 `ctx.getSurface()`：返回 `{ transparent: boolean, hostBackground: boolean }`，其中 `hostBackground` 与桌面端一致，在透明悬浮或透明立体层下为 `false`（表示由宿主底层提供背景或完全透明，模组不应再绘制不透明全屏底色）。

### 2.3 双平面模组钩子（`dual-plane` 可选扩展）

当 `spatialMode: "dual-plane"` 时，模组可在 `folium.registries.visualizers.register(...)` 中额外声明 `mountBackdrop(container, ctx)`：

```js
folium.registries.visualizers.register({
  id: 'starlight-dual',
  label: { 'zh-CN': '星光双幕', en: 'Starlight Dual' },
  hostLayers: { background: true },
  // 仅在「主舞台 + 平面模式 + 未被其他模组背景覆盖」时自动挂载到背景层；
  // 开启「空间立体分层」或切入「悬浮歌词」时宿主自动卸载该底幕，只保留下方透明前景 mount()！
  mountBackdrop(container, ctx) {
    const bg = document.createElement('div');
    bg.style.cssText = 'position:absolute;inset:0;background:radial-gradient(circle,#1e293b,#020617);';
    container.appendChild(bg);
    return () => bg.remove();
  },
  mount(container, ctx) {
    // 始终保持透明背景，仅渲染歌词与贴近歌词的轻盈特效
    return () => {};
  },
});
```

---

## 3. 强制性接口要求（MUST）

不符合以下任意一条的模组将被安装器显式拒绝，或在运行时触发报错回退：

1. **纯前端 ESM 打包，零桌面主进程依赖**
   - 必须在 `mod.json` 声明有效的相对路径 `"client"` 入口（`.mjs` / `.js`），导出 `export default function activate(folium)`（或命名导出 `export function activate(folium)`）。
   - **禁止**声明 `"main"`、`"sources"` 或引用 `window.electron` / Node.js 内置模块（`fs`、`path`、`child_process` 等）。
   - 仅允许申请头显白名单权限：`stageLayers`、`ui.stage`、`visualizer.beatEffects`、`visualizer.tuning`、`filesystem.data`；申请 `net.fetch`、`shell` 等桌面权限会被明确判定为不兼容。
   - **禁止**依赖其他模组（`"depends"` 须为空），第三方库（如 PixiJS / Three.js 精简版）需随模组一并打包进 `.zip`。
2. **诚实声明透明层与背景职责**
   - 若模组会绘制不透明全屏底色、天空盒或全屏覆盖式 Shader，**必须**声明 `hostLayers: { background: false }` 或 `"foliaSpace": { "spatialMode": "opaque-stage" }`。
   - 声明为 `"transparent-layer"` 时，根容器与 Canvas 必须保持 `alpha: true` 且清屏为 `rgba(0,0,0,0)`，不得填充不透明底色。
3. **严格释放生命周期资源（防止 XR 显存泄漏 / `VK_ERROR_DEVICE_LOST`）**
   - `mount()` / `mountBackdrop()` **必须**返回清理函数（或通过 `ctx.onDispose()` 注册），在卸载时彻底清理：
     - 取消自定义 `requestAnimationFrame` / `setInterval` / `ResizeObserver`；
     - 移除自身创建的 DOM / `<iframe>` / `<canvas>`；
     - 若使用 WebGL / Three.js / PixiJS，务必释放纹理、几何体、Shader，并调用 `renderer.dispose()` / `app.destroy(true)` 或 `gl.getExtension('WEBGL_lose_context')?.loseContext()`。
4. **使用宿主时钟与音频频谱**
   - 必须通过 `ctx.currentTime.get()` / `ctx.onLyricTime(fn)` / `ctx.onFrame(fn)` 驱动时间轴，通过 `ctx.audio.getPower()`、`ctx.audio.getBands()`（`bass / lowMid / mid / vocal / treble`，归一化 `0..1`）和 `ctx.audio.getSpectrum()`（`Uint8Array`）获取实时频谱。
   - **禁止**假设页面存在 `<audio>` 元素或访问远程未授权音乐接口。
5. **安全打包与资源引用**
   - 单个 `.zip` 压缩包与解压总大小均不得超过 **32 MB**，单文件不超过 **16 MB**，文件总数不超过 **500**，不得包含符号链接或 `../` 路径穿越。
   - 模组内静态资源（图片、字体、GLSL、WASM、GLB 等）须通过 `folium.assets.url('relative/path')` 解析，宿主将以同源 HTTPS + CORS 头提供服务（支持 `.mjs/.js/.css/.json/.svg/.png/.webp/.jpg/.woff2/.ttf/.wasm/.glsl/.glb/.gltf/.usdz/.ktx2`）。

---

## 4. PICO OS 6 体验与性能建议指南（SHOULD）

1. **严控移动端 XR GPU 开销（高刷双目预算）**
   - 单个模组尽量只创建 **1 个** Canvas / WebGL 上下文，切勿每行歌词新建独立 WebGL 上下文。
   - 若包含重型片元着色器或全屏后处理，建议在 `foliaSpace` 中显式设置 `"maxDpr": 1.0` 或 `1.25` 及 `"recommendedPerfTier": "balanced"`；在创建 Canvas 时优先乘以 `ctx.foliaSpace?.effectiveDpr || window.devicePixelRatio`。
   - **尽量避免**对逐字 `<span>` 或全屏层施加动态 CSS `filter: blur(>12px)`、`backdrop-filter` 或半径超过 `24px` 的多层 `text-shadow`（在移动端 tile-based GPU 上极易引发掉帧）。
   - 监听 `folium.visualizer.getRenderQuality()`（`'low' | 'balanced' | 'high'`）动态缩减粒子数量或抗锯齿等级。
2. **适配异形画布与右侧抽屉安全留白**
   - Folia Space 支持「矩形 / 心形 / 圆形」三种舞台画布与无边框悬浮歌词。建议将核心歌词排版收敛在水平居中、四周预留 `>= 8%` 安全边距（直接读取 `ctx.foliaSpace?.safeMarginPct`），并在 `ctx.foliaSpace?.stageSceneMode === 'heart' || 'circle'` 时适度收缩横向宽度与垂直上缘，避免被心形凹槽或圆形弧边裁切。
   - 务必响应 `ctx.onResize(({ width, height }) => ...)`，兼容右侧效果抽屉展开或悬浮歌词小窗尺寸变化。
3. **响应浅色 / 深色双态主题与封面取色**
   - 从 `ctx.getTheme()` 读取 `isDaylight`、`primaryColor`、`secondaryColor`、`accentColor` 及 `folium.theme.resolveFontStack(theme)`，并在 `ctx.onChange(...)` 中即时刷新，确保切歌与切换日月主题后文字对比度始终清晰。
4. **暂停与拖动进度条友好**
   - 尽量以 `ctx.currentTime.get()` 作为渲染状态真值（支持随时向前后拖拽进度条），在 `ctx.isPaused()` 为 `true` 时放缓或定格粒子推进，节省头显功耗。
5. **提供 `16:9` 静态预览图**
   - 在模组根目录放置 `preview.jpg`（或 `preview.png` / `preview.webp`，推荐 `640×360`，`< 150 KB`），并在 `mod.json` 中配置 `"preview": "preview.jpg"`，即可在效果面板二级菜单自动展示清晰缩略图。

---

## 5. 最小可用 PICO 优化模组模板

### `mod.json`
```json
{
  "folium": 2,
  "id": "demo-pico-prism-lyrics",
  "name": "棱镜清辉",
  "version": "1.0.0",
  "author": "Community",
  "description": "面向 PICO OS 6 空间舞台与悬浮歌词优化的轻盈逐字词效模板。",
  "client": "client.mjs",
  "preview": "preview.jpg",
  "foliaSpace": {
    "specVersion": 1,
    "picoOptimized": true,
    "spatialMode": "transparent-layer",
    "companionSupported": true,
    "recommendedPerfTier": "balanced",
    "maxDpr": 1.5,
    "safeMarginPct": 9
  }
}
```

### `client.mjs`
```js
export default function activate(folium) {
  folium.registries.visualizers.register({
    id: 'prism-clean',
    label: { 'zh-CN': '棱镜清辉', en: 'Prism Clean' },
    order: 450,
    hostLayers: { background: true },
    settings: [
      {
        key: 'fontScale',
        type: 'number',
        label: { 'zh-CN': '字号倍率', en: 'Font Scale' },
        min: 0.75,
        max: 1.35,
        step: 0.05,
        defaultValue: 1.0,
      },
    ],
    mount(container, ctx) {
      const pico = ctx.foliaSpace || null;
      const marginPct = pico ? pico.safeMarginPct : 9;
      const sceneExtra = pico && (pico.stageSceneMode === 'heart' || pico.stageSceneMode === 'circle') ? 6 : 0;

      const root = document.createElement('div');
      root.style.cssText =
        'position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;' +
        `padding:0 ${marginPct + sceneExtra}%;box-sizing:border-box;pointer-events:none;text-align:center;`;

      const mainLine = document.createElement('div');
      mainLine.style.cssText = 'line-height:1.36;letter-spacing:0.03em;word-break:break-word;';
      const subLine = document.createElement('div');
      subLine.style.cssText = 'margin-top:10px;font-size:18px;opacity:0.76;';
      root.appendChild(mainLine);
      root.appendChild(subLine);
      container.appendChild(root);

      const applyStyle = () => {
        const theme = ctx.getTheme();
        const cfg = ctx.getSettings() || {};
        const scale = (ctx.getDisplay().lyricsFontScale || 1.0) * (Number(cfg.fontScale) || 1.0);
        mainLine.style.fontFamily = folium.theme.resolveFontStack(theme);
        mainLine.style.fontWeight = String(folium.theme.resolveFontWeight(theme, 600));
        mainLine.style.fontSize = (52 * scale).toFixed(1) + 'px';
        mainLine.style.color = theme.primaryColor || (theme.isDaylight ? '#0f172a' : '#f8fafc');
        subLine.style.fontFamily = folium.theme.resolveTranslationFontStack(theme);
        subLine.style.color = theme.secondaryColor || (theme.isDaylight ? '#475569' : '#cbd5e1');
      };

      let lastIdx = -2;
      const render = () => {
        const idx = ctx.getLineIndex();
        if (idx === lastIdx) return;
        lastIdx = idx;
        const line = idx >= 0 ? ctx.lines[idx] : null;
        mainLine.textContent = line ? line.fullText : '';
        subLine.textContent = line ? (line.translation || line.romanization || '') : '';
      };

      applyStyle();
      render();
      ctx.onLyricTime(render);
      ctx.onChange(() => {
        applyStyle();
        lastIdx = -2;
        render();
      });

      return () => {
        root.remove();
      };
    },
  });
}
```

---

## 6. 在 PICO Space Pro 本地调试流程

1. 将模组目录或 `.zip` 推入头显下载目录：
   ```powershell
   adb push my-pico-spatial-lyrics.zip /sdcard/Download/FoliaSpace/mods/
   ```
2. 在 Folia Space 中打开 **设置 → 音源与模组 → 舞台视觉模组**，开启总开关并点击 **「扫描本地 .zip」**。
3. 确认卡片在 **`社区`** 标签后已亮起专属 **`PICO`** 徽标及对应空间模式标签，进入歌词舞台或在右侧效果面板切换至该模组。
4. 通过 ADB 查看 WebView 控制台日志与错误栈：
   ```powershell
   adb logcat -s FoliaWebBridge:D FoliaWebBridge:W FoliaWebBridge:E
   ```
5. 验证完成后，若模组同时发布至社区市场（`folium-compound`），只需保持 `mod.json` 内的 `"foliaSpace"` 字段不变即可自动在桌面端与头显端双端兼容。
