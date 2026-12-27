package com.wav.android.playback

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.wav.android.data.AudioLabSettings
import org.json.JSONArray
import org.json.JSONObject

sealed class YtEngineEvent {
    data class State(val videoId: String, val state: String) : YtEngineEvent()
    data class Progress(val videoId: String, val positionMs: Long, val durationMs: Long) : YtEngineEvent()
    data class Ended(val videoId: String) : YtEngineEvent()
    data class Error(val videoId: String, val message: String) : YtEngineEvent()
}

private class BackgroundWebView(context: Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(View.VISIBLE)
    }

    override fun dispatchWindowVisibilityChanged(visibility: Int) {
        super.dispatchWindowVisibilityChanged(View.VISIBLE)
    }
}

object YtWebViewEngine {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var currentVideoId: String = ""

    @Volatile
    private var wantPlay: Boolean = false

    @Volatile
    private var currentVolume: Float = 1.0f

    @Volatile
    private var currentAudioLab: AudioLabSettings = AudioLabSettings()

    private var webView: BackgroundWebView? = null

    @Volatile
    var eventListener: ((YtEngineEvent) -> Unit)? = null

    private const val VISIBILITY_SPOOF_JS = """
(function(){
  if (window.__wavVisPatched) return;
  window.__wavVisPatched = true;
  try {
    Object.defineProperty(document, 'hidden', { configurable: true, get: function(){ return false; } });
    Object.defineProperty(document, 'visibilityState', { configurable: true, get: function(){ return 'visible'; } });
    document.addEventListener('visibilitychange', function(e){ e.stopImmediatePropagation(); }, true);
    window.addEventListener('pagehide', function(e){ e.stopImmediatePropagation(); }, true);
    window.addEventListener('blur', function(e){ e.stopImmediatePropagation(); }, true);
  } catch (_) {}
})();
"""

    private fun dspJson(s: AudioLabSettings): JSONObject {
        val arr = JSONArray()
        for (i in 0 until 5) arr.put(s.bandsDb.getOrElse(i) { 0f }.toDouble())
        return JSONObject().apply {
            put("enabled", s.enabled)
            put("bands", arr)
            put("bassBoost", s.bassBoost.toDouble())
            put("loudness", s.loudnessEnabled)
            put("speed", s.speed.toDouble())
            put("preservesPitch", s.preservesPitch)
        }
    }

