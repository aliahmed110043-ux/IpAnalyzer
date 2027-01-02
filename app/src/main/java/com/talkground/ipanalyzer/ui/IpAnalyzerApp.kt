package com.talkground.ipanalyzer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.talkground.ipanalyzer.ui.screens.AboutScreen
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
                NavigationBarItem(
                    selected = state.tab == Tab.Home,
                    onClick = { vm.selectTab(Tab.Home) },
                    icon = {
                        Icon(Icons.Filled.Home, contentDescription = "Home")
                    },
                    label = { Text("Download") }
                )

                NavigationBarItem(
                    selected = state.tab == Tab.About,
                    onClick = { vm.selectTab(Tab.About) },
                    icon = {
                        Icon(Icons.Filled.Info, contentDescription = "About")
                    },
                    label = { Text("About") }
                )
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
                onCancel = vm::cancel,
                onPermissionDenied = vm::onPermissionDenied,
                modifier = modifier
            )

            Tab.About -> AboutScreen(modifier)
        }
    }
}
