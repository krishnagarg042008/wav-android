package com.wav.android.playback

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

sealed class YtEngineEvent {
    data object Ready : YtEngineEvent()
    data object ApiError : YtEngineEvent()
    data class State(val code: Int) : YtEngineEvent()
    data class Progress(val positionMs: Long, val durationMs: Long) : YtEngineEvent()
    data class Error(val code: Int) : YtEngineEvent()
}

private class BackgroundWebView(context: Context) : WebView(context) {
    // Keep Chromium media renderer alive when the screen turns off or the app is minimized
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
    private var serverPort: Int = 0

    @Volatile
    private var serverStarted = false

    @Volatile
    private var isReady = false

    @Volatile
    private var pendingVideoId: String? = null

    private var webView: BackgroundWebView? = null

    @Volatile
    var eventListener: ((YtEngineEvent) -> Unit)? = null

    private const val YT_HTML = """<!doctype html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <meta name="referrer" content="strict-origin-when-cross-origin" />
  <style>
    html,body{margin:0;padding:0;width:240px;height:240px;overflow:hidden;background:#000;}
    #player{width:240px;height:240px;}
  </style>
</head>
<body>
  <div id="player"></div>
  <script>
    var player = null;
    var ready = false;
    var pendingId = null;
    var progTimer = null;
    var lastCt = -1;
    var lastSt = -1;

    function sendEvent(obj) {
      try {
        if (window.WavNative && window.WavNative.onEvent) {
          window.WavNative.onEvent(JSON.stringify(obj));
        }
      } catch (e) {}
    }

    function startPolling() {
      if (progTimer) clearInterval(progTimer);
      progTimer = setInterval(function () {
        if (!ready || !player || !player.getCurrentTime) return;
        try {
          var st = player.getPlayerState ? player.getPlayerState() : -1;
          if (st !== 1 && st !== 2 && st !== 3) return;
          var ct = player.getCurrentTime() || 0;
          var dur = player.getDuration() || 0;
          if (st !== 1 && Math.abs(ct - lastCt) < 0.08 && st === lastSt) return;
          if (Math.abs(ct - lastCt) < 0.06 && st === lastSt) return;
          lastCt = ct;
          lastSt = st;
          sendEvent({ type: "progress", currentTime: ct, duration: dur });
        } catch (e) {}
      }, 400);
    }

    window.__wavCmd = function (d) {
      if (!d || !d.cmd) return;
      if (d.cmd === "load" && d.videoId) {
        lastCt = -1;
        lastSt = -1;
        if (ready && player && player.loadVideoById) {
          try { player.unMute(); player.setVolume(100); } catch (_) {}
          player.loadVideoById({ videoId: d.videoId, suggestedQuality: "small" });
        } else {
          pendingId = d.videoId;
        }
      } else if (d.cmd === "play") {
        if (ready && player && player.playVideo) {
          try { player.unMute(); player.setVolume(100); } catch (_) {}
          player.playVideo();
        }
      } else if (d.cmd === "pause") {
        if (ready && player && player.pauseVideo) {
          player.pauseVideo();
        }
      } else if (d.cmd === "seek") {
        if (ready && player && player.seekTo) {
          player.seekTo(Number(d.time) || 0, true);
        }
      }
    };

    window.onYouTubeIframeAPIReady = function () {
      player = new YT.Player("player", {
        height: "240",
        width: "240",
        playerVars: {
          autoplay: 1,
          controls: 0,
          modestbranding: 1,
          playsinline: 1,
          rel: 0,
          enablejsapi: 1,
          iv_load_policy: 3,
          cc_load_policy: 0,
          fs: 0,
          disablekb: 1,
          origin: window.location.origin
        },
        events: {
          onReady: function (e) {
            ready = true;
            try { e.target.unMute(); e.target.setVolume(100); } catch (_) {}
            startPolling();
            sendEvent({ type: "ready" });
            if (pendingId) {
              var id = pendingId;
              pendingId = null;
              e.target.loadVideoById({ videoId: id, suggestedQuality: "small" });
            }
          },
          onStateChange: function (e) {
            if (e.data === 1 || e.data === 3) {
              try { e.target.setPlaybackQuality && e.target.setPlaybackQuality("small"); } catch (_) {}
            }
            sendEvent({ type: "state", state: e.data });
          },
          onError: function (e) {
            sendEvent({ type: "error", code: e.data });
          }
        }
      });
    };

    var tag = document.createElement("script");
    tag.src = "https://www.youtube.com/iframe_api";
    tag.onerror = function () {
      sendEvent({ type: "api_error" });
    };
    document.head.appendChild(tag);
  </script>
</body>
</html>"""

