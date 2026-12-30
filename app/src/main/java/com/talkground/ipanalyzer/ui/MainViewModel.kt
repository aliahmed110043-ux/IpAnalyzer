package com.talkground.ipanalyzer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.talkground.ipanalyzer.data.DemoRepository
import com.talkground.ipanalyzer.data.ProfileReport
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Tab { Home, Dashboard, About }

data class UiState(
    val showSplash: Boolean = true,
    val tab: Tab = Tab.Home,
    val username: String = "",
    val error: String? = null,
    val report: ProfileReport? = null
)

class MainViewModel : ViewModel() {
    private val repository = DemoRepository()
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            delay(1500)
            _state.update { it.copy(showSplash = false) }
        }
    }

    fun onUsernameChange(value: String) =
        _state.update { it.copy(username = value.take(31), error = null) }

    fun selectTab(tab: Tab) = _state.update { it.copy(tab = tab) }

    fun analyze() {
        val name = _state.value.username.trim().removePrefix("@").lowercase()
        if (!name.matches(Regex("[a-z0-9._]{1,30}"))) {
            _state.update { it.copy(error = "Use 1–30 letters, numbers, dots or underscores") }
            return
        }
        _state.update { it.copy(report = repository.report(name), tab = Tab.Dashboard) }
    }
}
