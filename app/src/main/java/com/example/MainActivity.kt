package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.lifecycleScope
import androidx.core.os.LocaleListCompat
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.firstOrNull
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.*
import com.example.feature.home.ChatsHomeScreen
import com.example.feature.chat.ChatThreadScreen
import com.example.feature.pinned.PinnedMessagesScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.search.SearchScreen
import com.example.feature.splash.SplashScreen
import com.example.feature.topic.create.CreateTopicScreen
import com.example.feature.topic.create.CropPhotoScreen
import com.example.feature.widgets.QuickCaptureScreen
import com.example.feature.widgets.WidgetManagementScreen
import com.example.feature.widgets.WidgetTopicConfigScreen
import com.example.ui.screens.chatlist.ChatsViewModel
import com.example.ui.screens.chatlist.ChatsViewModelFactory
import com.example.ui.screens.thread.ThreadViewModel
import com.example.ui.screens.thread.ThreadViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import androidx.navigation.navArgument
import androidx.navigation.NavType

class MainActivity : AppCompatActivity() {

    // Route from a reminder notification or the home-screen widget.
    private var pendingRoute by mutableStateOf<String?>(null)

    private fun routeFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        val chatId = intent.getStringExtra("chatId")
        return when {
            intent.getBooleanExtra("open_quick_capture", false) ->
                if (chatId != null) "quick_capture?topicId=$chatId" else "quick_capture"
            chatId != null -> "chat/$chatId"
            else -> null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = routeFromIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        pendingRoute = routeFromIntent(intent)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val chatRepository = ChatRepositoryImpl(database.chatDao())
        val messageRepository = MessageRepositoryImpl(database.messageDao())
        val preferencesManager = PreferencesManager(applicationContext)

        // Sync stored language settings on startup
        lifecycleScope.launch {
            val languageTag = preferencesManager.languageFlow.firstOrNull() ?: ""
            val currentLocales = AppCompatDelegate.getApplicationLocales()
            val currentTag = if (currentLocales.isEmpty) "" else currentLocales.get(0)?.language ?: ""
            if (currentTag != languageTag) {
                val appLocale = if (languageTag.isEmpty()) {
                    LocaleListCompat.getEmptyLocaleList()
                } else {
                    LocaleListCompat.forLanguageTags(languageTag)
                }
                AppCompatDelegate.setApplicationLocales(appLocale)
            }
        }

        setContent {
            val currentTheme by preferencesManager.themeFlow.collectAsState(initial = "System")
            val dynamicColor by preferencesManager.dynamicColorFlow.collectAsState(initial = false)

            val darkTheme = when (currentTheme) {
                "Light" -> false
                "Dark" -> true
                else -> isSystemInDarkTheme()
            }

            MyApplicationTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor
            ) {
                val navController = rememberNavController()

                LaunchedEffect(pendingRoute) {
                    val route = pendingRoute ?: return@LaunchedEffect
                    pendingRoute = null
                    val onSplash = navController.currentDestination?.route == "splash"
                    navController.navigate(route) {
                        if (onSplash) {
                            popUpTo("splash") { inclusive = true }
                        }
                        launchSingleTop = true
                    }
                }

                val chatsViewModel: ChatsViewModel = viewModel(
                    factory = ChatsViewModelFactory(chatRepository, messageRepository, preferencesManager)
                )

                val threadViewModel: ThreadViewModel = viewModel(
                    factory = ThreadViewModelFactory(chatRepository, messageRepository, applicationContext, preferencesManager)
                )

                NavHost(
                    navController = navController,
                    startDestination = "splash"
                ) {
                    composable("splash") {
                        SplashScreen(
                            onNavigateToHome = {
                                navController.navigate("home") {
                                    popUpTo("splash") { inclusive = true }
                                }
                            }
                        )
                    }

                    composable("home") {
                        ChatsHomeScreen(
                            viewModel = chatsViewModel,
                            onNavigateToChat = { chatId ->
                                navController.navigate("chat/$chatId")
                            },
                            onNavigateToSettings = {
                                navController.navigate("settings")
                            },
                            onNavigateToSearch = {
                                navController.navigate("search")
                            },
                            onNavigateToCreateTopic = { topicId ->
                                val route = if (topicId != null) "create_topic?topicId=$topicId" else "create_topic"
                                navController.navigate(route)
                            },
                            onNavigateToWidgetManagement = {
                                navController.navigate("widget_management")
                            }
                        )
                    }

                    composable("chat/{chatId}") { backStackEntry ->
                        val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
                        ChatThreadScreen(
                            viewModel = threadViewModel,
                            chatId = chatId,
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                            onNavigateToPinned = {
                                navController.navigate("chat/$chatId/pinned")
                            },
                            onNavigateToTopicSettings = { topicId ->
                                navController.navigate("create_topic?topicId=$topicId")
                            }
                        )
                    }

                    composable("chat/{chatId}/pinned") { backStackEntry ->
                        val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
                        threadViewModel.setChatId(chatId)
                        PinnedMessagesScreen(
                            viewModel = threadViewModel,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            preferencesManager = preferencesManager,
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                            onNavigateToLanguageSelection = {
                                navController.navigate("language_settings")
                            }
                        )
                    }

                    composable("language_settings") {
                        com.example.feature.settings.language.LanguageSelectionScreen(
                            preferencesManager = preferencesManager,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("search") {
                        SearchScreen(
                            chatRepository = chatRepository,
                            messageRepository = messageRepository,
                            onNavigateToChat = { chatId ->
                                navController.navigate("chat/$chatId")
                            },
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(
                        route = "create_topic?topicId={topicId}",
                        arguments = listOf(navArgument("topicId") { type = NavType.StringType; nullable = true; defaultValue = null })
                    ) { backStackEntry ->
                        val topicId = backStackEntry.arguments?.getString("topicId")
                        val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
                        val croppedImagePath = savedStateHandle?.getStateFlow<String?>("croppedImagePath", null)?.collectAsState()?.value
                        
                        CreateTopicScreen(
                            viewModel = chatsViewModel,
                            topicIdToEdit = topicId,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToChat = { chatId ->
                                navController.navigate("chat/$chatId") {
                                    popUpTo("home")
                                }
                            },
                            onLaunchCrop = { imageUri ->
                                navController.navigate("crop_photo?uri=" + Uri.encode(imageUri))
                            },
                            croppedImagePath = croppedImagePath
                        )
                    }

                    composable(
                        route = "crop_photo?uri={uri}",
                        arguments = listOf(navArgument("uri") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val uri = backStackEntry.arguments?.getString("uri") ?: ""
                        CropPhotoScreen(
                            imageUriStr = uri,
                            onNavigateBack = { navController.popBackStack() },
                            onCropConfirmed = { croppedPath ->
                                navController.previousBackStackEntry?.savedStateHandle?.set("croppedImagePath", croppedPath)
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("widget_management") {
                        WidgetManagementScreen(
                            chatsViewModel = chatsViewModel,
                            onNavigateToConfig = { topicId ->
                                navController.navigate("widget_config/$topicId")
                            },
                            onNavigateToQuickCapture = { topicId ->
                                val route = if (topicId != null) "quick_capture?topicId=$topicId" else "quick_capture"
                                navController.navigate(route)
                            },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = "widget_config/{topicId}",
                        arguments = listOf(navArgument("topicId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val topicId = backStackEntry.arguments?.getString("topicId") ?: ""
                        WidgetTopicConfigScreen(
                            chatsViewModel = chatsViewModel,
                            initialChatId = topicId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = "quick_capture?topicId={topicId}",
                        arguments = listOf(navArgument("topicId") { type = NavType.StringType; nullable = true; defaultValue = null })
                    ) { backStackEntry ->
                        val topicId = backStackEntry.arguments?.getString("topicId")
                        QuickCaptureScreen(
                            chatsViewModel = chatsViewModel,
                            threadViewModel = threadViewModel,
                            initialChatId = topicId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
