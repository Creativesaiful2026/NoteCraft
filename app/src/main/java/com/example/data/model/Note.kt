package com.example.data.model

import androidx.annotation.Keep
import com.example.ui.theme.NoteColorPalette
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Note(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val colorKey: String = NoteColorPalette.PAPER.key,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val palette: NoteColorPalette
        get() = NoteColorPalette.fromKey(colorKey)

    val effectiveTimestamp: Timestamp
        get() = updatedAt ?: createdAt ?: Timestamp(0, 0)

    val wordCount: Int
        get() {
            val combined = "$title $content".trim()
            return if (combined.isEmpty()) 0 else combined.split(Regex("\\s+")).size
        }

    companion object {
        const val MAX_TITLE_LENGTH = 200
        const val MAX_CONTENT_LENGTH = 20000
        const val MAX_TAGS = 10
        const val MAX_TAG_LENGTH = 32
    }
}
