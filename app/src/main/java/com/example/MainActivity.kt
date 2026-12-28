package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CleDirectDatabase
import com.example.data.CleDirectRepository
import com.example.ui.CleDirectViewModel
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.MessagesInboxScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.CleDirectTheme

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    EXPLORE("Explorer", Icons.Filled.Home, Icons.Outlined.Home, "nav_explore"),
    MESSAGES("Messages", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    APPOINTMENTS("Visites", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_appointments"),
    PROFILE("Profil", Icons.Filled.Person, Icons.Outlined.PersonOutline, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = CleDirectDatabase.getInstance(applicationContext)
        val repository = CleDirectRepository(db)

        setContent {
            CleDirectTheme {
                val viewModel: CleDirectViewModel = viewModel(
                    factory = CleDirectViewModel.Factory(repository)
                )
                CleDirectApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun CleDirectApp(viewModel: CleDirectViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.EXPLORE) }
    var activeConversationId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (activeConversationId != null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            ChatScreen(
                conversationId = activeConversationId!!,
                viewModel = viewModel,
                uiState = uiState,
                onBack = { activeConversationId = null },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = when (tab) {
                                AppTab.MESSAGES -> uiState.totalUnreadMessages
                                AppTab.APPOINTMENTS -> uiState.pendingAppointmentsCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                ) {
                                                    Text(badgeCount.coerceAtMost(9).toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.tag)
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = when (tab) {
                                AppTab.MESSAGES -> uiState.totalUnreadMessages
                                AppTab.APPOINTMENTS -> uiState.pendingAppointmentsCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text(badgeCount.coerceAtMost(9).toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppTab.EXPLORE -> ExploreScreen(
                            uiState = uiState,
                            onSearchChanged = viewModel::updateSearchQuery,
                            onCategorySelected = viewModel::selectCategory,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onContactLandlord = { property ->
                                viewModel.openConversationForProperty(property) { convId ->
                                    activeConversationId = convId
                                }
                            },
                            onCreateListing = viewModel::createListing
                        )

                        AppTab.MESSAGES -> MessagesInboxScreen(
                            uiState = uiState,
                            onSelectRole = viewModel::setActiveRole,
                            onOpenConversation = { convId ->
                                activeConversationId = convId
                            }
                        )

                        AppTab.APPOINTMENTS -> AppointmentsScreen(
                            uiState = uiState,
                            onSelectRole = viewModel::setActiveRole,
                            onOpenConversation = { convId ->
                                activeConversationId = convId
                            },
                            onUpdateStatus = viewModel::updateAppointmentStatus,
                            onSubmitReview = viewModel::submitReview
                        )

                        AppTab.PROFILE -> ProfileScreen(
                            uiState = uiState,
                            onSelectRole = viewModel::setActiveRole,
                            onSubmitVerification = viewModel::submitIdentityVerification,
                            onApproveVerification = viewModel::approveIdentityVerification,
                            onUpdateProfile = viewModel::updateProfileDetails
                        )
                    }
                }
            }
        }
    }
}
