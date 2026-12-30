#!/usr/bin/env node
/**
 * Folia Space — Reproducible Style Preview Thumbnail Pipeline
 *
 * Renders all 18 `folia-major` lyric visualizers + 5 dynamic background engines
 * inside a focused compact 16:9 viewport (`560x315 @2x`) using the iconic
 * "Never gonna give you up" chorus with word-by-word timing, then exports
 * lightweight PNGs (converted to WebP by Pillow/sharp if available) into
 * `app/src/main/assets/style_previews/`.
 *
 * Usage:
 *   node tools/generate-style-previews.mjs
 */

import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const REPO_ROOT = path.resolve(__dirname, '..');
const ASSETS_FOLIA_DIR = path.join(REPO_ROOT, 'app', 'src', 'main', 'assets', 'folia');
const RAW_OUT_DIR = path.join(REPO_ROOT, 'build', 'style_previews_raw');
fs.mkdirSync(RAW_OUT_DIR, { recursive: true });

// Locate Playwright (project node_modules or optional PLAYWRIGHT_PATH env)
const require = createRequire(import.meta.url);
const candidatePlaywrightPaths = [
  'playwright',
  path.join(REPO_ROOT, 'node_modules', 'playwright'),
  ...(process.env.PLAYWRIGHT_PATH ? [process.env.PLAYWRIGHT_PATH] : []),
];
let playwright = null;
for (const p of candidatePlaywrightPaths) {
  try {
    playwright = require(p);
    break;
  } catch {}
}
if (!playwright) {
  console.error('Playwright not found. Install playwright or set NODE_PATH.');
  process.exit(1);
}

const progFiles = process.env.PROGRAMFILES || '';
const progFiles86 = process.env['PROGRAMFILES(X86)'] || '';
const CHROME_CANDIDATES = [
  process.env.CHROME_PATH || '',
  progFiles ? path.join(progFiles, 'Google', 'Chrome', 'Application', 'chrome.exe') : '',
  progFiles86 ? path.join(progFiles86, 'Google', 'Chrome', 'Application', 'chrome.exe') : '',
  progFiles86 ? path.join(progFiles86, 'Microsoft', 'Edge', 'Application', 'msedge.exe') : '',
].filter(Boolean);
const CHROME_EXE = CHROME_CANDIDATES.find((p) => fs.existsSync(p));

// Pick an authentic built-in placeholder cover shipped with folia-major assets (100% CORS-safe, vivid colors)
function findBuiltInCoverUrl() {
  const assetsDir = path.join(ASSETS_FOLIA_DIR, 'assets');
  const files = fs.readdirSync(assetsDir).filter((f) => /^placeholder_cover-.*\.jpg$/i.test(f));
  if (files.length > 0) return `/assets/${files[0]}`;
  return '/icon.svg';
}

const MIME_MAP = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.woff2': 'font/woff2',
  '.woff': 'font/woff',
  '.ttf': 'font/ttf',
  '.json': 'application/json; charset=utf-8',
  '.wasm': 'application/wasm',
  '.webmanifest': 'application/manifest+json',
};

function startStaticServer() {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      const urlPath = (req.url || '/').split('?')[0];
      const relPath = urlPath === '/' ? 'index.html' : urlPath.replace(/^\/+/, '');
      const fullPath = path.resolve(ASSETS_FOLIA_DIR, relPath);
      if (!fullPath.startsWith(ASSETS_FOLIA_DIR) || !fs.existsSync(fullPath) || fs.statSync(fullPath).isDirectory()) {
        res.writeHead(404);
        res.end('Not found');
        return;
      }
      const ext = path.extname(fullPath).toLowerCase();
      res.writeHead(200, {
        'Content-Type': MIME_MAP[ext] || 'application/octet-stream',
        'Access-Control-Allow-Origin': '*',
        'Cache-Control': 'no-cache',
      });
      fs.createReadStream(fullPath).pipe(res);
    });
    server.listen(0, '127.0.0.1', () => {
      const addr = server.address();
      resolve({ server, port: addr.port });
    });
  });
}

function makeWords(tokens, startSec, stepSec) {
  let t = startSec;
  return tokens.map((tok) => {
    const w = { text: tok, startTime: Number(t.toFixed(2)), endTime: Number((t + stepSec).toFixed(2)) };
    t += stepSec;
    return w;
  });
}

