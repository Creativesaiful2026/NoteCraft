package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Note
import com.example.ui.components.MarkdownPreview
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.NoteColorPalette
import com.example.ui.viewmodel.NotesViewModel
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: String?,
    viewModel: NotesViewModel,
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var loadedNote by remember(noteId) { mutableStateOf<Note?>(null) }
    var isLoading by remember(noteId) { mutableStateOf(noteId != null) }
    var isSaving by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var colorKey by remember { mutableStateOf(NoteColorPalette.PAPER.key) }
    var pinned by remember { mutableStateOf(false) }
    var archived by remember { mutableStateOf(false) }
    val tags = remember { mutableStateListOf<String>() }
    var tagInput by remember { mutableStateOf("") }
    var isPreviewMode by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var hasInitialized by remember(noteId) { mutableStateOf(noteId == null) }

    LaunchedEffect(noteId) {
        if (noteId != null) {
            isLoading = true
            val fetched = viewModel.getNoteById(noteId)
            if (fetched != null) {
                loadedNote = fetched
                title = fetched.title
                content = fetched.content
                colorKey = fetched.colorKey
                pinned = fetched.pinned
                archived = fetched.archived
                tags.clear()
                tags.addAll(fetched.tags)
            }
            isLoading = false
            hasInitialized = true
        }
    }

    val selectedPalette = NoteColorPalette.fromKey(colorKey)
    val surfaceColor = selectedPalette.containerColor(isDarkTheme)

    val isDirty = remember(title, content, colorKey, pinned, archived, tags.toList(), loadedNote, hasInitialized) {
        if (!hasInitialized) return@remember false
        val orig = loadedNote
        if (orig == null) {
            title.isNotBlank() || content.isNotBlank()
        } else {
            title != orig.title ||
                content != orig.content ||
                colorKey != orig.colorKey ||
                pinned != orig.pinned ||
                archived != orig.archived ||
                tags.toList() != orig.tags
        }
    }

    fun handleSaveAndExit() {
        if (isSaving) return
        val hasText = title.isNotBlank() || content.isNotBlank()
        if (!hasText) {
            onNavigateBack()
            return
        }
        if (!isDirty && loadedNote != null) {
            onNavigateBack()
            return
        }
        scope.launch {
            isSaving = true
            val result = viewModel.saveNote(
                existingNoteId = noteId,
                title = title,
                content = content,
                colorKey = colorKey,
                pinned = pinned,
                archived = archived,
                tags = tags.toList(),
            )
            isSaving = false
            if (result.isSuccess) {
                onNavigateBack()
            } else {
                snackbarHostState.showSnackbar(
                    result.exceptionOrNull()?.localizedMessage ?: "Failed to save note"
                )
            }
        }
    }

    BackHandler(enabled = !isSaving) {
        handleSaveAndExit()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = surfaceColor,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surfaceColor,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { handleSaveAndExit() },
                        modifier = Modifier.testTag("editor_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                        )
                    }
                },
                title = {
                    Text(
                        text = if (isPreviewMode) "Preview" else if (noteId == null) "New Note" else "Edit Note",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                actions = {
                    IconButton(
                        onClick = { isPreviewMode = !isPreviewMode },
                        modifier = Modifier.testTag("toggle_preview_button"),
                    ) {
                        Icon(
                            imageVector = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                            contentDescription = stringResource(R.string.cd_toggle_preview),
                            tint = if (isPreviewMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    IconButton(
                        onClick = {
                            pinned = !pinned
                            if (pinned) archived = false
                        },
                        modifier = Modifier.testTag("editor_pin_button"),
                    ) {
                        Icon(
                            imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(R.string.cd_pin_note),
                            tint = if (pinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    if (noteId != null) {
                        IconButton(
                            onClick = {
                                archived = !archived
                                if (archived) pinned = false
                            },
                            modifier = Modifier.testTag("editor_archive_button"),
                        ) {
                            Icon(
                                imageVector = if (archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = stringResource(R.string.cd_archive_note),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                if (title.isNotBlank()) append("# $title\n\n")
                                append(content)
                            }.trim()
                            if (shareText.isNotEmpty()) {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "NoteCraft Note" })
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Markdown"))
                            }
                        },
                        modifier = Modifier.testTag("editor_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share_note),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (noteId != null) {
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("editor_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_note),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    TextButton(
                        onClick = { handleSaveAndExit() },
                        enabled = !isSaving && (title.isNotBlank() || content.isNotBlank()),
                        modifier = Modifier.testTag("save_note_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Save")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surfaceColor),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (!isPreviewMode) {
                        MarkdownToolbar(
                            onInsertSnippet = { snippet ->
                                content = if (content.isEmpty() || content.endsWith("\n")) {
                                    content + snippet
                                } else {
                                    "$content\n$snippet"
                                }
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val wordCount = remember(title, content) {
                            val combined = "$title $content".trim()
                            if (combined.isEmpty()) 0 else combined.split(Regex("\\s+")).size
                        }
                        Text(
                            text = "$wordCount words • ${content.length} chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = loadedNote?.let {
                                "Edited ${formatRelativeTimestamp(it.updatedAt ?: it.createdAt ?: Timestamp.now())}"
                            } ?: "Draft",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Color tint selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NoteColorPalette.entries.forEach { palette ->
                            val selected = palette.key == colorKey
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = CircleShape,
                                    )
                                    .clickable { colorKey = palette.key }
                                    .testTag("color_swatch_${palette.key.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = palette.label,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (isPreviewMode) {
                        Text(
                            text = title.ifBlank { "Untitled Note" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        MarkdownPreview(
                            markdown = content,
                            onToggleChecklistLine = { lineIndex ->
                                val lines = content.lines().toMutableList()
                                if (lineIndex in lines.indices) {
                                    val line = lines[lineIndex]
                                    lines[lineIndex] = when {
                                        line.trimStart().startsWith("- [ ] ") ->
                                            line.replaceFirst("- [ ] ", "- [x] ")
                                        line.trimStart().startsWith("- [x] ") ->
                                            line.replaceFirst("- [x] ", "- [ ] ")
                                        line.trimStart().startsWith("- [X] ") ->
                                            line.replaceFirst("- [X] ", "- [ ] ")
                                        else -> line
                                    }
                                    content = lines.joinToString("\n")
                                }
                            },
                        )
                    } else {
                        // Title field
                        BasicTextField(
                            value = title,
                            onValueChange = { if (it.length <= Note.MAX_TITLE_LENGTH) title = it },
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("note_title_input"),
                            decorationBox = { innerTextField ->
                                if (title.isEmpty()) {
                                    Text(
                                        text = "Note title",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    )
                                }
                                innerTextField()
                            },
                        )

                        // Tags section
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (tags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    tags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clickable { tags.remove(tag) }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Remove tag $tag",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (tags.size < Note.MAX_TAGS) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = tagInput,
                                        onValueChange = {
                                            if (it.length <= Note.MAX_TAG_LENGTH) tagInput = it
                                        },
                                        placeholder = {
                                            Text(
                                                text = "Add tag (e.g. release, ideas)",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                val clean = tagInput.trim().lowercase().removePrefix("#")
                                                if (clean.isNotEmpty() && !tags.contains(clean)) {
                                                    tags.add(clean)
                                                }
                                                tagInput = ""
                                            }
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("tag_input"),
                                    )
                                    IconButton(
                                        onClick = {
                                            val clean = tagInput.trim().lowercase().removePrefix("#")
                                            if (clean.isNotEmpty() && !tags.contains(clean)) {
                                                tags.add(clean)
                                            }
                                            tagInput = ""
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("add_tag_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = "Add tag",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Body text field
                        BasicTextField(
                            value = content,
                            onValueChange = { if (it.length <= Note.MAX_CONTENT_LENGTH) content = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .testTag("note_content_input"),
                            decorationBox = { innerTextField ->
                                if (content.isEmpty()) {
                                    Text(
                                        text = "Start writing in plain text or Markdown...\n\nTip: Use # for headings, - [ ] for checklists, and ``` for code snippets.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    )
                                }
                                innerTextField()
                            },
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog && noteId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete note?") },
            text = { Text("This note will be permanently removed from your cloud workspace.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteNote(noteId, onDeleted = onNavigateBack)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun MarkdownToolbar(
    onInsertSnippet: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolbarChip(icon = Icons.Outlined.Title, label = "H1") { onInsertSnippet("# ") }
        ToolbarChip(icon = Icons.Outlined.Title, label = "H2") { onInsertSnippet("## ") }
        ToolbarChip(icon = Icons.Outlined.CheckBox, label = "Task") { onInsertSnippet("- [ ] ") }
        ToolbarChip(icon = Icons.AutoMirrored.Outlined.FormatListBulleted, label = "List") { onInsertSnippet("- ") }
        ToolbarChip(icon = Icons.Outlined.FormatQuote, label = "Quote") { onInsertSnippet("> ") }
        ToolbarChip(icon = Icons.Outlined.Code, label = "Code") { onInsertSnippet("```\n\n```") }
    }
}

@Composable
private fun ToolbarChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