    private fun buildBridgeJs(targetVideoId: String, shouldPlay: Boolean): String {
        val safeId = JSONObject.quote(targetVideoId)
        val initialDsp = dspJson(currentAudioLab).toString()
        val initialVol = currentVolume.toDouble()
        return """
(function(){
  $VISIBILITY_SPOOF_JS
  window.__wavTargetId = $safeId;
  window.__wavWantPlay = $shouldPlay;
  window.__wavEndedSent = false;
  window.__wavDsp = $initialDsp;
  window.__wavVolume = $initialVol;

  if (window.__wavBridgeInstalled) {
    if (window.__wavApplyDsp) window.__wavApplyDsp();
    if (window.__wavTick) window.__wavTick();
    return;
  }
  window.__wavBridgeInstalled = true;

  var lastSentState = "";
  var lastCt = -1;
  var playNudgeCount = 0;
  var FREQS = [60, 230, 910, 3600, 14000];

  function emit(obj) {
    try {
      if (window.WavNative && window.WavNative.onEvent) {
        window.WavNative.onEvent(JSON.stringify(obj));
      }
    } catch (_) {}
  }

  function getVideo() {
    return document.querySelector('video.html5-main-video') || document.querySelector('video');
  }

  function isAdActive() {
    return Boolean(
      document.querySelector('.ad-showing, .ad-interrupting, .ytp-ad-player-overlay, .ytp-ad-player-overlay-layout')
    );
  }

  function getPageVideoId() {
    try {
      var u = new URL(window.location.href);
      return u.searchParams.get('v') || "";
    } catch (_) {
      return "";
    }
  }

  function setState(st) {
    if (st === lastSentState) return;
    lastSentState = st;
    emit({ type: "state", videoId: window.__wavTargetId || "", state: st });
  }

  function needsWebAudio(cfg) {
    if (!cfg || !cfg.enabled) return false;
    if (cfg.loudness || (cfg.bassBoost && cfg.bassBoost > 0.5)) return true;
    if (Array.isArray(cfg.bands)) {
      for (var i = 0; i < cfg.bands.length; i++) {
        if (Math.abs(Number(cfg.bands[i]) || 0) > 0.1) return true;
      }
    }
    return false;
  }

  function ensureDspGraph(v) {
    if (!v) return null;
    if (v.__wavDspNodes) return v.__wavDspNodes;
    // Safety guard: only hook MSE blob: streams so CORS never silences playback
    var src = v.currentSrc || v.src || "";
    if (src.indexOf("blob:") !== 0) return null;
    try {
      var AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return null;
      var ctx = window.__wavAudioCtx || new AC();
      window.__wavAudioCtx = ctx;
      var source = ctx.createMediaElementSource(v);
      var bass = ctx.createBiquadFilter();
      bass.type = "lowshelf";
      bass.frequency.value = 95;
      bass.gain.value = 0;

      var filters = FREQS.map(function (f, idx) {
        var bq = ctx.createBiquadFilter();
        bq.type = idx === 0 ? "lowshelf" : (idx === FREQS.length - 1 ? "highshelf" : "peaking");
        bq.frequency.value = f;
        bq.Q.value = 1.05;
        bq.gain.value = 0;
        return bq;
      });

      var comp = ctx.createDynamicsCompressor();
      comp.threshold.value = 0;
      comp.knee.value = 24;
      comp.ratio.value = 1;
      comp.attack.value = 0.004;
      comp.release.value = 0.18;

      var makeup = ctx.createGain();
      makeup.gain.value = 1.0;

      source.connect(bass);
      var prev = bass;
      for (var i = 0; i < filters.length; i++) {
        prev.connect(filters[i]);
        prev = filters[i];
      }
      prev.connect(comp);
      comp.connect(makeup);
      makeup.connect(ctx.destination);

      v.__wavDspNodes = { ctx: ctx, source: source, bass: bass, filters: filters, comp: comp, makeup: makeup, bypassed: false };
      return v.__wavDspNodes;
    } catch (_) {
      return null;
    }
  }

  function setGraphBypass(g, bypass) {
    if (!g || g.bypassed === bypass) return;
    g.bypassed = bypass;
    try {
      g.source.disconnect();
      if (bypass) {
        g.source.connect(g.ctx.destination);
      } else {
        g.source.connect(g.bass);
      }
    } catch (_) {}
  }

  window.__wavApplyDsp = function () {
    var v = getVideo();
    var cfg = window.__wavDsp || {};
    if (!v) return;
    var on = Boolean(cfg.enabled);

    if (!isAdActive()) {
      var spd = on ? Number(cfg.speed) : 1.0;
      if (!isFinite(spd) || spd < 0.75 || spd > 1.5) spd = 1.0;
      var pp = on ? (cfg.preservesPitch !== false) : true;
      try {
        if (typeof v.preservesPitch !== "undefined") v.preservesPitch = pp;
        if (typeof v.webkitPreservesPitch !== "undefined") v.webkitPreservesPitch = pp;
        if (Math.abs((v.playbackRate || 1) - spd) > 0.005) v.playbackRate = spd;
      } catch (_) {}
      try {
        var targetVol = isFinite(window.__wavVolume) ? Math.max(0, Math.min(1, window.__wavVolume)) : 1;
        if (Math.abs(v.volume - targetVol) > 0.01) v.volume = targetVol;
      } catch (_) {}
    }

    var activeGraph = v.__wavDspNodes || (needsWebAudio(cfg) ? ensureDspGraph(v) : null);
    if (!activeGraph) return;

    try {
      if (activeGraph.ctx.state === "suspended" && !v.paused) {
        activeGraph.ctx.resume().catch(function () {});
      }
      var now = activeGraph.ctx.currentTime;
      if (!on) {
        setGraphBypass(activeGraph, true);
        activeGraph.bass.gain.setTargetAtTime(0, now, 0.02);
        for (var j = 0; j < activeGraph.filters.length; j++) {
          activeGraph.filters[j].gain.setTargetAtTime(0, now, 0.02);
        }
        activeGraph.comp.threshold.setTargetAtTime(0, now, 0.02);
        activeGraph.comp.ratio.setTargetAtTime(1, now, 0.02);
        activeGraph.makeup.gain.setTargetAtTime(1.0, now, 0.02);
        return;
      }

      setGraphBypass(activeGraph, false);
      var bassDb = (Math.max(0, Math.min(100, Number(cfg.bassBoost) || 0)) / 100.0) * 10.0;
      activeGraph.bass.gain.setTargetAtTime(bassDb, now, 0.03);

      for (var i = 0; i < activeGraph.filters.length; i++) {
        var db = Array.isArray(cfg.bands) ? Math.max(-12, Math.min(12, Number(cfg.bands[i]) || 0)) : 0;
        activeGraph.filters[i].gain.setTargetAtTime(db, now, 0.03);
      }

      if (cfg.loudness) {
        activeGraph.comp.threshold.setTargetAtTime(-20, now, 0.04);
        activeGraph.comp.ratio.setTargetAtTime(3.6, now, 0.04);
        activeGraph.makeup.gain.setTargetAtTime(1.18, now, 0.04);
      } else {
        activeGraph.comp.threshold.setTargetAtTime(0, now, 0.04);
        activeGraph.comp.ratio.setTargetAtTime(1, now, 0.04);
        activeGraph.makeup.gain.setTargetAtTime(1.0, now, 0.04);
      }
    } catch (_) {}
  };

  window.__wavCmd = function(d) {
    if (!d || !d.cmd) return;
    var v = getVideo();
    if (d.cmd === "play") {
      window.__wavWantPlay = true;
      playNudgeCount = 0;
      if (v) {
        try { v.muted = false; v.volume = window.__wavVolume; } catch (_) {}
        if (v.paused) {
          try {
            var p = v.play();
            if (p && p.catch) {
              p.catch(function(){
                var btn = document.querySelector('.ytp-large-play-button');
                if (btn && v.paused) { try { btn.click(); } catch (_) {} }
              });
            }
          } catch (_) {}
        }
        window.__wavApplyDsp();
      }
    } else if (d.cmd === "pause") {
      window.__wavWantPlay = false;
      if (v) { try { v.pause(); } catch (_) {} }
      setState("paused");
    } else if (d.cmd === "seek") {
      var t = Number(d.time) || 0;
      if (v && isFinite(t) && t >= 0) {
        try { v.currentTime = t; } catch (_) {}
      }
    } else if (d.cmd === "dsp" && d.settings) {
      window.__wavDsp = d.settings;
      window.__wavApplyDsp();
    } else if (d.cmd === "volume") {
      var vol = Math.max(0, Math.min(1, Number(d.volume)));
      if (isFinite(vol)) {
        window.__wavVolume = vol;
        if (v && !isAdActive()) {
          try { v.volume = vol; } catch (_) {}
        }
      }
    }
  };

  window.__wavTick = function() {
    var targetId = window.__wavTargetId || "";
    if (!targetId) return;

    var pageId = getPageVideoId();
    if (pageId && pageId !== targetId) return;

    try {
      var mp = document.getElementById('movie_player');
      if (mp && mp.setPlaybackQualityRange && !window.__wavQualSetFor) {
        mp.setPlaybackQualityRange('tiny', 'small');
        window.__wavQualSetFor = targetId;
      }
    } catch (_) {}

    var v = getVideo();
    if (!v) {
      setState("buffering");
      return;
    }

    if (isAdActive()) {
      setState("buffering");
      try {
        v.muted = true;
        if (isFinite(v.duration) && v.duration > 0) {
          v.playbackRate = 8;
        }
        var skipBtn = document.querySelector('.ytp-skip-ad-button, .ytp-ad-skip-button, .ytp-ad-skip-button-modern');
        if (skipBtn) skipBtn.click();
      } catch (_) {}
      return;
    }

    window.__wavApplyDsp();

    if (window.__wavWantPlay) {
      try {
        if (v.muted) v.muted = false;
      } catch (_) {}
      var unmuteBtn = document.querySelector('.ytp-unmute');
      if (unmuteBtn) { try { unmuteBtn.click(); } catch (_) {} }

      if (v.paused && !v.ended && playNudgeCount < 25) {
        playNudgeCount++;
        try { v.play().catch(function(){}); } catch (_) {}
        var playBtn = document.querySelector('.ytp-large-play-button');
        if (playBtn && v.currentTime < 0.2 && playNudgeCount % 4 === 1) {
          try { playBtn.click(); } catch (_) {}
        }
      }
    }

    var dur = Number(v.duration);
    var ct = Number(v.currentTime);
    var validDur = isFinite(dur) && dur > 1;
    var validCt = isFinite(ct) && ct >= 0;

    if (!window.__wavEndedSent && (v.ended || (validDur && validCt && ct >= dur - 0.45 && dur > 6))) {
      window.__wavEndedSent = true;
      window.__wavWantPlay = false;
      try { v.pause(); } catch (_) {}
      emit({ type: "ended", videoId: targetId });
      return;
    }

    if (v.error) {
      emit({ type: "error", videoId: targetId, message: "Media error " + v.error.code });
      return;
    }

    if (!v.paused && v.readyState >= 3) {
      playNudgeCount = 0;
      setState("playing");
    } else if (window.__wavWantPlay && (v.readyState < 3 || v.paused)) {
      setState("buffering");
    } else if (v.paused) {
      setState("paused");
    }

    if (validCt && (Math.abs(ct - lastCt) >= 0.04 || validDur)) {
      lastCt = ct;
      emit({
        type: "progress",
        videoId: targetId,
        currentTime: ct,
        duration: validDur ? dur : 0
      });
    }
  };

  setInterval(window.__wavTick, 250);
  window.__wavTick();
})();
"""
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(appContext: Context): WebView {
        val existing = webView
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        val wv = BackgroundWebView(appContext.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true

            val baseUa = runCatching { WebSettings.getDefaultUserAgent(appContext) }.getOrDefault("")
            settings.userAgentString = if (baseUa.isNotBlank()) {
                baseUa.replace("; wv)", ")")
            } else {
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            }

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return true
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme != "https" && scheme != "http") return true
                    val host = uri.host?.lowercase().orEmpty()
                    val allowed = host.endsWith("youtube.com") ||
                        host.endsWith("youtu.be") ||
                        host.endsWith("google.com")
                    return !allowed
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    view?.evaluateJavascript(VISIBILITY_SPOOF_JS, null)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val target = currentVideoId
                    if (target.isNotBlank()) {
                        view?.evaluateJavascript(buildBridgeJs(target, wantPlay), null)
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(v: WebView?, url: String?, msg: String?, r: JsResult?): Boolean {
                    r?.cancel()
                    return true
                }
                override fun onJsConfirm(v: WebView?, url: String?, msg: String?, r: JsResult?): Boolean {
                    r?.cancel()
                    return true
                }
                override fun onJsPrompt(v: WebView?, url: String?, msg: String?, def: String?, r: JsPromptResult?): Boolean {
                    r?.cancel()
                    return true
                }
            }

            addJavascriptInterface(object {
                @JavascriptInterface
                fun onEvent(rawJson: String) {
                    handleJsEvent(rawJson)
                }
            }, "WavNative")
        }

        webView = wv
        if (currentVideoId.isNotBlank()) {
            wv.loadUrl("https://m.youtube.com/watch?v=$currentVideoId")
        } else {
            wv.loadUrl("https://m.youtube.com/")
        }
        return wv
    }

