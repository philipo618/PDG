package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CameraViewMode
import com.example.data.local.GameSettings
import com.example.data.local.GraphicsQuality
import com.example.data.local.SteeringMode
import com.example.ui.theme.CardBorderCarbon
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.NitroCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onSteeringModeChange: (SteeringMode) -> Unit,
    onCameraModeChange: (CameraViewMode) -> Unit,
    onGraphicsQualityChange: (GraphicsQuality) -> Unit,
    onShowMinimapChange: (Boolean) -> Unit,
    onAutoAccelerateChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepCarbon)
                        .border(1.dp, CardBorderCarbon, CircleShape)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "CONTROLS & ENGINE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Customize driving feel & 3D rendering",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            SettingsChoiceCard(
                title = "Steering Control",
                subtitle = "Choose between dual thumb arrows or an analog steering slider",
                options = SteeringMode.entries.map { it to it.label },
                selected = settings.steeringMode,
                onSelect = onSteeringModeChange
            )

            Spacer(Modifier.height(14.dp))

            SettingsChoiceCard(
                title = "Camera Angle",
                subtitle = "Default chase perspective in the 3D city",
                options = CameraViewMode.entries.map { it to it.label },
                selected = settings.cameraMode,
                onSelect = onCameraModeChange
            )

            Spacer(Modifier.height(14.dp))

            SettingsChoiceCard(
                title = "3D Graphics Quality",
                subtitle = "Adjust anti-aliasing and post-processing detail",
                options = GraphicsQuality.entries.map { it to it.label },
                selected = settings.graphicsQuality,
                onSelect = onGraphicsQualityChange
            )

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(DeepCarbon)
                    .border(1.dp, CardBorderCarbon, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToggleRow(
                    title = "City Radar Mini-Map",
                    subtitle = "Display live road grid, checkpoints, and petrol bays",
                    checked = settings.showMinimap,
                    testTag = "toggle_minimap",
                    onCheckedChange = onShowMinimapChange
                )
                ToggleRow(
                    title = "Auto-Accelerate Assist",
                    subtitle = "Maintain forward throttle automatically unless braking",
                    checked = settings.autoAccelerate,
                    testTag = "toggle_auto_accel",
                    onCheckedChange = onAutoAccelerateChange
                )
            }
        }
    }
}

@Composable
private fun <T> SettingsChoiceCard(
    title: String,
    subtitle: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DeepCarbon)
            .border(1.dp, CardBorderCarbon, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(2.dp))
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) NitroCoral else ElevatedCarbon)
                        .border(
                            1.dp,
                            if (isSelected) NitroCoral else CardBorderCarbon,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(value) }
                        .padding(vertical = 11.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightAsphalt,
                checkedTrackColor = ElectricCyan
            )
        )
    }
}
