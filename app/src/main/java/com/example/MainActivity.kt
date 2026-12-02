package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AuthSessionState
import com.example.ui.DiscoverTab
import com.example.ui.DiscoverViewModel
import com.example.ui.Screen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.explore.CatalogScreen
import com.example.ui.explore.EpisodeDetailScreen
import com.example.ui.explore.GalleryScreen
import com.example.ui.home.HomeScreen
import com.example.ui.library.CollectionScreen
import com.example.ui.player.EpisodeAiChatSheet
import com.example.ui.player.MiniPlayerBar
import com.example.ui.player.PlayerScreen
import com.example.ui.player.VisualInspectionDialog
import com.example.ui.profile.ProfileScreen
import com.example.utils.configureAppCheck
import com.example.ui.theme.DiscoverBackground
import com.example.ui.theme.DiscoverBorder
import com.example.ui.theme.DiscoverLavender
import com.example.ui.theme.DiscoverSurface
import com.example.ui.theme.DiscoverSurfaceContainer
import com.example.ui.theme.DiscoverTextMuted
import com.example.ui.theme.DiscoverTheme

/**
 * Activité principale de l'application DISCOVER.
 * Initialise App Check, active le rendu bord-à-bord et sauvegarde la progression audio en arrière-plan.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: DiscoverViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            DiscoverTheme {
                val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
                when (val session = sessionState) {
                    AuthSessionState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DiscoverBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = DiscoverLavender)
                        }
                    }

                    AuthSessionState.Unauthenticated -> {
                        AuthScreen(viewModel = authViewModel)
                    }

                    is AuthSessionState.Authenticated -> {
                        DiscoverApp(
                            viewModel = viewModel,
                            currentUsername = session.user.username,
                            onLogout = {
                                viewModel.playbackManager.pause()
                                viewModel.savePlaybackProgressNow()
                                viewModel.setTab(DiscoverTab.HOME)
                                authViewModel.logout()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }

    override fun onStop() {
        super.onStop()
        viewModel.savePlaybackProgressNow()
    }
}

/**
 * Conteneur racine Jetpack Compose gérant la navigation par onglets, les écrans secondaires,
 * le mini-lecteur et les feuilles modales globales.
 */
@Composable
fun DiscoverApp(
    viewModel: DiscoverViewModel,
    currentUsername: String? = null,
    onLogout: () -> Unit = {}
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val inspectedVisual by viewModel.inspectedVisual.collectAsStateWithLifecycle()
    val chatEpisode by viewModel.chatEpisode.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()

    // Gestion du retour système
    BackHandler(enabled = currentScreen !is Screen.MainNav) {
        viewModel.navigateBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DiscoverBackground)
    ) {
        when (val screen = currentScreen) {
            is Screen.MainNav -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = DiscoverBackground,
                    bottomBar = {
                        DiscoverBottomBar(
                            currentTab = currentTab,
                            onTabSelected = { viewModel.setTab(it) }
                        )
                    }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                DiscoverTab.HOME -> HomeScreen(
                                    viewModel = viewModel,
                                    loggedInUsername = currentUsername
                                )
                                DiscoverTab.CATALOG -> CatalogScreen(viewModel = viewModel)
                                DiscoverTab.COLLECTION -> CollectionScreen(viewModel = viewModel)
                                DiscoverTab.PROFILE -> ProfileScreen(
                                    viewModel = viewModel,
                                    loggedInUsername = currentUsername,
                                    onLogout = onLogout
                                )
                            }
                        }

                        // Mini lecteur flottant au-dessus de la barre de navigation
                        MiniPlayerBar(
                            playbackManager = viewModel.playbackManager,
                            onOpenPlayer = { episodeId ->
                                viewModel.navigateToPlayer(episodeId)
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }

            is Screen.EpisodeDetail -> {
                EpisodeDetailScreen(
                    episodeId = screen.episodeId,
                    viewModel = viewModel
                )
            }

            is Screen.Player -> {
                PlayerScreen(
                    episodeId = screen.episodeId,
                    viewModel = viewModel
                )
            }

            is Screen.Gallery -> {
                GalleryScreen(
                    episodeId = screen.episodeId,
                    viewModel = viewModel
                )
            }
        }

        // Fiche d'inspection globale (F07, RG9)
        VisualInspectionDialog(
            visual = inspectedVisual,
            onDismiss = { viewModel.inspectVisual(null) },
            onJumpToTimestamp = { visual ->
                viewModel.jumpToVisualTimestamp(visual)
            }
        )

        // Mini-chat IA contextuel sur l'épisode (« Demander à l'IA »)
        EpisodeAiChatSheet(
            episode = chatEpisode,
            messages = chatMessages,
            isLoading = isChatLoading,
            errorMessage = chatError,
            onSendMessage = { viewModel.sendChatMessage(it) },
            onRetry = { viewModel.retryLastChatMessage() },
            onClearChat = { viewModel.clearEpisodeChat() },
            onDismiss = { viewModel.closeEpisodeChat() }
        )
    }
}

