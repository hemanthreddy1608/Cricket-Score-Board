package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOutFromGoogle
import com.example.data.MatchRepository
import com.example.model.MatchStatus
import com.example.model.UiState
import com.example.ui.MatchViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LiveScoreboardScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.NewMatchSheet
import com.example.ui.screens.ScorecardScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.CricketBoardTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val MATCHES = "matches"
    const val LIVE = "live"
    const val STATS = "stats"
    const val SCORECARD = "scorecard/{matchId}"
    fun scorecard(matchId: String) = "scorecard/$matchId"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TOP_DESTINATIONS = listOf(
    NavDestination(
        route = Routes.MATCHES,
        labelRes = R.string.tab_matches,
        selectedIcon = Icons.Rounded.FormatListBulleted,
        unselectedIcon = Icons.Outlined.FormatListBulleted,
        testTag = "nav_matches",
    ),
    NavDestination(
        route = Routes.LIVE,
        labelRes = R.string.tab_live,
        selectedIcon = Icons.Rounded.SportsCricket,
        unselectedIcon = Icons.Outlined.SportsCricket,
        testTag = "nav_live",
    ),
    NavDestination(
        route = Routes.STATS,
        labelRes = R.string.tab_stats,
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_stats",
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CricketBoardTheme {
                CricketBoardRoot()
            }
        }
    }
}

@Composable
private fun CricketBoardRoot() {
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
        key(user.uid) {
            AuthenticatedCricketApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
            )
        }
    }
}

@Composable
private fun AuthenticatedCricketApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MatchViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MatchViewModel(MatchRepository(db), currentUserId)
            }
        },
    )

    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val selectedMatchId by viewModel.selectedMatchId.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val livePrompt by viewModel.livePrompt.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val matchesList = (matchesState as? UiState.Success)?.data.orEmpty()
    val activeMatch = remember(matchesList, selectedMatchId) {
        matchesList.find { it.id == selectedMatchId }
            ?: matchesList.firstOrNull { it.status == MatchStatus.LIVE }
    }

    var showNewMatchSheet by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TOP_DESTINATIONS.map { it.route }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.MATCHES,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(Routes.MATCHES) {
                        MatchesScreen(
                            matchesState = matchesState,
                            selectedFilter = filter,
                            onFilterChange = viewModel::setFilter,
                            onNewMatchClick = { showNewMatchSheet = true },
                            onResumeMatch = { matchId ->
                                viewModel.selectMatch(matchId)
                                navigateTab(Routes.LIVE)
                            },
                            onViewScorecard = { matchId ->
                                navController.navigate(Routes.scorecard(matchId))
                            },
                            onDeleteMatch = viewModel::deleteMatch,
                        )
                    }

                    composable(Routes.LIVE) {
                        LiveScoreboardScreen(
                            match = activeMatch,
                            livePrompt = livePrompt,
                            onRecordBall = { runs, extra, extraRuns, wicket, outBatter, nextBatter ->
                                activeMatch?.let {
                                    viewModel.recordBall(it, runs, extra, extraRuns, wicket, outBatter, nextBatter)
                                }
                            },
                            onUndo = { activeMatch?.let(viewModel::undoLastBall) },
                            onSwapStrike = { activeMatch?.let(viewModel::swapStrike) },
                            onChangeBowler = { bowler -> activeMatch?.let { viewModel.changeBowler(it, bowler) } },
                            onStartSecondInnings = { s, ns, b ->
                                activeMatch?.let { viewModel.startSecondInnings(it, s, ns, b) }
                            },
                            onFinishMatch = { activeMatch?.let(viewModel::finishMatch) },
                            onDismissPrompt = viewModel::dismissLivePrompt,
                            onOpenScorecard = { matchId -> navController.navigate(Routes.scorecard(matchId)) },
                            onNewMatchClick = { showNewMatchSheet = true },
                            onQuickStart = { overs ->
                                viewModel.createMatch(
                                    teamA = "Royal Strikers",
                                    teamB = "City Titans",
                                    totalOvers = overs,
                                    playersPerTeam = 11,
                                    tossWinner = "Royal Strikers",
                                    tossDecision = com.example.model.TossDecision.BAT,
                                    openingStriker = "Opener 1",
                                    openingNonStriker = "Opener 2",
                                    openingBowler = "Bowler 1",
                                    onCreated = { },
                                )
                            },
                        )
                    }

                    composable(Routes.STATS) {
                        StatsScreen(
                            matchesState = matchesState,
                            userDisplayName = userDisplayName,
                            userEmail = userEmail,
                            onSignOut = {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                )
                            },
                        )
                    }

                    composable(
                        route = Routes.SCORECARD,
                        arguments = listOf(navArgument("matchId") { type = NavType.StringType }),
                    ) { entry ->
                        val id = entry.arguments?.getString("matchId").orEmpty()
                        val match = matchesList.find { it.id == id }
                        ScorecardScreen(
                            match = match,
                            onBack = { navController.popBackStack() },
                            onResumeScoring = { matchId ->
                                viewModel.selectMatch(matchId)
                                navController.popBackStack()
                                navigateTab(Routes.LIVE)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showNewMatchSheet) {
        NewMatchSheet(
            isSaving = isSaving,
            onDismiss = { showNewMatchSheet = false },
            onCreateMatch = { teamA, teamB, overs, players, tossWinner, tossDec, striker, nonStriker, bowler ->
                viewModel.createMatch(
                    teamA = teamA,
                    teamB = teamB,
                    totalOvers = overs,
                    playersPerTeam = players,
                    tossWinner = tossWinner,
                    tossDecision = tossDec,
                    openingStriker = striker,
                    openingNonStriker = nonStriker,
                    openingBowler = bowler,
                    onCreated = {
                        showNewMatchSheet = false
                        navigateTab(Routes.LIVE)
                    },
                )
            },
        )
    }
}
