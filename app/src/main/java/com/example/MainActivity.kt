package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.DictionaryRepository
import com.example.data.TyperRepository
import com.example.model.UiState
import com.example.ui.TyperViewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.DictionaryScreen
import com.example.ui.screens.OpenScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TypeBoardScreen
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ItsTyperTheme
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

const val ROUTE_TYPE_BOARD = "type_board"
const val ROUTE_DICTIONARY = "dictionary"
const val ROUTE_SETTINGS = "settings"

private enum class AppStage {
    OPEN,
    PERMISSIONS,
    PLANS,
    MAIN_BOARD,
    ADMIN_PANEL
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ItsTyperTheme {
                ItsTyperRoot()
            }
        }
    }
}

@Composable
private fun ItsTyperRoot() {
    val viewModel: TyperViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repository = TyperRepository(app)
                val dictionary = DictionaryRepository(app)
                TyperViewModel(
                    repository = repository,
                    dictionaryRepo = dictionary,
                    appContext = app
                )
            }
        }
    )

    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val settingsUi by viewModel.settingsState.collectAsStateWithLifecycle()
    val settings = (settingsUi as? UiState.Success)?.data ?: viewModel.currentSettings()

    var stage by rememberSaveable { mutableStateOf(AppStage.OPEN) }

    LaunchedEffect(settings.blocked, stage) {
        if (settings.blocked && (stage == AppStage.MAIN_BOARD || stage == AppStage.PLANS || stage == AppStage.PERMISSIONS)) {
            stage = AppStage.OPEN
        }
    }

    when (stage) {
        AppStage.OPEN -> {
            OpenScreen(
                appConfig = appConfig,
                isBlocked = settings.blocked,
                onOpenClick = { stage = AppStage.PERMISSIONS },
                onAdminUnlocked = { stage = AppStage.ADMIN_PANEL }
            )
        }

        AppStage.PERMISSIONS -> {
            PermissionsScreen(
                onBack = { stage = AppStage.OPEN },
                onStartItsTyper = {
                    viewModel.startOverlayIfPermitted()
                    stage = AppStage.PLANS
                }
            )
        }

        AppStage.PLANS -> {
            PlansScreen(
                appConfig = appConfig,
                settings = settings,
                onBack = { stage = AppStage.PERMISSIONS },
                onFreeTrial = {
                    viewModel.activateFreeTrial()
                    stage = AppStage.MAIN_BOARD
                },
                onBuyPlan = { planType, method ->
                    viewModel.purchasePlan(planType, method)
                },
                onOpenTypeBoard = {
                    viewModel.startOverlayIfPermitted()
                    stage = AppStage.MAIN_BOARD
                }
            )
        }

        AppStage.ADMIN_PANEL -> {
            AdminPanelScreen(
                viewModel = viewModel,
                onLogoutAdmin = { stage = AppStage.OPEN }
            )
        }

        AppStage.MAIN_BOARD -> {
            MainAppShell(
                viewModel = viewModel,
                onOpenPlans = { stage = AppStage.PLANS }
            )
        }
    }
}

@Composable
private fun MainAppShell(
    viewModel: TyperViewModel,
    onOpenPlans: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TYPE_BOARD
    val snackbarHostState = remember { SnackbarHostState() }
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val useNavRail = screenWidthDp >= 840

    val navigateTo: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(ROUTE_TYPE_BOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        containerColor = DeepBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        bottomBar = {
            if (!useNavRail) {
                NavigationBar(
                    containerColor = SurfaceDark,
                    tonalElevation = 0.dp
                ) {
                    NavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TextWhite,
                                selectedTextColor = GoldAccent,
                                indicatorColor = EmeraldDark,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag("nav_${item.route}")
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
            if (useNavRail) {
                NavigationRail(containerColor = SurfaceDark) {
                    NavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = TextWhite,
                                selectedTextColor = GoldAccent,
                                indicatorColor = EmeraldPrimary,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_TYPE_BOARD
                ) {
                    composable(ROUTE_TYPE_BOARD) {
                        TypeBoardScreen(
                            viewModel = viewModel,
                            onNavigateToSettings = { navigateTo(ROUTE_SETTINGS) }
                        )
                    }
                    composable(ROUTE_DICTIONARY) {
                        DictionaryScreen(
                            viewModel = viewModel,
                            onBackToBoard = { navigateTo(ROUTE_TYPE_BOARD) }
                        )
                    }
                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onOpenPlans = onOpenPlans,
                            onBackToBoard = { navigateTo(ROUTE_TYPE_BOARD) }
                        )
                    }
                }
            }
        }
    }
}

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)

private val NavItems = listOf(
    NavItem(ROUTE_TYPE_BOARD, "Type Board", Icons.Filled.Keyboard, Icons.Outlined.Keyboard),
    NavItem(ROUTE_DICTIONARY, "Names & Words", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    NavItem(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)
