package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.github.GitHubReleaseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "notecraft_prefs")

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Daylight"),
    DARK("Obsidian");

    companion object {
        fun fromName(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

class AppPreferencesRepository(private val context: Context) {
    private val gridLayoutKey = booleanPreferencesKey("is_grid_layout")
    private val githubRepoKey = stringPreferencesKey("github_repo_slug")
    private val themePrefKey = stringPreferencesKey("theme_preference")

    val isGridLayout: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[gridLayoutKey] ?: true
    }

    val githubRepoSlug: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[githubRepoKey]?.takeIf { it.isNotBlank() }
            ?: GitHubReleaseRepository.DEFAULT_REPO_SLUG
    }

    val themePreference: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        ThemePreference.fromName(prefs[themePrefKey])
    }

    suspend fun setGridLayout(isGrid: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[gridLayoutKey] = isGrid
        }
    }

    suspend fun setGithubRepoSlug(slug: String) {
        context.dataStore.edit { prefs ->
            prefs[githubRepoKey] = slug.trim()
        }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.dataStore.edit { prefs ->
            prefs[themePrefKey] = preference.name
        }
    }
}
