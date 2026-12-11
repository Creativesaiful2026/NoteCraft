package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.auth.signOut
import com.example.data.github.GitHubReleaseDto
import com.example.data.model.Note
import com.example.data.preferences.ThemePreference
import com.example.ui.components.NoteCard
import com.example.ui.state.UiState
import com.example.ui.viewmodel.NotesFilterTab
import com.example.ui.viewmodel.NotesViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesHomeScreen(
    viewModel: NotesViewModel,
    isDarkTheme: Boolean,
    onCreateNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenReleases: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.workspaceState.collectAsStateWithLifecycle()
    val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAccountSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNote,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.new_note)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("new_note_fab"),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            WorkspaceHeader(
                isGridLayout = state.isGridLayout,
                hasUpdateAvailable = availableUpdate != null,
                onToggleLayout = viewModel::toggleLayoutMode,
                onOpenReleases = onOpenReleases,
                onOpenAccount = { showAccountSheet = true },
            )

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_notes_hint),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    AnimatedVisibility(visible = state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("search_notes_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(NotesFilterTab.entries) { tab ->
                    val countSuffix = when (tab) {
                        NotesFilterTab.ALL -> if (state.totalActiveCount > 0) " (${state.totalActiveCount})" else ""
                        NotesFilterTab.ARCHIVE -> if (state.totalArchivedCount > 0) " (${state.totalArchivedCount})" else ""
                        NotesFilterTab.PINNED -> ""
                    }
                    FilterChip(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = {
                            Text(
                                text = "${tab.label}$countSuffix",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("filter_tab_${tab.name.lowercase()}"),
                    )
                }

                if (state.activeTab != NotesFilterTab.ARCHIVE) {
                    items(state.availableTags) { tag ->
                        FilterChip(
                            selected = state.selectedTag == tag,
                            onClick = { viewModel.toggleTagFilter(tag) },
                            label = {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedVisibility(visible = availableUpdate != null) {
                availableUpdate?.let { release ->
                    UpdateAvailableBanner(
                        release = release,
                        onDownload = {
                            val apkUrl = release.assets.firstOrNull {
                                it.name.endsWith(".apk", ignoreCase = true)
                            }?.browserDownloadUrl ?: release.htmlUrl
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                        },
                        onViewDetails = onOpenReleases,
                        onDismiss = viewModel::dismissUpdateBanner,
                    )
                }
            }

            when (val notesState = state.notesState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.widthIn(max = 460.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Sync interrupted",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = notesState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    if (state.filteredNotes.isEmpty()) {
                        EmptyNotesPlaceholder(
                            activeTab = state.activeTab,
                            hasActiveFilter = state.searchQuery.isNotBlank() || state.selectedTag != null,
                            onClearFilters = viewModel::clearFilters,
                            onCreateNote = onCreateNote,
                        )
                    } else {
                        NotesCollectionContent(
                            pinnedNotes = state.pinnedNotes,
                            unpinnedNotes = state.unpinnedNotes,
                            allFilteredNotes = state.filteredNotes,
                            showPinnedSplit = state.activeTab == NotesFilterTab.ALL &&
                                state.pinnedNotes.isNotEmpty() &&
                                state.unpinnedNotes.isNotEmpty(),
                            isGridLayout = state.isGridLayout,
                            isDarkTheme = isDarkTheme,
                            onOpenNote = onOpenNote,
                            onTogglePin = viewModel::togglePin,
                            onToggleArchive = viewModel::toggleArchive,
                        )
                    }
                }
            }
        }
    }

    if (showAccountSheet) {
        AccountAndSettingsSheet(
            themePreference = themePref,
            onSelectTheme = viewModel::setThemePreference,
            onOpenReleases = {
                showAccountSheet = false
                onOpenReleases()
            },
            onDismiss = { showAccountSheet = false },
        )
    }
}

@Composable
private fun WorkspaceHeader(
    isGridLayout: Boolean,
    hasUpdateAvailable: Boolean,
    onToggleLayout: () -> Unit,
    onOpenReleases: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            val badgeContainer = if (hasUpdateAvailable) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
            val badgeContent = if (hasUpdateAvailable) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            }
            Surface(
                onClick = onOpenReleases,
                shape = CircleShape,
                color = badgeContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.testTag("version_badge_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NewReleases,
                        contentDescription = stringResource(R.string.cd_releases),
                        tint = badgeContent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (hasUpdateAvailable) {
                            "v${BuildConfig.VERSION_NAME} • Update"
                        } else {
                            "v${BuildConfig.VERSION_NAME}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeContent,
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleLayout,
                modifier = Modifier.testTag("toggle_layout_button"),
            ) {
                Icon(
                    imageVector = if (isGridLayout) {
                        Icons.AutoMirrored.Outlined.ViewList
                    } else {
                        Icons.Outlined.GridView
                    },
                    contentDescription = stringResource(R.string.cd_toggle_view),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onOpenAccount,
                modifier = Modifier.testTag("account_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = stringResource(R.string.cd_account),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesCollectionContent(
    pinnedNotes: List<Note>,
    unpinnedNotes: List<Note>,
    allFilteredNotes: List<Note>,
    showPinnedSplit: Boolean,
    isGridLayout: Boolean,
    isDarkTheme: Boolean,
    onOpenNote: (String) -> Unit,
    onTogglePin: (Note) -> Unit,
    onToggleArchive: (Note) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            !isGridLayout -> 1
            maxWidth >= 840.dp -> 3
            else -> 2
        }

        if (columns == 1) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showPinnedSplit) {
                    item(key = "header_pinned") {
                        SectionEyebrow("PINNED")
                    }
                    items(pinnedNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isDarkTheme = isDarkTheme,
                            onClick = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                        )
                    }
                    item(key = "header_others") {
                        SectionEyebrow("OTHERS", modifier = Modifier.padding(top = 8.dp))
                    }
                    items(unpinnedNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isDarkTheme = isDarkTheme,
                            onClick = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                        )
                    }
                } else {
                    items(allFilteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isDarkTheme = isDarkTheme,
                            onClick = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                        )
                    }
                }
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 96.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
            ) {
                if (showPinnedSplit) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "grid_header_pinned") {
                        SectionEyebrow("PINNED")
                    }
                    items(pinnedNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isDarkTheme = isDarkTheme,
                            onClick = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                        )
                    }
                    item(span = StaggeredGridItemSpan.FullLine, key = "grid_header_others") {
                        SectionEyebrow("OTHERS", modifier = Modifier.padding(top = 8.dp))
                    }
                    items(unpinnedNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isDarkTheme = isDarkTheme,
                            onClick = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                        )
                    }
                } else {
                    items(allFilteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isDarkTheme = isDarkTheme,
                            onClick = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionEyebrow(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun EmptyNotesPlaceholder(
    activeTab: NotesFilterTab,
    hasActiveFilter: Boolean,
    onClearFilters: () -> Unit,
    onCreateNote: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_notes),
                contentDescription = stringResource(R.string.cd_empty_notes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )

            val (title, subtitle) = when {
                hasActiveFilter -> stringResource(R.string.empty_search_title) to
                    stringResource(R.string.empty_search_subtitle)
                activeTab == NotesFilterTab.ARCHIVE -> stringResource(R.string.empty_archive_title) to
                    stringResource(R.string.empty_archive_subtitle)
                else -> stringResource(R.string.empty_notes_title) to
                    stringResource(R.string.empty_notes_subtitle)
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (hasActiveFilter) {
                OutlinedButton(
                    onClick = onClearFilters,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Clear filters")
                }
            } else if (activeTab != NotesFilterTab.ARCHIVE) {
                Button(
                    onClick = onCreateNote,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_create_note_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create First Note")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountAndSettingsSheet(
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    onOpenReleases: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val user = remember { Firebase.auth.currentUser }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (user?.displayName?.firstOrNull()
                            ?: user?.email?.firstOrNull()
                            ?: 'N').uppercaseChar().toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column {
                    Text(
                        text = user?.displayName ?: "NoteCraft Writer",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = user?.email ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemePreference.entries.forEachIndexed { index, pref ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemePreference.entries.size,
                            ),
                            selected = themePreference == pref,
                            onClick = { onSelectTheme(pref) },
                        ) {
                            Text(
                                text = pref.label,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenReleases,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_open_releases_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Outlined.NewReleases, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("GitHub Releases & App Version (v${BuildConfig.VERSION_NAME})")
            }

            TextButton(
                onClick = {
                    onDismiss()
                    signOut(credentialManager = credentialManager, scope = scope)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sign_out),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun UpdateAvailableBanner(
    release: GitHubReleaseDto,
    onDownload: () -> Unit,
    onViewDetails: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("update_available_banner"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Update ${release.tagName} available",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss update notice",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onDownload,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("banner_download_update_button"),
                ) {
                    Text(
                        text = "Download APK",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                TextButton(
                    onClick = onViewDetails,
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(
                        text = "Release notes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}
