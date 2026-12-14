package com.example.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.BrainBiteContainer
import com.example.firebase.signOut
import com.example.model.ThemePreference
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateReviewerScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.ReviewerResultsScreen
import com.example.ui.screens.SavedReviewersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BrainBiteTheme
import com.example.viewmodel.AppPreferencesViewModel
import com.example.viewmodel.HomeDashboardViewModel
import com.example.viewmodel.SavedReviewersViewModel
import com.example.viewmodel.StudyWorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private data class TopLevelNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelNavItem(
        route = BrainBiteRoutes.ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelNavItem(
        route = BrainBiteRoutes.ROUTE_SAVED_REVIEWERS,
        labelRes = R.string.nav_reviewers,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        testTag = "nav_reviewers"
    ),
    TopLevelNavItem(
        route = BrainBiteRoutes.ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun BrainBiteApp(container: BrainBiteContainer) {
    val preferencesViewModel: AppPreferencesViewModel = viewModel(
        factory = AppPreferencesViewModel.Factory(container.userPreferencesRepository)
    )
    val onboardingCompleted by preferencesViewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val preferredLanguage by preferencesViewModel.preferredLanguage.collectAsStateWithLifecycle()
    val themePreference by preferencesViewModel.themePreference.collectAsStateWithLifecycle()

    val isDarkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    BrainBiteTheme(darkTheme = isDarkTheme) {
        val activeUser = currentUser
        if (activeUser == null) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else if (onboardingCompleted == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            key(activeUser.uid) {
                AuthenticatedBrainBiteContent(
                    container = container,
                    currentUser = activeUser,
                    onboardingCompleted = onboardingCompleted == true,
                    preferredLanguage = preferredLanguage,
                    themePreference = themePreference,
                    preferencesViewModel = preferencesViewModel
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedBrainBiteContent(
    container: BrainBiteContainer,
    currentUser: FirebaseUser,
    onboardingCompleted: Boolean,
    preferredLanguage: com.example.model.StudyLanguage,
    themePreference: ThemePreference,
    preferencesViewModel: AppPreferencesViewModel
) {
    val uid = currentUser.uid
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val startDestination = if (onboardingCompleted) {
        BrainBiteRoutes.ROUTE_HOME
    } else {
        BrainBiteRoutes.ROUTE_ONBOARDING
    }

    val navController = rememberNavController()
    val homeViewModel: HomeDashboardViewModel = viewModel(
        key = "home_$uid",
        factory = HomeDashboardViewModel.Factory(container.studyRepository, uid)
    )
    val workspaceViewModel: StudyWorkspaceViewModel = viewModel(
        key = "workspace_$uid",
        factory = StudyWorkspaceViewModel.Factory(container.studyRepository, uid)
    )
    val savedViewModel: SavedReviewersViewModel = viewModel(
        key = "saved_$uid",
        factory = SavedReviewersViewModel.Factory(container.studyRepository, uid)
    )

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val formState by workspaceViewModel.formState.collectAsStateWithLifecycle()
    val generationState by workspaceViewModel.generationState.collectAsStateWithLifecycle()
    val activeSession by workspaceViewModel.activeSession.collectAsStateWithLifecycle()
    val savedState by savedViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val activeError = homeState.errorMessage ?: savedState.errorMessage
    LaunchedEffect(activeError) {
        if (!activeError.isNullOrBlank()) {
            snackbarHostState.showSnackbar(activeError)
            savedViewModel.clearErrorMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showTopLevelNav = currentDestination?.route in topLevelDestinations.map { it.route }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openCreateReviewer: () -> Unit = {
        workspaceViewModel.syncDefaultLanguage(preferredLanguage)
        workspaceViewModel.resetGenerationState()
        navController.navigate(BrainBiteRoutes.ROUTE_CREATE_REVIEWER)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar {
                        topLevelDestinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail {
                        topLevelDestinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(BrainBiteRoutes.ROUTE_ONBOARDING) {
                        OnboardingScreen(
                            onGetStarted = {
                                preferencesViewModel.completeOnboarding()
                                navController.navigate(BrainBiteRoutes.ROUTE_HOME) {
                                    popUpTo(BrainBiteRoutes.ROUTE_ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(BrainBiteRoutes.ROUTE_HOME) {
                        HomeDashboardScreen(
                            uiState = homeState,
                            onCreateReviewerClick = openCreateReviewer,
                            onOpenReviewer = { reviewerId ->
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                                navController.navigate(BrainBiteRoutes.reviewerResultsRoute(reviewerId))
                            },
                            onQuickFlashcards = { reviewerId ->
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                                navController.navigate(BrainBiteRoutes.flashcardsRoute(reviewerId))
                            },
                            onQuickQuiz = { reviewerId ->
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                                navController.navigate(BrainBiteRoutes.quizRoute(reviewerId))
                            },
                            onViewAllReviewers = {
                                navigateTopLevel(BrainBiteRoutes.ROUTE_SAVED_REVIEWERS)
                            },
                            onTrySampleDemo = {
                                workspaceViewModel.syncDefaultLanguage(preferredLanguage)
                                workspaceViewModel.loadSampleDemoReviewer {
                                    navController.navigate(BrainBiteRoutes.reviewerResultsRoute())
                                }
                            }
                        )
                    }

                    composable(BrainBiteRoutes.ROUTE_SAVED_REVIEWERS) {
                        SavedReviewersScreen(
                            uiState = savedState,
                            onSearchQueryChange = savedViewModel::updateSearchQuery,
                            onLanguageFilterSelect = savedViewModel::selectLanguageFilter,
                            onCreateReviewerClick = openCreateReviewer,
                            onOpenReviewer = { reviewerId ->
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                                navController.navigate(BrainBiteRoutes.reviewerResultsRoute(reviewerId))
                            },
                            onOpenFlashcards = { reviewerId ->
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                                navController.navigate(BrainBiteRoutes.flashcardsRoute(reviewerId))
                            },
                            onRetakeQuiz = { reviewerId ->
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                                navController.navigate(BrainBiteRoutes.quizRoute(reviewerId))
                            },
                            onDeleteReviewer = savedViewModel::deleteReviewer
                        )
                    }

                    composable(BrainBiteRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            preferredLanguage = preferredLanguage,
                            themePreference = themePreference,
                            userDisplayName = currentUser.displayName,
                            userEmail = currentUser.email,
                            onSelectLanguage = preferencesViewModel::setPreferredLanguage,
                            onSelectTheme = preferencesViewModel::setThemePreference,
                            onClearStudyHistory = savedViewModel::clearAllHistory,
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }

                    composable(BrainBiteRoutes.ROUTE_CREATE_REVIEWER) {
                        CreateReviewerScreen(
                            formState = formState,
                            generationState = generationState,
                            onBack = { navController.popBackStack() },
                            onTitleChange = workspaceViewModel::updateLessonTitle,
                            onSubjectChange = workspaceViewModel::updateSubject,
                            onNotesChange = workspaceViewModel::updateNotes,
                            onImportDocument = workspaceViewModel::applyImportedDocument,
                            onRemovePdfNote = workspaceViewModel::removePdfNote,
                            onAddPhotoNote = workspaceViewModel::addPhotoNote,
                            onRemovePhotoNote = workspaceViewModel::removePhotoNote,
                            onLanguageSelect = workspaceViewModel::updateLanguage,
                            onDifficultySelect = workspaceViewModel::updateDifficulty,
                            onFillSampleNotes = workspaceViewModel::fillSampleNotesForDemo,
                            onGenerateClick = {
                                workspaceViewModel.generateReviewer {
                                    navController.navigate(BrainBiteRoutes.reviewerResultsRoute())
                                }
                            },
                            onOpenSampleDemo = {
                                workspaceViewModel.loadSampleDemoReviewer {
                                    navController.navigate(BrainBiteRoutes.reviewerResultsRoute())
                                }
                            }
                        )
                    }

                    composable(
                        route = "${BrainBiteRoutes.ROUTE_REVIEWER_RESULTS}/{reviewerId}",
                        arguments = listOf(navArgument("reviewerId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val reviewerId = backStackEntry.arguments?.getString("reviewerId")
                            ?: BrainBiteRoutes.DRAFT_REVIEWER_ID
                        LaunchedEffect(reviewerId) {
                            if (reviewerId != BrainBiteRoutes.DRAFT_REVIEWER_ID) {
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                            }
                        }
                        ReviewerResultsScreen(
                            session = activeSession,
                            generationState = generationState,
                            onBack = { navController.popBackStack() },
                            onSaveReviewer = workspaceViewModel::saveActiveReviewer,
                            onOpenFlashcards = {
                                val id = activeSession?.savedId ?: BrainBiteRoutes.DRAFT_REVIEWER_ID
                                navController.navigate(BrainBiteRoutes.flashcardsRoute(id))
                            },
                            onStartQuiz = {
                                val id = activeSession?.savedId ?: BrainBiteRoutes.DRAFT_REVIEWER_ID
                                navController.navigate(BrainBiteRoutes.quizRoute(id))
                            },
                            onRegenerate = {
                                workspaceViewModel.regenerateActiveReviewer(null)
                            },
                            onChangeLanguage = { newLang ->
                                workspaceViewModel.regenerateActiveReviewer(newLang)
                            },
                            onGenerateMoreFlashcards = workspaceViewModel::generateMoreFlashcards,
                            onClearActionMessage = workspaceViewModel::clearActionMessage
                        )
                    }

                    composable(
                        route = "${BrainBiteRoutes.ROUTE_FLASHCARDS}/{reviewerId}",
                        arguments = listOf(navArgument("reviewerId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val reviewerId = backStackEntry.arguments?.getString("reviewerId")
                            ?: BrainBiteRoutes.DRAFT_REVIEWER_ID
                        LaunchedEffect(reviewerId) {
                            if (reviewerId != BrainBiteRoutes.DRAFT_REVIEWER_ID) {
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                            }
                        }
                        FlashcardsScreen(
                            lessonTitle = activeSession?.reviewer?.lessonTitle ?: "Flashcards",
                            flashcards = activeSession?.reviewer?.flashcards.orEmpty(),
                            onBack = { navController.popBackStack() },
                            onMarkCardStatus = workspaceViewModel::updateFlashcardStatus
                        )
                    }

                    composable(
                        route = "${BrainBiteRoutes.ROUTE_QUIZ}/{reviewerId}",
                        arguments = listOf(navArgument("reviewerId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val reviewerId = backStackEntry.arguments?.getString("reviewerId")
                            ?: BrainBiteRoutes.DRAFT_REVIEWER_ID
                        LaunchedEffect(reviewerId) {
                            if (reviewerId != BrainBiteRoutes.DRAFT_REVIEWER_ID) {
                                workspaceViewModel.loadSavedReviewer(reviewerId)
                            }
                        }
                        QuizScreen(
                            lessonTitle = activeSession?.reviewer?.lessonTitle ?: "Practice Quiz",
                            questions = activeSession?.reviewer?.quizQuestions.orEmpty(),
                            onBack = { navController.popBackStack() },
                            onQuizCompleted = workspaceViewModel::recordQuizCompletion
                        )
                    }
                }
            }
        }
    }
}
