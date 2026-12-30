<div align="center">

<img src="design/assets/app-icon/icon_preview.png" width="128" alt="Folia Space Icon" />

# Folia Space

**把桌面端 Folia 的蒙德里安唱片墙与艺术逐字歌词，带进 PICO OS 6 的无界三维空间**

<p>
  <img src="https://img.shields.io/badge/Version-v1.2.0-6366F1?style=flat-square" alt="v1.2.0" />
  <img src="https://img.shields.io/badge/Platform-PICO%20OS%206%20(Space%20Pro)-4F46E5?style=flat-square" alt="PICO OS 6" />
  <img src="https://img.shields.io/badge/UI-PICO%20SpatialUI-0EA5E9?style=flat-square" alt="SpatialUI" />
  <img src="https://img.shields.io/badge/Visualizers-18%20Lyric%20Engines%20(13%20Stereo)-F59E0B?style=flat-square" alt="18 Engines (13 Stereo)" />
  <img src="https://img.shields.io/badge/License-GNU%20AGPL--3.0-10B981?style=flat-square" alt="AGPL-3.0" />
</p>

<p>
  <sub>
    衍生自桌面端开源音乐播放器 <a href="https://github.com/chthollyphile/folia-major"><strong>Folia (folia-major v0.8.4)</strong></a> · 针对 XR 双目视差与混合现实空间重塑
  </sub>
</p>

</div>

<p align="center">
  <img src="docs/screenshots/01-hero-bravais-wall.jpg" width="100%" alt="Folia Space 无界空间唱片墙" />
</p>

