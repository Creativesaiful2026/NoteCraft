package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.github.GitHubReleaseDto
import com.example.data.github.GitHubReleaseRepository
import com.example.data.model.Note
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.ThemePreference
import com.example.data.repository.NotesRepository
import com.example.ui.state.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NotesFilterTab(val label: String) {
    ALL("Notes"),
    PINNED("Pinned"),
    ARCHIVE("Archive"),
}

data class NotesWorkspaceState(
    val notesState: UiState<List<Note>> = UiState.Loading,
    val filteredNotes: List<Note> = emptyList(),
    val pinnedNotes: List<Note> = emptyList(),
    val unpinnedNotes: List<Note> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val searchQuery: String = "",
    val activeTab: NotesFilterTab = NotesFilterTab.ALL,
    val selectedTag: String? = null,
    val isGridLayout: Boolean = true,
    val totalActiveCount: Int = 0,
    val totalArchivedCount: Int = 0,
)

class NotesViewModel(
    private val repository: NotesRepository,
    private val prefsRepository: AppPreferencesRepository,
    private val currentUserId: String,
    private val gitHubRepository: GitHubReleaseRepository = GitHubReleaseRepository(),
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _activeTab = MutableStateFlow(NotesFilterTab.ALL)
    private val _selectedTag = MutableStateFlow<String?>(null)
    private val _availableUpdate = MutableStateFlow<GitHubReleaseDto?>(null)
    val availableUpdate: StateFlow<GitHubReleaseDto?> = _availableUpdate.asStateFlow()
    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            val slug = prefsRepository.githubRepoSlug.first()
            _availableUpdate.value = gitHubRepository.fetchLatestAvailableUpdate(
                repoSlug = slug,
                currentVersionName = BuildConfig.VERSION_NAME,
            )
        }
    }

    fun dismissUpdateBanner() {
        _availableUpdate.value = null
    }

    val isGridLayout: StateFlow<Boolean> = prefsRepository.isGridLayout.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = true,
    )

    val themePreference: StateFlow<ThemePreference> = prefsRepository.themePreference.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ThemePreference.SYSTEM,
    )

    private val rawNotesState: StateFlow<UiState<List<Note>>> = repository.observeNotes(currentUserId)
        .map<List<Note>, UiState<List<Note>>> { notes -> UiState.Success(notes) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing notes", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Unable to sync notes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val workspaceState: StateFlow<NotesWorkspaceState> = combine(
        rawNotesState,
        _searchQuery,
        _activeTab,
        _selectedTag,
        isGridLayout,
    ) { notesUiState, query, tab, tag, grid ->
        val allNotes = (notesUiState as? UiState.Success)?.data.orEmpty()
        val activeNotes = allNotes.filter { !it.archived }
        val archivedNotes = allNotes.filter { it.archived }

        val tags = activeNotes
            .flatMap { it.tags }
            .distinct()
            .sorted()

        val baseList = when (tab) {
            NotesFilterTab.ALL -> activeNotes
            NotesFilterTab.PINNED -> activeNotes.filter { it.pinned }
            NotesFilterTab.ARCHIVE -> archivedNotes
        }

        val tagFiltered = if (tag == null) {
            baseList
        } else {
            baseList.filter { note -> note.tags.any { it.equals(tag, ignoreCase = true) } }
        }

        val cleanQuery = query.trim()
        val finalFiltered = if (cleanQuery.isEmpty()) {
            tagFiltered
        } else {
            tagFiltered.filter { note ->
                note.title.contains(cleanQuery, ignoreCase = true) ||
                    note.content.contains(cleanQuery, ignoreCase = true) ||
                    note.tags.any { it.contains(cleanQuery, ignoreCase = true) }
            }
        }.sortedWith(
            compareByDescending<Note> { it.pinned }
                .thenByDescending { it.effectiveTimestamp }
        )

        NotesWorkspaceState(
            notesState = notesUiState,
            filteredNotes = finalFiltered,
            pinnedNotes = finalFiltered.filter { it.pinned },
            unpinnedNotes = finalFiltered.filter { !it.pinned },
            availableTags = tags,
            searchQuery = query,
            activeTab = tab,
            selectedTag = tag,
            isGridLayout = grid,
            totalActiveCount = activeNotes.size,
            totalArchivedCount = archivedNotes.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = NotesWorkspaceState(),
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectTab(tab: NotesFilterTab) {
        _activeTab.value = tab
        if (tab == NotesFilterTab.ARCHIVE) {
            _selectedTag.value = null
        }
    }

    fun toggleTagFilter(tag: String) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedTag.value = null
    }

    fun toggleLayoutMode() {
        viewModelScope.launch {
            prefsRepository.setGridLayout(!isGridLayout.value)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            prefsRepository.setThemePreference(preference)
        }
    }

    suspend fun getNoteById(noteId: String): Note? {
        val currentList = (rawNotesState.value as? UiState.Success)?.data
        val cached = currentList?.firstOrNull { it.id == noteId }
        if (cached != null) return cached
        return repository.getNote(currentUserId, noteId).getOrNull()
    }

    suspend fun saveNote(
        existingNoteId: String?,
        title: String,
        content: String,
        colorKey: String,
        pinned: Boolean,
        archived: Boolean,
        tags: List<String>,
    ): Result<String> {
        return if (existingNoteId.isNullOrBlank()) {
            val result = repository.createNote(
                userId = currentUserId,
                title = title,
                content = content,
                colorKey = colorKey,
                pinned = pinned,
                tags = tags,
            )
            result.onFailure {
                _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to save note")
            }
            result
        } else {
            val result = repository.updateNote(
                userId = currentUserId,
                noteId = existingNoteId,
                title = title,
                content = content,
                colorKey = colorKey,
                pinned = pinned,
                archived = archived,
                tags = tags,
            )
            result.onFailure {
                _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to update note")
            }
            result.map { existingNoteId }
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch {
            repository.togglePin(currentUserId, note.id, !note.pinned)
                .onFailure {
                    _snackbarMessages.tryEmit(it.localizedMessage ?: "Unable to update pin")
                }
        }
    }

    fun toggleArchive(note: Note) {
        viewModelScope.launch {
            val nextArchived = !note.archived
            repository.toggleArchive(currentUserId, note.id, nextArchived)
                .onSuccess {
                    _snackbarMessages.tryEmit(
                        if (nextArchived) "Note archived" else "Note restored"
                    )
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.localizedMessage ?: "Unable to update archive")
                }
        }
    }

    fun deleteNote(noteId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteNote(currentUserId, noteId)
                .onSuccess {
                    _snackbarMessages.tryEmit("Note deleted")
                    onDeleted()
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.localizedMessage ?: "Failed to delete note")
                }
        }
    }

    private companion object {
        const val TAG = "NotesViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
