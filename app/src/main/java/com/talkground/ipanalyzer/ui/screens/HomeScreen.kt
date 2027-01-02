package com.talkground.ipanalyzer.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.talkground.ipanalyzer.data.DownloadStatus
import com.talkground.ipanalyzer.data.LinkDetector
import com.talkground.ipanalyzer.data.UrlCheck
import com.talkground.ipanalyzer.data.UrlValidator
import com.talkground.ipanalyzer.data.progressFraction
import com.talkground.ipanalyzer.ui.UiState

@Composable
fun HomeScreen(
    state: UiState,
    onLinkChange: (String) -> Unit,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val active = state.status.isActive
    val link = (UrlValidator.check(state.link) as? UrlCheck.Valid)
        ?.let { LinkDetector.detect(it.url) }
    val blocked = link?.blockedMessage != null
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onDownload() else onPermissionDenied() }

    // Android 9 and older need permission to write to the public Downloads folder.
    fun startDownload() {
        val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(permission)
        } else {
            onDownload()
        }
    }

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("SnapLoad", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Video & Media Downloader",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
            value = state.link,
            onValueChange = onLinkChange,
            enabled = !active,
            label = { Text("Media URL") },
            placeholder = { Text("https://example.com/video.mp4") },
            isError = state.error != null,
            supportingText = { Text(state.error ?: "Direct HTTPS file links only") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
            maxLines = 4
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                enabled = !active,
                onClick = {
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.text?.let { onLinkChange(it.toString().trim()) }
                }
            ) { Text("Paste") }
            TextButton(
                enabled = !active && state.link.isNotEmpty(),
                onClick = { onLinkChange("") }
            ) { Text("Clear") }
        }

        if (link != null) {
            Text(
                "Detected: ${link.platform} · ${link.type}",
                color = MaterialTheme.colorScheme.primary
            )
            link.blockedMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        OutlinedButton(
            onClick = onPreview,
            enabled = !active && !blocked && !state.checking && state.link.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Preview")
        }

        Button(
            onClick = { startDownload() },
            enabled = !active && !blocked && !state.checking,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(
                when {
                    state.checking -> "Checking link…"
                    active -> "Downloading…"
                    else -> "Download"
                }
            )
        }

        state.preview?.let { PreviewCard(it) }

        if (state.status != DownloadStatus.Idle) {
            DownloadCard(state.fileName, state.status, onCancel)
        }

        Text(
            "Only download content you own or have permission to save. YouTube, Instagram, Facebook and private or DRM-protected content aren’t supported.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun DownloadCard(fileName: String, status: DownloadStatus, onCancel: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(10.dp)) {
            Text(fileName, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            when (status) {
                DownloadStatus.Queued -> {
                    Text("Queued…")
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                is DownloadStatus.Running -> Progress("Downloading", status.downloaded, status.total)
                is DownloadStatus.Paused -> Progress(status.message, status.downloaded, status.total)
                DownloadStatus.Completed -> Text(
                    "Completed. Saved to your Downloads folder.",
                    color = MaterialTheme.colorScheme.primary
                )
                DownloadStatus.Cancelled -> Text("Download cancelled.")
                is DownloadStatus.Failed -> Text(status.message, color = MaterialTheme.colorScheme.error)
                DownloadStatus.Idle -> Unit
            }
            if (status.isActive) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel download")
                }
            }
        }
    }
}

@Composable
private fun Progress(label: String, downloaded: Long, total: Long) {
    val context = LocalContext.current
    val fraction = progressFraction(downloaded, total)
    val done = Formatter.formatShortFileSize(context, downloaded.coerceAtLeast(0))

    Text(label)
    if (fraction == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text("$done downloaded", style = MaterialTheme.typography.bodySmall)
    } else {
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        Text(
            "${(fraction * 100).toInt()}% · $done of ${Formatter.formatShortFileSize(context, total)}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
