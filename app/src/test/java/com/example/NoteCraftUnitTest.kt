package com.example

import com.example.data.github.GitHubReleaseRepository
import com.example.ui.theme.NoteColorPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteCraftUnitTest {

    @Test
    fun normalizeSlug_handlesOwnerRepoAndGithubUrl() {
        assertEquals(
            "Creativesaiful2026" to "NoteCraft",
            GitHubReleaseRepository.normalizeSlug(GitHubReleaseRepository.DEFAULT_REPO_SLUG)
        )
        assertEquals(
            "Creativesaiful2026" to "NoteCraft",
            GitHubReleaseRepository.normalizeSlug("https://github.com/Creativesaiful2026/NoteCraft")
        )
        assertNull(GitHubReleaseRepository.normalizeSlug("invalid-slug"))
    }

    @Test
    fun isNewerVersion_comparesSemanticVersionsAccurately() {
        assertTrue(GitHubReleaseRepository.isNewerVersion("v1.1.0", "1.0.0"))
        assertTrue(GitHubReleaseRepository.isNewerVersion("1.0.1", "1.0.0"))
        assertFalse(GitHubReleaseRepository.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(GitHubReleaseRepository.isNewerVersion("v0.9.5", "1.0.0"))
    }

    @Test
    fun noteColorPalette_fallsBackSafelyToPaper() {
        assertEquals(NoteColorPalette.SAGE, NoteColorPalette.fromKey("SAGE"))
        assertEquals(NoteColorPalette.PAPER, NoteColorPalette.fromKey("UNKNOWN"))
        assertEquals(NoteColorPalette.PAPER, NoteColorPalette.fromKey(null))
    }
}
