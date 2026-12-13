package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.MissionCatalog
import com.example.ui.GameViewModel
import com.example.ui.screens.DriveWorldScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PdgTheme
import kotlinx.serialization.Serializable

@Serializable
object HomeHubRoute

@Serializable
data class DriveWorldRoute(val missionId: String)

@Serializable
object GarageRoute

@Serializable
object SettingsRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PdgTheme {
                val navController = rememberNavController()
                val viewModel: GameViewModel = viewModel()

                val careerState by viewModel.careerState.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
                val missionProgress by viewModel.missionProgress.collectAsStateWithLifecycle()
                val missionResult by viewModel.missionResult.collectAsStateWithLifecycle()
                val loadProgress by viewModel.loadProgress.collectAsStateWithLifecycle()
                val isWorldReady by viewModel.isWorldReady.collectAsStateWithLifecycle()
                val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
                val garageMessage by viewModel.garageMessage.collectAsStateWithLifecycle()

                NavHost(
                    navController = navController,
                    startDestination = HomeHubRoute
                ) {
                    composable<HomeHubRoute> {
                        HomeHubScreen(
                            careerState = careerState,
                            onStartFreeRoam = {
                                navController.navigate(DriveWorldRoute(MissionCatalog.FREE_ROAM.id))
                            },
                            onStartMission = { mission ->
                                navController.navigate(DriveWorldRoute(mission.id))
                            },
                            onOpenGarage = {
                                navController.navigate(GarageRoute)
                            },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute)
                            }
                        )
                    }

                    composable<DriveWorldRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<DriveWorldRoute>()
                        DriveWorldScreen(
                            missionId = route.missionId,
                            viewModel = viewModel,
                            careerState = careerState,
                            settings = settings,
                            telemetry = telemetry,
                            missionProgress = missionProgress,
                            missionResult = missionResult,
                            loadProgress = loadProgress,
                            isWorldReady = isWorldReady,
                            isPaused = isPaused,
                            onExitToHub = {
                                navController.popBackStack(HomeHubRoute, inclusive = false)
                            },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute)
                            }
                        )
                    }

                    composable<GarageRoute> {
                        GarageScreen(
                            careerState = careerState,
                            garageMessage = garageMessage,
                            onSelectOrUnlock = viewModel::selectOrUnlockVehicle,
                            onUpgradeEngine = viewModel::upgradeEngine,
                            onUpgradeNitro = viewModel::upgradeNitro,
                            onClearMessage = viewModel::clearGarageMessage,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = settings,
                            onSteeringModeChange = viewModel::setSteeringMode,
                            onCameraModeChange = viewModel::setCameraMode,
                            onGraphicsQualityChange = viewModel::setGraphicsQuality,
                            onShowMinimapChange = viewModel::setShowMinimap,
                            onAutoAccelerateChange = viewModel::setAutoAccelerate,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
