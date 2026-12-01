package com.example.ui

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.Carrier
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.CarrierSelectionScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RechargeScreen

object AppRoutes {
    const val HOME = "home"
    const val CARRIERS = "carriers"
    const val SCANNER = "scanner"
    const val RECHARGE_BASE = "recharge"
    const val RECHARGE_PATTERN = "recharge/{carrierId}?prefill={prefill}"

    fun rechargeRoute(carrier: Carrier, prefill: String = ""): String {
        val encodedPrefill = Uri.encode(prefill)
        return "$RECHARGE_BASE/${carrier.id}?prefill=$encodedPrefill"
    }
}

@Composable
fun RechargeApp(
    viewModel: MainViewModel = viewModel()
) {
    val navController = rememberNavController()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        NavHost(
            navController = navController,
            startDestination = AppRoutes.HOME,
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
            popEnterTransition = { fadeIn(animationSpec = tween(220)) },
            popExitTransition = { fadeOut(animationSpec = tween(180)) }
        ) {
            composable(AppRoutes.HOME) {
                HomeScreen(
                    historyItems = historyItems,
                    onSelectCarrierClick = {
                        navController.navigate(AppRoutes.CARRIERS)
                    },
                    onScanBarcodeClick = {
                        navController.navigate(AppRoutes.SCANNER)
                    },
                    onClearHistoryClick = {
                        viewModel.clearHistory()
                    }
                )
            }

            composable(AppRoutes.CARRIERS) {
                CarrierSelectionScreen(
                    onBackClick = { navController.popBackStack() },
                    onCarrierSelected = { carrier ->
                        navController.navigate(AppRoutes.rechargeRoute(carrier))
                    }
                )
            }

            composable(
                route = AppRoutes.RECHARGE_PATTERN,
                arguments = listOf(
                    navArgument("carrierId") { type = NavType.StringType },
                    navArgument("prefill") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val carrier = Carrier.fromId(backStackEntry.arguments?.getString("carrierId"))
                    ?: Carrier.LIBYANA
                val prefill = backStackEntry.arguments?.getString("prefill").orEmpty()

                RechargeScreen(
                    carrier = carrier,
                    initialCardCode = prefill,
                    onBackClick = { navController.popBackStack() },
                    onOpenScannerClick = {
                        navController.navigate(AppRoutes.SCANNER)
                    },
                    onOperationRecorded = { targetCarrier, status ->
                        viewModel.recordOperation(targetCarrier, status)
                    }
                )
            }

            composable(AppRoutes.SCANNER) {
                BarcodeScannerScreen(
                    onBackClick = { navController.popBackStack() },
                    onManualEntryClick = {
                        navController.navigate(AppRoutes.CARRIERS) {
                            popUpTo(AppRoutes.HOME) { inclusive = false }
                        }
                    },
                    onUseScannedCodeWithCarrier = { carrier, rawDigits ->
                        navController.navigate(AppRoutes.rechargeRoute(carrier, rawDigits)) {
                            popUpTo(AppRoutes.HOME) { inclusive = false }
                        }
                    }
                )
            }
        }
    }
}
