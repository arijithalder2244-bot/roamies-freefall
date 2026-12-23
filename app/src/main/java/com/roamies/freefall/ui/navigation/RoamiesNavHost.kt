package com.roamies.freefall.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.roamies.freefall.feature.abilities.AbilitiesScreen
import com.roamies.freefall.feature.abilities.AbilitiesViewModel
import com.roamies.freefall.feature.chat.ChatScreen
import com.roamies.freefall.feature.chat.ChatViewModel
import com.roamies.freefall.feature.home.HomeScreen
import com.roamies.freefall.feature.home.HomeViewModel
import com.roamies.freefall.feature.memory.MemoryScreen
import com.roamies.freefall.feature.memory.MemoryViewModel
import com.roamies.freefall.feature.model.ModelScreen
import com.roamies.freefall.feature.model.ModelViewModel
import com.roamies.freefall.feature.screen.ScreenHelperScreen
import com.roamies.freefall.feature.settings.SettingsScreen
import com.roamies.freefall.feature.settings.SettingsViewModel
import com.roamies.freefall.feature.voice.VoiceControlSheet
import com.roamies.freefall.feature.voice.VoiceViewModel
import com.roamies.freefall.ui.theme.RoamiesColors

private const val CHAT_ROUTE = "chat/{conversationId}"
private const val SCREEN_HELPER_ROUTE = "screen_helper"

@Composable
fun RoamiesNavHost() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route != CHAT_ROUTE &&
        currentDestination?.route != SCREEN_HELPER_ROUTE

    val voiceViewModel: VoiceViewModel = viewModel()
    var showHomeVoiceSheet by remember { mutableStateOf(false) }
    var pendingChatPrompt by remember { mutableStateOf<String?>(null) }

    if (showHomeVoiceSheet) {
        VoiceControlSheet(
            viewModel = voiceViewModel,
            onTranscriptReady = { transcript ->
                showHomeVoiceSheet = false
                pendingChatPrompt = transcript
                navController.navigate("chat/new")
            },
            onDismiss = { showHomeVoiceSheet = false }
        )
    }

    Scaffold(
        containerColor = RoamiesColors.Background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = RoamiesColors.Panel,
                    tonalElevation = 0.dp
                ) {
                    Screen.bottomNavItems.forEach { screen ->
                        val selected = currentDestination
                            ?.hierarchy
                            ?.any { it.route == screen.route } == true

                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = screen.icon,
                                    contentDescription = stringResource(screen.labelRes)
                                )
                            },
                            label = { Text(text = stringResource(screen.labelRes)) },
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RoamiesColors.OnMint,
                                selectedTextColor = RoamiesColors.Mint,
                                indicatorColor = RoamiesColors.Mint,
                                unselectedIconColor = RoamiesColors.TextMuted,
                                unselectedTextColor = RoamiesColors.TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                val homeViewModel: HomeViewModel = viewModel()
                HomeScreen(
                    viewModel = homeViewModel,
                    onNavigateToTab = { target ->
                        navController.navigate(target.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenChat = { conversationId ->
                        val arg = conversationId?.takeIf { it.isNotBlank() } ?: "new"
                        navController.navigate("chat/$arg")
                    },
                    onOpenVoice = { showHomeVoiceSheet = true },
                    onOpenScreenHelper = { navController.navigate(SCREEN_HELPER_ROUTE) }
                )
            }
            composable(SCREEN_HELPER_ROUTE) {
                ScreenHelperScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSendReviewedOcrToChat = { reviewedPrompt ->
                        pendingChatPrompt = reviewedPrompt
                        navController.navigate("chat/new") {
                            popUpTo(SCREEN_HELPER_ROUTE) { inclusive = true }
                        }
                    }
                )
            }
            composable(
                route = CHAT_ROUTE,
                arguments = listOf(
                    navArgument("conversationId") {
                        type = NavType.StringType
                        defaultValue = "new"
                    }
                )
            ) { entry ->
                val convId = entry.arguments?.getString("conversationId")
                val chatViewModel = remember(convId) {
                    ChatViewModel(initialConversationId = convId)
                }
                LaunchedEffect(pendingChatPrompt) {
                    val prompt = pendingChatPrompt
                    if (!prompt.isNullOrBlank()) {
                        pendingChatPrompt = null
                        chatViewModel.onInputChanged(prompt)
                        chatViewModel.sendMessage()
                    }
                }
                ChatScreen(
                    viewModel = chatViewModel,
                    voiceViewModel = voiceViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Memory.route) {
                val memoryViewModel: MemoryViewModel = viewModel()
                MemoryScreen(viewModel = memoryViewModel)
            }
            composable(Screen.Abilities.route) {
                val abilitiesViewModel: AbilitiesViewModel = viewModel()
                AbilitiesScreen(viewModel = abilitiesViewModel)
            }
            composable(Screen.Model.route) {
                val modelViewModel: ModelViewModel = viewModel()
                ModelScreen(viewModel = modelViewModel)
            }
            composable(Screen.Settings.route) {
                val settingsViewModel: SettingsViewModel = viewModel()
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onOpenModels = {
                        navController.navigate(Screen.Model.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    }
}