const RICKROLL_LINES = [
  {
    startTime: 0.2,
    endTime: 3.0,
    fullText: "We're no strangers to love",
    translation: '我们彼此都不陌生',
    isChorus: false,
    agentId: 'v1',
    words: makeWords(["We're ", 'no ', 'strangers ', 'to ', 'love'], 0.2, 0.52),
  },
  {
    startTime: 3.1,
    endTime: 8.6,
    fullText: 'Never gonna give you up',
    translation: '绝不放弃你',
    isChorus: true,
    agentId: 'v2',
    words: makeWords(['Never ', 'gonna ', 'give ', 'you ', 'up'], 3.1, 0.95),
  },
  {
    startTime: 8.8,
    endTime: 13.6,
    fullText: 'Never gonna let you down',
    translation: '绝不让你失望',
    isChorus: true,
    agentId: 'v1',
    words: makeWords(['Never ', 'gonna ', 'let ', 'you ', 'down'], 8.8, 0.88),
  },
  {
    startTime: 13.8,
    endTime: 18.6,
    fullText: 'Never gonna run around and desert you',
    translation: '绝不转身抛下你',
    isChorus: true,
    agentId: 'v2',
    words: makeWords(['Never ', 'gonna ', 'run ', 'around ', 'and ', 'desert ', 'you'], 13.8, 0.65),
  },
];

