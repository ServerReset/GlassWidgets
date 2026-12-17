package com.lordreset.glasswidgets.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.util.Log
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.AppSettings
import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.ThemeMode
import com.lordreset.glasswidgets.ui.theme.GlassWidgetsTheme
import kotlinx.coroutines.delay
import androidx.core.net.toUri
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Full-screen in-app video playback on the platform MediaPlayer pipeline
 * (VideoView + MediaController). On the emulator the media3/ExoPlayer codec
 * path fails for both H.264 and VP9 while the system pipeline decodes the same
 * files, so the app uses the pipeline that actually works.
 */
class VideoPlayerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val uri = intent.getStringExtra(EXTRA_URI)
        val name = intent.getStringExtra(EXTRA_NAME) ?: "Video"
        setContent {
            GlassWidgetsTheme(AppSettings(themeMode = ThemeMode.DARK, dynamicColor = false)) {
                if (uri == null) {
                    finish()
                } else {
                    VideoPlayerScreen(uri = uri, name = name, onClose = { finish() })
                }
            }
        }
    }

    companion object {
        private const val EXTRA_URI = "uri"
        private const val EXTRA_NAME = "name"

        fun intent(context: Context, item: MediaItem): Intent =
            Intent(context, VideoPlayerActivity::class.java)
                .putExtra(EXTRA_URI, item.uri)
                .putExtra(EXTRA_NAME, item.displayName)
    }
}

@Composable
private fun VideoPlayerScreen(uri: String, name: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var error by remember { mutableStateOf<String?>(null) }
    val videoView = remember { VideoView(context) }
    var showControls by remember { mutableStateOf(true) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var looping by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableFloatStateOf(0f) }
    DisposableEffect(uri) {
        videoView.setVideoURI(uri.toUri())
        videoView.setOnPreparedListener {
            it.start()
            durationMs = videoView.duration.coerceAtLeast(0)
        }
        videoView.setOnCompletionListener {
            if (looping) {
                videoView.seekTo(0)
                videoView.start()
            }
        }
        videoView.setOnErrorListener { _, what, extra ->
            error = "Playback failed ($what/$extra)"
            true
        }
        onDispose { videoView.stopPlayback() }
    }
    LaunchedEffect(uri) {
        while (true) {
            delay(500)
            playing = videoView.isPlaying
            if (durationMs <= 0) durationMs = videoView.duration.coerceAtLeast(0)
            if (!scrubbing) positionMs = videoView.currentPosition
            if (videoView.isPlaying) {
                Log.d("GlassVideo", "position=${videoView.currentPosition} duration=${videoView.duration}")
            }
        }
    }
    // Controls fade out while playing, stay while paused.
    LaunchedEffect(showControls, playing) {
        if (showControls && playing) {
            delay(4_000)
            showControls = false
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Surface(Modifier.fillMaxSize(), color = Color.Black) {
        Box(
            Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Spacebar -> {
                            if (videoView.isPlaying) videoView.pause() else videoView.start()
                            showControls = true
                            true
                        }
                        Key.DirectionLeft -> {
                            videoView.seekTo((videoView.currentPosition - 10_000).coerceAtLeast(0))
                            showControls = true
                            true
                        }
                        Key.DirectionRight -> {
                            val target = videoView.currentPosition + 10_000
                            videoView.seekTo(if (durationMs > 0) target.coerceAtMost(durationMs) else target)
                            showControls = true
                            true
                        }
                        Key.Escape -> {
                            onClose()
                            true
                        }
                        else -> false
                    }
                },
        ) {
            AndroidView(
                factory = { videoView },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 56.dp)
                    .pointerInput(Unit) { detectTapGestures { showControls = !showControls } },
            )
            Row(
                Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close player", tint = Color.White)
                }
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showControls) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Slider(
                        value = if (scrubbing) scrubPosition else positionMs.toFloat(),
                        onValueChange = {
                            scrubbing = true
                            scrubPosition = it
                        },
                        onValueChangeFinished = {
                            videoView.seekTo(scrubPosition.toInt())
                            positionMs = scrubPosition.toInt()
                            scrubbing = false
                        },
                        valueRange = 0f..(if (durationMs > 0) durationMs.toFloat() else 1f),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                        ),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                videoView.seekTo((videoView.currentPosition - 10_000).coerceAtLeast(0))
                                positionMs = videoView.currentPosition
                                showControls = true
                            },
                        ) {
                            Icon(Icons.Filled.Replay10, contentDescription = "Back 10 seconds", tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                if (playing) {
                                    videoView.pause()
                                } else {
                                    if (durationMs > 0 && positionMs >= durationMs - 500) videoView.seekTo(0)
                                    videoView.start()
                                }
                                showControls = true
                            },
                        ) {
                            Icon(
                                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                val target = videoView.currentPosition + 10_000
                                videoView.seekTo(if (durationMs > 0) target.coerceAtMost(durationMs) else target)
                                positionMs = videoView.currentPosition
                                showControls = true
                            },
                        ) {
                            Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White)
                        }
                        Text(
                            "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                        IconButton(onClick = { looping = !looping }) {
                            Icon(
                                Icons.Filled.Repeat,
                                contentDescription = if (looping) "Loop on" else "Loop off",
                                tint = if (looping) MaterialTheme.colorScheme.primary else Color.White,
                            )
                        }
                    }
                }
            }
            error?.let { message ->
                Text(message, color = Color.White, modifier = Modifier.align(Alignment.Center).padding(24.dp))
            }
        }
    }
}

private fun formatTime(ms: Int): String {
    val totalSeconds = ms.coerceAtLeast(0) / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
