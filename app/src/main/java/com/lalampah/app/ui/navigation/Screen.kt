package com.lalampah.app.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object BiometricUnlock : Screen("biometric_unlock")
    object Onboarding : Screen("onboarding")
    object Login : Screen("login")
    object ForgotPassword : Screen("forgot_password")
    object Home : Screen("home")
    object Rute : Screen("rute")
    object Search : Screen("search")
    object DetailRute : Screen("detail_rute/{routeCode}") {
        fun createRoute(routeCode: String) = "detail_rute/$routeCode"
    }
    object Notification : Screen("notification")
    object News : Screen("news")
    object NewsDetail : Screen("news_detail/{newsId}") {
        fun createRoute(newsId: String) = "news_detail/$newsId"
    }
    object Profile : Screen("profile")
    object EditProfile : Screen("edit_profile")
    object PaymentMethods : Screen("payment_methods")
    object TripHistory : Screen("trip_history")
    object QrisScan : Screen("qris_scan")
    object TransactionDetail : Screen("transaction_detail?wallet={wallet}&routeTitle={routeTitle}&amount={amount}&txId={txId}") {
        fun createRoute(
            wallet: String = "ShopeePay",
            routeTitle: String = "TMB-01: Dago - Leuwi Panjang",
            amount: String = "Rp. 5.000",
            txId: String = "LP-9823412"
        ): String {
            val encodedWallet = android.net.Uri.encode(wallet)
            val encodedTitle = android.net.Uri.encode(routeTitle)
            val encodedAmount = android.net.Uri.encode(amount)
            val encodedTx = android.net.Uri.encode(txId)
            return "transaction_detail?wallet=$encodedWallet&routeTitle=$encodedTitle&amount=$encodedAmount&txId=$encodedTx"
        }
    }
    object DigitalTicket : Screen("digital_ticket?routeTitle={routeTitle}&txId={txId}&paymentMethod={paymentMethod}") {
        fun createRoute(
            routeTitle: String = "TMB-01: Dago - Leuwi Panjang",
            txId: String = "LP-9823412",
            paymentMethod: String = "DANA"
        ): String {
            val encodedTitle = android.net.Uri.encode(routeTitle)
            val encodedTx = android.net.Uri.encode(txId)
            val encodedMethod = android.net.Uri.encode(paymentMethod)
            return "digital_ticket?routeTitle=$encodedTitle&txId=$encodedTx&paymentMethod=$encodedMethod"
        }
    }
}
