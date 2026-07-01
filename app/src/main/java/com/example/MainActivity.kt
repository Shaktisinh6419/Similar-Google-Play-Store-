package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppEntity
import com.example.ui.AppStoreViewModel
import com.example.ui.detail.AppDetailScreen
import com.example.ui.home.HomeScreen
import com.example.ui.miniapps.MiniAppContainer
import com.example.ui.myapps.MyAppsScreen
import com.example.ui.theme.MyApplicationTheme

sealed class Screen {
    object Market : Screen()
    object MyApps : Screen()
    data class AppDetail(val packageName: String) : Screen()
    data class Sandbox(val app: AppEntity) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val storeViewModel: AppStoreViewModel = viewModel()

                var currentScreen by remember { mutableStateOf<Screen>(Screen.Market) }
                val backStack = remember { mutableStateListOf<Screen>() }

                // Custom navigation handler to support back stack nicely
                val navigateTo: (Screen) -> Unit = { screen ->
                    backStack.add(currentScreen)
                    currentScreen = screen
                }

                val navigateBack: () -> Unit = {
                    if (backStack.isNotEmpty()) {
                        currentScreen = backStack.removeAt(backStack.lastIndex)
                    } else {
                        currentScreen = Screen.Market
                    }
                }

                // Intercept system Back button
                BackHandler(enabled = currentScreen !is Screen.Market) {
                    navigateBack()
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // Show bottom nav bar ONLY on Market and MyApps main screens
                        if (currentScreen is Screen.Market || currentScreen is Screen.MyApps) {
                            NavigationBar(
                                containerColor = Color.White,
                                tonalElevation = 8.dp,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .testTag("bottom_nav")
                            ) {
                                NavigationBarItem(
                                    selected = currentScreen is Screen.Market,
                                    onClick = {
                                        if (currentScreen !is Screen.Market) {
                                            backStack.clear()
                                            currentScreen = Screen.Market
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentScreen is Screen.Market) Icons.Default.Apps else Icons.Outlined.Apps,
                                            contentDescription = "Market"
                                        )
                                    },
                                    label = { Text("Market") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF01875F),
                                        selectedTextColor = Color(0xFF01875F),
                                        indicatorColor = Color(0xFFE8F5E9)
                                    ),
                                    modifier = Modifier.testTag("nav_market")
                                )

                                NavigationBarItem(
                                    selected = currentScreen is Screen.MyApps,
                                    onClick = {
                                        if (currentScreen !is Screen.MyApps) {
                                            backStack.clear()
                                            currentScreen = Screen.MyApps
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentScreen is Screen.MyApps) Icons.Default.Shop else Icons.Outlined.Shop,
                                            contentDescription = "Library"
                                        )
                                    },
                                    label = { Text("My Apps") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF01875F),
                                        selectedTextColor = Color(0xFF01875F),
                                        indicatorColor = Color(0xFFE8F5E9)
                                    ),
                                    modifier = Modifier.testTag("nav_my_apps")
                                )
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                slideInHorizontally { width -> width } + fadeIn() togetherWith
                                        slideOutHorizontally { width -> -width } + fadeOut()
                            },
                            label = "screen_transitions"
                        ) { targetState ->
                            when (targetState) {
                                is Screen.Market -> {
                                    HomeScreen(
                                        viewModel = storeViewModel,
                                        onAppSelected = { app ->
                                            navigateTo(Screen.AppDetail(app.packageName))
                                        },
                                        onNavigateToScreen = navigateTo,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is Screen.MyApps -> {
                                    MyAppsScreen(
                                        viewModel = storeViewModel,
                                        onLaunchApp = { app ->
                                            navigateTo(Screen.Sandbox(app))
                                        },
                                        onAppSelected = { app ->
                                            navigateTo(Screen.AppDetail(app.packageName))
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is Screen.AppDetail -> {
                                    AppDetailScreen(
                                        packageName = targetState.packageName,
                                        viewModel = storeViewModel,
                                        onBack = navigateBack,
                                        onLaunchApp = { app ->
                                            navigateTo(Screen.Sandbox(app))
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is Screen.Sandbox -> {
                                    MiniAppContainer(
                                        app = targetState.app,
                                        onClose = navigateBack,
                                        modifier = Modifier.fillMaxSize()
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
