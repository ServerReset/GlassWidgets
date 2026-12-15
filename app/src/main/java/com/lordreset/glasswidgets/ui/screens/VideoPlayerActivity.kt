package com.lordreset.glasswidgets.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val videoView = remember {
        VideoView(context).apply {
            setMediaController(MediaController(context).also { it.setAnchorView(this) })
        }
    }
    DisposableEffect(uri) {
        videoView.setVideoURI(Uri.parse(uri))
        videoView.setOnPreparedListener { it.start() }
        videoView.setOnErrorListener { _, what, extra ->
            error = "Playback failed ($what/$extra)"
            true
        }
        onDispose { videoView.stopPlayback() }
    }
    LaunchedEffect(uri) {
        while (true) {
            delay(1_000)
            if (videoView.isPlaying) {
                Log.d("GlassVideo", "position=${videoView.currentPosition} duration=${videoView.duration}")
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color.Black) {
        Box(Modifier.fillMaxSize()) {
            AndroidView(factory = { videoView }, modifier = Modifier.fillMaxSize().padding(top = 56.dp))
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
            error?.let { message ->
                Text(message, color = Color.White, modifier = Modifier.align(Alignment.Center).padding(24.dp))
            }
        }
    }
}
