package rs.ruffle

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

object Destinations {
    const val HOME_ROUTE = "home"
    const val BROWSER_ROUTE = "browser"
}

@Composable
fun RuffleNavHost(
    navController: NavHostController = rememberNavController(),
    openSwf: (uri: Uri) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Destinations.HOME_ROUTE
    ) {
        composable(Destinations.HOME_ROUTE) {
            HomeRoute(
                onBrowse = { navController.navigate(Destinations.BROWSER_ROUTE) }
            )
        }
        composable(Destinations.BROWSER_ROUTE) {
            FileBrowserRoute(
                onBack = { navController.popBackStack() },
                onFileSelected = { uri -> openSwf(uri) }
            )
        }
    }
}