/**
 * Barre de navigation inférieure à quatre onglets : Accueil, Explorer, Ma bibliothèque et Profil.
 */
@Composable
fun DiscoverBottomBar(
    currentTab: DiscoverTab,
    onTabSelected: (DiscoverTab) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .background(DiscoverSurface)
            .border(width = 1.dp, color = DiscoverBorder)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("discover_bottom_nav"),
        containerColor = DiscoverSurface,
        tonalElevation = 0.dp
    ) {
        // 1. Accueil
        NavigationBarItem(
            selected = currentTab == DiscoverTab.HOME,
            onClick = { onTabSelected(DiscoverTab.HOME) },
            icon = {
                Icon(
                    imageVector = if (currentTab == DiscoverTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = "Accueil"
                )
            },
            label = {
                Text(
                    text = "Accueil",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (currentTab == DiscoverTab.HOME) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 12.sp
                    )
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = DiscoverBackground,
                selectedTextColor = DiscoverLavender,
                indicatorColor = DiscoverLavender,
                unselectedIconColor = DiscoverTextMuted,
                unselectedTextColor = DiscoverTextMuted
            ),
            modifier = Modifier.testTag("tab_home")
        )

        // 2. Explorer (Catalogue)
        NavigationBarItem(
            selected = currentTab == DiscoverTab.CATALOG,
            onClick = { onTabSelected(DiscoverTab.CATALOG) },
            icon = {
                Icon(
                    imageVector = if (currentTab == DiscoverTab.CATALOG) Icons.Filled.Explore else Icons.Outlined.Explore,
                    contentDescription = "Explorer"
                )
            },
            label = {
                Text(
                    text = "Explorer",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (currentTab == DiscoverTab.CATALOG) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 12.sp
                    )
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = DiscoverBackground,
                selectedTextColor = DiscoverLavender,
                indicatorColor = DiscoverLavender,
                unselectedIconColor = DiscoverTextMuted,
                unselectedTextColor = DiscoverTextMuted
            ),
            modifier = Modifier.testTag("tab_explorer")
        )

        // 3. Ma bibliothèque (Ma collection)
        NavigationBarItem(
            selected = currentTab == DiscoverTab.COLLECTION,
            onClick = { onTabSelected(DiscoverTab.COLLECTION) },
            icon = {
                Icon(
                    imageVector = if (currentTab == DiscoverTab.COLLECTION) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Ma bibliothèque"
                )
            },
            label = {
                Text(
                    text = "Ma bibliothèque",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (currentTab == DiscoverTab.COLLECTION) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 12.sp
                    )
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = DiscoverBackground,
                selectedTextColor = DiscoverLavender,
                indicatorColor = DiscoverLavender,
                unselectedIconColor = DiscoverTextMuted,
                unselectedTextColor = DiscoverTextMuted
            ),
            modifier = Modifier.testTag("tab_library")
        )

        // 4. Profil (Vu sur la maquette)
        NavigationBarItem(
            selected = currentTab == DiscoverTab.PROFILE,
            onClick = { onTabSelected(DiscoverTab.PROFILE) },
            icon = {
                Icon(
                    imageVector = if (currentTab == DiscoverTab.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = "Profil"
                )
            },
            label = {
                Text(
                    text = "Profil",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (currentTab == DiscoverTab.PROFILE) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 12.sp
                    )
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = DiscoverBackground,
                selectedTextColor = DiscoverLavender,
                indicatorColor = DiscoverLavender,
                unselectedIconColor = DiscoverTextMuted,
                unselectedTextColor = DiscoverTextMuted
            ),
            modifier = Modifier.testTag("tab_profile")
        )
    }
}
