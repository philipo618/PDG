package com.example

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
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
import com.example.game.missions.MissionCatalog
import com.example.ui.PdgGameViewModel
import com.example.ui.StringsL10n
import com.example.ui.screens.AssetInspectorScreen
import com.example.ui.screens.AssetLibraryScreen
import com.example.ui.screens.DrivingScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.PdgTheme
import kotlinx.serialization.Serializable

@Serializable
object SplashRoute

@Serializable
object MainMenuRoute

@Serializable
object GarageRoute

@Serializable
object MissionsRoute

@Serializable
data class DriveRoute(val missionId: String)

@Serializable
object SettingsRoute

@Serializable
object AssetLibraryRoute

@Serializable
data class AssetInspectorRoute(val assetId: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        enableEdgeToEdge()
        setContent {
            PdgTheme {
                val navController = rememberNavController()
                val viewModel: PdgGameViewModel = viewModel()

                val career by viewModel.careerState.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val manifestState by viewModel.manifestState.collectAsStateWithLifecycle()
                val missionResult by viewModel.lastMissionResult.collectAsStateWithLifecycle()
                val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
                val strings = StringsL10n.forLang(settings.language)

                NavHost(
                    navController = navController,
                    startDestination = SplashRoute
                ) {
                    composable<SplashRoute> {
                        SplashScreen(
                            strings = strings,
                            onContinue = {
                                navController.navigate(MainMenuRoute) {
                                    popUpTo(SplashRoute) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<MainMenuRoute> {
                        MainMenuScreen(
                            career = career,
                            strings = strings,
                            onCareerClick = {
                                val nextMission = viewModel.nextCareerMission(career)
                                viewModel.clearMissionResult()
                                navController.navigate(DriveRoute(nextMission.id))
                            },
                            onFreeRoamClick = {
                                viewModel.clearMissionResult()
                                navController.navigate(DriveRoute(MissionCatalog.FREE_ROAM.id))
                            },
                            onGarageClick = {
                                navController.navigate(GarageRoute)
                            },
                            onMissionsClick = {
                                navController.navigate(MissionsRoute)
                            },
                            onSettingsClick = {
                                navController.navigate(SettingsRoute)
                            },
                            onExitClick = {
                                finish()
                            }
                        )
                    }

                    composable<GarageRoute> {
                        GarageScreen(
                            career = career,
                            settings = settings,
                            strings = strings,
                            actionMessage = actionMessage,
                            onClearMessage = viewModel::clearActionMessage,
                            onSelectVehicle = viewModel::selectVehicle,
                            onUnlockVehicle = viewModel::unlockVehicle,
                            onUpgradeStat = viewModel::upgradeStat,
                            onSetVehicleAppearance = viewModel::setVehicleAppearance,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<MissionsRoute> {
                        MissionsScreen(
                            career = career,
                            language = settings.language,
                            strings = strings,
                            onStartMission = { mission ->
                                viewModel.clearMissionResult()
                                navController.navigate(DriveRoute(mission.id))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<DriveRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<DriveRoute>()
                        val hasNext = viewModel.getNextMission(route.missionId) != null
                        DrivingScreen(
                            missionId = route.missionId,
                            career = career,
                            settings = settings,
                            strings = strings,
                            audioEngine = viewModel.audioEngine,
                            missionResult = missionResult,
                            hasNextMission = hasNext,
                            onMissionOutcome = viewModel::handleMissionOutcome,
                            onFreeRoamCommit = viewModel::commitFreeRoamDistance,
                            onCameraCyclePersist = viewModel::updateCameraMode,
                            onClearResult = viewModel::clearMissionResult,
                            onNavigateMission = { nextId ->
                                navController.navigate(DriveRoute(nextId)) {
                                    popUpTo(DriveRoute(route.missionId)) { inclusive = true }
                                }
                            },
                            onReturnToGarage = {
                                navController.navigate(GarageRoute) {
                                    popUpTo(MainMenuRoute) { inclusive = false }
                                }
                            },
                            onExitToMenu = {
                                navController.popBackStack(MainMenuRoute, inclusive = false)
                            }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = settings,
                            onSave = viewModel::saveSettings,
                            onReset = viewModel::resetSettings,
                            onOpenAssetLibrary = {
                                navController.navigate(AssetLibraryRoute)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AssetLibraryRoute> {
                        AssetLibraryScreen(
                            manifestState = manifestState,
                            strings = strings,
                            onInspectAsset = { entry ->
                                navController.navigate(AssetInspectorRoute(entry.id))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AssetInspectorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<AssetInspectorRoute>()
                        val entry = viewModel.findAssetById(route.assetId)
                        AssetInspectorScreen(
                            entry = entry,
                            settings = settings,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
