package com.talkground.ipanalyzer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.talkground.ipanalyzer.ui.UiState

@Composable
fun HomeScreen(
    state: UiState,
    onUsernameChange: (String) -> Unit,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        Text("Understand a profile at a glance",
            style = MaterialTheme.typography.headlineLarge)
        Text("Demo version: all results are sample data, not real Instagram statistics.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = state.username,
            onValueChange = onUsernameChange,
            label = { Text("Profile username") },
            prefix = { Text("@") },
            singleLine = true,
            isError = state.error != null,
            supportingText = state.error?.let { message -> { Text(message) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onAnalyze() }),
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = onAnalyze, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Analyze")
        }
    }
}