function buildConfig({ modeId, bgMode = 'latent', coverUrl, pureBackground = false, fontScale = 1.0, isDaylight = false }) {
  const isSelfBg = !pureBackground && ['machi', 'tune', 'nebbia', 'metaphor', 'hanabi'].includes(modeId);
  return {
    version: 1,
    activePlaybackContext: 'main',
    stageSource: null,
    hasTrack: true,
    song: {
      id: 'rickroll-preview-1987',
      name: 'Never Gonna Give You Up',
    },
    songArtist: 'Rick Astley',
    songAlbum: 'Whenever You Need Somebody',
    coverUrl,
    lyrics: {
      lines: pureBackground ? [] : RICKROLL_LINES,
      title: 'Never Gonna Give You Up',
      artist: 'Rick Astley',
      isWordByWord: true,
      ttml: {
        timingMode: 'Word',
        agents: {
          v1: { id: 'v1', name: 'Lead' },
          v2: { id: 'v2', name: 'Chorus' },
        },
      },
    },
    theme: {
      name: 'Sunset Vinyl',
      backgroundColor: '#131726',
      primaryColor: '#f8fafc',
      accentColor: '#ff7eb3',
      secondaryColor: '#67d4ff',
      fontStyle: 'editorial',
      fontWeight: 600,
      animationIntensity: 'normal',
    },
    isDaylight,
    visualizerMode: modeId,
    background: {
      mode: isSelfBg ? 'common' : bgMode,
      transparent: false,
      common: {
        useCoverColorBg: !isSelfBg,
        opacity: 0.22,
        disableGeometricBackground: false,
        disableVignette: false,
      },
      latent: {
        tuning: {
          displayMode: 'both',
          colorSource: 'cover-theme',
          dynamicOnlyInPlayer: false,
          enhancedBeatResponse: true,
          ditheringSpeed: 0.14,
          ditheringAudioSpeed: 1.4,
          ditheringSize: 2.6,
          ditheringOpacity: 0.72,
          meshSpeed: 0.35,
          meshAudioSpeed: 2.0,
          meshDistortion: 0.85,
          meshSwirl: 0.18,
          overlayEnabled: true,
          overlayOpacity: 0.22,
        },
      },
      monet: {
        tuning: {
          backgroundSource: 'cover-derived',
          backgroundLayout: 'full-overlay',
          backgroundBlurPx: 8,
          backgroundOverlayOpacity: 0.24,
          backgroundGrayscale: 0.0,
          backgroundSaturation: 1.38,
          backgroundWash: 0.28,
          backgroundHalfPaneOffsetX: 0,
          backgroundWashColorMode: 'theme',
          backgroundWashCustomColor: '#09090b',
          backgroundDriftEnabled: true,
          backgroundDriftStrength: 0.85,
          backgroundStreaksEnabled: true,
        },
      },
      nomand: {
        tuning: {
          imageSource: 'cover-derived',
          effect: 'dithering',
          ditheringType: '8x8',
          size: 3,
          colorSteps: 5,
          originalColors: false,
          inverted: false,
          overlayEnabled: true,
          overlayOpacity: 0.20,
        },
      },
      sora: {
        tuning: {
          blank: false,
        },
      },
    },
    transparentBackground: false,
    visualizerTunings: {
      lumiere: {
        render: { scale: 'global', antialias: 'global' },
        lightIntensity: 1.25,
        audioResponse: 1.3,
        fogDensity: 0.42,
        darkField: 0.20,
        moteAmount: 1.0,
        bloom: 1.1,
        textBloom: 1.15,
        unlitOpacity: 0.28,
        windowNeighbors: 2,
        decay: 1.0,
        echo: 1.0,
        fogOctaves: 4,
        lineArt: true,
        frontBokeh: true,
        trails: false,
        hideTrails: false,
        seamlessTransitions: true,
        overlayFrame: true,
        textOnly: false,
        keywordColors: true,
        themeIcons: true,
        themeColorMix: 0.55,
        renderQuality: 'balanced',
      },
      fume: {
        hidePrintSymbols: false,
        disableGeometricBackground: false,
        backgroundObjectOpacity: 0.55,
        textHoldRatio: 0.5,
        cameraTrackingMode: 'smooth',
        cameraSpeed: 1.0,
        glowIntensity: 1.2,
        heroScale: 1.0,
        render: { scale: 'global', antialias: 'global' },
        handwriting: false,
      },
      hanabi: {
        colorMode: 'mixed',
        sparkAmount: 1.15,
        ornamentAmount: 1.1,
        textMotion: 1.0,
        blockOpacity: 1.0,
        riseSpeed: 1.0,
        spin: 1.0,
        ambient: 0.9,
        glow: 1.1,
        bloom: 1.1,
        chorusBloom: 1.4,
        launches: true,
        overlayFrame: true,
        textOnly: false,
        sky: 1.0,
        collage: 1.0,
        render: { scale: 'global', antialias: 'global' },
        renderQuality: 'balanced',
      },
      monet: {
        keywordColoringEnabled: true,
        showDescription: false,
        descriptionVisibility: 'hidden',
        showAudioVisualization: false,
        fontScale: 1.0,
        portraitSource: 'cover',
        portraitOffsetX: 0,
        portraitStyle: 'rectangular',
        showPortraitDragHanger: false,
        portraitHangerVisibility: 'hidden',
        mirrorLayout: false,
        render: { scale: 'global', antialias: 'global' },
      },
      nebbia: {
        render: { scale: 'global', antialias: 'global' },
        appear: ['write', 'fade'],
        fade: ['fog'],
        layouts: ['ribbon', 'lines2', 'lines3', 'cross', 'pillar'],
        scenery: ['spot', 'buildings', 'lights', 'cars', 'road'],
        behind: 'night',
        glass: 'rain',
        rain: 'slant',
        credits: false,
        jitter: 0.5,
        warp: 0.5,
        mist: 0.72,
        hold: 1.2,
        refog: 4.0,
        strokeWidth: 0.09,
        writeSpeed: 1.4,
        doodle: 0.3,
        busSpeed: 1.0,
        neon: 1.1,
        spot: 0.6,
        spotX: 0.78,
        rainHit: 1.0,
        rainBig: 1.0,
        bump: 1.0,
      },
      machi: {
        scene: 'konbini',
        timeOfDay: 'night',
        weather: 'rain',
        camera: 'default',
        views: {
          konbini: { azimuth: 0, elevation: 0, zoom: 1.0, panX: 0, panZ: 0 },
          station: { azimuth: 0, elevation: 0, zoom: 1.0, panX: 0, panZ: 0 },
          kowloon: { azimuth: 0, elevation: 0, zoom: 1.0, panX: 0, panZ: 0 },
        },
        motion: true,
        motionSpeed: 0.85,
        aperture: 8,
        dof: 0.85,
        dofRange: 1.0,
        tiltShift: 0.25,
        focus: 'center',
        focusOffset: 0,
        simulatedBeat: true,
        quality: { renderScale: 'global', antialias: 'fxaa', shadows: 'low', reflections: 'low', glow: true, adaptive: true, revision: 2 },
      },
      sonnet: {
        render: { scale: 1.0, antialias: 'off' },
        cameraIntensity: 0.82,
        typographyMotion: 0.96,
        mgDensity: 1.0,
        showOnlyText: false,
        showGuide: false,
        showBackgroundMg: true,
        showFixedGeo: true,
        showGiantDecorativeText: true,
        showBackgroundDecor: true,
        enableTransitions: false,
        outerFrameMode: 'full',
        textureResolution: 1.0,
        postProcessEnabled: false,
      },
      tempera: {
        render: { scale: 'global', antialias: 'global' },
        cameraIntensity: 1.0,
        glyphMotion: 1.0,
        wholeLineLyrics: true,
        glyphSettleStretch: 0.5,
        depthOfField: 0.85,
        depthPan: 0.9,
        glyphDepth: 1.0,
        colorMode: 'duo',
        textInversion: true,
        layerImages: [],
        layerImageDepth: 'back',
        layerImageFrequency: 0.6,
        showBlocks: true,
        showDecor: true,
        showCornerMarks: true,
        enableTransitions: true,
        textureResolution: 1.0,
        postProcessEnabled: false,
      },
      pendolo: {
        render: { scale: 'global', antialias: 'global' },
        arcRadius: 0.52,
        arcAngleDeg: 96,
        wheelCenterX: 0.0,
        wheelCenterY: 0.5,
        tickSnappiness: 1.1,
        activeScale: 1.24,
        showGearDecor: 'full',
        showCenterGradient: true,
        showCoverOnWatchFace: true,
        enableLineGlow: true,
        mirrorLayout: false,
        tiltDeg: 0,
        tiltAxisDeg: 0,
        parallaxDepth: 1.15,
        hubView: false,
      },
      claddagh: {
        focusScaleRatio: 0.65,
        radiusScale: 0.82,
        ellipseTiltDeg: 45,
        showAxisLine: true,
        letterSpacingOffset: 0.0,
        positionX: 0,
        positionY: 0,
        showTranslation: false,
        translationScale: 1.0,
        translationLetterSpacingOffset: 0.0,
      },
      partita: {
        showGuideLines: true,
        useSemanticLayout: true,
        staggerMin: 24,
        staggerMax: 72,
        avoidOverlap: true,
        handwriting: false,
      },
      cadenza: {
        fontScale: 1.15,
        widthRatio: 0.78,
        motionAmount: 1.0,
        glowIntensity: 1.05,
        beamIntensity: 0,
        handwriting: false,
        render: { scale: 'global', antialias: 'global' },
      },
      tilt: {
        splitProbability: 0.65,
        tiltStyleProbability: 0.65,
        colorScheme: 'default',
      },
      metaphor: {
        render: { scale: 'global', antialias: 'global' },
        cutPace: 1.0,
        cameraMotion: 1.0,
        flow: 1.0,
        blobs: 1.0,
        halftone: 1.0,
        grain: 0.85,
        negative: true,
        flip: false,
        keywordColors: true,
        transitions: true,
      },
      tune: {
        scene: 'flight',
        character: 'folia',
        keywordColors: true,
      },
      classic: {
        enableWordRotation: true,
        breathingFloatMultiplier: 1.0,
        useLegacyLayout: false,
        wordSpacing: 0.7,
        avoidOverlap: true,
        handwriting: false,
      },
      cappella: {
        showEmoMessages: true,
        emojiPackSource: 'builtin',
        avatarSource: 'cover',
        maxVisibleBubbles: 4,
      },
      still: {
        align: 'center',
        verticalPosition: 'center',
        blurInactiveLines: false,
      },
    },
    nowPlayingCard: null,
    lyricsFontScale: fontScale,
    subtitleFontScale: 0.9,
    visualizerOpacity: 1.0,
    subtitleOverlayOpacity: 0.0,
    subtitleOverlayBackground: false,
    subtitleUpcomingLyricsBlur: false,
    showHarmonySubtitle: false,
    harmonySubtitleBackground: false,
    staticMode: false,
    hideTranslationSubtitle: true,
    showSubtitleTranslation: false,
    subtitleContentMode: 'none',
    subtitleOverlayLayout: 'translation|only',
    seed: `rickroll-${modeId}-${bgMode}`,
    language: 'zh-CN',
    updatedAt: Date.now(),
  };
}

