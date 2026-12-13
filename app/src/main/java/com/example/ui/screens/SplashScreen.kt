package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.PdgUiStrings
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldFuel
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.NitroCoral
import com.example.ui.theme.RacingBlue
import com.example.ui.theme.TextPrimary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    strings: PdgUiStrings,
    onContinue: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "splash_anim")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val gaugeSweep by transition.animateFloat(
        initialValue = 35f,
        targetValue = 165f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gauge"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
            .clickable(onClick = onContinue)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner),
            contentDescription = "PDG Tanzania Racing",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightAsphalt.copy(alpha = 0.72f),
                            MidnightAsphalt.copy(alpha = 0.35f),
                            MidnightAsphalt.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Tanzanian flag-inspired ribbon in top-left corner
        Row(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
        ) {
            Box(Modifier.size(width = 18.dp, height = 10.dp).background(EmeraldFuel))
            Box(Modifier.size(width = 8.dp, height = 10.dp).background(ChampionshipGold))
            Box(Modifier.size(width = 14.dp, height = 10.dp).background(Color.Black))
            Box(Modifier.size(width = 8.dp, height = 10.dp).background(ChampionshipGold))
            Box(Modifier.size(width = 18.dp, height = 10.dp).background(RacingBlue))
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Speedometer dial gauge above PDG title
            Canvas(modifier = Modifier.size(width = 160.dp, height = 74.dp)) {
                val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                val arcSize = Size(size.width - 20.dp.toPx(), (size.width - 20.dp.toPx()))
                val topLeft = Offset(10.dp.toPx(), 10.dp.toPx())
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
                drawArc(
                    brush = Brush.horizontalGradient(listOf(ElectricCyan, ChampionshipGold, NitroCoral)),
                    startAngle = 180f,
                    sweepAngle = gaugeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
                val needleRad = Math.toRadians((180.0 + gaugeSweep))
                val cx = size.width / 2f
                val cy = size.height - 4.dp.toPx()
                val r = arcSize.width / 2f - 8.dp.toPx()
                drawLine(
                    color = ChampionshipGold,
                    start = Offset(cx, cy),
                    end = Offset(
                        cx + (cos(needleRad) * r).toFloat(),
                        cy + (sin(needleRad) * r).toFloat()
                    ),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            Text(
                text = "PDG",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp
                ),
                color = TextPrimary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChampionshipGold)
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "TANZANIA RACING",
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp),
                    color = MidnightAsphalt
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.driveRaceComplete,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary.copy(alpha = 0.92f)
            )
        }

        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(
                containerColor = ChampionshipGold.copy(alpha = 0.95f),
                contentColor = MidnightAsphalt
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 22.dp)
                .height(50.dp)
                .width(240.dp)
                .alpha(pulseAlpha)
                .testTag("splash_start_button")
        ) {
            Text(
                text = strings.tapToStart,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
