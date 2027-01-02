package com.talkground.ipanalyzer.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.talkground.ipanalyzer.data.DownloadRecord
import com.talkground.ipanalyzer.data.EntryState
import com.talkground.ipanalyzer.data.progressFraction
import java.text.DateFormat
import java.util.Date

@Composable
fun DownloadsScreen(
    records: List<DownloadRecord>,
    notice: String?,
    onCancel: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onClear: () -> Unit,
    onNotice: (String) -> Unit,
    file: (Long) -> Pair<Uri, String>?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    fun launch(id: Long, share: Boolean) {
        val (uri, type) = file(id) ?: return onNotice("The file is no longer available.")
        if (!openFile(context, uri, type, share)) onNotice("No app on this phone can open this file.")
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Text("Downloads", style = MaterialTheme.typography.headlineMedium)
            notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (records.isEmpty()) Text("No downloads yet.")
            if (records.any { !it.isActive }) {
                TextButton(onClick = { confirmClear = true }) { Text("Clear history") }
            }
        }
        items(records, key = { it.id }) { record ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp)) {
                    Details(record)
                    Row {
                        if (record.isActive) {
                            TextButton(onClick = { onCancel(record.id) }) { Text("Cancel") }
                        } else {
                            if (record.state == EntryState.COMPLETED) {
                                TextButton(onClick = { launch(record.id, false) }) { Text("Open") }
                                TextButton(onClick = { launch(record.id, true) }) { Text("Share") }
                            }
                            if (record.canRetry) {
                                TextButton(onClick = { onRetry(record.id) }) { Text("Retry") }
                            }
                            TextButton(onClick = { onRemove(record.id) }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear history?") },
            text = { Text("Downloaded files stay on your phone. Active downloads continue.") },
            confirmButton = {
                TextButton(onClick = { onClear(); confirmClear = false }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Keep") }
            }
        )
    }
}

@Composable
private fun Details(record: DownloadRecord) {
    val context = LocalContext.current
    fun size(bytes: Long) = Formatter.formatShortFileSize(context, bytes.coerceAtLeast(0))
    val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(record.date))
    val total = if (record.total > 0) size(record.total) else "Unknown size"

    Text(record.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 2)
    Text("${record.fileType} · $total · $date", style = MaterialTheme.typography.bodySmall)
    Text(
        record.state.name.lowercase().replaceFirstChar { it.uppercase() },
        color = if (record.state == EntryState.FAILED) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.primary
    )
    if (record.message.isNotEmpty()) Text(record.message)

    if (record.isActive) {
        val fraction = progressFraction(record.downloaded, record.total)
        if (fraction == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("${size(record.downloaded)} downloaded")
        } else {
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            Text("${(fraction * 100).toInt()}% · ${size(record.downloaded)} of ${size(record.total)}")
        }
    }
}

private fun openFile(context: Context, uri: Uri, type: String, share: Boolean): Boolean {
    val intent = if (share) {
        Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
    } else {
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, type)
    }
    intent.clipData = ClipData.newRawUri("", uri)
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        context.startActivity(if (share) Intent.createChooser(intent, "Share file") else intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