// Focused viewport & timing overrides per mode so "Never gonna give you up" fills the thumbnail crisply!
const VISUALIZER_JOBS = [
  { key: 'viz_lumiere', modeId: 'lumiere', bgMode: 'latent', width: 660, height: 372, fontScale: 1.08, timeSec: 5.5, settleMs: 2500 },
  { key: 'viz_fume', modeId: 'fume', bgMode: 'latent', width: 760, height: 428, fontScale: 0.78, timeSec: 5.4, settleMs: 2300 },
  { key: 'viz_hanabi', modeId: 'hanabi', bgMode: 'common', width: 660, height: 372, fontScale: 1.02, timeSec: 5.5, settleMs: 3000 },
  { key: 'viz_monet', modeId: 'monet', bgMode: 'latent', width: 920, height: 518, fontScale: 1.05, timeSec: 5.5, settleMs: 2800 },
  { key: 'viz_nebbia', modeId: 'nebbia', bgMode: 'common', width: 660, height: 372, fontScale: 1.02, timeSec: 5.6, settleMs: 2800 },
  { key: 'viz_machi', modeId: 'machi', bgMode: 'common', width: 640, height: 360, fontScale: 1.05, timeSec: 5.5, settleMs: 3200 },
  { key: 'viz_pendolo', modeId: 'pendolo', bgMode: 'latent', width: 780, height: 438, fontScale: 1.06, timeSec: 5.5, settleMs: 2400 },
  { key: 'viz_sonnet', modeId: 'sonnet', bgMode: 'latent', width: 720, height: 405, fontScale: 1.02, timeSec: 4.5, settleMs: 2400 },
  { key: 'viz_tempera', modeId: 'tempera', bgMode: 'latent', width: 760, height: 428, fontScale: 0.92, timeSec: 5.2, settleMs: 2400 },
  { key: 'viz_cappella', modeId: 'cappella', bgMode: 'latent', width: 680, height: 382, fontScale: 1.04, timeSec: 5.8, settleMs: 2300 },
  { key: 'viz_claddagh', modeId: 'claddagh', bgMode: 'latent', width: 780, height: 438, fontScale: 0.74, timeSec: 5.4, settleMs: 2300 },
  { key: 'viz_partita', modeId: 'partita', bgMode: 'latent', width: 660, height: 372, fontScale: 1.06, timeSec: 5.8, settleMs: 2300 },
  { key: 'viz_cadenza', modeId: 'cadenza', bgMode: 'latent', width: 700, height: 394, fontScale: 0.88, timeSec: 5.4, settleMs: 2300 },
  { key: 'viz_tilt', modeId: 'tilt', bgMode: 'latent', width: 680, height: 382, fontScale: 1.08, timeSec: 5.4, settleMs: 2100 },
  { key: 'viz_metaphor', modeId: 'metaphor', bgMode: 'common', width: 740, height: 416, fontScale: 0.82, timeSec: 5.5, settleMs: 2600 },
  { key: 'viz_still', modeId: 'still', bgMode: 'latent', width: 720, height: 405, fontScale: 0.86, timeSec: 5.4, settleMs: 1800 },
  { key: 'viz_tune', modeId: 'tune', bgMode: 'common', width: 700, height: 394, fontScale: 1.0, timeSec: 5.5, settleMs: 2600 },
  { key: 'viz_classic', modeId: 'classic', bgMode: 'latent', width: 660, height: 372, fontScale: 1.08, timeSec: 5.5, settleMs: 2100 },
];

