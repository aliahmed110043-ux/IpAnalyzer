
package com.talkground.ipanalyzer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Tab {
    Home, About
}

data class UiState(
    val showSplash: Boolean = true,
    val tab: Tab = Tab.Home,
    val link: String = "",
    val message: String = ""
)

class MainViewModel : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            delay(1500)
            _state.update { it.copy(showSplash = false) }
        }
    }

    fun onLinkChange(value: String) {
        _state.update {
            it.copy(link = value, message = "")
        }
    }

    fun selectTab(tab: Tab) {
        _state.update { it.copy(tab = tab) }
    }

    fun setMessage(value: String) {
        _state.update { it.copy(message = value) }
    }
}
