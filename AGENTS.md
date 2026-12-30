# Folia Space — Project Agent Guidance

## Overview
**Folia Space** (`v1.0`, formerly `FoliaSpatial`) is a **PICO Space Pro (PICO OS 6)** spatial music companion app featuring:
1. **Authentic Desktop-Folia Infinite 2D Bravais Lattice (`1760×1020 dp` default window)** (`SPATIAL_EXPLORE_WALL`, `Color.Transparent` root respecting PICO OS 6 system immersion/passthrough) using the 4 verbatim `12×8` square-cell Mondrian templates (`66×66.dp` cells, `8.dp` seams, `2.dp` micro-corners, quantized `90.dp` `derivedStateOf` culling + RenderThread `graphicsLayer` **zero-recomposition 90 Hz pan** + inertia fling + hoisted `homePanState` persistence).
   - **Dual Independent Top-Bar Switches** (persisted, available in both Home and Collection views): **`渐隐`** (cyan dot ON = `FEATHERED_BORDERLESS` leaf-level per-pixel horizontal `DstIn` gradient fade across a `240.dp` left/right band with **zero boundary tile culling** and crisp `0°` vertical `safeTop..safeBottom` clipping; muted OFF = `CLASSIC_RECT` clean rounded rectangular clip) and **`景深`** (warm-gold dot ON = Option A radial convex 3D focal dome protruding center tiles outward up to `+92.dp` via zero-recomposition `Modifier.zOffset { ... }`, strictly `z >= 0`, plus subtle depth-coupled ambient shading; muted OFF = flat resting tier plane).
   - **Textured `-4°` Collection Editorial Spine** (`BravaisCollectionSeam`): rendered in a dedicated full-height `-4°` overlay host extending past both top/bottom tile boundaries with an **always-on top/bottom vertical `DstIn` gradient fade** (independent of the `渐隐` toggle), while Collection **`← 返回书库`** and **`渐隐 · 景深`** bubbles flank left/right of the bottom Now-Playing capsule. Slate-obsidian gradient, album-accent radial washes, subtle vinyl groove arcs, double editorial hairlines, `writing-mode: vertical-rl` CJK/ASCII title, `过滤当前页`, `▶ 播放全部` / shuffle, and **`+ 加入播放队列`**.
   - **Multi-Tier Physical Stereo Z-Relief**: pre-cached `SlotStyleCache` gives Hero (`+13.dp`), Medium (`+9.dp`), and Small (`+5.dp`) covers genuine binocular depth relief, with compact unclipped editorial typography strictly ahead of each cover silhouette. *(Note: PICO OS 6 `PXR-HWUI` privacy-isolated eye-gaze compositor exposes XY hover only, no dynamic `TranslateZEffect` on unpinched gaze.)*
   - **Light Liquid Glass Floating Chrome & Queue Popover**: airy pearlescent bubbles (`backgroundMaterial(Material.Thin, MaterialHighlight.Visible)` + edge-opaque-to-center-translucent vertical wash + inner Fresnel rim + specular border) across the top menu bar, Collection top bar, search strip, status banner, bottom Now-Playing capsule (`44.dp` rounded thumbnail, `telemetry`-driven scrubber, **`⏮ / ▶⏸ / ⏭`**, **`顺序/随机/单曲`**, **`☰ 队列`**, **`悬浮歌词`**), and `PlaybackQueuePopover`.
