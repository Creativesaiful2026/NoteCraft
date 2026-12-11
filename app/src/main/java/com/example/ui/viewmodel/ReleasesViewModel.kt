package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.github.GitHubReleaseDto
import com.example.data.github.GitHubReleaseRepository
import com.example.data.preferences.AppPreferencesRepository
import com.example.ui.state.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReleasesUiModel(
    val repoSlug: String,
    val releases: List<GitHubReleaseDto>,
    val latestRelease: GitHubReleaseDto?,
    val isUpdateAvailable: Boolean,
)

class ReleasesViewModel(
    private val gitHubRepository: GitHubReleaseRepository,
    private val prefsRepository: AppPreferencesRepository,
) : ViewModel() {

    val savedRepoSlug: StateFlow<String> = prefsRepository.githubRepoSlug.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = GitHubReleaseRepository.DEFAULT_REPO_SLUG,
    )

    private val _releasesState = MutableStateFlow<UiState<ReleasesUiModel>?>(null)
    val releasesState: StateFlow<UiState<ReleasesUiModel>?> = _releasesState.asStateFlow()

    init {
        viewModelScope.launch {
            val initialSlug = prefsRepository.githubRepoSlug.first()
            if (initialSlug.isNotBlank()) {
                fetchReleases(initialSlug)
            }
        }
    }

    fun saveAndFetchReleases(slugInput: String) {
        val normalized = GitHubReleaseRepository.normalizeSlug(slugInput)
        if (normalized == null) {
            _releasesState.value = UiState.Error(
                "Enter a valid GitHub repository like Creativesaiful2026/NoteCraft"
            )
            return
        }
        val cleanSlug = "${normalized.first}/${normalized.second}"
        viewModelScope.launch {
            prefsRepository.setGithubRepoSlug(cleanSlug)
            fetchReleases(cleanSlug)
        }
    }

    fun refresh() {
        val slug = savedRepoSlug.value
        if (slug.isNotBlank()) {
            viewModelScope.launch {
                fetchReleases(slug)
            }
        }
    }

    fun resetToDefaultRepo() {
        viewModelScope.launch {
            prefsRepository.setGithubRepoSlug(GitHubReleaseRepository.DEFAULT_REPO_SLUG)
            fetchReleases(GitHubReleaseRepository.DEFAULT_REPO_SLUG)
        }
    }

    private suspend fun fetchReleases(slug: String) {
        _releasesState.value = UiState.Loading
        gitHubRepository.fetchReleases(slug)
            .onSuccess { releases ->
                val latest = releases.firstOrNull { !it.prerelease } ?: releases.firstOrNull()
                val hasUpdate = latest?.let {
                    GitHubReleaseRepository.isNewerVersion(it.tagName, BuildConfig.VERSION_NAME)
                } ?: false
                _releasesState.value = UiState.Success(
                    ReleasesUiModel(
                        repoSlug = slug,
                        releases = releases,
                        latestRelease = latest,
                        isUpdateAvailable = hasUpdate,
                    )
                )
            }
            .onFailure { error ->
                _releasesState.value = UiState.Error(
                    error.localizedMessage ?: "Failed to fetch releases from GitHub"
                )
            }
    }
}
