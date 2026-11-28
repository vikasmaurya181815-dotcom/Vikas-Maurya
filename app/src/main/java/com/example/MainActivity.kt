package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AccessControl
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.PreferencesStore
import com.example.data.PortalRole
import com.example.data.SchoolRepository
import com.example.ui.PortalSession
import com.example.ui.SchoolViewModel
import com.example.ui.admin.AdminPortalScreen
import com.example.ui.components.PortalLoginDialog
import com.example.ui.components.UnauthorizedAccessScreen
import com.example.ui.publicsite.PublicWebsiteScreen
import com.example.ui.staff.StaffPortalScreen
import com.example.ui.student.StudentParentPortalScreen
import com.example.ui.theme.SchoolPortalTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SchoolPortalAppRoot()
        }
    }
}

@Composable
fun SchoolPortalAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val language by prefsStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val darkMode by prefsStore.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var pendingRole by remember { mutableStateOf(PortalRole.ADMIN) }
    var showLoginDialog by remember { mutableStateOf(false) }

    // Silent auto sign-in check on cold start (single GetGoogleIdOption per request)
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val toggleLanguage: () -> Unit = {
        val next = if (language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        scope.launch { prefsStore.setLanguage(next) }
    }
    val toggleDarkMode: () -> Unit = {
        scope.launch { prefsStore.setDarkMode(!darkMode) }
    }

    CompositionLocalProvider(LocalAppLanguage provides language) {
        SchoolPortalTheme(darkTheme = darkMode) {
            val user = currentUser
            when {
                user == null -> {
                    // Unauthenticated Public Website — ZERO Firestore queries or listeners attach here!
                    PublicWebsiteScreen(
                        publicContent = emptyList(),
                        notices = emptyList(),
                        feeStructures = emptyList(),
                        facultyList = emptyList(),
                        darkMode = darkMode,
                        signedIn = false,
                        onToggleDarkMode = toggleDarkMode,
                        onToggleLanguage = toggleLanguage,
                        onOpenPortalLogin = { role ->
                            pendingRole = role
                            showLoginDialog = true
                        }
                    )

                    if (showLoginDialog) {
                        PortalLoginDialog(
                            initialRole = pendingRole,
                            schoolSessionConnected = false,
                            onDismiss = { showLoginDialog = false },
                            onAdminGoogleAuthenticated = { showLoginDialog = false }
                        )
                    }
                }

                !AccessControl.isAuthorizedAdminEmail(user.email) -> {
                    // Unknown Google account — ZERO ViewModel & ZERO Firestore listeners!
                    UnauthorizedAccessScreen(
                        signedInEmail = user.email.orEmpty(),
                        darkMode = darkMode,
                        onToggleDarkMode = toggleDarkMode,
                        onToggleLanguage = toggleLanguage,
                        onSignOut = { signOutUser(credentialManager, scope) }
                    )
                }

                else -> {
                    // Authorized school account strictly keyed by user.uid so account switch disposes listeners cleanly
                    key(user.uid) {
                        AuthenticatedPortalHost(
                            uid = user.uid,
                            displayName = user.displayName ?: "Principal Admin",
                            email = user.email.orEmpty(),
                            requestedRole = pendingRole,
                            darkMode = darkMode,
                            onToggleDarkMode = toggleDarkMode,
                            onToggleLanguage = toggleLanguage,
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedPortalHost(
    uid: String,
    displayName: String,
    email: String,
    requestedRole: PortalRole,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val initialSession = remember(uid, requestedRole) {
        if (requestedRole == PortalRole.ADMIN) PortalSession.Admin else PortalSession.PublicSite
    }
    var showLoginDialog by remember(uid) { mutableStateOf(requestedRole != PortalRole.ADMIN) }
    var loginDialogRole by remember(uid) { mutableStateOf(requestedRole) }

    val viewModel: SchoolViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SchoolViewModel(
                    repository = SchoolRepository(db),
                    currentUserId = uid,
                    userDisplayName = displayName,
                    userEmail = email,
                    initialSession = initialSession
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (uiState.portalSession) {
        is PortalSession.PublicSite -> {
            PublicWebsiteScreen(
                publicContent = uiState.publicContent,
                notices = uiState.notices,
                feeStructures = uiState.feeStructures,
                facultyList = uiState.staff,
                darkMode = darkMode,
                signedIn = true,
                onToggleDarkMode = onToggleDarkMode,
                onToggleLanguage = onToggleLanguage,
                onOpenPortalLogin = { role ->
                    loginDialogRole = role
                    showLoginDialog = true
                },
                onReturnToPortal = null,
                onSubmitAdmission = { app -> viewModel.submitAdmission(app) },
                onSignOut = onSignOut
            )
        }

        is PortalSession.Admin -> {
            AdminPortalScreen(
                uiState = uiState,
                viewModel = viewModel,
                darkMode = darkMode,
                onToggleDarkMode = onToggleDarkMode,
                onToggleLanguage = onToggleLanguage,
                onOpenPortalLogin = { role ->
                    loginDialogRole = role
                    showLoginDialog = true
                },
                onSignOut = onSignOut
            )
        }

        is PortalSession.Staff -> {
            StaffPortalScreen(
                uiState = uiState,
                viewModel = viewModel,
                darkMode = darkMode,
                onToggleDarkMode = onToggleDarkMode,
                onToggleLanguage = onToggleLanguage,
                onSignOut = { viewModel.exitSubPortal() }
            )
        }

        is PortalSession.StudentParent -> {
            StudentParentPortalScreen(
                uiState = uiState,
                viewModel = viewModel,
                darkMode = darkMode,
                onToggleDarkMode = onToggleDarkMode,
                onToggleLanguage = onToggleLanguage,
                onSignOut = { viewModel.exitSubPortal() }
            )
        }
    }

    if (showLoginDialog) {
        PortalLoginDialog(
            initialRole = loginDialogRole,
            schoolSessionConnected = true,
            connectedAdminEmail = email,
            onDismiss = { showLoginDialog = false },
            onAdminGoogleAuthenticated = { showLoginDialog = false },
            onContinueAsAdmin = { viewModel.enterAdminPortal() },
            onStaffLogin = { staffId, password ->
                viewModel.authenticateStaff(staffId, password)
            },
            onFindLinkedStudents = { mobile ->
                viewModel.findLinkedStudentsForMobile(mobile)
            },
            onCompleteParentLogin = { mobile ->
                viewModel.completeParentPhoneLogin(mobile)
            }
        )
    }
}
