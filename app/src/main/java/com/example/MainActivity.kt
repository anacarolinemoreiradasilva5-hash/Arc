package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.ArqAiRepository
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.ProjectRepository
import com.example.model.ViewportTheme
import com.example.ui.StudioViewModel
import com.example.ui.screens.ProjectHubScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.ArqStudioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            ArqStudioTheme(darkTheme = true) {
                ArqStudioRoot()
            }
        }
    }
}

@Composable
private fun ArqStudioRoot() {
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
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedStudioApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: user.email ?: "Arquiteto"
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioApp(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(
                    projectRepo = ProjectRepository(db),
                    aiRepo = ArqAiRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()

    ArqStudioTheme(darkTheme = activeProject?.viewportTheme != ViewportTheme.BLUEPRINT_LIGHT) {
        if (activeProject == null) {
            ProjectHubScreen(
                projectsState = projectsState,
                userDisplayName = userDisplayName,
                onOpenProject = viewModel::openProject,
                onCreateProject = viewModel::createAndOpenProject,
                onDuplicateProject = viewModel::duplicateProject,
                onDeleteProject = viewModel::deleteProject,
                onSignOut = {
                    signOutUser(credentialManager, scope)
                }
            )
        } else {
            StudioScreen(
                viewModel = viewModel,
                onBackToHub = viewModel::closeProject
            )
        }
    }
}
