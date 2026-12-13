package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pdg_settings")

enum class SteeringMode(val label: String) {
    BUTTONS("Touch Arrows"),
    WHEEL("Steering Slider")
}

enum class CameraViewMode(val label: String) {
    CHASE("Chase Cam"),
    DYNAMIC_FAR("Wide Chase"),
    HOOD("Hood Cam")
}

enum class GraphicsQuality(val label: String) {
    BALANCED("Balanced 3D"),
    HIGH("High Detail")
}

data class GameSettings(
    val steeringMode: SteeringMode = SteeringMode.BUTTONS,
    val cameraMode: CameraViewMode = CameraViewMode.CHASE,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.BALANCED,
    val showMinimap: Boolean = true,
    val autoAccelerate: Boolean = false
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val STEERING_MODE = stringPreferencesKey("steering_mode")
        val CAMERA_MODE = stringPreferencesKey("camera_mode")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val SHOW_MINIMAP = booleanPreferencesKey("show_minimap")
        val AUTO_ACCELERATE = booleanPreferencesKey("auto_accelerate")
    }

    val settingsFlow: Flow<GameSettings> = context.dataStore.data.map { prefs ->
        GameSettings(
            steeringMode = prefs[Keys.STEERING_MODE]?.let { runCatching { SteeringMode.valueOf(it) }.getOrNull() }
                ?: SteeringMode.BUTTONS,
            cameraMode = prefs[Keys.CAMERA_MODE]?.let { runCatching { CameraViewMode.valueOf(it) }.getOrNull() }
                ?: CameraViewMode.CHASE,
            graphicsQuality = prefs[Keys.GRAPHICS_QUALITY]?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() }
                ?: GraphicsQuality.BALANCED,
            showMinimap = prefs[Keys.SHOW_MINIMAP] ?: true,
            autoAccelerate = prefs[Keys.AUTO_ACCELERATE] ?: false
        )
    }

    suspend fun setSteeringMode(mode: SteeringMode) {
        context.dataStore.edit { it[Keys.STEERING_MODE] = mode.name }
    }

    suspend fun setCameraMode(mode: CameraViewMode) {
        context.dataStore.edit { it[Keys.CAMERA_MODE] = mode.name }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.dataStore.edit { it[Keys.GRAPHICS_QUALITY] = quality.name }
    }

    suspend fun setShowMinimap(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_MINIMAP] = show }
    }

    suspend fun setAutoAccelerate(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ACCELERATE] = enabled }
    }
}
