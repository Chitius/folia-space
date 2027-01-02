/* FoliaSpatial <-> folia-major Web Engine Bridge Shim */
(function () {
  if (window.__foliaSpatialShimInstalled) return;
  window.__foliaSpatialShimInstalled = true;

  var lastWarnAtByKey = {};
  function warnBridge(key, err) {
    try {
      var now = Date.now();
      var prev = lastWarnAtByKey[key] || 0;
      if (now - prev < 5000) return;
      lastWarnAtByKey[key] = now;
      console.warn('[FoliaBridge]', key, err && err.message ? err.message : err);
    } catch (_ignored) {}
  }

  var activeVisualizerMode = null;
  var activeModVisualizerId = null;

  // On real PICO Space Pro hardware (!isEmulator), lock window.devicePixelRatio at high-DPI (2.0)
  // with configurable:false so ?obs=1 (`jet`'s try/catch) cannot clobber DPR down to 1.0.
  // When a community visual mod (Folium) is actively mounted as the foreground visualizer with
  // performance optimization enabled, `window.__foliaModPerfDpr` temporarily scales DPR (0.75 / 1.0 / 1.35)
  // to cut 2D/WebGL fill-rate by 54%–86%, then immediately restores native 2.0x when switching back to built-in visualizers!
  // On the x86_64 QEMU/gfxstream emulator, keep native/OBS 1.0x DPR untouched unless a foreground mod caps it <= 1.0.
  var isEmuRuntime = false;
  try {
    if (window.FoliaSpatialNative && typeof window.FoliaSpatialNative.isEmulator === 'function') {
      isEmuRuntime = !!window.FoliaSpatialNative.isEmulator();
    }
  } catch (e) {
    warnBridge('isEmulator', e);
  }

  window.__foliaModPerfDpr = null;
  window.__foliumModExecDepth = 0;

  try {
    var nativeFallbackDpr = Number(window.devicePixelRatio) || 1.0;
    var realDpr = isEmuRuntime
      ? Math.min(1.0, Math.max(0.5, nativeFallbackDpr))
      : Math.min(2.0, Math.max(1.5, nativeFallbackDpr || 2.0));
    if (!isEmuRuntime && window.FoliaSpatialNative && typeof window.FoliaSpatialNative.getTargetDpr === 'function') {
      var td = Number(window.FoliaSpatialNative.getTargetDpr());
      if (isFinite(td) && td >= 1.5) realDpr = td;
    }
    Object.defineProperty(window, 'devicePixelRatio', {
      configurable: false,
      enumerable: true,
      get: function () {
        if ((activeModVisualizerId || window.__foliumModExecDepth > 0) && window.__foliaModPerfDpr !== null) {
          var modDpr = Number(window.__foliaModPerfDpr);
          if (isFinite(modDpr) && modDpr >= 0.5 && modDpr <= 2.5) {
            return isEmuRuntime ? Math.min(realDpr, modDpr) : modDpr;
          }
        }
        if (isEmuRuntime) return realDpr;
        var override = Number(window.__foliaTargetDpr);
        return isFinite(override) && override >= 1.5 ? override : realDpr;
      },
    });
  } catch (e) {
    warnBridge('dpr-define', e);
  }

  try {
    window.localStorage.setItem(
      'lyric_render_quality',
      JSON.stringify({ scale: 1, antialias: isEmuRuntime ? 'off' : 'auto' })
    );
  } catch (e) {}

  // Disable Service Worker registration inside WebViewAssetLoader
  try {
    if (navigator.serviceWorker) {
      Object.defineProperty(navigator, 'serviceWorker', {
        configurable: true,
        get: function () {
          return {
            register: function () { return Promise.resolve({ update: function () {}, unregister: function () { return Promise.resolve(true); } }); },
            getRegistrations: function () { return Promise.resolve([]); },
            ready: Promise.resolve({}),
            addEventListener: function () {},
            removeEventListener: function () {},
          };
        },
      });
    }
  } catch (e) {}

  var activeSources = [];
  var lastConfig = null;
  var lastClock = null;
  var lastAudio = null;
  var lastBroadcastLyricsSig = '';
  var postConfigClockRafId = 0;

  function emitToSource(es, type, data) {
    if (!es || es.readyState === 2) return;
    var listeners = es.__listeners[type];
    if (!listeners || listeners.length === 0) return;
    var evt = new MessageEvent(type, { data: typeof data === 'string' ? data : JSON.stringify(data) });
    for (var i = 0; i < listeners.length; i++) {
      try { listeners[i].call(es, evt); } catch (err) { console.error('[FoliaBridge] listener error', type, err); }
    }
  }

  function schedulePostLyricsClockReplay() {
    if (postConfigClockRafId) {
      cancelAnimationFrame(postConfigClockRafId);
      postConfigClockRafId = 0;
    }
    postConfigClockRafId = requestAnimationFrame(function () {
      postConfigClockRafId = 0;
      try {
        var freshClk = null;
        if (window.FoliaSpatialNative && typeof window.FoliaSpatialNative.getInitialClock === 'function') {
          freshClk = window.FoliaSpatialNative.getInitialClock();
        }
        if (!freshClk && lastClock) freshClk = lastClock;
        if (!freshClk) return;
        var parsedClk = typeof freshClk === 'string' ? JSON.parse(freshClk) : Object.assign({}, freshClk);
        if (!parsedClk || typeof parsedClk !== 'object') return;
        // Force Framer Motion's MotionValue (`y.set(n)`) to emit a fresh change event even when paused
        // or right after async lyrics arrive so Claddagh spans repaint out of initial `opacity: 0` immediately.
        if (parsedClk.playerState !== 'PLAYING') {
          parsedClk.currentTime = Math.max(0, (Number(parsedClk.currentTime) || 0) + 0.002);
        }
        parsedClk.sentAtMs = Date.now();
        var filtered = filterClockPayload(JSON.stringify(parsedClk));
        lastClock = filtered;
        if (window.__foliumOnHostClock) {
          try { window.__foliumOnHostClock(JSON.parse(filtered)); } catch (e) { warnBridge('clock-replay-mod', e); }
        }
        for (var j = activeSources.length - 1; j >= 0; j--) {
          var es2 = activeSources[j];
          if (es2.readyState === 2) {
            activeSources.splice(j, 1);
            continue;
          }
          emitToSource(es2, 'clock', filtered);
        }
      } catch (e) {
        warnBridge('clock-replay', e);
      }
    });
  }

  function broadcast(type, payloadStr) {
    if (type === 'config') lastConfig = payloadStr;
    else if (type === 'clock') lastClock = payloadStr;
    else if (type === 'audio') lastAudio = payloadStr;
    var parsedForMod = null;
    try {
      parsedForMod = typeof payloadStr === 'string' ? JSON.parse(payloadStr) : payloadStr;
      if (type === 'config' && window.__foliumOnHostConfig) window.__foliumOnHostConfig(parsedForMod);
      else if (type === 'clock' && window.__foliumOnHostClock) window.__foliumOnHostClock(parsedForMod);
      else if (type === 'audio' && window.__foliumOnHostAudio) window.__foliumOnHostAudio(parsedForMod);
    } catch (e) {
      warnBridge('broadcast-mod:' + type, e);
    }
    for (var i = activeSources.length - 1; i >= 0; i--) {
      var es = activeSources[i];
      if (es.readyState === 2) {
        activeSources.splice(i, 1);
        continue;
      }
      emitToSource(es, type, payloadStr);
    }
    if (type === 'config' && parsedForMod && typeof parsedForMod === 'object') {
      var lyrLines = parsedForMod.lyrics && Array.isArray(parsedForMod.lyrics.lines) ? parsedForMod.lyrics.lines : [];
      var firstLine = lyrLines.length > 0 ? lyrLines[0] : null;
      var lastLine = lyrLines.length > 0 ? lyrLines[lyrLines.length - 1] : null;
      var hasWordTimings = false;
      var totalWordCount = 0;
      for (var wi = 0; wi < lyrLines.length; wi++) {
        var lineWords = lyrLines[wi] && Array.isArray(lyrLines[wi].words) ? lyrLines[wi].words : null;
        if (lineWords && lineWords.length > 0) {
          hasWordTimings = true;
          totalWordCount += lineWords.length;
        }
      }
      var nextSig = [
        String((parsedForMod.song && parsedForMod.song.id) || ''),
        lyrLines.length,
        firstLine ? (firstLine.fullText || '') : '',
        firstLine ? (String(firstLine.startTime) + ':' + String(firstLine.endTime)) : '',
        lastLine ? (String(lastLine.startTime) + ':' + String(lastLine.endTime)) : '',
        hasWordTimings ? 'w1' : 'w0',
        (parsedForMod.lyrics && parsedForMod.lyrics.isWordByWord) ? 'wbw' : 'line',
        totalWordCount,
      ].join('|');
      if (nextSig !== lastBroadcastLyricsSig) {
        lastBroadcastLyricsSig = nextSig;
        // Reset monotonic clock slew filter on track/lyrics swap and replay a fresh clock tick after React commits.
        clockFilter.active = false;
        if (lyrLines.length > 0) {
          schedulePostLyricsClockReplay();
        }
      }
    }
  }

  // Monotonic phase-locked clock slew filter to prevent sawtooth micro-jumps in folia-major's E1 interpolator.
  var clockFilter = {
    active: false,
    anchorTime: 0,
    anchorWallMs: 0,
    rate: 1.0,
    baseRate: 1.0,
    playerState: '',
    offsetMs: 0,
    duration: 0,
  };

  // Smooth zero-snap paused/ambient lyric breathing float for lyric-centric styles
  // that otherwise freeze completely when rAF/Pixi stops on pause.
  var PAUSED_FLOAT_MODES = {
    sonnet: true,
    tempera: true,
    cadenza: true,
    fume: true,
    tilt: true,
    claddagh: true,
    metaphor: true,
    cappella: true,
    pendolo: true,
  };
  var isPausedState = true;
  var currentAnimationIntensity = 'normal';
  var isSpatialSplitPendolo = false;
  var pausedFloatAmp = 0;
  var pausedFloatRafId = 0;
  var pausedFloatLastMs = 0;
  var lastFloatEl = null;

  function isPausedFloatEligible() {
    if (activeModVisualizerId) return false;
    if (!activeVisualizerMode || !PAUSED_FLOAT_MODES[activeVisualizerMode]) return false;
    if (activeVisualizerMode === 'pendolo' && isSpatialSplitPendolo) return false;
    return true;
  }

  function findActiveVisualizerHost() {
    if (!activeVisualizerMode) return null;
    return document.querySelector('[data-visualizer-style="' + activeVisualizerMode + '"]:not([inert])') ||
      document.querySelector('[data-visualizer-style="' + activeVisualizerMode + '"]');
  }

  function clearFloatTransform(el) {
    if (!el) return;
    try {
      if (el.style.transform) el.style.transform = '';
      if (el.style.willChange === 'transform') el.style.willChange = '';
    } catch (e) {}
  }

  function ensurePausedFloatLoop() {
    if (pausedFloatRafId) return;
    if (!isPausedState && pausedFloatAmp <= 0.002) return;
    pausedFloatLastMs = 0;
    pausedFloatRafId = requestAnimationFrame(tickPausedFloat);
  }

  function tickPausedFloat(nowMs) {
    pausedFloatRafId = 0;
    var dt = pausedFloatLastMs > 0 ? Math.min(0.08, Math.max(0.004, (nowMs - pausedFloatLastMs) / 1000)) : 0.016;
    pausedFloatLastMs = nowMs;

    var wantFloat = isPausedState && isPausedFloatEligible();
    if (wantFloat) {
      pausedFloatAmp += (1.0 - pausedFloatAmp) * (1.0 - Math.exp(-dt / 0.35));
    } else {
      pausedFloatAmp *= Math.exp(-dt / 0.16);
    }

    var el = findActiveVisualizerHost();
    if (lastFloatEl && lastFloatEl !== el) {
      clearFloatTransform(lastFloatEl);
    }
    lastFloatEl = el;

    if (pausedFloatAmp <= 0.002 && !wantFloat) {
      pausedFloatAmp = 0;
      clearFloatTransform(el);
      lastFloatEl = null;
      return;
    }

    if (el) {
      var intensityMul = currentAnimationIntensity === 'calm'
        ? 0.62
        : (currentAnimationIntensity === 'chaotic' ? 1.32 : 1.0);
      var t = nowMs / 1000;
      var dx = Math.sin(t * 0.68) * 4.2 * intensityMul * pausedFloatAmp;
      var dy = (-7.5 * Math.sin(t * 0.88) + 2.4 * Math.cos(t * 0.51)) * intensityMul * pausedFloatAmp;
      var sc = 1.0 + 0.0055 * Math.sin(t * 0.88) * intensityMul * pausedFloatAmp;
      el.style.willChange = 'transform';
      el.style.transform = 'translate3d(' + dx.toFixed(2) + 'px,' + dy.toFixed(2) + 'px,0) scale(' + sc.toFixed(4) + ')';
    }

    pausedFloatRafId = requestAnimationFrame(tickPausedFloat);
  }

  window.__foliaGetPausedFloatState = function () {
    return {
      active: pausedFloatAmp > 0.002,
      amp: pausedFloatAmp,
      mode: activeVisualizerMode,
      paused: isPausedState,
      eligible: isPausedFloatEligible(),
    };
  };

  function filterClockPayload(jsonStr) {
    try {
      var obj = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
      if (!obj || typeof obj !== 'object') return jsonStr;
      var now = Date.now();
      var inState = obj.playerState || 'PAUSED';
      isPausedState = inState !== 'PLAYING';
      ensurePausedFloatLoop();
      var inOffset = obj.lyricOffsetMs || 0;
      var inDur = obj.duration || 0;
      var inRate = Number(obj.playbackRate);
      if (!isFinite(inRate) || inRate <= 0) inRate = 1.0;
      var inElapsed = Math.max(0, (now - (obj.sentAtMs || now)) / 1000);
      var inTargetTime = (obj.currentTime || 0) + (inState === 'PLAYING' ? inElapsed * inRate : 0);
      if (inDur > 0 && inTargetTime > inDur) inTargetTime = inDur;
      if (inTargetTime < 0) inTargetTime = 0;

      var shouldSnap =
        inState !== 'PLAYING' ||
        !clockFilter.active ||
        clockFilter.playerState !== 'PLAYING' ||
        clockFilter.offsetMs !== inOffset ||
        Math.abs(clockFilter.baseRate - inRate) > 0.001 ||
        Math.abs(clockFilter.duration - inDur) > 1.0;

      if (shouldSnap) {
        clockFilter.active = true;
        clockFilter.anchorTime = inTargetTime;
        clockFilter.anchorWallMs = now;
        clockFilter.baseRate = inRate;
        clockFilter.rate = inRate;
        clockFilter.playerState = inState;
        clockFilter.offsetMs = inOffset;
        clockFilter.duration = inDur;
      } else {
        var predNow = clockFilter.anchorTime + Math.max(0, (now - clockFilter.anchorWallMs) / 1000) * clockFilter.rate;
        if (inDur > 0 && predNow > inDur) predNow = inDur;
        var err = inTargetTime - predNow;
        var isTrackRestart = inTargetTime < 0.35 && predNow > 1.2;
        if (Math.abs(err) >= 0.085 || isTrackRestart) {
          // Real user seek / initial audio buffer lock / >85ms drift: snap cleanly
          clockFilter.anchorTime = inTargetTime;
          clockFilter.anchorWallMs = now;
          clockFilter.baseRate = inRate;
          clockFilter.rate = inRate;
        } else {
          // Fast responsive C0 monotonic slew preserving non-1.0x playback speeds
          clockFilter.anchorTime = predNow;
          clockFilter.anchorWallMs = now;
          clockFilter.baseRate = inRate;
          clockFilter.rate = Math.abs(err) < 0.008
            ? inRate
            : inRate * Math.max(0.82, Math.min(1.22, 1.0 + err * 1.8));
        }
        clockFilter.duration = inDur;
      }

      obj.currentTime = clockFilter.anchorTime;
      obj.sentAtMs = now;
      obj.playbackRate = clockFilter.rate;
      return JSON.stringify(obj);
    } catch (e) {
      warnBridge('clock-filter', e);
      return jsonStr;
    }
  }

  var CANVAS_VISUALIZER_MODES = {
    lumiere: true,
    hanabi: true,
    sonnet: true,
    tempera: true,
    fume: true,
    cadenza: true,
    metaphor: true,
    pendolo: true,
    machi: true,
    nebbia: true,
    tune: true,
  };

  var hasDeliveredInitialConfig = false;
  var hasDeliveredInitialMods = false;

  // Readiness-gated transition state machine: 'idle' | 'fading_out' | 'waiting_ready' | 'fading_in'
  var transitionPhase = 'idle';
  var transitionToken = 0;
  var fadeOutTimer = null;
  var readyRafId = 0;
  var readySafetyTimer = null;
  var activeAnim = null;

  var pendingConfigStr = null;
  var pendingSurfaceOpts = null;
  var pendingModSync = null;

  var canUseCssScale = (function () {
    try {
      return !!(window.CSS && typeof window.CSS.supports === 'function' && window.CSS.supports('scale', '1.015'));
    } catch (e) {
      return false;
    }
  })();

  function makeTransitionKeyframes(fromOp, fromScale, toOp, toScale) {
    if (canUseCssScale) {
      return [
        { opacity: fromOp, scale: String(fromScale) },
        { opacity: toOp, scale: String(toScale) },
      ];
    }
    var fs = 1;
    var bs = 1;
    try {
      var csRoot = getComputedStyle(document.documentElement);
      var parsed = parseFloat(csRoot.getPropertyValue('--folia-frustum-scale'));
      if (isFinite(parsed) && parsed > 0) fs = parsed;
      var parsedBeat = parseFloat(csRoot.getPropertyValue('--folia-beat-scale'));
      if (isFinite(parsedBeat) && parsedBeat > 0) bs = parsedBeat;
    } catch (e) {}
    return [
      { opacity: fromOp, transform: 'scale(' + (fs * bs * fromScale).toFixed(4) + ')' },
      { opacity: toOp, transform: 'scale(' + (fs * bs * toScale).toFixed(4) + ')' },
    ];
  }

  function parseJsonSafe(val) {
    if (!val) return null;
    if (typeof val === 'object') return val;
    if (typeof val !== 'string') return null;
    try { return JSON.parse(val); } catch (e) { return null; }
  }

  function normalizeModId(val) {
    if (typeof val !== 'string') return null;
    var trimmed = val.trim();
    return trimmed.length > 0 ? trimmed : null;
  }

  function parseConfigMeta(jsonStr) {
    try {
      var obj = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
      if (!obj || typeof obj !== 'object') return null;
      var animInt = (obj.theme && obj.theme.animationIntensity) ? String(obj.theme.animationIntensity) : 'normal';
      var pendoloSplit = obj.visualizerMode === 'pendolo' &&
        obj.visualizerTunings &&
        obj.visualizerTunings.pendolo &&
        obj.visualizerTunings.pendolo.showGearDecor === 'none';
      return {
        visualizerMode: obj.visualizerMode || null,
        hasTrack: !!obj.hasTrack,
        animationIntensity: animInt,
        isSpatialSplitPendolo: !!pendoloSplit,
      };
    } catch (e) {
      return null;
    }
  }

  function applyConfigFloatMeta(meta) {
    if (!meta) return;
    currentAnimationIntensity = meta.animationIntensity || 'normal';
    isSpatialSplitPendolo = !!meta.isSpatialSplitPendolo;
    ensurePausedFloatLoop();
  }

  function getTransitionTargetEl() {
    return document.getElementById('root') || document.querySelector('#root > div');
  }

  function applySurfaceOptsNow(optsInput) {
    var opts = parseJsonSafe(optsInput);
    if (!opts) return;
    try {
      if (!isEmuRuntime) {
        try { window.__foliaTargetDpr = 2.0; } catch (e) {}
      }
      var h = document.documentElement;
      var b = document.body;
      var r = document.getElementById('root');
      var fallbackBg = opts.fallbackBgHex || '#09090b';
      var rootBg = (opts.transparent || opts.rootTransparent) ? 'transparent' : fallbackBg;

      if (h) {
        h.style.setProperty('--folia-root-bg', rootBg);
        h.style.setProperty('--folia-stage-bg', opts.transparent ? 'transparent' : fallbackBg);
        h.style.background = 'transparent';
        h.style.backgroundColor = 'transparent';
      }
      if (b) {
        b.style.background = 'transparent';
        b.style.backgroundColor = 'transparent';
      }
      if (r) {
        r.style.background = rootBg;
        r.style.backgroundColor = rootBg;
      }

      if (opts.transparent && opts.edgeFeatherMask) {
        var hx = 'linear-gradient(90deg,transparent 0%,rgba(0,0,0,0.5) 3.5%,#000 8.5%,#000 91.5%,rgba(0,0,0,0.5) 96.5%,transparent 100%)';
        var vy = 'linear-gradient(180deg,transparent 0%,rgba(0,0,0,0.5) 4.5%,#000 11%,#000 89%,rgba(0,0,0,0.5) 95.5%,transparent 100%)';
        if (h) { h.style.webkitMaskImage = hx; h.style.maskImage = hx; h.style.overflow = 'hidden'; }
        if (b) { b.style.webkitMaskImage = vy; b.style.maskImage = vy; b.style.overflow = 'hidden'; }
      } else {
        if (h) { h.style.webkitMaskImage = 'none'; h.style.maskImage = 'none'; h.style.overflow = 'hidden'; }
        if (b) { b.style.webkitMaskImage = 'none'; b.style.maskImage = 'none'; b.style.overflow = 'hidden'; }
      }

      if (typeof opts.fixesCss === 'string') {
        var styleId = 'folia-spatial-fixes';
        var styleEl = document.getElementById(styleId);
        if (!opts.fixesCss) {
          if (styleEl && styleEl.parentNode) styleEl.parentNode.removeChild(styleEl);
        } else {
          if (!styleEl) {
            styleEl = document.createElement('style');
            styleEl.id = styleId;
            (document.head || document.documentElement).appendChild(styleEl);
          }
          if (styleEl.textContent !== opts.fixesCss) {
            styleEl.textContent = opts.fixesCss;
          }
        }
      }

      if (opts.useRootInsets) {
        if (!window.__foliaStageSizePatched) {
          window.__foliaStageSizePatched = true;
          try {
            Object.defineProperty(window, 'innerWidth', {
              get: function () {
                var rr = document.getElementById('root');
                return (rr && rr.clientWidth > 64) ? rr.clientWidth : document.documentElement.clientWidth;
              },
              configurable: true,
            });
            Object.defineProperty(window, 'innerHeight', {
              get: function () {
                var rr = document.getElementById('root');
                return (rr && rr.clientHeight > 64) ? rr.clientHeight : document.documentElement.clientHeight;
              },
              configurable: true,
            });
          } catch (e) {
            warnBridge('stage-size-patch', e);
          }
        }
        if (opts.stageSig && window.__foliaLastStageSig !== opts.stageSig) {
          window.__foliaLastStageSig = opts.stageSig;
          setTimeout(function () {
            try { window.dispatchEvent(new Event('resize')); } catch (e) { warnBridge('stage-resize-event', e); }
          }, 32);
        }
      }
    } catch (e) {
      warnBridge('apply-surface-opts', e);
    }
  }

  function clearTransitionTimers() {
    if (fadeOutTimer !== null) {
      clearTimeout(fadeOutTimer);
      fadeOutTimer = null;
    }
    if (readyRafId) {
      cancelAnimationFrame(readyRafId);
      readyRafId = 0;
    }
    if (readySafetyTimer !== null) {
      clearTimeout(readySafetyTimer);
      readySafetyTimer = null;
    }
  }

  function escapeAttrVal(val) {
    return String(val || '').replace(/\\/g, '\\\\').replace(/"/g, '\\"');
  }

  function isIncomingVisualizerReady(targetMode, targetModId) {
    if (targetModId) {
      var host = document.getElementById('folium-visualizer-host');
      if (!host) return false;
      var mount = host.querySelector('[data-folium-visualizer-mount="' + escapeAttrVal(targetModId) + '"]') || host.firstElementChild;
      if (!mount) return false;
      var hasContent = mount.children.length > 0 || (mount.textContent && mount.textContent.trim().length > 0);
      if (!hasContent) return false;
      var modCanvases = mount.querySelectorAll('canvas');
      if (modCanvases.length > 0) {
        var anyModCanvasReady = false;
        for (var i = 0; i < modCanvases.length; i++) {
          if (modCanvases[i].width > 0 && modCanvases[i].height > 0) {
            anyModCanvasReady = true;
            break;
          }
        }
        if (!anyModCanvasReady) return false;
      }
      return true;
    }

    if (!targetMode) return true;
    var container = document.querySelector('[data-visualizer-style="' + escapeAttrVal(targetMode) + '"]:not([inert])');
    if (!container) return false;
    if (CANVAS_VISUALIZER_MODES[targetMode]) {
      var canvases = container.querySelectorAll('canvas');
      if (canvases.length === 0) return false;
      var anyCanvasReady = false;
      for (var j = 0; j < canvases.length; j++) {
        if (canvases[j].width > 0 && canvases[j].height > 0) {
          anyCanvasReady = true;
          break;
        }
      }
      if (!anyCanvasReady) return false;
    }
    return true;
  }

  function runSoftFocusEaseIn(myToken) {
    if (myToken !== transitionToken) return;
    clearTransitionTimers();
    transitionPhase = 'fading_in';
    var el = getTransitionTargetEl();
    if (!el) {
      transitionPhase = 'idle';
      return;
    }
    if (typeof el.animate !== 'function') {
      el.style.opacity = '';
      el.style.scale = '';
      transitionPhase = 'idle';
      return;
    }
    try {
      if (activeAnim) {
        activeAnim.cancel();
        activeAnim = null;
      }
      var enterAnim = el.animate(
        makeTransitionKeyframes(0, 1.018, 1, 1),
        {
          duration: 320,
          easing: 'cubic-bezier(0.16, 1, 0.3, 1)',
          fill: 'forwards',
        }
      );
      el.style.opacity = '';
      el.style.scale = '';
      activeAnim = enterAnim;
      enterAnim.onfinish = function () {
        if (myToken !== transitionToken) return;
        if (activeAnim === enterAnim) activeAnim = null;
        transitionPhase = 'idle';
        try { enterAnim.cancel(); } catch (e) {}
        el.style.opacity = '';
        el.style.scale = '';
      };
      enterAnim.oncancel = function () {
        if (activeAnim === enterAnim) activeAnim = null;
      };
    } catch (e) {
      el.style.opacity = '';
      el.style.scale = '';
      transitionPhase = 'idle';
    }
  }

  function flushPendingAtTrough() {
    var hasAnnouncedModFromSurf = false;
    var announcedModFromSurf = null;

    // 1. Apply pending surface/background CSS while completely invisible (prevents t=0 black flash)
    if (pendingSurfaceOpts !== null) {
      var surf = pendingSurfaceOpts;
      pendingSurfaceOpts = null;
      if (surf && Object.prototype.hasOwnProperty.call(surf, 'activeModVisualizerId')) {
        hasAnnouncedModFromSurf = true;
        announcedModFromSurf = normalizeModId(surf.activeModVisualizerId);
      }
      applySurfaceOptsNow(surf);
    }

    // 2. Broadcast pending config
    if (pendingConfigStr !== null) {
      var nextStr = pendingConfigStr;
      pendingConfigStr = null;
      var nextMeta = parseConfigMeta(nextStr);
      if (nextMeta && nextMeta.visualizerMode) {
        activeVisualizerMode = nextMeta.visualizerMode;
      }
      applyConfigFloatMeta(nextMeta);
      hasDeliveredInitialConfig = true;
      broadcast('config', nextStr);
    }

    // 3. Run pending Folium mod visualizer sync (or deterministically adopt announced mod ID from surfaceOpts
    //    so built-in <-> mod dual-channel delivery cannot race or double-flash while polling readiness)
    if (pendingModSync !== null) {
      var modTask = pendingModSync;
      pendingModSync = null;
      activeModVisualizerId = modTask.nextModVizId;
      hasDeliveredInitialMods = true;
      ensurePausedFloatLoop();
      try {
        modTask.runner(modTask.payload);
      } catch (e) {
        console.error('[FoliaBridge] mod sync error', e);
      }
    } else if (hasAnnouncedModFromSurf && activeModVisualizerId !== announcedModFromSurf) {
      activeModVisualizerId = announcedModFromSurf;
      ensurePausedFloatLoop();
    }
  }

  function commitAtTroughAndPollReady(myToken) {
    if (myToken !== transitionToken) return;
    clearTransitionTimers();
    transitionPhase = 'waiting_ready';

    var el = getTransitionTargetEl();
    if (el) {
      el.style.opacity = '0';
    }
    if (activeAnim) {
      try { activeAnim.cancel(); } catch (e) {}
      activeAnim = null;
    }

    flushPendingAtTrough();

    var targetMode = activeVisualizerMode;
    var targetModId = activeModVisualizerId;
    var extraFramesRemaining = -1;

    readySafetyTimer = setTimeout(function () {
      readySafetyTimer = null;
      runSoftFocusEaseIn(myToken);
    }, 550);

    function pollReadyFrame() {
      readyRafId = 0;
      if (myToken !== transitionToken) return;
      if (extraFramesRemaining < 0) {
        if (isIncomingVisualizerReady(targetMode, targetModId)) {
          extraFramesRemaining = 2;
        }
        readyRafId = requestAnimationFrame(pollReadyFrame);
        return;
      }
      extraFramesRemaining--;
      if (extraFramesRemaining > 0) {
        readyRafId = requestAnimationFrame(pollReadyFrame);
        return;
      }
      runSoftFocusEaseIn(myToken);
    }

    readyRafId = requestAnimationFrame(pollReadyFrame);
  }

  function startStyleSwitchTransition() {
    var el = getTransitionTargetEl();
    if (!el || typeof el.animate !== 'function') {
      transitionToken++;
      clearTransitionTimers();
      transitionPhase = 'idle';
      flushPendingAtTrough();
      return;
    }

    // Already fading out: let the active 160ms fade-out finish and commit the latest pending payload at the trough
    if (transitionPhase === 'fading_out') {
      return;
    }

    // Already at opacity: 0 waiting for readiness: cancel prior poll and commit immediately at opacity: 0
    if (transitionPhase === 'waiting_ready') {
      var nextToken = ++transitionToken;
      commitAtTroughAndPollReady(nextToken);
      return;
    }

    // 'idle' or 'fading_in': run smooth 160ms fade-out (proportional if reversing mid-ease-in)
    var myToken = ++transitionToken;
    clearTransitionTimers();
    var startOp = 1;
    var startScale = 1;
    var fadeDur = 160;
    if (transitionPhase === 'fading_in') {
      try {
        var cs = getComputedStyle(el);
        var curOp = parseFloat(cs.opacity);
        if (isFinite(curOp)) startOp = Math.max(0, Math.min(1, curOp));
        if (canUseCssScale && cs.scale && cs.scale !== 'none') {
          var curSc = parseFloat(cs.scale);
          if (isFinite(curSc) && curSc > 0.5 && curSc < 2) startScale = curSc;
        }
        fadeDur = Math.max(40, Math.round(160 * startOp));
      } catch (e) {}
    }
    if (activeAnim) {
      try { activeAnim.cancel(); } catch (e) {}
      activeAnim = null;
    }

    transitionPhase = 'fading_out';
    try {
      activeAnim = el.animate(
        makeTransitionKeyframes(startOp, startScale, 0, 1.015),
        {
          duration: fadeDur,
          easing: 'cubic-bezier(0.4, 0, 1, 1)',
          fill: 'forwards',
        }
      );
    } catch (e) {}

    fadeOutTimer = setTimeout(function () {
      fadeOutTimer = null;
      commitAtTroughAndPollReady(myToken);
    }, fadeDur);
  }

  window.__foliaSetBeatScale = function (scale) {
    try {
      var n = Number(scale);
      var s = isFinite(n) ? Math.max(0.90, Math.min(1.14, n)) : 1.0;
      if (document.documentElement) {
        document.documentElement.style.setProperty('--folia-beat-scale', s.toFixed(4));
      }
    } catch (e) {}
  };

  window.__foliaApplySurfaceOpts = function (optsInput) {
    var opts = parseJsonSafe(optsInput);
    if (!opts) return;
    if (transitionPhase === 'fading_out') {
      pendingSurfaceOpts = opts;
      return;
    }
    applySurfaceOptsNow(opts);
  };

  window.__foliaScheduleModSync = function (parsed, runner) {
    if (!parsed || typeof runner !== 'function') return;
    var nextModVizId = parsed.enabled ? normalizeModId(parsed.activeVisualizerId) : null;

    if (!hasDeliveredInitialMods) {
      hasDeliveredInitialMods = true;
      activeModVisualizerId = nextModVizId;
      ensurePausedFloatLoop();
      runner(parsed);
      return;
    }

    if (transitionPhase === 'fading_out') {
      pendingModSync = { payload: parsed, nextModVizId: nextModVizId, runner: runner };
      return;
    }

    if (nextModVizId !== activeModVisualizerId) {
      pendingModSync = { payload: parsed, nextModVizId: nextModVizId, runner: runner };
      startStyleSwitchTransition();
      return;
    }

    runner(parsed);
  };

  window.__foliaPushConfig = function (jsonStr, surfaceOptsInput) {
    var meta = parseConfigMeta(jsonStr);
    var surfaceOpts = parseJsonSafe(surfaceOptsInput);
    var hasAnnouncedMod = !!(surfaceOpts && Object.prototype.hasOwnProperty.call(surfaceOpts, 'activeModVisualizerId'));
    var announcedModVizId = hasAnnouncedMod
      ? normalizeModId(surfaceOpts.activeModVisualizerId)
      : activeModVisualizerId;

    if (!meta || !hasDeliveredInitialConfig || !activeVisualizerMode || !meta.hasTrack || !meta.visualizerMode) {
      if (transitionPhase === 'fading_out') {
        pendingConfigStr = jsonStr;
        if (surfaceOpts) pendingSurfaceOpts = surfaceOpts;
        return;
      }
      if (surfaceOpts) applySurfaceOptsNow(surfaceOpts);
      if (hasAnnouncedMod) activeModVisualizerId = announcedModVizId;
      if (meta && meta.visualizerMode) activeVisualizerMode = meta.visualizerMode;
      applyConfigFloatMeta(meta);
      hasDeliveredInitialConfig = true;
      broadcast('config', jsonStr);
      return;
    }

    var modeChanged = meta.visualizerMode !== activeVisualizerMode;
    var modChanged = announcedModVizId !== activeModVisualizerId;

    if (!modeChanged && !modChanged) {
      if (transitionPhase === 'fading_out') {
        pendingConfigStr = jsonStr;
        if (surfaceOpts) pendingSurfaceOpts = surfaceOpts;
        return;
      }
      if (surfaceOpts) applySurfaceOptsNow(surfaceOpts);
      applyConfigFloatMeta(meta);
      broadcast('config', jsonStr);
      return;
    }

    pendingConfigStr = jsonStr;
    if (surfaceOpts) pendingSurfaceOpts = surfaceOpts;
    startStyleSwitchTransition();
  };
  window.__foliaPushClock = function (jsonStr) { broadcast('clock', filterClockPayload(jsonStr)); };
  window.__foliaPushAudio = function (jsonStr) {
    // Claddagh (`回环`) on Desktop orbits smoothly without jumpy bass-radius bounce;
    // keep WebView bass/power calm on Claddagh while Plane 1 native orbit still uses live telemetry.
    if (activeVisualizerMode === 'claddagh' && !activeModVisualizerId) {
      try {
        var aud = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
        if (aud && typeof aud === 'object') {
          aud.audioPower = 0;
          aud.power = 0;
          aud.energy = 0;
          if (aud.bands && typeof aud.bands === 'object') {
            aud.bands.bass = 0;
            aud.bands.lowMid = 0;
            aud.bands.vocal = 0;
          }
          broadcast('audio', JSON.stringify(aud));
          return;
        }
      } catch (e) {
        warnBridge('audio-claddagh', e);
      }
    }
    broadcast('audio', jsonStr);
  };
  window.__foliaGetDebugInfo = function () {
    return JSON.stringify({
      sources: activeSources.length,
      hasConfig: !!lastConfig,
      hasClock: !!lastClock,
      href: window.location.href,
      hasNativeBridge: !!window.FoliaSpatialNative,
    });
  };

  var NativeES = window.EventSource;
  function FoliaEventSource(url, init) {
    var urlStr = String(url || '');
    if (urlStr.indexOf('/obs/events') === -1) {
      return new NativeES(url, init);
    }
    var self = this;
    this.url = urlStr;
    this.withCredentials = false;
    this.readyState = 0;
    this.onopen = null;
    this.onerror = null;
    this.onmessage = null;
    this.__listeners = {};
    activeSources.push(this);

    setTimeout(function () {
      if (self.readyState === 2) return;
      self.readyState = 1;
      if (typeof self.onopen === 'function') {
        try { self.onopen({ type: 'open' }); } catch (e) {}
      }
      try {
        if (window.FoliaSpatialNative) {
          var initCfg = window.FoliaSpatialNative.getInitialConfig();
          if (initCfg && initCfg.length > 2) lastConfig = initCfg;
          var initClk = window.FoliaSpatialNative.getInitialClock();
          if (initClk && initClk.length > 2) lastClock = initClk;
          var initAud = window.FoliaSpatialNative.getInitialAudio();
          if (initAud && initAud.length > 2) lastAudio = initAud;
        }
      } catch (err) {
        console.error('[FoliaBridge] init pull error', err);
      }
      if (lastConfig) {
        var initMeta = parseConfigMeta(lastConfig);
        if (initMeta && initMeta.visualizerMode && !activeVisualizerMode) {
          activeVisualizerMode = initMeta.visualizerMode;
        }
        applyConfigFloatMeta(initMeta);
        hasDeliveredInitialConfig = true;
        emitToSource(self, 'config', lastConfig);
        try { if (window.__foliumOnHostConfig) window.__foliumOnHostConfig(JSON.parse(lastConfig)); } catch (e) { warnBridge('init-mod-config', e); }
      }
      if (lastClock) {
        emitToSource(self, 'clock', lastClock);
        try { if (window.__foliumOnHostClock) window.__foliumOnHostClock(JSON.parse(lastClock)); } catch (e) { warnBridge('init-mod-clock', e); }
      }
      if (lastAudio) {
        emitToSource(self, 'audio', lastAudio);
        try { if (window.__foliumOnHostAudio) window.__foliumOnHostAudio(JSON.parse(lastAudio)); } catch (e) { warnBridge('init-mod-audio', e); }
      }
      try {
        if (window.FoliaSpatialNative && typeof window.FoliaSpatialNative.getFoliumModsBootstrap === 'function' && window.__foliumSyncMods) {
          var bs = window.FoliaSpatialNative.getFoliumModsBootstrap();
          if (bs && bs.length > 2) window.__foliumSyncMods(bs);
        }
      } catch (e) {
        warnBridge('init-mod-bootstrap', e);
      }
    }, 30);
  }
  FoliaEventSource.prototype.CONNECTING = 0;
  FoliaEventSource.prototype.OPEN = 1;
  FoliaEventSource.prototype.CLOSED = 2;
  FoliaEventSource.prototype.addEventListener = function (type, cb) {
    if (!this.__listeners[type]) this.__listeners[type] = [];
    this.__listeners[type].push(cb);
  };
  FoliaEventSource.prototype.removeEventListener = function (type, cb) {
    var list = this.__listeners[type];
    if (!list) return;
    var idx = list.indexOf(cb);
    if (idx !== -1) list.splice(idx, 1);
  };
  FoliaEventSource.prototype.close = function () {
    this.readyState = 2;
    var idx = activeSources.indexOf(this);
    if (idx !== -1) activeSources.splice(idx, 1);
  };
  window.EventSource = FoliaEventSource;
  // Keep html/body transparent from the earliest DOM tick so index.html's inline #09090b rule never flashes around #root.
  try {
    document.addEventListener('DOMContentLoaded', function () {
      try {
        if (document.documentElement) {
          document.documentElement.style.background = 'transparent';
          document.documentElement.style.backgroundColor = 'transparent';
        }
        if (document.body) {
          document.body.style.background = 'transparent';
          document.body.style.backgroundColor = 'transparent';
        }
      } catch (e) {}
    }, { once: true });
  } catch (e) {}
})();
