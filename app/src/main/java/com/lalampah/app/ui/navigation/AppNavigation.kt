package com.lalampah.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lalampah.app.ui.components.BottomTab
import com.lalampah.app.ui.screens.*

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        enterTransition = { fadeIn(animationSpec = tween(300)) },
        exitTransition = { fadeOut(animationSpec = tween(300)) }
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToBiometric = {
                    navController.navigate(Screen.BiometricUnlock.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToOnboarding = {
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.BiometricUnlock.route) {
            BiometricUnlockScreen(
                onUnlockSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.BiometricUnlock.route) { inclusive = true }
                    }
                },
                onFallbackToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.BiometricUnlock.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinishOnboarding = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToForgotPassword = {
                    navController.navigate(Screen.ForgotPassword.route)
                }
            )
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                onBack = {
                    navController.popBackStack()
                },
                onResetSuccess = {
                    navController.popBackStack()
                }
            )
        }

        // Home Page (Beranda)
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToSearch = {
                    navController.navigate(Screen.Search.route)
                },
                onNavigateToRute = {
                    navController.navigate(Screen.Rute.route)
                },
                onNavigateToNotification = {
                    navController.navigate(Screen.Notification.route)
                },
                onNavigateToDetail = { routeCode ->
                    navController.navigate(Screen.DetailRute.createRoute(routeCode))
                },
                onTabSelected = { tab ->
                    handleBottomTabNavigation(navController, tab)
                },
                onNavigateToFullTicket = { routeTitle, txId, paymentMethod ->
                    navController.navigate(Screen.DigitalTicket.createRoute(routeTitle, txId, paymentMethod))
                }
            )
        }

        // Rute Page
        composable(Screen.Rute.route) {
            RuteScreen(
                onNavigateToDetail = { routeCode ->
                    navController.navigate(Screen.DetailRute.createRoute(routeCode))
                },
                onNavigateToNotification = {
                    navController.navigate(Screen.Notification.route)
                },
                onTabSelected = { tab ->
                    handleBottomTabNavigation(navController, tab)
                }
            )
        }

        // Search / Trip Planner Screen
        composable(Screen.Search.route) {
            SearchTripScreen(
                onNavigateToDetail = { routeCode ->
                    navController.navigate(Screen.DetailRute.createRoute(routeCode))
                },
                onTabSelected = { tab ->
                    handleBottomTabNavigation(navController, tab)
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Detail Rute Screen
        composable(
            route = Screen.DetailRute.route,
            arguments = listOf(
                navArgument("routeCode") {
                    type = NavType.StringType
                    defaultValue = "K1"
                }
            )
        ) { backStackEntry ->
            val routeCode = backStackEntry.arguments?.getString("routeCode") ?: "K1"
            DetailRuteScreen(
                routeCode = routeCode,
                onBack = {
                    navController.popBackStack()
                },
                onNavigateToRoute = { newCode ->
                    if (!newCode.equals(routeCode, ignoreCase = true)) {
                        navController.navigate(Screen.DetailRute.createRoute(newCode))
                    }
                },
                onNavigateToQris = {
                    navController.navigate(Screen.QrisScan.route)
                }
            )
        }

        // Notification Screen
        composable(Screen.Notification.route) {
            NotificationScreen(
                onBack = {
                    navController.popBackStack()
                },
                onNavigateToTicket = { routeTitle, txId ->
                    navController.navigate(Screen.DigitalTicket.createRoute(routeTitle, txId))
                },
                onNavigateToRoute = { routeCode ->
                    navController.navigate(Screen.DetailRute.createRoute(routeCode))
                },
                onNavigateToNews = { newsId ->
                    navController.navigate(Screen.NewsDetail.createRoute(newsId))
                }
            )
        }

        // Berita Tab
        composable(Screen.News.route) {
            NewsScreen(
                onTabSelected = { tab ->
                    handleBottomTabNavigation(navController, tab)
                },
                onNavigateToDetail = { newsId ->
                    navController.navigate(Screen.NewsDetail.createRoute(newsId))
                },
                onNavigateToNotification = {
                    navController.navigate(Screen.Notification.route)
                }
            )
        }

        // Detail Berita Screen
        composable(
            route = Screen.NewsDetail.route,
            arguments = listOf(
                navArgument("newsId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val newsId = backStackEntry.arguments?.getString("newsId") ?: ""
            DetailNewsScreen(
                newsId = newsId,
                onBack = { navController.popBackStack() },
                onNavigateToRute = { routeCode ->
                    navController.navigate(Screen.DetailRute.createRoute(routeCode))
                },
                onNavigateToNewsDetail = { nextNewsId ->
                    navController.navigate(Screen.NewsDetail.createRoute(nextNewsId))
                }
            )
        }

        // Profile Tab
        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigateToEditProfile = {
                    navController.navigate(Screen.EditProfile.route)
                },
                onNavigateToPaymentMethods = {
                    navController.navigate(Screen.PaymentMethods.route)
                },
                onNavigateToTripHistory = {
                    navController.navigate(Screen.TripHistory.route)
                },
                onLogout = {
                    com.lalampah.app.data.repository.UserProfileRepository.logout(context)
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onTabSelected = { tab ->
                    handleBottomTabNavigation(navController, tab)
                }
            )
        }

        // Edit Profile Screen
        composable(Screen.EditProfile.route) {
            EditProfileScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // Payment Methods Screen
        composable(Screen.PaymentMethods.route) {
            PaymentMethodScreen(
                onBack = { navController.popBackStack() },
                onNavigateToAllHistory = {
                    navController.navigate(Screen.TripHistory.route)
                },
                onNavigateToTransactionDetail = { wallet, title, amount, txId ->
                    navController.navigate(
                        Screen.TransactionDetail.createRoute(
                            wallet = wallet,
                            routeTitle = title,
                            amount = amount,
                            txId = txId
                        )
                    )
                }
            )
        }

        // Trip History Screen
        composable(Screen.TripHistory.route) {
            TripHistoryScreen(
                onBack = { navController.popBackStack() },
                onNavigateToDetail = { routeCode ->
                    navController.navigate(Screen.DetailRute.createRoute(routeCode))
                },
                onNavigateToNotification = {
                    navController.navigate(Screen.Notification.route)
                }
            )
        }

        // QRIS Scanner Screen
        composable(Screen.QrisScan.route) {
            QrisScannerScreen(
                onBack = {
                    navController.popBackStack()
                },
                onPaymentSuccess = { walletName, routeTitle, amount, txId ->
                    navController.navigate(
                        Screen.TransactionDetail.createRoute(
                            wallet = walletName,
                            routeTitle = routeTitle,
                            amount = amount,
                            txId = txId
                        )
                    ) {
                        popUpTo(Screen.QrisScan.route) { inclusive = true }
                    }
                }
            )
        }

        // Transaction Detail (Success Receipt) Screen
        composable(
            route = Screen.TransactionDetail.route,
            arguments = listOf(
                navArgument("wallet") {
                    type = NavType.StringType
                    defaultValue = "ShopeePay"
                },
                navArgument("routeTitle") {
                    type = NavType.StringType
                    defaultValue = "TMB-01: Dago – Leuwi Panjang"
                },
                navArgument("amount") {
                    type = NavType.StringType
                    defaultValue = "Rp. 5.000"
                },
                navArgument("txId") {
                    type = NavType.StringType
                    defaultValue = "LP-9823412"
                }
            )
        ) { backStackEntry ->
            val rawWallet = backStackEntry.arguments?.getString("wallet") ?: "ShopeePay"
            val rawRouteTitle = backStackEntry.arguments?.getString("routeTitle") ?: "TMB-01: Dago – Leuwi Panjang"
            val rawAmount = backStackEntry.arguments?.getString("amount") ?: "Rp 5.000"
            val rawTxId = backStackEntry.arguments?.getString("txId") ?: "LP-9823412"

            val wallet = android.net.Uri.decode(rawWallet).replace("+", " ")
            val routeTitle = android.net.Uri.decode(rawRouteTitle).replace("+", " ")
            val amount = android.net.Uri.decode(rawAmount).replace("+", " ")
            val txId = android.net.Uri.decode(rawTxId).replace("+", " ")

            TransactionDetailScreen(
                walletName = wallet,
                routeTitle = routeTitle,
                amount = amount,
                txId = txId,
                onClose = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                },
                onViewTicket = {
                    navController.navigate(
                        Screen.DigitalTicket.createRoute(
                            routeTitle = routeTitle,
                            txId = txId,
                            paymentMethod = wallet
                        )
                    )
                },
                onBackToHome = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }

        // Digital Ticket Screen
        composable(
            route = Screen.DigitalTicket.route,
            arguments = listOf(
                navArgument("routeTitle") {
                    type = NavType.StringType
                    defaultValue = "TMB-01: Dago – Leuwi Panjang"
                },
                navArgument("txId") {
                    type = NavType.StringType
                    defaultValue = "LP-9823412"
                },
                navArgument("paymentMethod") {
                    type = NavType.StringType
                    defaultValue = "DANA"
                }
            )
        ) { backStackEntry ->
            val rawRouteTitle = backStackEntry.arguments?.getString("routeTitle") ?: "TMB-01: Dago – Leuwi Panjang"
            val rawTxId = backStackEntry.arguments?.getString("txId") ?: "LP-9823412"
            val rawPaymentMethod = backStackEntry.arguments?.getString("paymentMethod") ?: "DANA"
            val routeTitle = android.net.Uri.decode(rawRouteTitle).replace("+", " ")
            val txId = android.net.Uri.decode(rawTxId).replace("+", " ")
            val paymentMethod = android.net.Uri.decode(rawPaymentMethod).replace("+", " ")

            DigitalTicketScreen(
                routeTitle = routeTitle,
                txId = txId,
                paymentMethod = paymentMethod,
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

private fun handleBottomTabNavigation(
    navController: NavHostController,
    tab: BottomTab
) {
    if (tab == BottomTab.QRIS) {
        navController.navigate(Screen.QrisScan.route)
        return
    }

    val destinationRoute = when (tab) {
        BottomTab.BERANDA -> Screen.Home.route
        BottomTab.RUTE -> Screen.Rute.route
        BottomTab.QRIS -> Screen.QrisScan.route
        BottomTab.BERITA -> Screen.News.route
        BottomTab.PROFIL -> Screen.Profile.route
    }

    val currentRoute = navController.currentBackStackEntry?.destination?.route
    if (currentRoute == destinationRoute) {
        return
    }

    if (destinationRoute == Screen.Home.route) {
        // Pop back to Home if it exists in back stack
        val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
        if (!popped) {
            navController.navigate(Screen.Home.route) {
                popUpTo(0) { inclusive = false }
                launchSingleTop = true
            }
        }
    } else {
        navController.navigate(destinationRoute) {
            popUpTo(Screen.Home.route) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
}
