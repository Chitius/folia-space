/* Folia Space — Tier 2 Pure-Frontend Folium Visual Mod Stage Runtime */
(function () {
  if (window.__foliumStageRuntimeInstalled) return;
  window.__foliumStageRuntimeInstalled = true;

  var MOD_BASE_ORIGIN = 'https://appassets.androidplatform.net/folium-mods/';
  var VALID_SLOTS = {
    'player.stage.back': true,
    'player.stage.front': true,
    'app.overlay': true,
  };

  var hostState = {
    config: null,
    lines: [],
    song: { id: null, title: '', artist: '', album: null, coverUrl: null, source: 'host', ref: null },
    theme: {
      name: 'Default',
      backgroundColor: '#09090b',
      primaryColor: '#f8fafc',
      accentColor: '#7dd3fc',
      secondaryColor: '#cbd5e1',
      fontStyle: 'serif',
      animationIntensity: 'normal',
      wordColors: [],
      lyricsIcons: [],
      isDaylight: false,
    },
    coverUrl: null,
    transparent: false,
    isDaylight: false,
    display: {
      showText: true,
      lyricsFontScale: 1.0,
      subtitleFontScale: 1.0,
      subtitleOverlayOpacity: 0.6,
      subtitleOverlayBackground: true,
      subtitleUpcomingLyricsBlur: true,
      showHarmonySubtitle: true,
      harmonySubtitleBackground: true,
      showSubtitleTranslation: true,
      hideTranslationSubtitle: false,
      subtitleContentMode: 'translation',
      isPlayerChromeHidden: false,
      isPanelOpen: false,
      visualizerOpacity: 1.0,
    },
    clock: {
      currentTime: 0,
      anchorTime: 0,
      anchorWallMs: Date.now(),
      duration: 0,
      rate: 1.0,
      paused: true,
    },
    audio: {
      power: 0,
      bands: { bass: 0, lowMid: 0, mid: 0, vocal: 0, treble: 0 },
      spectrum: null,
    },
    lineIndex: -1,
    songSig: '',
  };

  var bootstrap = {
    enabled: false,
    activeVisualizerId: null,
    activeBackgroundId: null,
    mods: [],
    params: {},
  };

  var modLoadEpoch = 0;
  var loadedMods = {};     // modId -> { sig, disposers: [], error: null }
  var modErrors = {};      // modId -> string
  var registry = {
    visualizers: {},       // fullId -> entry
    backgrounds: {},       // fullId -> entry
    stageLayers: {},       // fullId -> entry
    tunings: {},           // fullId -> entry (bridged to upstream tunings-BB0HAD3_.js singleton)
  };
  var BUILTIN_TUNINGS_URL = 'https://appassets.androidplatform.net/assets/folia/assets/tunings-BB0HAD3_.js';
  var builtinTuningsReg = null;
  var builtinTuningsLoadPromise = null;

  function ensureBuiltinTuningsRegistry() {
    if (builtinTuningsReg) return Promise.resolve(builtinTuningsReg);
    if (!builtinTuningsLoadPromise) {
      builtinTuningsLoadPromise = import(BUILTIN_TUNINGS_URL)
        .then(function (ns) {
          builtinTuningsReg = (ns && ns.n && typeof ns.n.register === 'function') ? ns.n : null;
          return builtinTuningsReg;
        })
        .catch(function (err) {
          console.warn('[FoliumRuntime] failed to load builtin tunings registry:', err);
          return null;
        });
    }
    return builtinTuningsLoadPromise;
  }

  function applyTuningParamsToBuiltin() {
    var ids = Object.keys(registry.tunings);
    for (var i = 0; i < ids.length; i++) {
      var t = registry.tunings[ids[i]];
      if (!t || !t.access) continue;
      var rawMap = bootstrap.params && bootstrap.params['tuning:' + t.fullId];
      if (rawMap && Object.keys(rawMap).length > 0) {
        var nextValues = {};
        var schema = t.settings || [];
        for (var j = 0; j < schema.length; j++) {
          var f = schema[j];
          if (!Object.prototype.hasOwnProperty.call(rawMap, f.key)) continue;
          var num = Number(rawMap[f.key]);
          if (!isFinite(num)) continue;
          nextValues[f.key] = Math.min(f.max, Math.max(f.min, num));
        }
        try {
          if (Object.keys(nextValues).length > 0) t.access.set(nextValues);
        } catch (e) {
          console.warn('[FoliumRuntime] failed to apply tuning params for ' + t.fullId, e);
        }
      } else {
        try { t.access.reset(); } catch (e) {}
      }
    }
  }
  var activeMounts = {
    visualizer: null,      // { fullId, songSig, cleanup, notify, emitTime, emitFrame }
    background: null,      // { fullId, cleanup, notify, emitTime, emitFrame }
    stageLayers: {},       // fullId -> { fullId, cleanup, notify, emitTime, emitFrame }
  };

  var hostsReady = false;
  var hostEls = {
    bg: null,
    stageBack: null,
    visualizer: null,
    stageFront: null,
  };
  var rafId = 0;
  var syncInFlight = false;
  var pendingBootstrap = null;
  var lastRegistryReportJson = '';

  // ---------- Helpers matching upstream sharedHelpers.ts ----------
  function resolveFontStack(theme) {
    var t = theme || hostState.theme || {};
    if (t.fontFamily) return t.fontFamily + ', sans-serif';
    if (t.fontStyle === 'mono') return 'ui-monospace, SFMono-Regular, Menlo, monospace';
    if (t.fontStyle === 'serif') return '"Noto Serif SC", "Songti SC", Georgia, serif';
    return 'Inter, system-ui, -apple-system, "PingFang SC", sans-serif';
  }

  function resolveTranslationFontStack(theme) {
    var t = theme || hostState.theme;
    if (t.fontStyle === 'mono') return 'ui-monospace, SFMono-Regular, Menlo, monospace';
    return 'Inter, system-ui, -apple-system, "PingFang SC", sans-serif';
  }

  function resolveFontWeight(theme, fallback) {
    var w = Number(theme && theme.fontWeight);
    return isFinite(w) && w > 0 ? w : (fallback || 500);
  }

  function resolveLabel(label, fallback) {
    if (typeof label === 'string' && label.trim()) return label.trim();
    if (label && typeof label === 'object') {
      return label['zh-CN'] || label['zh-TW'] || label.en || Object.values(label).find(function (v) { return typeof v === 'string' && v.trim(); }) || fallback;
    }
    return fallback;
  }

  function normalizeSettingsSchema(rawSettings) {
    if (!Array.isArray(rawSettings)) return [];
    var out = [];
    for (var i = 0; i < rawSettings.length; i++) {
      var s = rawSettings[i];
      if (!s || typeof s !== 'object' || typeof s.key !== 'string' || !s.key.trim()) continue;
      var type = (s.type === 'boolean' || s.type === 'bool' || s.type === 'switch')
        ? 'boolean'
        : ((s.type === 'select' || s.type === 'enum')
          ? 'select'
          : ((s.type === 'color')
            ? 'color'
            : ((s.type === 'string' || s.type === 'text') ? 'string' : 'number')));
      var options = [];
      if (Array.isArray(s.options)) {
        for (var j = 0; j < s.options.length; j++) {
          var o = s.options[j];
          if (!o || o.value === undefined) continue;
          options.push({
            value: String(o.value),
            label: resolveLabel(o.label, String(o.value)),
          });
        }
      }
      var min = isFinite(Number(s.min)) ? Number(s.min) : 0;
      var max = isFinite(Number(s.max)) ? Number(s.max) : 1;
      var step = isFinite(Number(s.step)) && Number(s.step) > 0 ? Number(s.step) : 0.05;
      var defVal = s.defaultValue !== undefined
        ? String(s.defaultValue)
        : (type === 'boolean'
          ? 'false'
          : (type === 'select' && options[0]
            ? options[0].value
            : (type === 'color' ? '#7dd3fc' : (type === 'string' ? '' : String(min)))));
      out.push({
        key: s.key.trim(),
        type: type,
        label: resolveLabel(s.label, s.key.trim()),
        description: resolveLabel(s.description, ''),
        min: min,
        max: max > min ? max : min + 1,
        step: step,
        defaultValue: defVal,
        options: options,
      });
    }
    return out;
  }

  function readScopeSettings(scope, schema) {
    var rawMap = (bootstrap.params && bootstrap.params[scope]) || {};
    var out = {};
    for (var i = 0; i < schema.length; i++) {
      var f = schema[i];
      var raw = Object.prototype.hasOwnProperty.call(rawMap, f.key) ? rawMap[f.key] : f.defaultValue;
      if (f.type === 'number') {
        var n = Number(raw);
        out[f.key] = isFinite(n) ? Math.min(f.max, Math.max(f.min, n)) : Number(f.defaultValue);
      } else if (f.type === 'boolean') {
        out[f.key] = raw === true || raw === 'true' || raw === '1';
      } else if (f.type === 'color' || f.type === 'string') {
        out[f.key] = raw === undefined || raw === null ? String(f.defaultValue || '') : String(raw);
      } else {
        out[f.key] = String(raw);
      }
    }
    return Object.freeze(out);
  }

  function normalizeAudioVal(v) {
    var n = Number(v);
    if (!isFinite(n) || n <= 0) return 0;
    return n > 1 ? Math.min(1, n / 255) : n;
  }

  function computeLiveTimeSec() {
    var c = hostState.clock;
    if (c.paused) return c.anchorTime;
    var elapsed = Math.max(0, (Date.now() - c.anchorWallMs) / 1000) * (c.rate || 1);
    var t = c.anchorTime + elapsed;
    if (c.duration > 0 && t > c.duration) t = c.duration;
    return Math.max(0, t);
  }

  function findLineIndex(lines, timeSec) {
    if (!lines || lines.length === 0) return -1;
    var idx = -1;
    for (var i = 0; i < lines.length; i++) {
      if (timeSec >= (lines[i].startTime || 0)) idx = i;
      else break;
    }
    return idx;
  }

  function projectLines(rawLines) {
    if (!Array.isArray(rawLines)) return Object.freeze([]);
    return Object.freeze(rawLines.map(function (line, i) {
      var start = Number(line.startTime) || 0;
      var end = Math.max(start + 0.05, Number(line.endTime) || (start + 2.0));
      var rawDur = end - start;
      var words = Array.isArray(line.words) ? line.words.map(function (w) {
        return Object.freeze({
          text: String(w.text || ''),
          startTime: Number(w.startTime) || start,
          endTime: Number(w.endTime) || end,
          syllables: Array.isArray(w.syllables) ? w.syllables : undefined,
        });
      }) : [];
      var hints = Object.freeze({
        rawDuration: rawDur,
        timingClass: rawDur < 0.7 ? 'micro' : (rawDur < 1.5 ? 'short' : 'normal'),
        renderEndTime: end + 0.45,
        lineTransitionMode: rawDur < 0.7 ? 'none' : (rawDur < 1.5 ? 'fast' : 'normal'),
        wordRevealMode: rawDur < 0.7 ? 'instant' : (rawDur < 1.5 ? 'fast' : 'normal'),
      });
      return Object.freeze({
        id: line.id || ('line-' + i),
        startTime: start,
        endTime: end,
        fullText: String(line.fullText || ''),
        words: Object.freeze(words),
        translation: line.translation || undefined,
        romanization: line.romanization || undefined,
        agentId: line.agentId || undefined,
        backgroundVocals: line.backgroundVocals || undefined,
        renderHints: hints,
      });
    }));
  }

  function createAudioView() {
    return Object.freeze({
      getPower: function () { return hostState.audio.power; },
      getEnergy: function () { return hostState.audio.power; },
      getBands: function () { return hostState.audio.bands; },
      getSpectrum: function () { return hostState.audio.spectrum; },
    });
  }

  function createSharedLyricsApi() {
    return Object.freeze({
      getLineRenderEndTime: function (line) {
        if (!line) return 0;
        return (line.renderHints && line.renderHints.renderEndTime) || ((Number(line.endTime) || 0) + 0.45);
      },
      segmentWords: function (line) {
        if (!line || !line.fullText) return [];
        if (Array.isArray(line.wordSegments) && line.wordSegments.length > 0) return line.wordSegments;
        return String(line.fullText).split(/(\s+)/).filter(Boolean);
      },
      getRecentCompletedLine: function (lines, idx, time) {
        if (!Array.isArray(lines) || idx <= 0) return null;
        var prev = lines[idx - 1];
        if (!prev) return null;
        return (time - prev.endTime) < 3.5 ? prev : null;
      },
      getUpcomingLine: function (lines, idx) {
        if (!Array.isArray(lines)) return null;
        return lines[idx + 1] || null;
      },
      getUpcomingLines: function (lines, idx, count) {
        if (!Array.isArray(lines)) return [];
        return lines.slice(Math.max(0, idx + 1), Math.max(0, idx + 1) + (count || 2));
      },
      buildWordColorRanges: function (fullText, wordColors) {
        var ranges = [];
        var text = String(fullText || '');
        if (!text || !Array.isArray(wordColors)) return ranges;
        var lower = text.toLowerCase();
        for (var i = 0; i < wordColors.length; i++) {
          var wc = wordColors[i];
          if (!wc || !wc.word || !wc.color) continue;
          var needle = String(wc.word).toLowerCase();
          var pos = lower.indexOf(needle);
          if (pos !== -1) ranges.push({ start: pos, end: pos + needle.length, color: wc.color });
        }
        return ranges;
      },
      resolveWordColor: function (wordText, wordColors, fallbackColor) {
        if (!wordText || !Array.isArray(wordColors)) return fallbackColor;
        var needle = String(wordText).trim().toLowerCase();
        for (var i = 0; i < wordColors.length; i++) {
          var wc = wordColors[i];
          if (wc && wc.word && String(wc.word).trim().toLowerCase() === needle) return wc.color || fallbackColor;
        }
        return fallbackColor;
      },
      isPureMusicText: function (text) {
        if (!text) return false;
        return /纯音乐|instrumental|请欣赏/i.test(String(text));
      },
    });
  }

  function createSharedThemeApi() {
    return Object.freeze({
      resolveFontStack: resolveFontStack,
      resolveTranslationFontStack: resolveTranslationFontStack,
      resolveFontWeight: resolveFontWeight,
      getCurrent: function () { return hostState.theme; },
    });
  }

  var sharedLyricsApi = createSharedLyricsApi();
  var sharedThemeApi = createSharedThemeApi();
  var sharedAudioApi = createAudioView();

  // ---------- Host DOM Layer Containers ----------
  function ensureHostElements() {
    var root = document.getElementById('root');
    if (!root) return false;
    if (hostsReady && hostEls.bg && root.contains(hostEls.bg)) return true;

    function makeHost(id, zIndex) {
      var el = document.getElementById(id);
      if (!el) {
        el = document.createElement('div');
        el.id = id;
        el.setAttribute('data-folium-host', id);
      }
      el.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;overflow:hidden;pointer-events:none;z-index:' + zIndex + ';';
      if (!root.contains(el)) root.appendChild(el);
      return el;
    }

    hostEls.bg = makeHost('folium-bg-host', 1);
    hostEls.stageBack = makeHost('folium-stage-back-host', 4);
    hostEls.visualizer = makeHost('folium-visualizer-host', 15);
    hostEls.stageFront = makeHost('folium-stage-front-host', 28);
    hostsReady = true;
    return true;
  }

  function setBuiltinReactStageHidden(hidden) {
    var root = document.getElementById('root');
    if (!root) return;
    var kids = root.children;
    for (var i = 0; i < kids.length; i++) {
      var el = kids[i];
      if (el.hasAttribute && el.hasAttribute('data-folium-host')) continue;
      if (hidden) {
        el.style.visibility = 'hidden';
        el.style.opacity = '0';
        el.style.pointerEvents = 'none';
      } else {
        if (el.style.visibility === 'hidden') el.style.visibility = '';
        if (el.style.opacity === '0') el.style.opacity = '';
        if (el.style.pointerEvents === 'none') el.style.pointerEvents = '';
      }
    }
  }

  // ---------- Mount Scope & Context Builders ----------
  function createMountController(container, modId, where, kind, def, isBackground) {
    var changeListeners = [];
    var timeListeners = [];
    var frameListeners = [];
    var resizeObservers = [];
    var timers = [];
    var userDisposers = [];
    var ended = false;

    function safeCall(fn, arg) {
      if (ended) return;
      try { fn(arg); } catch (err) {
        console.error('[FoliumRuntime] ' + modId + ' (' + where + ') error:', err);
      }
    }

    var scopeKey = isBackground ? ('background:' + def.fullId.replace(/^mod:/, '')) : ('visualizer:' + def.fullId.replace(/^mod:/, ''));

    var baseHelpers = {
      onChange: function (fn) {
        if (typeof fn !== 'function' || ended) return function () {};
        changeListeners.push(fn);
        return function () {
          var idx = changeListeners.indexOf(fn);
          if (idx !== -1) changeListeners.splice(idx, 1);
        };
      },
      onFrame: function (fn) {
        if (typeof fn !== 'function' || ended) return function () {};
        frameListeners.push(fn);
        ensureRafLoop();
        return function () {
          var idx = frameListeners.indexOf(fn);
          if (idx !== -1) frameListeners.splice(idx, 1);
        };
      },
      onResize: function (fn) {
        if (typeof fn !== 'function' || ended || typeof ResizeObserver !== 'function') return function () {};
        var ro = new ResizeObserver(function (entries) {
          var last = entries[entries.length - 1];
          if (last && last.contentRect) {
            safeCall(fn, Object.freeze({ width: last.contentRect.width, height: last.contentRect.height }));
          }
        });
        ro.observe(container);
        resizeObservers.push(ro);
        return function () { try { ro.disconnect(); } catch (e) {} };
      },
      every: function (ms, fn) {
        if (typeof fn !== 'function' || ended) return function () {};
        var id = setInterval(function () { safeCall(fn); }, Math.max(16, Number(ms) || 100));
        timers.push(id);
        return function () { clearInterval(id); };
      },
      onDispose: function (fn) {
        if (typeof fn !== 'function') return;
        if (ended) safeCall(fn);
        else userDisposers.push(fn);
      },
    };

    var currentTimeView = Object.freeze({
      get: computeLiveTimeSec,
      on: function (fn) {
        if (typeof fn !== 'function' || ended) return function () {};
        timeListeners.push(fn);
        ensureRafLoop();
        return function () {
          var idx = timeListeners.indexOf(fn);
          if (idx !== -1) timeListeners.splice(idx, 1);
        };
      },
    });

    var ctx;
    if (isBackground) {
      ctx = Object.freeze(Object.assign({
        staticMode: false,
        currentTime: currentTimeView,
        subscribe: baseHelpers.onChange,
        isPaused: function () { return hostState.clock.paused; },
        getTheme: function () { return hostState.theme; },
        getSettings: function () { return readScopeSettings(scopeKey, def.settings || []); },
        getCoverUrl: function () { return hostState.coverUrl; },
        audio: sharedAudioApi,
      }, baseHelpers));
    } else {
      ctx = Object.freeze(Object.assign({
        lines: hostState.lines,
        song: hostState.song,
        staticMode: false,
        staticLineIndex: null,
        seed: hostState.song.id || hostState.song.title || null,
        isPreview: false,
        currentTime: currentTimeView,
        subscribe: baseHelpers.onChange,
        lyricTime: currentTimeView,
        onLyricTime: currentTimeView.on,
        getDuration: function () { return hostState.clock.duration; },
        getLineIndex: function () {
          var idx = findLineIndex(hostState.lines, computeLiveTimeSec());
          hostState.lineIndex = idx;
          return idx;
        },
        isPaused: function () { return hostState.clock.paused; },
        getTheme: function () { return hostState.theme; },
        getSubtitleTheme: function () { return hostState.theme; },
        getCoverUrl: function () { return hostState.coverUrl; },
        getDisplay: function () { return hostState.display; },
        getSettings: function () { return readScopeSettings(scopeKey, def.settings || []); },
        getSurface: function () { return Object.freeze({ transparent: hostState.transparent, hostBackground: def.hostBackground !== false }); },
        getLayout: function () { return null; },
        audio: sharedAudioApi,
      }, baseHelpers));
    }

    var mountRoot = document.createElement('div');
    if (kind === 'visualizer') {
      mountRoot.setAttribute('data-folium-visualizer-mount', def.fullId);
    }
    mountRoot.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;overflow:hidden;pointer-events:none;';
    container.appendChild(mountRoot);

    function handleMountFailure(err) {
      var msg = String(err && err.message ? err.message : err);
      modErrors[modId] = '运行失败：' + msg;
      console.error('[FoliumRuntime] mount failed for ' + where, err);
      if (kind === 'visualizer') {
        setBuiltinReactStageHidden(false);
      }
      reportRegistryToHost();
    }

    var returnedDispose = null;
    try {
      var res = def.mount(mountRoot, ctx);
      if (typeof res === 'function') returnedDispose = res;
      else if (res && typeof res.then === 'function') {
        res.then(function (d) {
          if (typeof d === 'function') {
            if (ended) safeCall(d);
            else returnedDispose = d;
          }
        }).catch(handleMountFailure);
      }
    } catch (err) {
      handleMountFailure(err);
    }

    return {
      fullId: def.fullId,
      songSig: hostState.songSig,
      notify: function () {
        for (var i = 0; i < changeListeners.length; i++) safeCall(changeListeners[i]);
      },
      emitTime: function (timeSec) {
        for (var i = 0; i < timeListeners.length; i++) safeCall(timeListeners[i], timeSec);
      },
      emitFrame: function (ts) {
        for (var i = 0; i < frameListeners.length; i++) safeCall(frameListeners[i], ts);
      },
      hasLoopSubscribers: function () {
        return timeListeners.length > 0 || frameListeners.length > 0;
      },
      cleanup: function () {
        if (ended) return;
        ended = true;
        if (typeof returnedDispose === 'function') {
          try { returnedDispose(); } catch (e) {}
        }
        while (userDisposers.length > 0) {
          try { userDisposers.pop()(); } catch (e) {}
        }
        for (var t = 0; t < timers.length; t++) clearInterval(timers[t]);
        for (var r = 0; r < resizeObservers.length; r++) {
          try { resizeObservers[r].disconnect(); } catch (e) {}
        }
        changeListeners.length = 0;
        timeListeners.length = 0;
        frameListeners.length = 0;
        try { mountRoot.remove(); } catch (e) {}
      },
    };
  }

  function hasAnyActiveLoop() {
    if (activeMounts.visualizer && activeMounts.visualizer.hasLoopSubscribers()) return true;
    if (activeMounts.background && activeMounts.background.hasLoopSubscribers()) return true;
    var keys = Object.keys(activeMounts.stageLayers);
    for (var i = 0; i < keys.length; i++) {
      var m = activeMounts.stageLayers[keys[i]];
      if (m && m.hasLoopSubscribers()) return true;
    }
    return false;
  }

  function ensureRafLoop() {
    if (rafId || !hasAnyActiveLoop()) return;
    rafId = requestAnimationFrame(tickRaf);
  }

  function tickRaf(ts) {
    rafId = 0;
    var tSec = computeLiveTimeSec();
    var nextIdx = findLineIndex(hostState.lines, tSec);
    var lineChanged = nextIdx !== hostState.lineIndex;
    if (lineChanged) hostState.lineIndex = nextIdx;

    if (activeMounts.background) {
      if (lineChanged) activeMounts.background.notify();
      activeMounts.background.emitFrame(ts);
    }
    if (activeMounts.visualizer) {
      if (lineChanged) activeMounts.visualizer.notify();
      activeMounts.visualizer.emitTime(tSec);
      activeMounts.visualizer.emitFrame(ts);
    }
    var layerKeys = Object.keys(activeMounts.stageLayers);
    for (var i = 0; i < layerKeys.length; i++) {
      var m = activeMounts.stageLayers[layerKeys[i]];
      if (!m) continue;
      if (lineChanged) m.notify();
      m.emitTime(tSec);
      m.emitFrame(ts);
    }

    if (hasAnyActiveLoop()) {
      rafId = requestAnimationFrame(tickRaf);
    }
  }

  // ---------- Reconcile Mounts with Current Bootstrap & Host State ----------
  function reconcileMounts() {
    if (!ensureHostElements()) return;

    var wantVizId = bootstrap.enabled ? bootstrap.activeVisualizerId : null;
    var vizDef = wantVizId ? registry.visualizers[wantVizId] : null;
    if (vizDef) {
      hostEls.visualizer.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;overflow:hidden;pointer-events:none;z-index:15;display:block;visibility:visible;opacity:1;';
      if (!activeMounts.visualizer || activeMounts.visualizer.fullId !== vizDef.fullId || activeMounts.visualizer.songSig !== hostState.songSig) {
        if (activeMounts.visualizer) activeMounts.visualizer.cleanup();
        activeMounts.visualizer = createMountController(hostEls.visualizer, vizDef.modId, 'visualizer ' + vizDef.fullId, 'visualizer', vizDef, false);
      } else {
        activeMounts.visualizer.notify();
      }
      setBuiltinReactStageHidden(true);
    } else {
      if (activeMounts.visualizer) {
        activeMounts.visualizer.cleanup();
        activeMounts.visualizer = null;
      }
      setBuiltinReactStageHidden(false);
    }

    var isCompanionWindow = false;
    try {
      if (window.FoliaSpatialNative && typeof window.FoliaSpatialNative.isCompanionWindow === 'function') {
        isCompanionWindow = !!window.FoliaSpatialNative.isCompanionWindow();
      }
    } catch (e) {}
    var wantBgId = (bootstrap.enabled && !isCompanionWindow) ? bootstrap.activeBackgroundId : null;
    var bgDef = wantBgId ? registry.backgrounds[wantBgId] : null;
    if (bgDef) {
      if (!activeMounts.background || activeMounts.background.fullId !== bgDef.fullId) {
        if (activeMounts.background) activeMounts.background.cleanup();
        activeMounts.background = createMountController(hostEls.bg, bgDef.modId, 'background ' + bgDef.fullId, 'background', bgDef, true);
      } else {
        activeMounts.background.notify();
      }
    } else if (activeMounts.background) {
      activeMounts.background.cleanup();
      activeMounts.background = null;
    }

    // Stage layers (`player.stage.back`, `player.stage.front`, `app.overlay`) only on non-companion main stage
    var desiredLayers = {};
    if (bootstrap.enabled && !isCompanionWindow) {
      var allLayerIds = Object.keys(registry.stageLayers);
      for (var i = 0; i < allLayerIds.length; i++) {
        desiredLayers[allLayerIds[i]] = registry.stageLayers[allLayerIds[i]];
      }
    }
    var curLayerIds = Object.keys(activeMounts.stageLayers);
    for (var j = 0; j < curLayerIds.length; j++) {
      var lid = curLayerIds[j];
      if (!desiredLayers[lid]) {
        activeMounts.stageLayers[lid].cleanup();
        delete activeMounts.stageLayers[lid];
      }
    }
    var wantLayerIds = Object.keys(desiredLayers);
    for (var k = 0; k < wantLayerIds.length; k++) {
      var wId = wantLayerIds[k];
      var lDef = desiredLayers[wId];
      var targetEl = lDef.slot === 'player.stage.back' ? hostEls.stageBack : hostEls.stageFront;
      if (!activeMounts.stageLayers[wId] || activeMounts.stageLayers[wId].songSig !== hostState.songSig) {
        if (activeMounts.stageLayers[wId]) activeMounts.stageLayers[wId].cleanup();
        activeMounts.stageLayers[wId] = createMountController(targetEl, lDef.modId, 'stageLayer ' + lDef.fullId, 'stageLayer', lDef, false);
      } else {
        activeMounts.stageLayers[wId].notify();
      }
    }

    ensureRafLoop();
  }

  function reportRegistryToHost() {
    var payload = JSON.stringify({
      visualizers: Object.keys(registry.visualizers).map(function (id) {
        var e = registry.visualizers[id];
        return {
          fullId: e.fullId,
          modId: e.modId,
          localId: e.localId,
          label: e.label,
          order: e.order,
          hostBackground: e.hostBackground,
          previewUrl: e.previewUrl || null,
          settings: e.settings || [],
        };
      }),
      backgrounds: Object.keys(registry.backgrounds).map(function (id) {
        var e = registry.backgrounds[id];
        return {
          fullId: e.fullId,
          modId: e.modId,
          localId: e.localId,
          label: e.label,
          order: e.order,
          settings: e.settings || [],
        };
      }),
      stageLayers: Object.keys(registry.stageLayers).map(function (id) {
        var e = registry.stageLayers[id];
        return {
          fullId: e.fullId,
          modId: e.modId,
          localId: e.localId,
          slot: e.slot,
          order: e.order,
        };
      }),
      tunings: Object.keys(registry.tunings).map(function (id) {
        var e = registry.tunings[id];
        return {
          fullId: e.fullId,
          modId: e.modId,
          localId: e.localId,
          target: e.target,
          label: e.label,
          settings: e.settings || [],
        };
      }),
      modErrors: modErrors,
    });
    if (payload === lastRegistryReportJson) return;
    lastRegistryReportJson = payload;
    try {
      if (window.FoliaSpatialNative && typeof window.FoliaSpatialNative.onFoliumRegistryChanged === 'function') {
        window.FoliaSpatialNative.onFoliumRegistryChanged(payload);
      }
    } catch (e) {}
  }

  // ---------- Build Per-Mod Folium Client API ----------
  function createInertRegistry(regName, modRecord) {
    return Object.freeze({
      register: function (def) {
        if (modRecord && modRecord.calledUnsupported && regName && modRecord.calledUnsupported.indexOf(regName) === -1) {
          modRecord.calledUnsupported.push(regName);
        }
        return Object.freeze({ id: String(def && def.id || ''), unregister: function () {} });
      },
    });
  }

  function createModFoliumApi(modMeta, modRecord) {
    var modId = modMeta.id;
    var previewUrl = modMeta.preview ? (MOD_BASE_ORIGIN + modId + '/' + modMeta.preview) : null;
    var logPrefix = '[FoliumMod:' + modId + ']';
    var modLogger = Object.freeze({
      debug: function () { if (console.debug) console.debug.apply(console, [logPrefix].concat([].slice.call(arguments))); },
      info: function () { console.info.apply(console, [logPrefix].concat([].slice.call(arguments))); },
      warn: function () { console.warn.apply(console, [logPrefix].concat([].slice.call(arguments))); },
      error: function () { console.error.apply(console, [logPrefix].concat([].slice.call(arguments))); },
    });
    var modI18n = Object.freeze({
      locale: 'zh-CN',
      t: function (val, fallback) { return resolveLabel(val, fallback || ''); },
    });
    var modAssets = Object.freeze({
      url: function (rel) { return MOD_BASE_ORIGIN + modId + '/' + String(rel || '').replace(/^\.\//, ''); },
    });

    var visualizersReg = Object.freeze({
      register: function (def) {
        if (!def || typeof def.mount !== 'function') throw new Error('visualizers.register: mount must be a function');
        var localId = String(def.id || 'default').trim();
        var fullId = 'mod:' + modId + ':' + localId;
        registry.visualizers[fullId] = {
          fullId: fullId,
          modId: modId,
          localId: localId,
          label: resolveLabel(def.label, localId),
          order: isFinite(Number(def.order)) ? Number(def.order) : 500,
          hostBackground: !(def.hostLayers && def.hostLayers.background === false),
          previewUrl: previewUrl,
          settings: normalizeSettingsSchema(def.settings),
          mount: def.mount,
        };
        var unregister = function () {
          delete registry.visualizers[fullId];
          if (activeMounts.visualizer && activeMounts.visualizer.fullId === fullId) {
            activeMounts.visualizer.cleanup();
            activeMounts.visualizer = null;
          }
          reportRegistryToHost();
        };
        modRecord.disposers.push(unregister);
        reportRegistryToHost();
        return Object.freeze({ id: fullId, unregister: unregister });
      },
    });

    var backgroundsReg = Object.freeze({
      register: function (def) {
        if (!def || typeof def.mount !== 'function') throw new Error('backgrounds.register: mount must be a function');
        var localId = String(def.id || 'default').trim();
        var fullId = 'mod:' + modId + ':' + localId;
        registry.backgrounds[fullId] = {
          fullId: fullId,
          modId: modId,
          localId: localId,
          label: resolveLabel(def.label, localId),
          order: isFinite(Number(def.order)) ? Number(def.order) : 500,
          settings: normalizeSettingsSchema(def.settings),
          mount: def.mount,
        };
        var unregister = function () {
          delete registry.backgrounds[fullId];
          if (activeMounts.background && activeMounts.background.fullId === fullId) {
            activeMounts.background.cleanup();
            activeMounts.background = null;
          }
          reportRegistryToHost();
        };
        modRecord.disposers.push(unregister);
        reportRegistryToHost();
        return Object.freeze({ id: fullId, unregister: unregister });
      },
    });

    var stageLayersReg = Object.freeze({
      register: function (def) {
        if (!def || typeof def.mount !== 'function') throw new Error('stageLayers.register: mount must be a function');
        var slot = String(def.slot || 'player.stage.front');
        if (!VALID_SLOTS[slot]) throw new Error('stageLayers.register: unsupported slot ' + slot);
        var localId = String(def.id || 'default').trim();
        var fullId = 'mod:' + modId + ':' + localId;
        registry.stageLayers[fullId] = {
          fullId: fullId,
          modId: modId,
          localId: localId,
          slot: slot,
          order: isFinite(Number(def.order)) ? Number(def.order) : 500,
          mount: def.mount,
        };
        var unregister = function () {
          delete registry.stageLayers[fullId];
          if (activeMounts.stageLayers[fullId]) {
            activeMounts.stageLayers[fullId].cleanup();
            delete activeMounts.stageLayers[fullId];
          }
          reportRegistryToHost();
        };
        modRecord.disposers.push(unregister);
        reportRegistryToHost();
        return Object.freeze({ id: fullId, unregister: unregister });
      },
    });

    var storagePrefix = 'folium_mod_kv_' + modId + '_';
    var storage = Object.freeze({
      get: function (k) {
        try { var v = window.localStorage.getItem(storagePrefix + k); return Promise.resolve(v === null ? undefined : JSON.parse(v)); }
        catch (e) { return Promise.resolve(undefined); }
      },
      set: function (k, v) {
        try { window.localStorage.setItem(storagePrefix + k, JSON.stringify(v)); } catch (e) {}
        return Promise.resolve();
      },
      has: function (k) {
        try { return Promise.resolve(window.localStorage.getItem(storagePrefix + k) !== null); }
        catch (e) { return Promise.resolve(false); }
      },
      delete: function (k) {
        try { window.localStorage.removeItem(storagePrefix + k); } catch (e) {}
        return Promise.resolve();
      },
      keys: function () {
        var out = [];
        try {
          for (var i = 0; i < window.localStorage.length; i++) {
            var key = window.localStorage.key(i);
            if (key && key.indexOf(storagePrefix) === 0) out.push(key.slice(storagePrefix.length));
          }
        } catch (e) {}
        return Promise.resolve(out);
      },
    });

    var experimentalProxy = new Proxy({}, {
      get: function (_t, prop) {
        return createInertRegistry('experimental.' + String(prop), modRecord);
      },
    });

    var tuningsReg = Object.freeze({
      register: function (def) {
        if (!builtinTuningsReg) {
          throw new Error('内置调参注册表未就绪');
        }
        var rawDefSettings = Array.isArray(def && def.settings)
          ? def.settings
          : (Array.isArray(def && def.params) ? def.params : []);
        var normalizedDef = Object.assign({}, def, { settings: rawDefSettings });
        var handle = builtinTuningsReg.register(modId, normalizedDef);
        var entry = builtinTuningsReg.get(handle.id);
        var target = String((entry && entry.def && entry.def.target) || (def && def.target) || '').trim();
        var rawSettings = (entry && entry.def && entry.def.settings) || rawDefSettings;
        var localId = String((def && def.id) || 'default').trim();
        registry.tunings[handle.id] = {
          fullId: handle.id,
          modId: modId,
          localId: localId,
          target: target,
          label: resolveLabel(def && def.label, localId || modId),
          settings: normalizeSettingsSchema(rawSettings),
          access: entry && entry.def ? entry.def.access : null,
          handle: handle,
        };
        applyTuningParamsToBuiltin();
        var unregister = function () {
          delete registry.tunings[handle.id];
          try { handle.unregister(); } catch (e) {}
          reportRegistryToHost();
        };
        modRecord.disposers.push(unregister);
        reportRegistryToHost();
        return Object.freeze({ id: handle.id, unregister: unregister });
      },
    });

    return Object.freeze({
      host: Object.freeze({ name: 'Folia Space', version: '1.2.3', folium: Object.freeze({ major: 2, minor: 5 }) }),
      env: Object.freeze({ context: 'main', platform: 'pico-os-6' }),
      mod: Object.freeze({ id: modId, name: modMeta.name || modId, version: modMeta.version || '1.0.0' }),
      log: modLogger,
      i18n: modI18n,
      assets: modAssets,
      ui: Object.freeze({
        pickFile: function () { return Promise.resolve(null); },
        restoreFile: function () { return Promise.resolve(null); },
        releaseFile: function () { return Promise.resolve(); },
        notify: function () {},
      }),
      visualizer: Object.freeze({
        getRenderQuality: function () { return 'balanced'; },
      }),
      theme: sharedThemeApi,
      lyrics: sharedLyricsApi,
      audio: sharedAudioApi,
      storage: storage,
      events: Object.freeze({ on: function () { return function () {}; }, emit: function () {} }),
      experimental: experimentalProxy,
      every: function (ms, fn) {
        var id = setInterval(function () { try { fn(); } catch (e) {} }, Math.max(16, Number(ms) || 100));
        var stop = function () { clearInterval(id); };
        modRecord.disposers.push(stop);
        return stop;
      },
      onDispose: function (fn) {
        if (typeof fn === 'function') modRecord.disposers.push(fn);
      },
      registries: Object.freeze({
        visualizers: visualizersReg,
        backgrounds: backgroundsReg,
        stageLayers: stageLayersReg,
        tunings: tuningsReg,
        commands: createInertRegistry('commands', modRecord),
        settingsSections: createInertRegistry('settingsSections', modRecord),
        playerPanelTabs: createInertRegistry('playerPanelTabs', modRecord),
        homeTabs: createInertRegistry('homeTabs', modRecord),
        progressButtons: createInertRegistry('progressButtons', modRecord),
        progressLayers: createInertRegistry('progressLayers', modRecord),
        styles: createInertRegistry('styles', modRecord),
      }),
    });
  }

  function unloadMod(modId) {
    var rec = loadedMods[modId];
    if (rec) {
      while (rec.disposers.length > 0) {
        try { rec.disposers.pop()(); } catch (e) {}
      }
      delete loadedMods[modId];
    }
    delete modErrors[modId];
  }

  async function syncModsInternal(nextBootstrap) {
    bootstrap = nextBootstrap || bootstrap;
    if (!bootstrap.enabled) {
      Object.keys(loadedMods).forEach(unloadMod);
      reconcileMounts();
      reportRegistryToHost();
      return;
    }

    var wanted = {};
    var modList = Array.isArray(bootstrap.mods) ? bootstrap.mods : [];
    for (var i = 0; i < modList.length; i++) {
      var m = modList[i];
      if (!m || !m.id || !m.client) continue;
      wanted[m.id] = m;
    }

    // Unload removed or changed mods
    var curIds = Object.keys(loadedMods);
    for (var j = 0; j < curIds.length; j++) {
      var curId = curIds[j];
      var nextMeta = wanted[curId];
      if (!nextMeta) {
        unloadMod(curId);
      } else {
        var nextSig = (nextMeta.version || '') + '|' + (nextMeta.client || '');
        if (loadedMods[curId].sig !== nextSig) unloadMod(curId);
      }
    }

    // Load upstream tunings registry singleton before activating mods
    await ensureBuiltinTuningsRegistry();

    // Load new mods
    for (var k = 0; k < modList.length; k++) {
      var meta = modList[k];
      if (!meta || !meta.id || !meta.client) continue;
      if (loadedMods[meta.id]) continue;

      modLoadEpoch++;
      var modRec = { sig: (meta.version || '') + '|' + (meta.client || ''), disposers: [], calledUnsupported: [] };
      loadedMods[meta.id] = modRec;
      delete modErrors[meta.id];

      var url = MOD_BASE_ORIGIN + meta.id + '/' + meta.client + '?v=' + modLoadEpoch;
      try {
        var moduleNs = await import(url);
        var activate = moduleNs && (typeof moduleNs.default === 'function' ? moduleNs.default : moduleNs.activate);
        if (typeof activate !== 'function') {
          throw new Error('模组入口未导出 default activate(folium) 函数');
        }
        var api = createModFoliumApi(meta, modRec);
        var maybeDispose = await activate(api);
        if (typeof maybeDispose === 'function') {
          modRec.disposers.push(maybeDispose);
        }
        var hasSupportedReg =
          Object.keys(registry.visualizers).some(function (id) { return registry.visualizers[id].modId === meta.id; }) ||
          Object.keys(registry.backgrounds).some(function (id) { return registry.backgrounds[id].modId === meta.id; }) ||
          Object.keys(registry.stageLayers).some(function (id) { return registry.stageLayers[id].modId === meta.id; }) ||
          Object.keys(registry.tunings).some(function (id) { return registry.tunings[id].modId === meta.id; });
        if (!hasSupportedReg && !modErrors[meta.id]) {
          var unsupSuffix = modRec.calledUnsupported.length > 0
            ? ('（仅调用了桌面端 ' + modRec.calledUnsupported.join('/') + '）')
            : '';
          modErrors[meta.id] = '不兼容：未注册头显舞台支持的词效/背景/叠加层' + unsupSuffix;
        }
      } catch (err) {
        modErrors[meta.id] = String(err && err.message ? err.message : err);
        console.error('[FoliumRuntime] failed to load mod ' + meta.id, err);
      }
    }

    applyTuningParamsToBuiltin();
    reconcileMounts();
    reportRegistryToHost();
  }

  // ---------- Host Event Entrypoints ----------
  function runSyncModsImmediate(parsed) {
    if (syncInFlight) {
      pendingBootstrap = parsed;
      return;
    }
    syncInFlight = true;
    syncModsInternal(parsed).finally(function () {
      syncInFlight = false;
      if (pendingBootstrap) {
        var next = pendingBootstrap;
        pendingBootstrap = null;
        runSyncModsImmediate(next);
      }
    });
  }

  window.__foliumSyncMods = function (jsonStr) {
    var parsed;
    try {
      parsed = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
    } catch (e) {
      return;
    }
    if (typeof window.__foliaScheduleModSync === 'function') {
      window.__foliaScheduleModSync(parsed, runSyncModsImmediate);
    } else {
      runSyncModsImmediate(parsed);
    }
  };

  window.__foliumOnHostConfig = function (cfg) {
    if (!cfg || typeof cfg !== 'object') return;
    hostState.config = cfg;
    hostState.transparent = !!cfg.transparentBackground;
    hostState.isDaylight = !!cfg.isDaylight;
    hostState.coverUrl = cfg.coverUrl || null;
    if (cfg.song) {
      hostState.song = Object.freeze({
        id: cfg.song.id || null,
        title: cfg.song.name || '',
        artist: cfg.songArtist || '',
        album: cfg.songAlbum || null,
        coverUrl: cfg.coverUrl || null,
        source: 'host',
        ref: null,
      });
    } else {
      hostState.song = Object.freeze({ id: null, title: '', artist: '', album: null, coverUrl: null, source: 'host', ref: null });
    }
    if (cfg.theme) {
      hostState.theme = Object.freeze(Object.assign({}, hostState.theme, cfg.theme, { isDaylight: !!cfg.isDaylight }));
    }
    var rawLines = (cfg.lyrics && Array.isArray(cfg.lyrics.lines)) ? cfg.lyrics.lines : [];
    var nextSongSig = String((cfg.song && cfg.song.id) || '') + '|' + rawLines.length + '|' + (rawLines[0] ? rawLines[0].fullText : '');
    if (nextSongSig !== hostState.songSig) {
      hostState.songSig = nextSongSig;
      hostState.lines = projectLines(rawLines);
      hostState.lineIndex = findLineIndex(hostState.lines, computeLiveTimeSec());
    }
    var nextFontScale = typeof cfg.lyricsFontScale === 'number'
      ? cfg.lyricsFontScale
      : (cfg.visualizer && typeof cfg.visualizer.fontScale === 'number'
        ? cfg.visualizer.fontScale
        : hostState.display.lyricsFontScale);
    var nextSubFontScale = typeof cfg.subtitleFontScale === 'number'
      ? cfg.subtitleFontScale
      : hostState.display.subtitleFontScale;
    var nextDisplay = Object.assign({}, hostState.display, {
      lyricsFontScale: nextFontScale,
      subtitleFontScale: nextSubFontScale,
    });
    if (typeof cfg.showHarmonySubtitle === 'boolean') nextDisplay.showHarmonySubtitle = cfg.showHarmonySubtitle;
    if (typeof cfg.harmonySubtitleBackground === 'boolean') nextDisplay.harmonySubtitleBackground = cfg.harmonySubtitleBackground;
    if (typeof cfg.showSubtitleTranslation === 'boolean') nextDisplay.showSubtitleTranslation = cfg.showSubtitleTranslation;
    if (typeof cfg.hideTranslationSubtitle === 'boolean') nextDisplay.hideTranslationSubtitle = cfg.hideTranslationSubtitle;
    if (typeof cfg.subtitleContentMode === 'string') nextDisplay.subtitleContentMode = cfg.subtitleContentMode;
    hostState.display = Object.freeze(nextDisplay);
    reconcileMounts();
  };

  window.__foliumOnHostClock = function (clk) {
    if (!clk || typeof clk !== 'object') return;
    hostState.clock.anchorTime = Number(clk.currentTime) || 0;
    hostState.clock.currentTime = hostState.clock.anchorTime;
    hostState.clock.anchorWallMs = Number(clk.sentAtMs) || Date.now();
    hostState.clock.duration = Number(clk.duration) || 0;
    hostState.clock.rate = Number(clk.playbackRate) || 1.0;
    var nextPaused = clk.playerState !== 'PLAYING';
    var pausedChanged = nextPaused !== hostState.clock.paused;
    hostState.clock.paused = nextPaused;
    var nextLineIdx = findLineIndex(hostState.lines, computeLiveTimeSec());
    var lineChanged = nextLineIdx !== hostState.lineIndex;
    hostState.lineIndex = nextLineIdx;
    if (pausedChanged || lineChanged) {
      if (activeMounts.background) activeMounts.background.notify();
      if (activeMounts.visualizer) activeMounts.visualizer.notify();
      Object.keys(activeMounts.stageLayers).forEach(function (k) {
        if (activeMounts.stageLayers[k]) activeMounts.stageLayers[k].notify();
      });
    }
  };

  window.__foliumOnHostAudio = function (aud) {
    if (!aud || typeof aud !== 'object') return;
    var b = aud.bands || {};
    var rawPower = aud.audioPower !== undefined
      ? aud.audioPower
      : (aud.power !== undefined ? aud.power : (aud.energy !== undefined ? aud.energy : 0));
    hostState.audio.power = normalizeAudioVal(rawPower);
    hostState.audio.bands = Object.freeze({
      bass: normalizeAudioVal(b.bass),
      lowMid: normalizeAudioVal(b.lowMid),
      mid: normalizeAudioVal(b.mid),
      vocal: normalizeAudioVal(b.vocal),
      treble: normalizeAudioVal(b.treble),
    });
    if (Array.isArray(aud.spectrum)) {
      var specArr = new Uint8Array(aud.spectrum.length);
      for (var s = 0; s < aud.spectrum.length; s++) {
        var sv = Number(aud.spectrum[s]);
        if (!isFinite(sv) || sv <= 0) specArr[s] = 0;
        else if (sv <= 1) specArr[s] = Math.round(sv * 255);
        else specArr[s] = Math.min(255, Math.round(sv));
      }
      hostState.audio.spectrum = specArr;
    } else {
      hostState.audio.spectrum = null;
    }
  };

  window.__foliumGetDebugState = function () {
    return JSON.stringify({
      enabled: bootstrap.enabled,
      loadedMods: Object.keys(loadedMods),
      visualizers: Object.keys(registry.visualizers),
      backgrounds: Object.keys(registry.backgrounds),
      stageLayers: Object.keys(registry.stageLayers),
      tunings: Object.keys(registry.tunings),
      activeViz: activeMounts.visualizer ? activeMounts.visualizer.fullId : null,
      activeBg: activeMounts.background ? activeMounts.background.fullId : null,
      errors: modErrors,
    });
  };
})();
