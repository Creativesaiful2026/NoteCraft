package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.data.github.GitHubReleaseRepository
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.ThemePreference
import com.example.data.repository.NotesRepository
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.NotesHomeScreen
import com.example.ui.screens.ReleasesScreen
import com.example.ui.theme.NoteCraftTheme
import com.example.ui.viewmodel.NotesViewModel
import com.example.ui.viewmodel.ReleasesViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "notes_home"
    const val EDITOR = "note_editor"
    const val EDITOR_WITH_ARG = "note_editor?noteId={noteId}"
    const val RELEASES = "releases"

    fun editorRoute(noteId: String? = null): String =
        if (noteId.isNullOrBlank()) EDITOR else "$EDITOR?noteId=$noteId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsRepo = remember { AppPreferencesRepository(applicationContext) }
            val themePref by prefsRepo.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.SYSTEM
            )
            val isDarkTheme = when (themePref) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            NoteCraftTheme(darkTheme = isDarkTheme) {
                AppContent(
                    prefsRepo = prefsRepo,
                    isDarkTheme = isDarkTheme,
                )
            }
        }
    }
}

@Composable
fun AppContent(
    prefsRepo: AppPreferencesRepository,
    isDarkTheme: Boolean,
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedNavHost(
                currentUserId = uid,
                prefsRepo = prefsRepo,
                isDarkTheme = isDarkTheme,
            )
        }
    }
}

@Composable
private fun AuthenticatedNavHost(
    currentUserId: String,
    prefsRepo: AppPreferencesRepository,
    isDarkTheme: Boolean,
) {
    val navController = rememberNavController()

    val notesViewModel: NotesViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NotesViewModel(
                    repository = NotesRepository(db),
                    prefsRepository = prefsRepo,
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val releasesViewModel: ReleasesViewModel = viewModel(
        key = "releases_$currentUserId",
        factory = viewModelFactory {
            initializer {
                ReleasesViewModel(
                    gitHubRepository = GitHubReleaseRepository(),
                    prefsRepository = prefsRepo,
                )
            }
        },
    )

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
    ) {
        composable(Routes.HOME) {
            NotesHomeScreen(
                viewModel = notesViewModel,
                isDarkTheme = isDarkTheme,
                onCreateNote = {
                    navController.navigate(Routes.editorRoute(null))
                },
                onOpenNote = { noteId ->
                    navController.navigate(Routes.editorRoute(noteId))
                },
                onOpenReleases = {
                    navController.navigate(Routes.RELEASES)
                },
            )
        }

        composable(
            route = Routes.EDITOR_WITH_ARG,
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            NoteEditorScreen(
                noteId = noteId,
                viewModel = notesViewModel,
                isDarkTheme = isDarkTheme,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(Routes.RELEASES) {
            ReleasesScreen(
                viewModel = releasesViewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
