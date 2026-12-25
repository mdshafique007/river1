package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.GolfCourse
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.GolfCourse
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.BookScreen
import com.example.ui.screens.BookingConfirmedDialog
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.ClubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReviewBookingSheet
import com.example.ui.state.TeeTimeViewModel
import com.example.ui.theme.TeeTimeSimTheme

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Home("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Book("book", "Book", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    Bookings("bookings", "Bookings", Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
    Club("club", "Club", Icons.Filled.GolfCourse, Icons.Outlined.GolfCourse);

    companion object {
        val items: List<AppDestination>
            get() = entries
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TeeTimeViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = uiState.darkThemeOverride ?: systemDark

            TeeTimeSimTheme(darkTheme = useDark) {
                TeeTimeApp(
                    viewModel = viewModel,
                    isDarkTheme = useDark,
                )
            }
        }
    }
}

@Composable
private fun TeeTimeApp(
    viewModel: TeeTimeViewModel,
    isDarkTheme: Boolean,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Home.route

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    fun navigateTo(destination: AppDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        AppDestination.items.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    NavIcon(
                                        destination = dest,
                                        selected = selected,
                                        upcomingCount = uiState.upcomingCount,
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppDestination.items.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                modifier = Modifier.testTag("nav_rail_${dest.route}"),
                                icon = {
                                    NavIcon(
                                        destination = dest,
                                        selected = selected,
                                        upcomingCount = uiState.upcomingCount,
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Home.route,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(AppDestination.Home.route) {
                        HomeScreen(
                            uiState = uiState,
                            onBookNow = { navigateTo(AppDestination.Book) },
                            onSelectBay = { bayId ->
                                viewModel.selectBay(bayId)
                                navigateTo(AppDestination.Book)
                            },
                            onQuickSlot = { slot ->
                                viewModel.quickPickSlot(slot.bay.id, slot.dateKey, slot.hour)
                                navigateTo(AppDestination.Book)
                            },
                            onOpenBookings = { navigateTo(AppDestination.Bookings) },
                            onOpenPackages = { navigateTo(AppDestination.Club) },
                        )
                    }

                    composable(AppDestination.Book.route) {
                        BookScreen(
                            uiState = uiState,
                            onSelectDate = viewModel::selectDate,
                            onSelectBay = viewModel::selectBay,
                            onSelectDuration = viewModel::selectDuration,
                            onUpdatePlayers = viewModel::updatePlayers,
                            onSelectRateMode = viewModel::selectRateMode,
                            onSelectHour = viewModel::selectStartHour,
                            onReviewBooking = viewModel::openReviewSheet,
                        )
                    }

                    composable(AppDestination.Bookings.route) {
                        BookingsScreen(
                            uiState = uiState,
                            onFilterChange = viewModel::setBookingFilter,
                            onBookNew = { navigateTo(AppDestination.Book) },
                            onCancelBooking = viewModel::cancelBooking,
                            onCompleteBooking = viewModel::completeBooking,
                            onDeleteBooking = viewModel::deleteBooking,
                            onRescheduleBooking = viewModel::rescheduleBooking,
                            onShowMessage = viewModel::showMessage,
                        )
                    }

                    composable(AppDestination.Club.route) {
                        ClubScreen(
                            uiState = uiState,
                            isDarkTheme = isDarkTheme,
                            onPurchasePack = viewModel::purchasePackage,
                            onResetDemoSchedule = viewModel::resetDemoSchedule,
                            onToggleTheme = { viewModel.toggleDarkTheme(isDarkTheme) },
                            onShowMessage = viewModel::showMessage,
                        )
                    }
                }
            }
        }
    }

    if (uiState.draft.isReviewSheetOpen) {
        ReviewBookingSheet(
            uiState = uiState,
            onSelectCourse = viewModel::selectCourse,
            onUpdateGuestName = viewModel::updateGuestName,
            onUpdateGuestContact = viewModel::updateGuestContact,
            onConfirm = viewModel::confirmBooking,
            onDismiss = viewModel::dismissReviewSheet,
        )
    }

    uiState.confirmedBooking?.let { confirmed ->
        BookingConfirmedDialog(
            booking = confirmed,
            onViewBookings = {
                viewModel.dismissConfirmation()
                navigateTo(AppDestination.Bookings)
            },
            onDismiss = viewModel::dismissConfirmation,
            onCalendarUnavailable = {
                viewModel.showMessage("No calendar app found on this device.")
            },
        )
    }
}

@Composable
private fun NavIcon(
    destination: AppDestination,
    selected: Boolean,
    upcomingCount: Int,
) {
    val icon = if (selected) destination.selectedIcon else destination.unselectedIcon
    if (destination == AppDestination.Bookings && upcomingCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(upcomingCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = destination.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = destination.label)
    }
}