    private fun ensureLocalServer(): Int {
        if (serverStarted && serverPort > 0) return serverPort
        synchronized(this) {
            if (serverStarted && serverPort > 0) return serverPort
            val socket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
            serverPort = socket.localPort
            serverStarted = true
            val htmlBytes = YT_HTML.toByteArray(Charsets.UTF_8)

            thread(name = "wav-yt-local-server", isDaemon = true) {
                while (true) {
                    runCatching {
                        socket.accept().use { client ->
                            client.soTimeout = 3000
                            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                            // Consume HTTP request headers
                            while (true) {
                                val line = reader.readLine()
                                if (line.isNullOrEmpty()) break
                            }
                            val header = buildString {
                                append("HTTP/1.1 200 OK\r\n")
                                append("Content-Type: text/html; charset=utf-8\r\n")
                                append("Content-Length: ${htmlBytes.size}\r\n")
                                append("Cache-Control: no-store\r\n")
                                append("Connection: close\r\n\r\n")
                            }.toByteArray(Charsets.UTF_8)
                            val out = client.getOutputStream()
                            out.write(header)
                            out.write(htmlBytes)
                            out.flush()
                        }
                    }
                }
            }
            return serverPort
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(appContext: Context): WebView {
        val existing = webView
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        val port = ensureLocalServer()
        val wv = BackgroundWebView(appContext.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.cacheMode = WebSettings.LOAD_DEFAULT

            // Present as standard Android Chrome instead of embedded WebView (; wv)
            val baseUa = runCatching { WebSettings.getDefaultUserAgent(appContext) }.getOrDefault("")
            if (baseUa.isNotBlank()) {
                settings.userAgentString = baseUa.replace("; wv)", ")")
            }

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webViewClient = WebViewClient()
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
        wv.loadUrl("http://127.0.0.1:$port/")
        return wv
    }

    private fun handleJsEvent(rawJson: String) {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return
        val event: YtEngineEvent = when (obj.optString("type")) {
            "ready" -> {
                isReady = true
                val pending = pendingVideoId
                if (pending != null) {
                    pendingVideoId = null
                    sendCommand(JSONObject().apply {
                        put("cmd", "load")
                        put("videoId", pending)
                    })
                }
                YtEngineEvent.Ready
            }
            "api_error" -> {
                isReady = false
                YtEngineEvent.ApiError
            }
            "state" -> YtEngineEvent.State(obj.optInt("state", -1))
            "progress" -> {
                val posMs = (obj.optDouble("currentTime", 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                val durMs = (obj.optDouble("duration", 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                YtEngineEvent.Progress(posMs, durMs)
            }
            "error" -> YtEngineEvent.Error(obj.optInt("code", -1))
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
        if (!isReady) {
            pendingVideoId = videoId
        }
        sendCommand(JSONObject().apply {
            put("cmd", "load")
            put("videoId", videoId)
        })
    }

    fun play() {
        sendCommand(JSONObject().apply { put("cmd", "play") })
    }

    fun pause() {
        sendCommand(JSONObject().apply { put("cmd", "pause") })
    }

    fun seekToMs(ms: Long) {
        sendCommand(JSONObject().apply {
            put("cmd", "seek")
            put("time", ms.coerceAtLeast(0L) / 1000.0)
        })
    }

    fun reload() {
        isReady = false
        mainHandler.post {
            val port = ensureLocalServer()
            webView?.loadUrl("http://127.0.0.1:$port/")
        }
    }
}
