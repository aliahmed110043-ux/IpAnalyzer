package com.talkground.ipanalyzer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    Column(modifier.padding(24.dp), Arrangement.spacedBy(16.dp)) {
        Text("About IpAnalyzer", style = MaterialTheme.typography.headlineMedium)
        Text("This version shows sample data only. It does not connect to or scrape Instagram.")
        Text("It cannot reveal who viewed a profile, including private visitors.")
        Text("Not affiliated with or endorsed by Instagram or Meta.")
    }
}
