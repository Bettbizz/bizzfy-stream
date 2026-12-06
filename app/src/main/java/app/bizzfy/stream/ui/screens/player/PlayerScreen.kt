package app.bizzfy.stream.ui.screens.player

import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.LocalMediaDrmCallback
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.data.model.StreamSource
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    item: MediaItem,
    stream: StreamSource,
    startPositionMs: Long,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val exoPlayer = remember(item.id, stream.url, stream.type, stream.drm) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(30000)
            .setUserAgent(Util.getUserAgent(context, "BizzfySports/1.0"))
            .apply {
                if (stream.headers.isNotEmpty()) {
                    setDefaultRequestProperties(stream.headers)
                }
            }
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(dataSourceFactory)

        val mediaItemBuilder = ExoMediaItem.Builder().setUri(stream.url)
        when (stream.type.lowercase()) {
            "hls" -> mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            "dash" -> mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
            "mp4" -> mediaItemBuilder.setMimeType(MimeTypes.VIDEO_MP4)
            "flv" -> mediaItemBuilder.setMimeType(MimeTypes.VIDEO_FLV)
        }

        val drmConfig = parseClearKey(stream.drm)
        if (drmConfig != null) {
            val (kidHex, keyHex) = drmConfig
            val keyJson = buildClearKeyJson(kidHex, keyHex)
            val callback = LocalMediaDrmCallback(keyJson.toByteArray(Charsets.UTF_8))
            val drmSessionManager = DefaultDrmSessionManager.Builder()
                .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
                .build(callback)
            mediaSourceFactory.setDrmSessionManagerProvider { drmSessionManager }
            mediaItemBuilder.setDrmConfiguration(
                ExoMediaItem.DrmConfiguration.Builder(C.CLEARKEY_UUID)
                    .build()
            )
        }

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
                setMediaItem(mediaItemBuilder.build())
                prepare()
                playWhenReady = true
                if (startPositionMs > 0) seekTo(startPositionMs)
            }
    }

    // Periodically report progress for Continue Watching.
    LaunchedEffect(exoPlayer) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (pos > 0 && dur > 0) onProgress(pos, dur)
            delay(5_000)
        }
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    onProgress(exoPlayer.duration.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                // Let ExoPlayer UI show error; keep state for logs.
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (pos > 0) onProgress(pos, dur)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY -> { exoPlayer.play(); true }
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> { exoPlayer.pause(); true }
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000).coerceAtLeast(0L)); true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        val dur = exoPlayer.duration
                        val next = exoPlayer.currentPosition + 10_000
                        exoPlayer.seekTo(if (dur > 0) next.coerceAtMost(dur) else next)
                        true
                    }
                    KeyEvent.KEYCODE_BACK -> {
                        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                        val dur = exoPlayer.duration.coerceAtLeast(0L)
                        if (pos > 0) onProgress(pos, dur)
                        onBack()
                        true
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    controllerShowTimeoutMs = 4000
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { it.player = exoPlayer }
        )
    }
}

private fun parseClearKey(drm: String?): Pair<String, String>? {
    if (drm.isNullOrBlank()) return null
    val value = drm.removePrefix("clearkey:").trim()
    val parts = value.split(":", limit = 2)
    if (parts.size != 2) return null
    val kid = parts[0].trim()
    val key = parts[1].trim()
    if (kid.isBlank() || key.isBlank()) return null
    return kid to key
}

private fun buildClearKeyJson(kidHex: String, keyHex: String): String {
    // ClearKey expects base64url-encoded key id/value.
    val kid = hexToBase64Url(kidHex)
    val key = hexToBase64Url(keyHex)
    val jwk = JSONObject()
        .put("kty", "oct")
        .put("k", key)
        .put("kid", kid)
    return JSONObject()
        .put("keys", JSONArray().put(jwk))
        .put("type", "temporary")
        .toString()
}

private fun hexToBase64Url(hex: String): String {
    val clean = hex.trim().removePrefix("0x")
    val bytes = ByteArray(clean.length / 2)
    var i = 0
    while (i < clean.length) {
        val b = clean.substring(i, i + 2).toInt(16)
        bytes[i / 2] = b.toByte()
        i += 2
    }
    return android.util.Base64.encodeToString(bytes, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP)
}
