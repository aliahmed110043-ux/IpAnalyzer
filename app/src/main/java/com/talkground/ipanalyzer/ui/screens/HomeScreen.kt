package com.talkground.ipanalyzer.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import com.talkground.ipanalyzer.data.LinkDetector
import com.talkground.ipanalyzer.data.UrlCheck
import com.talkground.ipanalyzer.data.UrlValidator
import com.talkground.ipanalyzer.ui.UiState

@Composable
fun HomeScreen(
    state: UiState,
    onLinkChange: (String) -> Unit,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
                onClick = {
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.text?.let { onLinkChange(it.toString().trim()) }
                }
            ) { Text("Paste") }
            TextButton(
                enabled = state.link.isNotEmpty(),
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
            enabled = !blocked && !state.checking && state.link.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Preview")
        }

        Button(
            onClick = { startDownload() },
            enabled = !blocked && !state.checking,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (state.checking) "Checking link…" else "Download")
        }

        state.preview?.let { PreviewCard(it) }

        Text(
            "Only download content you own or have permission to save. YouTube, Instagram, Facebook and private or DRM-protected content aren’t supported.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
