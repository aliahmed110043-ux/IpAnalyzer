package com.talkground.ipanalyzer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.talkground.ipanalyzer.data.DownloadRepository
import com.talkground.ipanalyzer.data.DownloadStatus
import com.talkground.ipanalyzer.data.LinkDetector
import com.talkground.ipanalyzer.data.MediaInspector
import com.talkground.ipanalyzer.data.MediaPreview
import com.talkground.ipanalyzer.data.RemoteInfo
import com.talkground.ipanalyzer.data.SavedDownload
import com.talkground.ipanalyzer.data.UrlCheck
import com.talkground.ipanalyzer.data.UrlValidator
import com.talkground.ipanalyzer.data.cancelSafely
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
    val checking: Boolean = false,
    val preview: MediaPreview? = null,
    val fileName: String = "",
    val status: DownloadStatus = DownloadStatus.Idle
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DownloadRepository(application)
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private var current: SavedDownload? = null
    private var tracking: Job? = null
    private var checking: Job? = null

    init {
        viewModelScope.launch {
            delay(1500)
            _state.update { it.copy(showSplash = false) }
        }
        repository.saved()?.let(::track)
    }

    fun onLinkChange(value: String) {
        checking?.cancel()
        _state.update { it.copy(link = value, error = null, checking = false, preview = null) }
    }

    fun selectTab(tab: Tab) {
        _state.update { it.copy(tab = tab) }
    }

    fun onPermissionDenied() {
        showError("Allow storage access to save files to Downloads.")
    }

    fun preview() = checkLink { url, info ->
        val kind = MediaInspector.previewKind(info?.finalUrl ?: url, info?.contentType)
        if (kind == null) {
            showError("No preview for this file type. You can still try downloading it.")
        } else {
            _state.update { it.copy(preview = MediaPreview(url, kind)) }
        }
    }

    fun download() {
        if (_state.value.status.isActive) return
        checkLink { url, info ->
            // The type of an error page must not decide the file extension.
            val contentType = info?.takeIf { it.code in 200..299 }?.contentType
            runCatching { repository.start(url, contentType) }
                .onSuccess(::track)
                .onFailure {
                    showError("Couldn't start the download. Check that Android's download service is enabled.")
                }
        }
    }

    /** Validates the link and asks the server about it before running [action]. */
    private fun checkLink(action: (String, RemoteInfo?) -> Unit) {
        if (_state.value.checking) return
        val url = when (val check = UrlValidator.check(_state.value.link)) {
            is UrlCheck.Invalid -> return showError(check.message)
            is UrlCheck.Valid -> check.url
        }
        LinkDetector.detect(url).blockedMessage?.let { return showError(it) }

        _state.update { it.copy(checking = true, error = null) }
        checking = viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { MediaInspector.inspect(url) }
            _state.update { it.copy(checking = false) }
            val rejection = info?.let(MediaInspector::rejection)
            if (rejection != null) showError(rejection) else action(url, info)
        }
    }

    private fun showError(message: String) {
        _state.update { it.copy(error = message) }
    }

    fun cancel() {
        val download = current ?: return
        // The screen may be out of date, so the status is read again before removing.
        runCatching {
            cancelSafely(
                query = { repository.query(download.id) },
                remove = { repository.remove(download.id) }
            )
        }.onSuccess { status ->
            _state.update { it.copy(status = status) }
            if (status.isActive) {
                showError("The download is finishing and can't be cancelled.")
            } else {
                tracking?.cancel()
                if (status == DownloadStatus.Cancelled) current = null
                else finish(download.id, status)
            }
        }.onFailure {
            showError("Couldn't cancel the download.")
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
