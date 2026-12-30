package com.talkground.ipanalyzer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.talkground.ipanalyzer.data.ProfileReport

@Composable
fun DashboardScreen(report: ProfileReport?, onStart: () -> Unit, modifier: Modifier = Modifier) {
    if (report == null) {
        Column(modifier.padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text("No analysis yet")
            TextButton(onClick = onStart) { Text("Enter a username") }
        }
        return
    }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("@${report.username}", style = MaterialTheme.typography.headlineMedium)
        Text("Demo data. These numbers are randomly generated.",
            color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Followers", "%,d".format(report.followers), Modifier.weight(1f))
            Stat("Following", "%,d".format(report.following), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Posts", "%,d".format(report.posts), Modifier.weight(1f))
            Stat("Engagement", "${report.engagementRate}%", Modifier.weight(1f))
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), Arrangement.spacedBy(10.dp)) {
                Text("Likes, last 7 days", style = MaterialTheme.typography.titleMedium)
                val max = report.weeklyLikes.max()
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    .zip(report.weeklyLikes)
                    .forEach { (day, likes) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(day, Modifier.width(44.dp))
                            LinearProgressIndicator(
                                progress = { likes.toFloat() / max },
                                modifier = Modifier.weight(1f).height(10.dp)
                            )
                            Text("  $likes")
                        }
                    }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
