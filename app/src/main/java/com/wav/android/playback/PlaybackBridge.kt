package com.wav.android.playback

object PlaybackBridge {
    @Volatile
    var currentUserAgent: String =
        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"

    @Volatile
    var onNextRequested: (() -> Unit)? = null

    @Volatile
    var onPrevRequested: (() -> Unit)? = null
}
