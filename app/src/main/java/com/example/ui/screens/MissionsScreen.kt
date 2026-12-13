package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.CareerState
import com.example.game.missions.MissionCatalog
import com.example.game.missions.MissionSpec
import com.example.game.vehicle.VehicleCatalog
import com.example.ui.PdgUiStrings
import com.example.ui.theme.CardBorderCarbon
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldFuel
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MissionsScreen(
    career: CareerState,
    language: AppLanguage,
    strings: PdgUiStrings,
    onStartMission: (MissionSpec) -> Unit,
    onBack: () -> Unit
) {
    val missions = MissionCatalog.missions
    var selectedMission by remember { mutableStateOf(missions.first()) }

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
            .safeDrawingPadding()
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DeepCarbon)
                            .border(1.dp, CardBorderCarbon, CircleShape)
                            .testTag("missions_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = TextPrimary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = strings.missions.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }

                StatusChip(
                    icon = Icons.Rounded.MonetizationOn,
                    text = "$${career.credits}",
                    accent = ChampionshipGold
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left Scrollable 5 Missions List
                LazyColumn(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(missions, key = { _, m -> m.id }) { idx, m ->
                        val record = career.missionRecords[m.id]
                        val isSelected = selectedMission.id == m.id
                        val title = if (language == AppLanguage.KISWAHILI) m.titleSw else m.title

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) ElevatedCarbon else DeepCarbon)
                                .border(
                                    1.5.dp,
                                    if (isSelected) ChampionshipGold else CardBorderCarbon,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedMission = m }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("mission_row_${m.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_banner),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(width = 68.dp, height = 46.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. $title",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Best: ${formatTimeSec(record?.bestTimeSec)} • ${m.difficultyLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) ElectricCyan else TextSecondary
                                )
                            }
                            MedalTrioBadges(bestMedalRank = record?.bestMedalRank ?: 0)
                        }
                    }
                }

                // Right Mission Detail & Start Panel
                val selTitle = if (language == AppLanguage.KISWAHILI) selectedMission.titleSw else selectedMission.title
                val selRecord = career.missionRecords[selectedMission.id]
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepCarbon)
                        .border(1.5.dp, CardBorderCarbon, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = selTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampionshipGold
                        )
                        Text(
                            text = selectedMission.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        DetailStat("Time Limit", formatTimeSec(selectedMission.timeLimitSec))
                        DetailStat("Gold Target", formatTimeSec(selectedMission.goldTimeSec))
                        DetailStat("Base Reward", "$${selectedMission.rewardCredits}", ChampionshipGold)
                        DetailStat(
                            "Recommended",
                            VehicleCatalog.byId(selectedMission.recommendedVehicleId).name,
                            ElectricCyan
                        )
                        DetailStat("Best Time", formatTimeSec(selRecord?.bestTimeSec), EmeraldFuel)
                    }

                    Button(
                        onClick = { onStartMission(selectedMission) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldFuel,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("missions_start_button")
                    ) {
                        Text(
                            text = strings.startMission,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun MedalTrioBadges(bestMedalRank: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // Gold=3, Silver=2, Bronze=1
        MedalCircle(earned = bestMedalRank >= 3, color = ChampionshipGold)
        MedalCircle(earned = bestMedalRank >= 2, color = Color(0xFFD1D5DB))
        MedalCircle(earned = bestMedalRank >= 1, color = Color(0xFFCD7F32))
    }
}

@Composable
private fun MedalCircle(earned: Boolean, color: Color) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (earned) color.copy(alpha = 0.22f) else ElevatedCarbon)
            .border(1.5.dp, if (earned) color else TextMuted.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = if (earned) color else TextMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun DetailStat(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = valueColor)
    }
}

fun formatTimeSec(sec: Float?): String {
    if (sec == null || sec <= 0f) return "--:--.--"
    val totalCs = (sec * 100).toInt()
    val mins = totalCs / 6000
    val secs = (totalCs % 6000) / 100
    val cs = totalCs % 100
    return String.format(java.util.Locale.US, "%02d:%02d.%02d", mins, secs, cs)
}
