package com.talkground.ipanalyzer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.talkground.ipanalyzer.ui.screens.*

@Composable
fun IpAnalyzerApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    if (state.showSplash) {
        SplashScreen()
        return
    }
    BackHandler(enabled = state.tab != Tab.Home) { vm.selectTab(Tab.Home) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    val icon = when (tab) {
                        Tab.Home -> Icons.Filled.Home
                        Tab.Dashboard -> Icons.AutoMirrored.Filled.List
                        Tab.About -> Icons.Filled.Info
                    }
                    NavigationBarItem(
                        selected = state.tab == tab,
                        onClick = { vm.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(tab.name) }
                    )
                }
            }
        }
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        when (state.tab) {
            Tab.Home -> HomeScreen(state, vm::onUsernameChange, vm::analyze, modifier)
            Tab.Dashboard -> DashboardScreen(state.report, { vm.selectTab(Tab.Home) }, modifier)
            Tab.About -> AboutScreen(modifier)
        }
    }
}
