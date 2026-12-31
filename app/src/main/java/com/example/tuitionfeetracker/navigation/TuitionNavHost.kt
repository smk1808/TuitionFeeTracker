package com.example.tuitionfeetracker.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tuitionfeetracker.TuitionFeeTrackerApp
import com.example.tuitionfeetracker.ui.backup.BackupRoute
import com.example.tuitionfeetracker.ui.calendar.CalendarRoute
import com.example.tuitionfeetracker.ui.dashboard.DashboardRoute
import com.example.tuitionfeetracker.ui.fees.FeesRoute
import com.example.tuitionfeetracker.ui.reports.ReportsRoute
import com.example.tuitionfeetracker.ui.students.StudentDetailRoute
import com.example.tuitionfeetracker.ui.students.StudentFormRoute
import com.example.tuitionfeetracker.ui.students.StudentsRoute
import com.example.tuitionfeetracker.ui.theme.TuitionTheme
import com.example.tuitionfeetracker.viewmodel.AppViewModelFactory
import com.example.tuitionfeetracker.viewmodel.BackupViewModel
import com.example.tuitionfeetracker.viewmodel.CalendarViewModel
import com.example.tuitionfeetracker.viewmodel.DashboardViewModel
import com.example.tuitionfeetracker.viewmodel.FeesViewModel
import com.example.tuitionfeetracker.viewmodel.ReportsViewModel
import com.example.tuitionfeetracker.viewmodel.StudentDetailViewModel
import com.example.tuitionfeetracker.viewmodel.StudentFormViewModel
import com.example.tuitionfeetracker.viewmodel.StudentsViewModel

@Composable
fun TuitionFeeTrackerRoot(
    app: TuitionFeeTrackerApp,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route in NavRoutes.bottomNavRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = TuitionTheme.semanticColors.cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NavigationBar(
                            modifier = Modifier.padding(top = 1.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            BottomNavDestination.entries.forEach { destination ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == destination.route
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(destination.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) {
                                                destination.selectedIcon
                                            } else {
                                                destination.unselectedIcon
                                            },
                                            contentDescription = destination.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = destination.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                        Text(
                            text = "Built by SMK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoutes.DASHBOARD,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(120)) },
            popEnterTransition = { EnterTransition.None + fadeIn(animationSpec = tween(160)) },
            popExitTransition = { ExitTransition.None + fadeOut(animationSpec = tween(120)) }
        ) {
            composable(NavRoutes.DASHBOARD) {
                val vm: DashboardViewModel = viewModel(factory = AppViewModelFactory(app))
                DashboardRoute(
                    viewModel = vm,
                    onAddStudentClick = { navController.navigate(NavRoutes.STUDENT_ADD) },
                    onMarkFeeClick = { navigateTopLevel(NavRoutes.FEES) },
                    onViewAllStudentsClick = { navigateTopLevel(NavRoutes.STUDENTS) },
                    onBackupClick = { navController.navigate(NavRoutes.BACKUP) },
                    onStudentClick = { studentId ->
                        navController.navigate(NavRoutes.studentDetailRoute(studentId))
                    }
                )
            }

            composable(NavRoutes.STUDENTS) {
                val vm: StudentsViewModel = viewModel(factory = AppViewModelFactory(app))
                StudentsRoute(
                    viewModel = vm,
                    onAddStudentClick = { navController.navigate(NavRoutes.STUDENT_ADD) },
                    onStudentClick = { studentId ->
                        navController.navigate(NavRoutes.studentDetailRoute(studentId))
                    },
                    onEditStudentClick = { studentId ->
                        navController.navigate(NavRoutes.studentEditRoute(studentId))
                    }
                )
            }

            composable(NavRoutes.FEES) {
                val vm: FeesViewModel = viewModel(factory = AppViewModelFactory(app))
                FeesRoute(
                    viewModel = vm,
                    onStudentClick = { studentId ->
                        navController.navigate(NavRoutes.studentDetailRoute(studentId))
                    },
                    onAddStudentClick = { navController.navigate(NavRoutes.STUDENT_ADD) }
                )
            }

            composable(NavRoutes.CALENDAR) {
                val vm: CalendarViewModel = viewModel(factory = AppViewModelFactory(app))
                CalendarRoute(
                    viewModel = vm,
                    onStudentClick = { studentId ->
                        navController.navigate(NavRoutes.studentDetailRoute(studentId))
                    }
                )
            }

            composable(NavRoutes.REPORTS) {
                val vm: ReportsViewModel = viewModel(factory = AppViewModelFactory(app))
                ReportsRoute(viewModel = vm)
            }

            composable(NavRoutes.STUDENT_ADD) {
                val vm: StudentFormViewModel = viewModel(
                    factory = AppViewModelFactory(app = app, studentId = null)
                )
                StudentFormRoute(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = NavRoutes.STUDENT_EDIT,
                arguments = listOf(navArgument(NavRoutes.ARG_STUDENT_ID) { type = NavType.LongType })
            ) { backStackEntry ->
                val studentId = backStackEntry.arguments?.getLong(NavRoutes.ARG_STUDENT_ID) ?: 0L
                val vm: StudentFormViewModel = viewModel(
                    factory = AppViewModelFactory(app = app, studentId = studentId)
                )
                StudentFormRoute(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = NavRoutes.STUDENT_DETAIL,
                arguments = listOf(navArgument(NavRoutes.ARG_STUDENT_ID) { type = NavType.LongType })
            ) { backStackEntry ->
                val studentId = backStackEntry.arguments?.getLong(NavRoutes.ARG_STUDENT_ID) ?: 0L
                val vm: StudentDetailViewModel = viewModel(
                    factory = AppViewModelFactory(app = app, studentId = studentId)
                )
                StudentDetailRoute(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onEditClick = { id ->
                        navController.navigate(NavRoutes.studentEditRoute(id))
                    }
                )
            }

            composable(NavRoutes.BACKUP) {
                val vm: BackupViewModel = viewModel(factory = AppViewModelFactory(app))
                BackupRoute(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