    private fun handleJsEvent(rawJson: String) {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return
        val vid = obj.optString("videoId", "")
        if (vid.isNotBlank() && vid != currentVideoId) return

        val event: YtEngineEvent = when (obj.optString("type")) {
            "state" -> YtEngineEvent.State(vid, obj.optString("state", ""))
            "progress" -> {
                val posMs = (obj.optDouble("currentTime", 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                val durMs = (obj.optDouble("duration", 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                YtEngineEvent.Progress(vid, posMs, durMs)
            }
            "ended" -> YtEngineEvent.Ended(vid)
            "error" -> YtEngineEvent.Error(vid, obj.optString("message", "Playback error"))
            else -> return
        }
        mainHandler.post { eventListener?.invoke(event) }
    }

    private fun sendCommand(payload: JSONObject) {
        val js = "window.__wavCmd && window.__wavCmd($payload);"
        mainHandler.post {
            webView?.evaluateJavascript(js, null)
        }
    }

    fun load(videoId: String) {
        currentVideoId = videoId
        wantPlay = true
        mainHandler.post {
            webView?.loadUrl("https://m.youtube.com/watch?v=$videoId")
        }
    }

    fun play() {
        wantPlay = true
        sendCommand(JSONObject().apply { put("cmd", "play") })
    }

    fun pause() {
        wantPlay = false
        sendCommand(JSONObject().apply { put("cmd", "pause") })
    }

    fun stop() {
        wantPlay = false
        currentVideoId = ""
        sendCommand(JSONObject().apply { put("cmd", "pause") })
    }

    fun seekToMs(ms: Long) {
        sendCommand(JSONObject().apply {
            put("cmd", "seek")
            put("time", ms.coerceAtLeast(0L) / 1000.0)
        })
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        currentVolume = clamped
        sendCommand(JSONObject().apply {
            put("cmd", "volume")
            put("volume", clamped.toDouble())
        })
    }

    fun applyAudioLab(settings: AudioLabSettings) {
        currentAudioLab = settings
        sendCommand(JSONObject().apply {
            put("cmd", "dsp")
            put("settings", dspJson(settings))
        })
    }
}
