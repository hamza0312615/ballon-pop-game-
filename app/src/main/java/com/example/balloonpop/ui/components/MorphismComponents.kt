package com.example.balloonpop.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Level Dive Cinematic Animation Overlay.
 * Triggers a hyper-speed zoom into the chosen stage portal with speed lines,
 * sound-synced countdown, and smooth stage start!
 */
@Composable
fun LevelDiveOverlay(
    level: Int,
    zoneName: String = "Twilight Grove",
    onDiveFinished: () -> Unit
) {
    var diveProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startTime = System.currentTimeMillis()
        val duration = 850L
        while (System.currentTimeMillis() - startTime < duration) {
            diveProgress = ((System.currentTimeMillis() - startTime).toFloat() / duration).coerceIn(0f, 1f)
            delay(16L)
        }
        diveProgress = 1f
        onDiveFinished()
    }

    val cameraScale = 1.0f + diveProgress * 2.8f
    val alphaFade = (1.0f - (diveProgress - 0.7f).coerceAtLeast(0f) / 0.3f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE605050C))
            .clickable { onDiveFinished() } // Tap to skip
            .testTag("level_dive_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Hyperspace Speed Lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.width.coerceAtLeast(size.height)
            val rayCount = 28

            for (i in 0 until rayCount) {
                val angle = (i.toFloat() / rayCount) * (2f * PI.toFloat())
                val innerR = 40f + (diveProgress * maxR * 0.4f)
                val outerR = maxR * (0.3f + diveProgress * 0.8f)

                val start = Offset(
                    center.x + cos(angle) * innerR,
                    center.y + sin(angle) * innerR
                )
                val end = Offset(
                    center.x + cos(angle) * outerR,
                    center.y + sin(angle) * outerR
                )

                drawLine(
                    color = if (i % 2 == 0) Color(0x6633103D) else Color(0x66FFD700),
                    start = start,
                    end = end,
                    strokeWidth = 3f + diveProgress * 6f
                )
            }
        }

        // Diving Portal Ring
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .scale(cameraScale)
                    .shadow(24.dp, CircleShape, spotColor = Color(0xFFFFD700))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFFFFEA00), Color(0xFFF59E0B), Color(0xFFB45309))
                        )
                    )
                    .border(3.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$level",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            Text(
                text = "DIVING INTO STAGE $level",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 1.sp
            )

            Text(
                text = zoneName,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFA6F750)
            )
        }
    }
}