const BACKGROUND_JOBS = [
  { key: 'bg_latent', modeId: 'classic', bgMode: 'latent', pureBackground: true, width: 600, height: 338, timeSec: 5.4, settleMs: 2600 },
  { key: 'bg_monet', modeId: 'classic', bgMode: 'monet', pureBackground: true, width: 600, height: 338, timeSec: 5.4, settleMs: 2600 },
  { key: 'bg_nomand', modeId: 'classic', bgMode: 'nomand', pureBackground: true, width: 600, height: 338, timeSec: 5.4, settleMs: 2600 },
  { key: 'bg_sora', modeId: 'classic', bgMode: 'sora', pureBackground: true, isDaylight: false, width: 600, height: 338, timeSec: 5.4, settleMs: 3200 },
  { key: 'bg_common', modeId: 'classic', bgMode: 'common', pureBackground: true, width: 600, height: 338, timeSec: 5.4, settleMs: 2200 },
];

const SYNTH_AUDIO = {
  audioPower: 186,
  bands: { bass: 192, lowMid: 158, mid: 146, vocal: 214, treble: 168 },
  spectrum: Array.from({ length: 64 }, (_, i) => Math.round(90 + 115 * Math.exp(-Math.pow((i - 14) / 16, 2)))),
  isPlaying: true,
};