2. **Authentic Embedded [`folia-major`](https://github.com/chthollyphile/folia-major) (`v0.8.4`) Web Visualizer Stage** (`ORIGINAL_PLAYER_STAGE`, PixiJS 8 / Three.js / Canvas2D) with **4-plane XR stereo depth layering (`空间立体分层`, default ON, `zDepthDp = 78f`, adjustable `24..110.dp`)**: Layer 0 native GPU **AGSL `RuntimeShader` fluid backdrop** (`0.dp`), Layer 1 mode-aware native SpatialUI midground frames/portrait/spectrum/astrolabe/bokeh (`0.46x` & `0.66x`), Layer 2 transparent `folia-major` lyric core (`zDepthDp`, `edgeFeatherMask = false`, stripped duplicate Web decor), Layer 3 floating chrome/drawer (`z+44/54.dp`), plus automatic unified bypass for scene-integrated `machi` & `nebbia`. All **18 visualizer engines** are directly selectable in the scrollable top pill bar and descriptive 2-column gallery (8 quick modes in floating `悬浮歌词`). Includes **5 cover-driven dynamic fluid backgrounds**, a **real-time 2048-point Audio FFT pipeline**, **lyric timeline offset controls (`-0.5s / 0.0s / +0.5s`)**, and prominent **`← 返回曲库`** navigation.
3. **Desktop-Aligned Neutral Core & Folium Mod Architecture (`v1.0`)**:
   - **Built-in Default Sources**: Direct **QQ Music** (`musicu` `search_type=7/3` + `ptlogin2` Web auto-cookie login + full 3DES `QrcDecryptor` word-by-word lyrics), direct **KuGou Music (`酷狗音乐`)** (`complexsearch` MD5-signed search + `m.kugou` playlists/toplists + `krc1` XOR+zlib `KrcDecryptor` word-by-word lyrics), **Local Headset Music** (`Music/FoliaSpace` + embedded ID3/FLAC cover extraction + `.ttml/.krc/.yrc/.qrc/.lrc` sidecars), **Navidrome / OpenSubsonic**, **PC Folia Stage Bridge**, and **Anonymous Lyric Fallback** (`AMLLDB` TTML + rate-limited cross-source `QRC`/`KRC`/`LRCLIB`).
   - **Opt-In Community Source Mods (`Folium`)**: **NetEase Cloud Music (`folium-netease`)** is **not** enabled or pre-mounted by default (matching Desktop `folia-major v0.8.4` neutral compliance decoupling); users can opt into community mods and mount/uninstall `folium-netease` or scan custom `.json` manifests under `Folia Space 设置 → 音源与模组`.
   - **3-Layer Display P3 Spatial Launcher Icon**: `design/assets/app-icon/{icon_bg,icon_fg2,icon_fg3,icon_preview}.png` integrated via `pico-cli project icon create` (`icon_3d_list` + `icon_sdf_list`).

- **Platform**: PICO Spatial SDK BOM `6.3.4`, Android API `35` (`compileSdk = 35`, `minSdk = 35`), Kotlin `2.1.20`, AGP `8.13.2`, Gradle `8.13`
- **Application ID**: `io.github.chitius.foliaspace` (source namespace `com.example.foliaspatial.p7f3a9c12`)
- **ABIs**: Dual-ABI `arm64-v8a` (real PICO Space Pro) and `x86_64` (local PICO Emulator `6.3.1`)
- **License Note**: `folia-major` is licensed under **AGPL-3.0**. Personal use is unrestricted; public redistribution requires complying with AGPL-3.0.

## Hard Rule: SpatialUI Only for Native Controls
Every native 2D UI surface (`MainStudioScreen` chrome/capsule/drawer, `CompanionLyricsWindow` remote pill, settings & login modals) **must** use **SpatialUI** (`com.pico.spatial.ui.design.*`) wrapped inside `PicoTheme { ... }`.
- `androidx.compose.material`, `androidx.compose.material3`, and `MaterialTheme` are **strictly forbidden**.
- Do not enable `pico.spatial.use_experimental_api=1` in `AndroidManifest.xml` without explicit user authorization.
- **No `DioramaVolume` / Volumetric Music Box**: Explicitly removed per user feedback. Do not re-add it.

## Spatial Architecture (2 Shared-Space Containers)
Defined in [`Main.kt`](app/src/main/java/com/example/foliaspatial/p7f3a9c12/Main.kt):
1. **`FoliaMainStudio`** (`DefaultWindowContainer`, `1380×790 dp` default, `materialbackground = 0`, `captionbar = 1` AutomaticHide): Dual-surface studio root — opens on the frameless `Color.Transparent` **Infinite Bravais Lattice Wall** (`SpatialBravaisExploreView.kt`) floating inside PICO OS 6, and morphs seamlessly into the **Original Folia Visualizer Stage** (`FoliaWebCanvas` running `?obs=1&splash=0` via `WebViewAssetLoader`, top 18-mode pill bar, bottom liquid-glass capsule with `← 返回曲库` + `立体效果 / 样式` + hide-chrome eye pill, and collapsible right-hand drawer). While Explore wall is active, `FoliaWebCanvas` sets `View.GONE` + `onPause()`.
2. **`CompanionLyrics`** (`WindowContainer`, `1180×520 dp`, `enableMaterialBackground = false`): Shared Space borderless **transparent** floating lyrics (`悬浮歌词`) powered by `folia-major` OBS transparent mode (`fontScaleBoost = 0.68f` with dual-axis CSS edge-feather mask so bloom/glow halos decay smoothly before hitting the container border). Uses **single-WebGL mutual-exclusion handoff** (outgoing `WebView` suspends/hides before launching incoming container, then closes after mount) preventing `VK_ERROR_DEVICE_LOST`. The bottom liquid-glass remote capsule auto-hides after `3.2s` idle.

## Key Files & Responsibilities
- `docs/folia-effect-parity-playbook.md` — Playbook codifying Desktop `folia-major v0.8.4` effect parity principles (source-first extraction, hybrid GLES30/Canvas pipeline, continuous phase integration, dual-res cover textures + `/proxy-cover` CORS, stage viewport invariance, XR Layer 1 discipline).
- `app/src/main/assets/folia/` — Built `folia-major v0.8.4` pure-web dist (`~23.95 MB`), including `assets/placeholder_cover-*.jpg`, `avatar*.png`, `icon.svg`, PixiJS/Three.js chunks, and `folia-spatial-bridge.js` (intercepts `EventSource('/obs/events')` for zero-latency native-to-web push).
- `app/src/main/res/drawable/ic_folia_logo.xml` — Official Folia geometric stacked **F** logo ported from `folia-major/public/icon.svg`.
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/ui/web/FoliaWebBridge.kt` — `WebViewAssetLoader` host (`https://appassets.androidplatform.net/assets/folia/index.html?obs=1&splash=0`), exact `ObsBrowserSourceConfig` / `Clock` / `Audio` JSON serializer, and `FoliaWebCanvas` composable.
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/ui/screens/MainStudioScreen.kt` — Dual-surface studio shell hosting the Infinite Bravais Wall and the 4-plane XR Lyric Visualizer Stage, Light Liquid Glass chrome, and right-hand style/settings drawer.
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/ui/containers/CompanionLyricsWindow.kt` — Transparent floating companion lyrics window (`悬浮歌词`) with auto-hiding liquid-glass remote capsule and expandable `词效 ▾` menu.
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/audio/DemoCoverArtGenerator.kt` — Generates vivid `512×512` artwork into `filesDir/demo_covers` served same-origin at `/covers/` for zero-CORS cover color extraction.
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/audio/RealAudioFftAnalyzer.kt` — Dual-tier real FFT engine (`android.media.audiofx.Visualizer` FFT -> direct PCM `.wav` 2048-point Hann-windowed Radix-2 FFT -> beat envelope), mapped to Desktop `folia-major`'s exact `0..255` 5-band scale (`bass`, `lowMid`, `mid`, `vocal`, `treble`).
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/model/LyricModels.kt` — `FoliaVisualizerMode` (18 built-in modes, default `LUMIERE`, `diorama` excluded), `FoliaBackgroundMode` (default `LATENT` with single-shader `displayMode = "mesh"`), `AudioFftSnapshot`, and `ThemePaletteId` (`AURORA` default).
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/player/SpatialPlayerRepository.kt` — App-wide `StateFlow` player engine synchronized across all containers; registers `com.example.foliaspatial.CONTROL` broadcast receiver.
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/ui/spatial/` — `SpatialBravaisExploreView.kt` (borderless 3D curved Bravais constellation with outward eye-gaze pop-out, central rift seam, vinyl unfolding, color gravity), `SpatialStageDepthLayers.kt` (Layer 0 AGSL fluid backdrop + cover palette extractor + Layer 1 mode-aware midground decor/bokeh planes), `QrLoginSpatialModal.kt` (floating QR + manual cookie modal), `SpatialCoverImage.kt` (LruCache + disk-cached cover loader).
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/lyrics/` — `LyricParser.kt`, `YrcParser.kt` (NetEase YRC word-by-word + tlyric/romalrc alignment), `QrcDecryptor.kt` (1:1 Kotlin port of 3DES + zlib/raw-deflate QRC decryptor & XML parser).
- `app/src/main/java/com/example/foliaspatial/p7f3a9c12/sources/` — `netease/NetEaseStandaloneClient.kt` (direct EAPI + ZXing QR login), `qq/QqMusicStandaloneClient.kt` (direct `musicu` `search_type=7/3` + `ptlogin2` QR login + cross-source QRC lyric upgrade), `FoliaStageBridgeClient.kt` (`:32107` HTTP + WS, `:32109/v1/lyric` word-by-word lyrics, queue fetch, same-origin cover cache), `SubsonicSourceClient.kt`, `LrcLibClient.kt`, `LocalDeviceMusicScanner.kt`.
- `tools/folia-lan-bridge.mjs` — Zero-dependency Wi-Fi LAN proxy (`0.0.0.0:32117` -> `127.0.0.1:32107` Stage API/WS + `127.0.0.1:32109` Lyric API).

## Build, Test & Run Commands
```powershell
# Unit tests & dual-ABI debug APK
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon

# Install & launch
pico-cli app install "app/build/outputs/apk/debug/app-debug.apk" --device <DEVICE_ID> --replace
pico-cli app launch io.github.chitius.foliaspace --device <DEVICE_ID>

# Optional wireless LAN bridge for PC Folia (when USB is unplugged)
node tools/folia-lan-bridge.mjs

# USB direct tunnel for PC Folia Stage API (:32107) + Lyric API (:32109)
adb -s <DEVICE_ID> reverse tcp:32107 tcp:32107
adb -s <DEVICE_ID> reverse tcp:32109 tcp:32109

# Runtime mode switches (broadcast — always include -p io.github.chitius.foliaspace)
# Preferred real-song verification commands (ALWAYS use real classic songs instead of synthetic demo tracks!):
pico-cli shell "am broadcast -p io.github.chitius.foliaspace -a com.example.foliaspatial.CONTROL --es mode play_real_bilingual" --device <DEVICE_ID>
pico-cli shell "am broadcast -p io.github.chitius.foliaspace -a com.example.foliaspatial.CONTROL --es mode play_real_classic" --device <DEVICE_ID>
pico-cli shell "am broadcast -p io.github.chitius.foliaspace -a com.example.foliaspatial.CONTROL --es play_query 'First Love 宇多田光' --ei seek_sec 28" --device <DEVICE_ID>

pico-cli shell "am broadcast -p io.github.chitius.foliaspace -a com.example.foliaspatial.CONTROL --es mode <explore_wall|player_stage|play_real_classic|play_real_bilingual|stage_split_on|stage_split_off|stage_split_toggle|stage_depth_92|wall_feathered|wall_classic|depth_on|depth_off|depth_toggle|open_first_tile|close_tile|queue_open|queue_close|queue_toggle|queue_append_expanded|order_cycle|lyric_offset_plus|lyric_offset_minus|lyric_offset_reset|source_qq|source_kugou|qr_qq|qr_close|viz_lumiere|viz_fume|viz_pendolo|viz_cappella|viz_classic|viz_hanabi|viz_tune|viz_machi|viz_nebbia|viz_sonnet|viz_tempera|bg_latent|bg_monet|bg_common|bg_sora|bg_nomand|track_next|track_prev|vibrancy_80|panel_themes|panel_library|panel_bridge|panel_close|companion|companion_viz_classic|companion_viz_fume|companion_viz_tune|companion_viz_lumiere|chrome_hide|chrome_show|restore_main|settings_about|chrome_theme_dark|chrome_theme_light|chrome_theme_auto>" --device <DEVICE_ID>
```

### Hard Testing Rule: Real Classic Songs Only for Visual Verification
- **Never** use placeholder built-in synthetic demo tracks (`DEMO_SHOWCASE` / `play_demo_now`, e.g. `极光浮世`) for UI/visualizer screenshot verification unless explicitly testing offline fallback.
- **Always** test and capture screenshots using a **real classic song** with authentic album cover art and real synced/word-by-word lyrics (`--es mode play_real_bilingual`, `--es mode play_real_classic`, or `--es play_query "<曲名 歌手>"`).

### Local Emulator Note (Dual-GPU Windows Hosts + WebView)
- On dual-GPU Windows hosts where the discrete NVIDIA Vulkan driver encounters WebView Vulkan instability, pin `VK_DRIVER_FILES` / `VK_ICD_FILENAMES` to the active integrated Intel(R) Graphics Vulkan ICD (`<Windows DriverStore>/iigd_dch.inf_amd64_*/igvk64.json` — sort by `LastWriteTime -Descending` if multiple `iigd_dch` folders exist) when launching the PICO Emulator.
- Always apply the stripe-free custom `2:1` panorama skybox (`cozy_twilight_skybox_2048x1024.png`) via `pico-cli emulator config set background` after starting the emulator so screenshots have a clean, comfortable human-friendly backdrop instead of SLAM calibration stripes.
- `backgroundMode = LATENT` is configured with **`displayMode = "mesh"`** (single `<MeshGradient>` WebGL shader instead of dual Mesh + Dithering shaders), which runs stably with zero `VK_ERROR_DEVICE_LOST` alongside `lumiere`, `fume`, and `pendolo` even on the emulator's Intel Vulkan ICD.

## Key Container Discovery (`SpatialContainerApis`)
- `navigator.minimizeWindowContainer()` throws `IllegalStateException("There is no stage open")` in Shared Space (`SpaceContext.checkSelfFullSpace() != 1`) and returns `false`. For true single-window Shared Space switching, always use the mount-then-close handoff (`LaunchModeBus.isCompanionMounted` / `isMainStudioMounted` + `navigator.closeWindowContainer()`).

## Recommended Next Steps (`v0.3`)
1. Add live audio FFT spectrum feeding `FoliaWebPayloadBuilder.buildAudioJson` (from Android `Visualizer` or PC Folia Stage WebSocket frames).
2. Real-device PICO Space Pro verification of all 18 `folia-major` engines (including `latent` / `monet` / `sora` shaders), FPS profiling (`pico-app-performance-check`), and launcher icon polish (`pico-project-icon`).