> **社区项目说明**：**Folia Space** 是面向 **PICO Space Pro（PICO OS 6）** 独立开发的空间计算移植与衍生作品，并非上游桌面版 [`chthollyphile/folia-major`](https://github.com/chthollyphile/folia-major) 官方出品。头显端相关的体验建议或问题反馈请直接提交至本仓库 Issue，请勿打扰原版作者。

---

## 这是什么？

如果你在电脑上用过 **[Folia](https://github.com/chthollyphile/folia-major)**，一定会对它紧密拼贴的**无限专辑海报墙**和每一首都像艺术装置般的**逐字歌词舞台**印象深刻。

当我们戴上 XR 头显时，音乐不该再被关进一块扁平死板的矩形屏幕里。**Folia Space** 保留了原版 Folia 全部 18 套歌词动效与克制优雅的编辑式排版美学，同时用真正属于三维空间的方式重新诠释了它们：

- **唱片墙不再有生硬的边框** —— 海报向四周空气自然渐隐消融，画面中央的封面朝你的视线微微浮凸；
- **歌词舞台拥有了真实的立体景深** —— 专辑流体光场沉在底层，机械齿轮、花火、星轨与磨砂画框跃出舞台边界悬于半空，逐字扫光的歌词则清澈地浮在最前方；
- **音乐可以轻盈地陪在你手边** —— 切到完全透明无边框的「悬浮歌词」小窗，串流电脑办公或浏览网页时，字句就像直接生长在房间的空气里。

---

## 一、 漂浮在空气里的无界唱片墙

打开应用，没有厚重的窗口底板——一片悬浮在混合现实空间里的蒙德里安式无限唱片墙会伴随**从中心向四周扩散的波纹浮现动效**徐徐展开。底层由全新 **100× `BravaisIceSkate` 零重组画布引擎**驱动，手指轻捏即可向任意方向以 90 Hz 丝滑漫游。

顶栏配备三枚全新空间图示开关：**9 宫格「海报聚焦叠色」**、**13 宫格点阵「边缘渐隐」**与**单层「景深」**（冷启动默认关闭，切换浅色/深色主题后立即响应注视悬停，聚焦时同步褪去亮雾或暗幕；支持在设置中自由调节 `70%–140%` 瓷砖全局缩放及实验性半透明底板不透明度）。底栏纯图标按钮自带**注视停留文字气泡**，喇叭按钮悬停弹出音量条、点击即刻静音。

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/02-collection-editorial-spine.jpg" width="100%" alt="-4° 倾斜歌单与宣纸/黑曜石书脊" />
      <br/>
      <sub><strong>-4° 倾斜歌单与动态流体书脊</strong><br/>点开歌单或歌手专页，整面唱片墙优雅微倾 -4° 并从中裂开切片当前背景效果的竖排标题带（浅色为宣纸雾面配 `#111215` 黑墨字迹，深色为烟熏黑曜），点击即可折叠为窄带；移出视野外自动收作侧边回中气泡。</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/03-obsidian-dark-wall-queue.jpg" width="100%" alt="深色主题视窗外发光与播放队列" />
      <br/>
      <sub><strong>浅色 / 深色双态系统与视窗外发光</strong><br/>右上角一键日月切换瓷白液态玻璃与沉稳烟熏黑曜面板（左上角 F 标志与默认 5 套流体背景同步联动，<code>绘光</code> 与 <code>花火</code> 仍恪守暗场契约），关闭渐隐与景深时呈现克制的视窗外发光；播放队列立体浮于封面之上。</sub>
    </td>
  </tr>
</table>

---

## 二、 跃出画框的三维立体歌词舞台

在二维屏幕上，背景、装饰物与歌词只能挤在同一张平面画布里，靠近边缘的巨大齿轮或烟花往往会被窗口边框生硬截断。

开启底栏右侧的 **「立体效果」** 后，Folia Space 会将画面拆解为三层物理景深：**底层**是由专辑封面色彩与实时音频频谱驱动的 OKLab 双态动态流体底幕，**中景**是完整无裁切、可自然探出舞台圆角边界的立体艺术装置，**前景**则是锐利发光的逐字歌词（舒适空间 `12..38 dp` 默认景深范围，可在抽屉内自由调节）；目前已有 **13 款词效**支持立体分层（新增**「倾诉 Tilt」**与**「心象 Cadenza」**），切换样式时全程采用平滑顺序交叉过渡，在 **PICO Space Pro** 真机上更原生锁定高分 `devicePixelRatio`、`2.0×` 超采样与矢量硬件抗锯齿（MSAA）。

<p align="center">
  <img src="docs/screenshots/04-stage-pendolo-360.jpg" width="100%" alt="时计 Pendolo 360° 微破框机械星盘" />
  <br/>
  <sub><strong>时计 (Pendolo) · 360° 完整机械星盘破框运转</strong> —— 告别平面窗口被左、上、下三边截断的半圆齿轮，升级立体模式后完整星盘与外圈齿牙直接探出舞台左缘，在开放 XR 空间中咬合旋转。</sub>
</p>

### 十款代表性空间立体与双态词效实拍

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/05-stage-monet-gallery.jpg" width="100%" alt="莫奈 Monet 肖像画框" />
      <br/>
      <sub><strong>莫奈 (Monet)</strong> · 与桌面原版 1:1 对齐的低透暗色玻璃画框与右侧滑入动效（支持竖幅画廊框 / 圆角方画切换），悬浮于前景立体视差层，左侧歌词留白与睡莲声波涟漪呼吸对齐</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/06-stage-hanabi-fireworks.jpg" width="100%" alt="花火 Hanabi 破框夜空礼花" />
      <br/>
      <sub><strong>花火 (Hanabi)</strong> · 专属独立夜空幕布与菊花/垂柳礼花微破框绽放，平面与立体双模共享完全一致的星屑氛围</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/07-stage-claddagh-orbit.jpg" width="100%" alt="回环 Claddagh 倾斜行星星轨与极点光轴" />
      <br/>
      <sub><strong>回环 (Claddagh)</strong> · -20° 破框行星双轨椭圆环横跨左右框外，中央窄带光轴旋转至 <strong>+70° 极点方向</strong>随低频鼓点柔和脉动（平面模式则对齐原版 45° 柔化光轴）</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/08-stage-sonnet-finder.jpg" width="100%" alt="商籁 Sonnet 光学取景框与诗稿排版" />
      <br/>
      <sub><strong>商籁 (Sonnet)</strong> · 四角光学宽银幕取景器角标与刻度尺悬浮框外，底层铺设短线边框与镂空巨字诗稿排版</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/09-stage-fume-handwriting.jpg" width="100%" alt="浮名 Fume 印刷出血裁切线与手写笔顺" />
      <br/>
      <sub><strong>浮名 (Fume)</strong> · 平面设计级四角印刷出血裁切线、十字准星与呼吸星芒释放至框外，搭配汉字逐笔手写生成</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/10-stage-partita-stairs.jpg" width="100%" alt="云阶 Partita 阶梯乐章与真实逐字节拍" />
      <br/>
      <sub><strong>云阶 (Partita)</strong> · 阶梯乐章式错落字句配合 L 形云梯引导线，接入真实逐字时间轴与自动 <code>AMLLDB / QRC / KRC</code> 升阶匹配，告别匀速假扫光</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/11-stage-cappella-sonar.jpg" width="100%" alt="群唱 Cappella 对唱气泡与框外声纳" />
      <br/>
      <sub><strong>群唱 (Cappella)</strong> · 随主副唱轮换与人声频段实时驱动左右框外同心声纳波纹，联动对唱聊天室气泡与表情贴纸</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/14-stage-timeline-seek.jpg" width="100%" alt="绘光 Lumiere 与全文时间轴点句跳转" />
      <br/>
      <sub><strong>绘光 (Lumiere) & 时间轴跳转</strong> · 底层丁达尔体积聚光灯束与中景焦外光斑（浅色外观下仍坚守暗场质感），随时呼出「时间轴」轻点任意一句歌词即刻跳转进度</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/18-stage-daylight-monet.jpg" width="100%" alt="浅色宣纸莫奈 Monet 与 9 秒微飘肖像框" />
      <br/>
      <sub><strong>浅色莫奈 (Monet)</strong> · 跟随「浅色」外观呈现宣纸流沙底幕与深墨排版，右侧肖像画框对齐桌面端 9 秒对角线柔缓漂浮呼吸动效</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/19-stage-cadenza-stereo.jpg" width="100%" alt="心象 Cadenza 立体浮字舞台" />
      <br/>
      <sub><strong>心象 (Cadenza) · 立体分层</strong> · 新增第 13 款立体分层支持，纯透明散落字句悬于流沙流体光场前方，呈现轻盈的空间呼吸感</sub>
    </td>
  </tr>
</table>

### 全量 18 款词效与专属「灵魂微调」（完整对齐桌面端官方中文名与双态配色）

除了上述立体破框样式，打开右侧 **「效果」** 面板即可在可视化预览画廊中一键切换 `凝彩 (Tempera)`、`雾笺 (Nebbia)`（雨雪水母凝雾玻璃、呼吸/指擦退散）、`町景 (Machi)`（3D 便利店/车站/九龙街区与雨雪昼夜）、`心象 (Cadenza)`、`倾诉 (Tilt)`、`隐喻 (Metaphor)`、`静止 (Still)`、`调谐 (Tune)`、`流光 (Classic)` 等全部 **18 款原版词效**（译名与顺序 1:1 对齐 `folia-major v0.8.4` 官方 `zh-CN` 规范），以及 `隐现`（像素抖动 + 流体混合）、`莫奈`、`漫游`（长虹玻璃 / 纸纹 / 半调网点 / 色散透镜）、`空`、`通用` **5 套双态封面动态流体背景**。每张词效与背景卡片均内置基于小视口预渲染的 `16:9` 静态效果缩略图（彩蛋：预设演示句为 *Never gonna give you up*），零运行时负担即可一眼直观预览风格。

歌词舞台顶部已彻底移除冗余浮条，把视觉空间完整留给歌词与破框特效；展开右侧 **「效果」** 抽屉时（面板固定位于前景层级，绝不随景深滑块漂移；右侧探出框外的立体装饰会自动平滑内收），还可以调节全部专属微调项（含 `调谐` 8 位像素陪伴角色如 `Kimi` / `GLM`、字体风格与动效强度、**「舞台配色跟随外观」**、`群唱` 内置头像等）、**多源手动搜词换源**、开关**译文 / 音译 / 顶部和声伴唱 / 首尾作词作曲杂讯净化**，或点击最右侧「闭眼」图标一键隐去所有按钮，享受画面零跳变的沉浸聆听。

<p align="center">
  <img src="docs/screenshots/12-stage-tune-soul-drawer.jpg" width="100%" alt="视觉化效果缩略图画廊与调谐舞台" />
  <br/>
  <sub><strong>可视化「效果」预览画廊与调谐舞台</strong> —— 内置全部 18 套词效与 5 套动态背景的 16:9 静态预览缩略图，支持立体分层的 13 款样式附带精致徽章；向下滚动即可微调当前词效专属参数与单曲绑词。</sub>
</p>

---

## 三、 陪伴多任务协作的无边框「悬浮歌词」

在头显里一边串流电脑写代码、回消息，一边想看歌词？点击底栏的 **「悬浮歌词」**，主舞台便会无缝交接为一扇**完全透明、零边框**的独立伴随小窗。

它开放了 **16 款真透明悬浮词效**，四周自带柔和的光晕边缘羽化，避免发光字体在窗口边界产生割裂感；底部的液态玻璃迷你控制栏在闲置 `3.2 秒` 后会自动隐去，只留下一行行浮在半空中的发光字句，轻点即刻唤醒。

<p align="center">
  <img src="docs/screenshots/15-companion-floating-lyrics.jpg" width="100%" alt="共享空间无边框真透明悬浮歌词伴随小窗" />
</p>

---

## 四、 开放音源、桌面联动与贴心细节

**Folia Space** 完整对齐了桌面版 Folia 的**中立核心 + 可选模组（Folium Mods）**架构，并针对头显内无需摘机扫码的使用习惯补齐了网页自动提取登录、跨源红心收藏、自建混编歌单与本地备份。

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/17-settings-sources-tab.jpg" width="100%" alt="内置中立音源与可选模组管理" />
      <br/>
      <sub><strong>内置音源与可选社区模组</strong><br/>开箱内置 QQ 音乐（QRC 逐字）、酷狗音乐（KRC 逐字）、头显本地无损音乐、Navidrome 自托管与 PC Folia 联动；支持头显内网页登录自动提取凭证，并可按需挂载社区模组。</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/16-settings-sources-mods.jpg" width="100%" alt="双栏空间设置与背景缩略图选择" />
      <br/>
      <sub><strong>双栏空间设置与瓷砖缩放</strong><br/>全新左侧导航 + 无硬框色阶分层设置窗，内置「浅色 / 深色」双主题、<strong>「舞台配色跟随外观」</strong>开关、5 套动态背景可视化预览卡、<code>70%–140%</code> 瓷砖整体大小滑块、底板不透明度调节、睡眠定时与曲库 JSON 备份恢复。</sub>
    </td>
  </tr>
</table>

| 能力维度 | 体验亮点 |
| :--- | :--- |
| **多源曲库与真实逐字节拍** | 原生支持 `TTML`（含双人对唱分流与逐字背景和声）、`QRC`、`KRC`、`YRC`、`ELRC` 逐字扫光，自动识别假匀速行并经 `AMLLDB` / `QRC` / `KRC` 升阶补齐，英文音节自动合词并收紧时钟同步 |
| **社区模组市场与调参桥接** | 接入官方 `folium-compound` 社区模组市场（兼容层显式报告不兼容项），并打通 `folium.registries.tunings`（支持 `K3Panel` 等深度参数调优模组直接内联进统一「效果」面板） |
| **播放体验与唱片墙增强** | 新增有限墙模式（去重 + 渐暗灰砖边界）、底栏「定位当前曲」、五段均衡器、倍速播放、暂停/恢复淡入淡出、一轮不重复随机与单曲笔记 |
| **PC Folia 实时联动** | 电脑端开启桌面版 Folia 的 `Stage Mode`，即可通过 USB 或局域网无线桥接，在头显里同步控制电脑播放队列与实时逐字歌词 |
| **真实音频频谱律动** | 实时采集 2048 点音频频谱并解算五频段能量（低频鼓点、中频、人声、高频），驱动流体背景、星轨光轴与声纳波纹随真实节拍呼吸 |

---

## 五、 快速上手：构建、安装与桌面联动

### 1. 环境准备与一键编译

- **开发环境**：JDK 21 + Android SDK (`API 35`)
- **目标设备**：**PICO Space Pro** 真机（`arm64-v8a`，PICO OS 6）或 **PICO Emulator `6.3.1+`**（`x86_64`）

```powershell
# Windows PowerShell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

```bash
# macOS / Linux
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

编译完成后，双架构安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。

### 2. 安装至头显或模拟器

```bash
# 使用 pico-cli 安装并启动
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --device <DEVICE_ID> --replace
pico-cli app launch com.example.foliaspatial.p7f3a9c12 --device <DEVICE_ID>

# 或使用标准 adb
adb -s <DEVICE_ID> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <DEVICE_ID> shell am start -n com.example.foliaspatial.p7f3a9c12/.platform.LaunchActivity
```

### 3. 连接电脑端桌面版 Folia（可选）

在电脑端 Folia 设置中开启 **Stage Mode** 并复制 Bearer Token：

- **USB 有线零延迟直连**：
  ```bash
  adb -s <DEVICE_ID> reverse tcp:32107 tcp:32107
  adb -s <DEVICE_ID> reverse tcp:32109 tcp:32109
  ```
  头显端打开 `设置 → 桥接与自托管`，地址保持 `http://127.0.0.1:32107`，粘贴 Token 即可连接。
- **Wi-Fi 无线自由联动**（拔掉数据线在房间任意位置使用）：
  ```bash
  node tools/folia-lan-bridge.mjs
  ```
  将终端打印的局域网地址（如 `http://192.168.x.x:32117`）与 Token 填入头显端桥接页即可。

<details>
<summary><strong>空间容器架构与工程目录结构（点击展开开发者参考）</strong></summary>

<br/>

原生交互层 100% 基于 **PICO SpatialUI (`com.pico.spatial.ui.design.*`)** 构建，采用双共享空间容器 + 单 WebGL 上下文互斥交接架构（详细渲染对齐手册见 [`docs/folia-effect-parity-playbook.md`](docs/folia-effect-parity-playbook.md)）：

- **`FoliaMainStudio` (`DefaultWindowContainer`)**：无系统磨砂底板的透明主舞台容器，承载无界 Bravais 唱片墙与多平面立体歌词舞台的 `280ms` 纵深交融切换。
- **`CompanionLyrics` (`WindowContainer`)**：无边框真透明悬浮歌词伴随容器。

```text
FoliaSpace/
├── app/src/main/
│   ├── assets/
│   │   ├── folia/                     # 内嵌 folia-major (v0.8.4) Web 可视化核心、笔顺库、字体许可证与桥接脚本
│   │   └── style_previews/            # 18 词效 + 5 背景预渲染 16:9 WebP 静态预览缩略图
│   ├── java/com/example/foliaspatial/p7f3a9c12/
│   │   ├── Main.kt                    # SpatialAppScope 双共享空间容器声明
│   │   ├── audio/                     # 实时 2048 点 FFT 频谱分析、封面缓存与离线合成音频
│   │   ├── lyrics/                    # TTML/ELRC/LRC 解析、纯音乐识别、杂讯净化与 QRC/KRC/YRC 解密
│   │   ├── model/                     # 状态契约、双外观主题、18 套词效微调预设与音源模组模型
│   │   ├── platform/                  # 应用入口与单 WebGL 窗口交接总线 LaunchModeBus
│   │   ├── player/                    # SpatialPlayerRepository 播放引擎与曲库/绑词/JSON 备份持久化
│   │   ├── sources/                   # QQ 音乐、酷狗音乐、AMLLDB、LRCLIB、Navidrome、本地扫描与 Stage 桥接
│   │   └── ui/
│   │       ├── components/            # Compose Canvas 矢量图标集（含 9 宫格/13 宫格点阵/单层景深空间开关）
│   │       ├── containers/            # CompanionLyricsWindow 16 引擎真透明悬浮歌词容器（含缩略图网格）
│   │       ├── screens/               # MainStudioScreen 无顶栏立体歌词舞台与可视化「效果」缩略图抽屉
│   │       ├── spatial/               # BravaisIceSkate 100× 画布引擎、OKLab 双态调色、双栏设置窗与玻璃材质体系
│   │       └── web/                   # WebViewAssetLoader 同源宿主、高分 DPR 锁定与透视补偿协议桥
│   └── res/                           # 3 层 Display P3 空间启动器图标、3D SDF 与自适应浅/深色内标
├── design/assets/app-icon/            # 1024×1024 Display P3 三层空间图标源文件与合成预览
├── docs/                              # 实拍演示图集 (docs/screenshots/) 与桌面级动效对齐手册
├── tools/
│   ├── folia-lan-bridge.mjs           # 零依赖桌面端 PC Folia 局域网无线反向代理脚本
│   └── generate-style-previews.mjs    # 可复现的 23 张样式预览缩略图渲染产线
├── NOTICE                             # 上游精确 Commit、对应源码复现步骤与修改记录（AGPL-3.0 §5/§6）
└── LICENSE                            # GNU Affero General Public License v3.0
```

</details>

---

## 六、 致谢与上游归属 (Credits & Acknowledgments)

**Folia Space** 站在优秀开源设计与工程的肩膀之上，在此向原版作者及开源社区致以诚挚谢意：

### 1. 原版核心项目 —— [Folia (`chthollyphile/folia-major`)](https://github.com/chthollyphile/folia-major)
- **上游仓库**：<https://github.com/chthollyphile/folia-major>
- **原作者与维护者**：[**@chthollyphile**](https://github.com/chthollyphile) 及全体 `folia-major` 贡献者
- **上游许可证**：**GNU Affero General Public License v3.0 (AGPL-3.0)**
- **对应上游提交（Corresponding Source）**：[`a5e21ea224109b714782c855e3498c132630b546`](https://github.com/chthollyphile/folia-major/commit/a5e21ea224109b714782c855e3498c132630b546)（`main` 分支 `2026-12-25`，`package.json` 版本 `0.8.4`）
- **衍生与致敬说明**：
  - 本项目内嵌的 `app/src/main/assets/folia/` 前端可视化核心由上述未修改上游提交执行 `npx vite build --base=./` 直接构建生成，仅额外新增了可读未混淆的 [`folia-spatial-bridge.js`](app/src/main/assets/folia/folia-spatial-bridge.js) 并在 [`index.html`](app/src/main/assets/folia/index.html) 头部引入该桥接脚本；完整修改内容、日期与复现构建步骤见根目录 [`NOTICE`](./NOTICE)。
  - 同时在 Kotlin / PICO SpatialUI 原生层移植了其标志性的 `12×8` Bravais 蒙德里安唱片墙网格模板、动态流体着色器美学、`QRC` / `KRC` 逐字歌词解密逻辑以及中立音源 + `Folium` 模组架构。
  - 没有 `folia-major` 惊艳的设计想象力，就不会有 `Folia Space` 在三维空间中的延伸。如果你喜欢这套视觉语言，请务必前往上游仓库为原版 **[`chthollyphile/folia-major`](https://github.com/chthollyphile/folia-major)** 点亮 Star！

### 2. 开放歌词生态与第三方开源组件
- **[Apple Music-like Lyrics TTML Database (`AMLLDB`)](https://github.com/Steve-xmh/amll-ttml-db)**（[**@Steve-xmh**](https://github.com/Steve-xmh) 与社区贡献者）：提供高质量匿名逐字 `TTML` 歌词匹配。
- **[LRCLIB](https://lrclib.net/)**：提供开放同步歌词检索兜底服务。
- **图形与着色器引擎**：**[PixiJS v8](https://pixijs.com/)**（MIT）、**[Three.js](https://threejs.org/)**（MIT）、**[@paper-design/shaders](https://github.com/paper-design/shaders)**（MIT）。
- **开源像素字体**（用于 `调谐 (Tune)` 词效，完整许可证文本随附于 [`app/src/main/assets/folia/licenses/tune/`](app/src/main/assets/folia/licenses/tune/)，均遵循 **SIL Open Font License 1.1**）：
  - **Ark Pixel Font（方舟像素字体）** — Copyright © TakWolf
  - **BoutiqueBitmap9x9（精品点阵体 9×9）** — Copyright © Luke Liu / BoutiqueBitmap9x9 Contributors
  - **Fusion Pixel Font（缝合像素字体）** — Copyright © TakWolf
  - **Galmuri** — Copyright © Minseo Lee (`quiple`)
- **空间计算与基础库**：**[PICO Spatial SDK & SpatialUI](https://developer-cn.picoxr.com/)**、**[OkHttp](https://square.github.io/okhttp/)**（Apache-2.0）、**[ZXing Core](https://github.com/zxing/zxing)**（Apache-2.0）、**[AndroidX WebKit](https://developer.android.com/jetpack/androidx/releases/webkit)**（Apache-2.0）。

---

## 七、 开源许可证与合规声明 (License — AGPL-3.0)

本项目衍生自采用 **GNU AGPL-3.0** 授权的 [`chthollyphile/folia-major`](https://github.com/chthollyphile/folia-major)，因此 **Folia Space** 整体同样遵循 **[GNU Affero General Public License v3.0 (AGPL-3.0)](./LICENSE)** 开源发布：

- 你可以自由运行、研究、修改与再分发本项目源码；
- 任何包含本项目（或其 `folia-major` 衍生部分）的修改版、APK 二进制分发或网络交互服务部署，**必须**同样以 **AGPL-3.0** 完整公开对应源码，并保留上游与本项目的版权声明及字体 OFL 许可文件；
- 本仓库仅作 **XR 空间交互与实时歌词可视化技术学习与研究**，不存储、不托管、不分发任何受版权保护的商业音乐音频文件；所有在线音源请求与账号凭证均仅由用户在本地头显沙盒内自主发起与保存。请支持正版音乐与创作者权益。
