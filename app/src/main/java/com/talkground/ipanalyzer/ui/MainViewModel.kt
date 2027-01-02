package com.talkground.ipanalyzer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.talkground.ipanalyzer.data.DownloadRepository
import com.talkground.ipanalyzer.data.DownloadStatus
import com.talkground.ipanalyzer.data.SavedDownload
import com.talkground.ipanalyzer.data.UrlCheck
import com.talkground.ipanalyzer.data.UrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab {
    Home, About
}

data class UiState(
    val showSplash: Boolean = true,
    val tab: Tab = Tab.Home,
    val link: String = "",
    val error: String? = null,
    val fileName: String = "",
    val status: DownloadStatus = DownloadStatus.Idle
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DownloadRepository(application)
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private var current: SavedDownload? = null
    private var tracking: Job? = null

    init {
        viewModelScope.launch {
            delay(1500)
            _state.update { it.copy(showSplash = false) }
        }
        repository.saved()?.let(::track)
    }

    fun onLinkChange(value: String) {
        _state.update { it.copy(link = value, error = null) }
    }

    fun selectTab(tab: Tab) {
        _state.update { it.copy(tab = tab) }
    }

    fun onPermissionDenied() {
        _state.update { it.copy(error = "Allow storage access to save files to Downloads.") }
    }

    fun download() {
        if (_state.value.status.isActive) return
        when (val check = UrlValidator.check(_state.value.link)) {
            is UrlCheck.Invalid -> _state.update { it.copy(error = check.message) }
            is UrlCheck.Valid -> runCatching { repository.start(check.url) }
                .onSuccess(::track)
                .onFailure {
                    _state.update {
                        it.copy(error = "Couldn't start the download. Check the link and that Android's download service is enabled.")
                    }
                }
        }
    }

    fun cancel() {
        val download = current ?: return
        tracking?.cancel()
        runCatching { repository.remove(download.id) }
            .onSuccess {
                current = null
                _state.update { it.copy(status = DownloadStatus.Cancelled) }
            }
            .onFailure {
                track(download)
                _state.update { it.copy(error = "Couldn't cancel the download.") }
            }
    }

    private fun track(download: SavedDownload) {
        tracking?.cancel()
        current = download
        _state.update {
            it.copy(fileName = download.fileName, status = DownloadStatus.Queued, error = null)
        }
        tracking = viewModelScope.launch {
            while (isActive) {
                // A failed query is retried; the download itself keeps running.
                val status = withContext(Dispatchers.IO) {
                    runCatching { repository.query(download.id) }.getOrNull()
                }
                if (status != null) {
                    _state.update { it.copy(status = status) }
                    if (!status.isActive) {
                        finish(download.id, status)
                        break
                    }
                }
                delay(500)
            }
        }
    }

    private fun finish(id: Long, status: DownloadStatus) {
        // Failed downloads (including web pages) are deleted; completed files are kept.
        runCatching {
            if (status is DownloadStatus.Failed) repository.remove(id) else repository.forget()
        }
        current = null
    }
}
