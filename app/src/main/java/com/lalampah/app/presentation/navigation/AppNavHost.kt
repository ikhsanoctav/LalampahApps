package com.lalampah.app.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lalampah.app.domain.repository.DestinationRepository
import com.lalampah.app.presentation.components.LalampahBottomBar
import com.lalampah.app.presentation.screens.detail.DetailScreen
import com.lalampah.app.presentation.screens.explore.ExploreScreen
import com.lalampah.app.presentation.screens.home.HomeScreen
import com.lalampah.app.presentation.screens.home.HomeViewModel
import com.lalampah.app.presentation.screens.profile.ProfileScreen
import com.lalampah.app.presentation.screens.saved.SavedScreen

@Composable
fun AppNavHost(
    repository: DestinationRepository,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.provideFactory(repository)
    )

    Scaffold(
        bottomBar = {
            LalampahBottomBar(navController = navController)
        },
        modifier = modifier
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onNavigateToDetail = { destinationId ->
                        navController.navigate(Screen.Detail.createRoute(destinationId))
                    }
                )
            }
            composable(Screen.Explore.route) {
                ExploreScreen()
            }
            composable(Screen.Saved.route) {
                SavedScreen(
                    viewModel = homeViewModel,
                    onNavigateToDetail = { destinationId ->
                        navController.navigate(Screen.Detail.createRoute(destinationId))
                    }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen()
            }
            composable(
                route = Screen.Detail.route,
                arguments = listOf(
                    navArgument("destinationId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val destinationId = backStackEntry.arguments?.getString("destinationId") ?: ""
                DetailScreen(
                    destinationId = destinationId,
                    viewModel = homeViewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
