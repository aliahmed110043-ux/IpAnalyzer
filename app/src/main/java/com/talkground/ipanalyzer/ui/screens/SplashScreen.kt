package com.talkground.ipanalyzer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SplashScreen() {
    Surface(Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("IpAnalyzer", style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp))
            LinearProgressIndicator(Modifier.width(120.dp))
        }
    }
}
