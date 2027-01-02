package com.talkground.ipanalyzer.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.talkground.ipanalyzer.data.MediaPreview
import com.talkground.ipanalyzer.data.PreviewKind

@Composable
fun PreviewCard(preview: MediaPreview) {
    var failed by remember(preview) { mutableStateOf(false) }
    var playing by remember(preview) { mutableStateOf(false) }
    val media = Modifier.fillMaxWidth().height(220.dp)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), Arrangement.spacedBy(8.dp)) {
            Text("Preview", style = MaterialTheme.typography.titleMedium)
            when {
                failed -> Text("Preview unavailable. You can still try downloading the file.")
                preview.kind == PreviewKind.IMAGE -> AsyncImage(
                    model = preview.url,
                    contentDescription = "Image preview",
                    contentScale = ContentScale.Fit,
                    onError = { failed = true },
                    modifier = media
                )
                else -> {
                    key(preview.url) {
                        AndroidView(
                            factory = { context ->
                                VideoView(context).apply {
                                    setOnPreparedListener { seekTo(1) }
                                    setOnCompletionListener { playing = false }
                                    setOnErrorListener { _, _, _ ->
                                        failed = true
                                        true
                                    }
                                    setVideoURI(Uri.parse(preview.url))
                                }
                            },
                            update = { view ->
                                if (playing) view.start() else if (view.isPlaying) view.pause()
                            },
                            onRelease = { it.stopPlayback() },
                            modifier = media
                        )
                    }
                    TextButton(onClick = { playing = !playing }) {
                        Text(if (playing) "Pause" else "Play")
                    }
                }
            }
        }
    }
}
