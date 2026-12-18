package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MyTeamViewModel
import com.example.ui.screens.DailyAttendanceScreen
import com.example.ui.screens.MemberSalaryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TeamSettingsScreen
import com.example.ui.theme.CardSurface
import com.example.ui.theme.MyTeamTheme
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary

object Routes {
    const val ATTENDANCE = "attendance"
    const val REPORTS = "reports"
    const val TEAM = "team"
    const val MEMBER_DETAIL = "member_detail/{memberId}"

    fun memberDetail(memberId: Long): String = "member_detail/$memberId"
}

private data class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topTabs = listOf(
    TopTab(
        route = Routes.ATTENDANCE,
        labelRes = R.string.tab_attendance,
        selectedIcon = Icons.Filled.EventAvailable,
        unselectedIcon = Icons.Outlined.EventAvailable,
        testTag = "nav_tab_attendance"
    ),
    TopTab(
        route = Routes.REPORTS,
        labelRes = R.string.tab_reports,
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_tab_reports"
    ),
    TopTab(
        route = Routes.TEAM,
        labelRes = R.string.tab_team,
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_tab_team"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyTeamTheme {
                MyTeamApp()
            }
        }
    }
}

@Composable
fun MyTeamApp(viewModel: MyTeamViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showTopLevelNav = currentRoute in setOf(Routes.ATTENDANCE, Routes.REPORTS, Routes.TEAM)
    val useNavRail = LocalConfiguration.current.screenWidthDp >= 600

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showTopLevelNav && !useNavRail) {
                NavigationBar(
                    containerColor = CardSurface,
                    tonalElevation = 2.dp
                ) {
                    topTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            modifier = Modifier.testTag(tab.testTag),
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(text = stringResource(tab.labelRes))
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TealPrimary,
                                selectedTextColor = TealPrimary,
                                indicatorColor = TealContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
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
            if (showTopLevelNav && useNavRail) {
                NavigationRail(
                    containerColor = CardSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    topTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            modifier = Modifier.testTag(tab.testTag),
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(text = stringResource(tab.labelRes))
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = TealPrimary,
                                selectedTextColor = TealPrimary,
                                indicatorColor = TealContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.ATTENDANCE
                ) {
                    composable(Routes.ATTENDANCE) {
                        DailyAttendanceScreen(
                            uiState = uiState,
                            onPreviousDay = { viewModel.shiftSelectedDate(-1) },
                            onNextDay = { viewModel.shiftSelectedDate(1) },
                            onJumpToToday = { viewModel.setSelectedDate(com.example.domain.DateValue.today()) },
                            onSearchQueryChange = { viewModel.setSearchQuery(it) },
                            onMemberProfileClick = { memberId ->
                                navController.navigate(Routes.memberDetail(memberId))
                            },
                            onStatusSelect = { memberId, status ->
                                viewModel.setAttendanceStatus(
                                    memberId = memberId,
                                    dateIso = uiState.selectedDate.toIsoString(),
                                    status = status
                                )
                            }
                        )
                    }

                    composable(Routes.REPORTS) {
                        ReportsScreen(
                            uiState = uiState,
                            onPreviousMonth = { viewModel.shiftReportMonth(-1) },
                            onNextMonth = { viewModel.shiftReportMonth(1) },
                            onMemberClick = { memberId ->
                                navController.navigate(Routes.memberDetail(memberId))
                            },
                            onExportExcel = { onResult ->
                                viewModel.exportMonthlyExcel(onResult)
                            }
                        )
                    }

                    composable(Routes.TEAM) {
                        TeamSettingsScreen(
                            uiState = uiState,
                            onSaveMember = { existing, name, phone, role, salary, joiningIso, upi, qrPath ->
                                viewModel.saveMember(
                                    existing = existing,
                                    fullName = name,
                                    phoneNumber = phone,
                                    role = role,
                                    monthlySalary = salary,
                                    joiningDateIso = joiningIso,
                                    upiId = upi,
                                    qrImagePath = qrPath
                                )
                            },
                            onArchiveMember = { member, archived ->
                                viewModel.setMemberArchived(member, archived)
                            },
                            onUpdateBusinessName = { viewModel.updateBusinessName(it) },
                            onUpdatePerDayRule = { viewModel.updatePerDayRule(it) },
                            onCopyQrUri = { uri -> viewModel.copyQrImage(uri) },
                            onMemberClick = { memberId ->
                                navController.navigate(Routes.memberDetail(memberId))
                            }
                        )
                    }

                    composable(
                        route = Routes.MEMBER_DETAIL,
                        arguments = listOf(navArgument("memberId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val memberId = backStackEntry.arguments?.getLong("memberId") ?: 0L
                        MemberSalaryScreen(
                            memberId = memberId,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSetAttendance = { id, dateIso, status, note ->
                                viewModel.setAttendanceStatus(id, dateIso, status, note)
                            },
                            onRecordPayout = { id, dateIso, amount, note ->
                                viewModel.recordPayout(id, dateIso, amount, note)
                            },
                            onDeletePayout = { payoutId ->
                                viewModel.deletePayout(payoutId)
                            },
                            onToggleAutoWhatsApp = { enabled ->
                                viewModel.updateAutoWhatsAppReceipt(enabled)
                            },
                            onUpdateMemberQr = { member, uri ->
                                viewModel.updateMemberQr(member, uri)
                            }
                        )
                    }
                }
            }
        }
    }
}
