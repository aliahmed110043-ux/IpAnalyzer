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
import com.talkground.ipanalyzer.ui.screens.AboutScreen
import com.talkground.ipanalyzer.ui.screens.DownloadsScreen
import com.talkground.ipanalyzer.ui.screens.HomeScreen
import com.talkground.ipanalyzer.ui.screens.SplashScreen

@Composable
fun IpAnalyzerApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    if (state.showSplash) {
        SplashScreen()
        return
    }

    BackHandler(enabled = state.tab != Tab.Home) {
        vm.selectTab(Tab.Home)
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = state.tab == tab,
                        onClick = { vm.selectTab(tab) },
                        icon = {
                            Icon(
                                when (tab) {
                                    Tab.Home -> Icons.Filled.Home
                                    Tab.Downloads -> Icons.AutoMirrored.Filled.List
                                    Tab.About -> Icons.Filled.Info
                                },
                                contentDescription = null
                            )
                        },
                        label = { Text(tab.name) }
                    )
                }
            }
        }
    ) { padding ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)

        when (state.tab) {
            Tab.Home -> HomeScreen(
                state = state,
                onLinkChange = vm::onLinkChange,
                onPreview = vm::preview,
                onDownload = vm::download,
                onPermissionDenied = vm::onPermissionDenied,
                modifier = modifier
            )

            Tab.Downloads -> DownloadsScreen(
                records = state.downloads,
                notice = state.notice,
                onCancel = vm::cancel,
                onRetry = vm::retry,
                onRemove = vm::removeEntry,
                onClear = vm::clearHistory,
                onNotice = vm::showNotice,
                file = vm::file,
                modifier = modifier
            )

            Tab.About -> AboutScreen(modifier)
        }
    }
}
