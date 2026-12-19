package com.rvh.video.ui.shorts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rvh.video.data.local.VideoRepository
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.VideoCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShortsViewModel(private val repository: VideoRepository) : ViewModel() {

    private val libraryShorts = repository
        .observeCategory(VideoCategory.SHORT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _shorts = MutableStateFlow<List<LocalVideoEntity>>(emptyList())
    val shorts: StateFlow<List<LocalVideoEntity>> = _shorts

    private val _sessionReady = MutableStateFlow(false)
    val sessionReady: StateFlow<Boolean> = _sessionReady

    private var sessionStarted = false
    private var lastLibrarySnapshot: List<LocalVideoEntity> = emptyList()
    private var externalShort: LocalVideoEntity? = null
    private var requestedShort: LocalVideoEntity? = null

    init {
        viewModelScope.launch {
            libraryShorts.collect { library ->
                lastLibrarySnapshot = library
                if (!sessionStarted) {
                    _shorts.value = library
                } else {
                    // Keep the active feed stable while scanning/classification updates
                    // arrive. New media is picked up on the next Shorts session.
                    val knownUris = library.mapTo(HashSet()) { it.uri }
                    val transient = externalShort
                    _shorts.value = _shorts.value.filter { it.uri in knownUris || it.uri == transient?.uri }
                }
            }
        }
    }

    /** Starts a fresh, intelligent Shorts session. */
    fun startNewSession(
        excludedUris: Set<String> = emptySet(),
        excludedFolders: Set<String> = emptySet(),
    ) {
        sessionStarted = true
        _sessionReady.value = false
        viewModelScope.launch {
            val currentLibrary = runCatching {
                libraryShorts.first()
            }.getOrDefault(lastLibrarySnapshot)
            lastLibrarySnapshot = currentLibrary
            val history = runCatching { repository.getPlaybackHistoryEntries() }.getOrDefault(emptyList())
            val planned = ShortsFeedPlanner.build(
                shorts = currentLibrary,
                history = history,
                seed = System.nanoTime(),
                excludedUris = excludedUris,
                excludedFolders = excludedFolders,
            )
            val transient = externalShort
            val requested = requestedShort
            val priority = requested ?: transient
            _shorts.value = if (priority == null) planned
                else listOf(priority) + planned.filterNot { it.uri == priority.uri }
            requestedShort = null
            _sessionReady.value = true
        }
    }

    /** Pins an explicitly requested Short to the front of the active session. */
    fun openRequestedShort(video: LocalVideoEntity) {
        requestedShort = video
        if (_sessionReady.value) {
            // Keep the request pending until startNewSession consumes it. ShortsScreen
            // starts a fresh randomized session on entry; clearing this here would
            // allow that session to replace the user's explicit selection.
            _shorts.value = listOf(video) + _shorts.value.filterNot { it.uri == video.uri }
        }
    }

    /** Adds an externally opened Short to this session only; Room/library state is untouched. */
    fun setExternalShort(video: LocalVideoEntity) {
        externalShort = video
        if (_sessionReady.value) {
            _shorts.value = listOf(video) + _shorts.value.filterNot { it.uri == video.uri }
        }
    }

    /** Removes one item from the active Shorts session without deleting library media. */
    fun hideFromCurrentSession(uri: String) {
        if (externalShort?.uri == uri) externalShort = null
        _shorts.value = _shorts.value.filterNot { it.uri == uri }
    }

    /** Removes every item from one source folder from the active Shorts session. */
    fun hideFolderFromCurrentSession(folderName: String) {
        if (externalShort?.folderName == folderName) externalShort = null
        _shorts.value = _shorts.value.filterNot { it.folderName == folderName }
    }

    fun toggleFavorite(uri: String, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(uri, favorite) }
    }

    fun toggleWatchLater(uri: String, watchLater: Boolean) {
        viewModelScope.launch { repository.setWatchLater(uri, watchLater) }
    }

    fun recategorize(uri: String, target: VideoCategory) {
        viewModelScope.launch { repository.setCategoryOverride(uri, target) }
    }
}
