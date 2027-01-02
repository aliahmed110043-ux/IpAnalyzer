package com.talkground.ipanalyzer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.talkground.ipanalyzer.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab {
    Home, Downloads, About
}

data class UiState(
    val showSplash: Boolean = true,
    val tab: Tab = Tab.Home,
    val link: String = "",
    val error: String? = null,
    val checking: Boolean = false,
    val preview: MediaPreview? = null,
    val downloads: List<DownloadRecord> = emptyList(),
    val notice: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DownloadRepository(application)
    private val _state = MutableStateFlow(UiState(downloads = repository.load()))
    val state = _state.asStateFlow()

    private var checking: Job? = null
    private val retrying = mutableSetOf<Long>()
    private val records get() = _state.value.downloads

    init {
        viewModelScope.launch {
            delay(1500)
            _state.update { it.copy(showSplash = false) }
        }
        viewModelScope.launch {
            while (true) {
                records.filter { it.isActive }.forEach { refresh(it.id) }
                delay(500)
            }
        }
    }

    private suspend fun refresh(id: Long) {
        // A failed query is tried again on the next round; Android keeps downloading.
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val status = repository.query(id)
                status to if (status == DownloadStatus.Completed) repository.size(id) else 0L
            }.getOrNull()
        } ?: return
        val (status, size) = result
        // It may have been cancelled while the query was running.
        if (records.none { it.id == id && it.isActive }) return
        var updated = records.applying(id, status)
        if (status == DownloadStatus.Completed) {
            updated = updated.map { if (it.id == id) it.copy(total = size, downloaded = size) else it }
        }
        // Deletes the partial file of a failed download.
        if (status is DownloadStatus.Failed) runCatching { repository.remove(id) }
        setRecords(updated)
    }

    private fun setRecords(updated: List<DownloadRecord>) {
        val changed = updated.map { Triple(it.id, it.state, it.message) } !=
            records.map { Triple(it.id, it.state, it.message) }
        _state.update { it.copy(downloads = updated) }
        if (changed) repository.save(updated)
    }

    fun onLinkChange(value: String) {
        checking?.cancel()
        _state.update { it.copy(link = value, error = null, checking = false, preview = null) }
    }

    fun selectTab(tab: Tab) {
        _state.update { it.copy(tab = tab, notice = null) }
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

    fun download() = checkLink { url, info ->
        if (records.hasActive(url)) {
            showError("This link is already in the queue.")
        } else {
            // The type of an error page must not decide the file extension.
            val contentType = info?.takeIf { it.code in 200..299 }?.contentType
            runCatching { repository.start(url, contentType, null) }
                .onSuccess {
                    setRecords(records.adding(it))
                    _state.update { s -> s.copy(link = "", preview = null, tab = Tab.Downloads, notice = null) }
                }
                .onFailure {
                    showError("Couldn't start the download. Check storage access and Android's download service.")
                }
        }
    }

    fun retry(id: Long) {
        val record = records.find { it.id == id && it.canRetry } ?: return
        if (!retrying.add(id)) return
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { MediaInspector.inspect(record.url) }
            retrying.remove(id)
            // The entry may have been removed while the server was being asked.
            if (records.none { it.id == id }) return@launch
            val problem = LinkDetector.detect(record.url).blockedMessage
                ?: info?.let(MediaInspector::rejection)
            when {
                problem != null -> showNotice(problem)
                records.hasActive(record.url) -> showNotice("This link is already in the queue.")
                else -> runCatching { repository.start(record.url, null, record.fileName) }
                    .onSuccess { setRecords(records.adding(it, replacing = id)) }
                    .onFailure { showNotice("Couldn't retry. Check storage access and try again.") }
            }
        }
    }

    fun cancel(id: Long) {
        if (records.none { it.id == id && it.isActive }) return
        // The screen may be out of date, so the status is read again before removing.
        runCatching {
            cancelSafely(query = { repository.query(id) }, remove = { repository.remove(id) })
        }.onSuccess { status ->
            if (status.isActive) {
                showNotice("The download is finishing and can't be cancelled.")
            } else {
                // Completed and failed results are picked up by the next refresh.
                if (status == DownloadStatus.Cancelled) setRecords(records.applying(id, status))
            }
        }.onFailure {
            showNotice("Couldn't cancel the download.")
        }
    }

    fun removeEntry(id: Long) = setRecords(records.removing(id))

    fun clearHistory() = setRecords(records.clearingHistory())

    fun file(id: Long) = repository.file(id)

    fun showNotice(message: String) {
        _state.update { it.copy(notice = message) }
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
}
