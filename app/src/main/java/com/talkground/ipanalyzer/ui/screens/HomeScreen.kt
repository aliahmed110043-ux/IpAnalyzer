
package com.talkground.ipanalyzer.ui.screens

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.talkground.ipanalyzer.ui.UiState

@Composable
fun HomeScreen(
    state: UiState,
    onUsernameChange: (String) -> Unit,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(30.dp))

        Text(
            "IpAnalyzer",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            "Video & Media Downloader",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            "Paste a direct media file link to download it.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = url,
            onValueChange = {
                url = it
                message = ""
            },
            label = { Text("Paste media URL") },
            placeholder = { Text("https://example.com/video.mp4") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 4
        )

        Button(
            onClick = {
                val cleanUrl = url.trim()
                val valid = runCatching {
                    val uri = Uri.parse(cleanUrl)
                    (uri.scheme == "https" || uri.scheme == "http") &&
                        !uri.host.isNullOrBlank()
                }.getOrDefault(false)

                if (!valid) {
                    message = "Please enter a valid HTTP or HTTPS media URL."
                } else {
                    try {
                        val fileName = URLUtil.guessFileName(
                            cleanUrl, null, null
                        ).ifBlank { "downloaded_media" }

                        val request = DownloadManager.Request(
                            Uri.parse(cleanUrl)
                        )
                            .setTitle(fileName)
                            .setDescription("Downloading media")
                            .setNotificationVisibility(
                                DownloadManager.Request
                                    .VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                            )
                            .setAllowedOverMetered(true)
                            .setDestinationInExternalPublicDir(
                                Environment.DIRECTORY_DOWNLOADS,
                                fileName
                            )

                        val manager = context.getSystemService(
                            Context.DOWNLOAD_SERVICE
                        ) as DownloadManager

                        manager.enqueue(request)
                        downloading = true
                        message = "Download started! Check your Downloads folder."
                    } catch (e: Exception) {
                        message = "Could not start download. Please check the link."
                    }
                }
            },
            enabled = !downloading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Download")
        }

        if (message.isNotBlank()) {
            Text(
                message,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Supported in this version",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("• Direct HTTP/HTTPS media file links")
                Text("• Files saved in your Downloads folder")
                Text("• Download notification from Android")
            }
        }

        Text(
            "Only download content you own or have permission to save. Social media share links and private or DRM-protected content are not supported in this version.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