async function main() {
  const { server, port } = await startStaticServer();
  const baseUrl = `http://127.0.0.1:${port}`;
  const coverUrl = `${baseUrl}${findBuiltInCoverUrl()}`;
  console.log(`Serving folia assets at ${baseUrl} (cover: ${coverUrl})`);

  const browser = await playwright.chromium.launch({
    headless: true,
    executablePath: CHROME_EXE || undefined,
    args: [
      '--use-gl=angle',
      '--use-angle=d3d11',
      '--enable-webgl',
      '--ignore-gpu-blocklist',
      '--autoplay-policy=no-user-gesture-required',
    ],
  });

  try {
    const context = await browser.newContext({
      viewport: { width: 640, height: 360 },
      deviceScaleFactor: 2,
    });
    const page = await context.newPage();
    page.on('pageerror', (err) => console.warn('[pageerror]', err.message));

    await page.goto(`${baseUrl}/index.html?obs=1&splash=0`, { waitUntil: 'domcontentloaded' });
    await page.waitForFunction(() => typeof window.__foliaPushConfig === 'function', { timeout: 15000 });

    // Hide plain-text subtitle overlay just like Android bridge
    await page.addStyleTag({
      content: `
        div.absolute.left-0.right-0.text-center.space-y-2.px-4.z-20.pointer-events-none,
        [data-font-debug-target="visualizer-translation"] { display: none !important; opacity: 0 !important; }
      `,
    });

    const onlyFilter = process.argv.find((a) => a.startsWith('--only='))?.slice('--only='.length);
    const jobs = [...VISUALIZER_JOBS, ...BACKGROUND_JOBS].filter((j) => !onlyFilter || j.key === onlyFilter);
    for (const job of jobs) {
      await page.setViewportSize({ width: job.width, height: job.height });
      const cfg = buildConfig({
        modeId: job.modeId,
        bgMode: job.bgMode,
        coverUrl,
        pureBackground: !!job.pureBackground,
        fontScale: job.fontScale || 1.0,
        isDaylight: !!job.isDaylight,
      });

      const clockStart = Math.max(0.2, job.timeSec - 1.4);
      await page.evaluate(
        ({ cfgStr, clockStart, audioStr }) => {
          window.__foliaPushConfig(cfgStr);
          window.__foliaPushClock(
            JSON.stringify({
              currentTime: clockStart,
              duration: 213,
              playerState: 'PLAYING',
              sentAtMs: Date.now(),
              playbackRate: 1.0,
              lyricOffsetMs: 0,
            }),
          );
          window.__foliaPushAudio(audioStr);
        },
        { cfgStr: JSON.stringify(cfg), clockStart, audioStr: JSON.stringify(SYNTH_AUDIO) },
      );

      // Pump periodic live audio pulses while animations unfold into "Never gonna give you up"
      const steps = Math.max(4, Math.round(job.settleMs / 350));
      for (let s = 0; s < steps; s++) {
        await page.waitForTimeout(Math.round(job.settleMs / steps));
        const pulse = 0.85 + 0.3 * Math.sin(s * 1.4);
        const curAudio = {
          audioPower: Math.min(255, Math.round(SYNTH_AUDIO.audioPower * pulse)),
          bands: {
            bass: Math.min(255, Math.round(SYNTH_AUDIO.bands.bass * pulse)),
            lowMid: Math.min(255, Math.round(SYNTH_AUDIO.bands.lowMid * pulse)),
            mid: Math.min(255, Math.round(SYNTH_AUDIO.bands.mid * pulse)),
            vocal: Math.min(255, Math.round(SYNTH_AUDIO.bands.vocal * pulse)),
            treble: Math.min(255, Math.round(SYNTH_AUDIO.bands.treble * pulse)),
          },
          spectrum: SYNTH_AUDIO.spectrum.map((v) => Math.min(255, Math.round(v * pulse))),
          isPlaying: true,
        };
        await page.evaluate((a) => window.__foliaPushAudio(a), JSON.stringify(curAudio));
      }

      const outPng = path.join(RAW_OUT_DIR, `${job.key}.png`);
      await page.screenshot({ path: outPng, type: 'png' });
      console.log(`  rendered ${job.key} (${job.width}x${job.height}@2x)`);
    }
  } finally {
    await browser.close();
    server.close();
  }
  console.log(`Done! Raw PNGs saved to ${RAW_OUT_DIR}`);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
