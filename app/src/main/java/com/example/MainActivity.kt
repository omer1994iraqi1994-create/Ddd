package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.FloatingStatusBanner
import com.example.ui.components.GameUnavailableNotice
import com.example.ui.components.OptionalRewardedAdDialog
import com.example.ui.games.DailyLuckBoxScreen
import com.example.ui.games.MemoryGameScreen
import com.example.ui.games.NumberPuzzleGameScreen
import com.example.ui.games.QuizGameScreen
import com.example.ui.games.SpeedChallengeGameScreen
import com.example.ui.games.SpinWheelGameScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CompetitionsScreen
import com.example.ui.screens.GamesHubScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.ArbahiTheme
import com.example.ui.viewmodel.GamingViewModel

private data class ArbahiNavTab(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    ArbahiNavTab("games_hub", "الألعاب", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    ArbahiNavTab("competitions", "المسابقات", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    ArbahiNavTab("wallet", "المحفظة", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    ArbahiNavTab("admin", "الإدارة", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ArbahiTheme {
                    ArbahiGamingApp()
                }
            }
        }
    }
}

@Composable
fun ArbahiGamingApp(
    viewModel: GamingViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showNavigationChrome = currentRoute in mainTabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showNavigationChrome && !useNavigationRail) {
                    NavigationBar {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo("games_hub") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showNavigationChrome && useNavigationRail) {
                    NavigationRail {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo("games_hub") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                    ) {
                        FloatingStatusBanner(
                            message = uiState.bannerMessage,
                            isError = uiState.isErrorBanner,
                            onDismiss = { viewModel.clearBanner() }
                        )

                        if (uiState.isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            NavHost(
                                navController = navController,
                                startDestination = "games_hub",
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable("games_hub") {
                                    GamesHubScreen(
                                        uiState = uiState,
                                        onOpenGame = { game ->
                                            viewModel.clearLastSettlement()
                                            navController.navigate("game/${game.gameId}")
                                        },
                                        onWatchOptionalAd = { game ->
                                            viewModel.requestOptionalAdBonus(game)
                                        },
                                        onGoToWallet = {
                                            navController.navigate("wallet") {
                                                popUpTo("games_hub") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }

                                composable("competitions") {
                                    CompetitionsScreen(
                                        uiState = uiState,
                                        onClaimPrize = { id -> viewModel.claimCompetition(id) },
                                        onToggleVerificationDemo = { verified ->
                                            viewModel.toggleDemoAccountVerification(verified)
                                        }
                                    )
                                }

                                composable("wallet") {
                                    WalletScreen(
                                        uiState = uiState,
                                        onConvertGamePoints = { gameId, pts ->
                                            viewModel.convertGamePoints(gameId, pts)
                                        },
                                        onConvertAllPoints = { viewModel.convertAllPoints() }
                                    )
                                }

                                composable("admin") {
                                    AdminDashboardScreen(
                                        uiState = uiState,
                                        onUpdateGame = { viewModel.adminUpdateGame(it) },
                                        onEmergencyStop = { id, stop, reason ->
                                            viewModel.adminToggleEmergencyStop(id, stop, reason)
                                        },
                                        onAddNewGame = { title, sub, pts, attempts, cap ->
                                            viewModel.adminAddGame(title, sub, pts, attempts, cap)
                                        },
                                        onSaveCompetition = { viewModel.adminSaveCompetition(it) },
                                        onUpdateGlobalCapAndBudget = { cap, addRiyal ->
                                            viewModel.adminUpdateGlobalCapAndBudget(cap, addRiyal)
                                        }
                                    )
                                }

                                composable(
                                    route = "game/{gameId}",
                                    arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                                ) { entry ->
                                    val gameId = entry.arguments?.getString("gameId") ?: ""
                                    val game = uiState.games.find { it.gameId == gameId }
                                    when (game?.typeKey) {
                                        "SPIN_WHEEL" -> SpinWheelGameScreen(
                                            game = game,
                                            lastSettlement = uiState.lastSettlement,
                                            viewModel = viewModel,
                                            onBack = { navController.popBackStack() }
                                        )
                                        "QUIZ", "CUSTOM_TRIVIA" -> QuizGameScreen(
                                            game = game,
                                            lastSettlement = uiState.lastSettlement,
                                            viewModel = viewModel,
                                            onBack = { navController.popBackStack() }
                                        )
                                        "MEMORY" -> MemoryGameScreen(
                                            game = game,
                                            lastSettlement = uiState.lastSettlement,
                                            viewModel = viewModel,
                                            onBack = { navController.popBackStack() }
                                        )
                                        "NUMBER_PUZZLE" -> NumberPuzzleGameScreen(
                                            game = game,
                                            lastSettlement = uiState.lastSettlement,
                                            viewModel = viewModel,
                                            onBack = { navController.popBackStack() }
                                        )
                                        "SPEED" -> SpeedChallengeGameScreen(
                                            game = game,
                                            lastSettlement = uiState.lastSettlement,
                                            viewModel = viewModel,
                                            onBack = { navController.popBackStack() }
                                        )
                                        "DAILY_LUCK" -> DailyLuckBoxScreen(
                                            game = game,
                                            profile = uiState.profile,
                                            lastSettlement = uiState.lastSettlement,
                                            viewModel = viewModel,
                                            onBack = { navController.popBackStack() }
                                        )
                                        else -> GameUnavailableNotice(
                                            reasonAr = "اللعبة غير متوفرة حالياً.",
                                            onRetryOrBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val adPrompt = uiState.adPrompt
    if (adPrompt != null) {
        OptionalRewardedAdDialog(
            state = adPrompt,
            onConfirmWatch = { viewModel.confirmWatchOptionalAd() },
            onSkip = { viewModel.dismissOptionalAd() }
        )
    }
}
