
package com.talkground.ipanalyzer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "About IpAnalyzer",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            "IpAnalyzer is a simple video and media downloader."
        )

        Text(
            "Currently supported: Direct HTTP and HTTPS media file links."
        )

        Text(
            "Downloaded files are saved in your phone's Downloads folder."
        )

        Text(
            "Social media share links, private content and DRM-protected media are not supported."
        )

        Text(
            "Please download only content you own or have permission to save."
        )

        Text(
            "Version 1.0"
        )
    }
}
