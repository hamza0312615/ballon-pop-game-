package com.example.balloonpop.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.ui.components.JewelButton
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.PopsterMascot
import com.example.balloonpop.ui.components.PopsterMood
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyIconButton
import com.example.balloonpop.ui.components.ToyPanelDialog
import com.example.balloonpop.ui.components.ToyPanelInsetGradient
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight

/**
 * Pass 32 — Custom Challenge Creator Dialog on the unified Violet Toy Panel skin.
 * Replaces legacy AmberDialogFrame and JellyButton call sites.
 */
@Composable
fun CustomChallengeDialog(
    initialTimeSeconds: Int = 15,
    initialTargetPops: Int = 23,
    initialMaxMisses: Int = 4,
    onStartChallenge: (timeSeconds: Int, targetPops: Int, maxMisses: Int) -> Unit,
    onClose: () -> Unit
) {
    var timeSeconds by remember { mutableIntStateOf(initialTimeSeconds) }
    var targetPops by remember { mutableIntStateOf(initialTargetPops) }
    var maxMisses by remember { mutableIntStateOf(initialMaxMisses) }

    ToyPanelDialog(
        onDismiss = onClose,
        ribbonText = "CUSTOM CHALLENGE",
        subtitle = "Design your own balloon run",
        closeTestTag = "custom_challenge_close_button",
        dialogTestTag = "custom_challenge_dialog",
        mascotSlot = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ToyPanelInsetGradient)
                    .border(1.2.dp, ToyVioletPanelLight.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PopsterMascot(mood = PopsterMood.CHEER, size = 44.dp)
                Text(
                    text = "Pick a preset or tune time, target pops, and miss limits.",
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = CreamText,
                    lineHeight = 16.sp
                )
            }
        },
        heroSlot = {
            JewelButton(
                text = "START CHALLENGE",
                onClick = { onStartChallenge(timeSeconds, targetPops, maxMisses) },
                style = JewelButtonStyle.SUNSET,
                minHeight = 54.dp,
                testTag = "start_custom_challenge_btn",
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        // Quick Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PresetChip(
                label = "23 in 15s (4 miss)",
                isSelected = timeSeconds == 15 && targetPops == 23 && maxMisses == 4,
                onClick = {
                    timeSeconds = 15
                    targetPops = 23
                    maxMisses = 4
                }
            )
            PresetChip(
                label = "15 in 10s (3 miss)",
                isSelected = timeSeconds == 10 && targetPops == 15 && maxMisses == 3,
                onClick = {
                    timeSeconds = 10
                    targetPops = 15
                    maxMisses = 3
                }
            )
            PresetChip(
                label = "45 in 30s (6 miss)",
                isSelected = timeSeconds == 30 && targetPops == 45 && maxMisses == 6,
                onClick = {
                    timeSeconds = 30
                    targetPops = 45
                    maxMisses = 6
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChallengeStepperRow(
                glyph = ToyGlyph.CLOCK,
                label = "Time Limit",
                valueText = "${timeSeconds}s",
                onDecrement = { timeSeconds = (timeSeconds - 5).coerceAtLeast(5) },
                onIncrement = { timeSeconds = (timeSeconds + 5).coerceAtMost(120) },
                minusTag = "custom_time_minus",
                plusTag = "custom_time_plus"
            )
            ChallengeStepperRow(
                glyph = ToyGlyph.BALLOON,
                label = "Target Balloons",
                valueText = "$targetPops",
                onDecrement = {
                    val step = if (targetPops > 30) 5 else 2
                    targetPops = (targetPops - step).coerceAtLeast(5)
                },
                onIncrement = {
                    val step = if (targetPops >= 30) 5 else 2
                    targetPops = (targetPops + step).coerceAtMost(150)
                },
                minusTag = "custom_pops_minus",
                plusTag = "custom_pops_plus"
            )
            ChallengeStepperRow(
                glyph = ToyGlyph.WARNING,
                label = "Max Misses",
                valueText = "$maxMisses",
                onDecrement = { maxMisses = (maxMisses - 1).coerceAtLeast(1) },
                onIncrement = { maxMisses = (maxMisses + 1).coerceAtMost(20) },
                minusTag = "custom_misses_minus",
                plusTag = "custom_misses_plus"
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(DesignTokens.ShapePill)
            .background(if (isSelected) ToyOrangeTop else ToyVioletPanelDark)
            .border(
                width = 1.5.dp,
                color = if (isSelected) Color.White else ToyVioletPanelLight,
                shape = DesignTokens.ShapePill
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun ChallengeStepperRow(
    glyph: ToyGlyph,
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    minusTag: String,
    plusTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ToyPanelInsetGradient)
            .border(1.2.dp, ToyVioletPanelLight.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            ToyIcon(glyph = glyph, size = 20.dp, tint = ToyGold)
            Text(
                text = label,
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = CreamText
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ToyIconButton(
                glyph = ToyGlyph.MINUS,
                onClick = onDecrement,
                contentDescription = "Decrease $label",
                style = JewelButtonStyle.PLUM,
                visualSize = 40.dp,
                iconSize = 16.dp,
                shape = CircleShape,
                testTag = minusTag
            )
            Text(
                text = valueText,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = ToyGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(46.dp)
            )
            ToyIconButton(
                glyph = ToyGlyph.PLUS,
                onClick = onIncrement,
                contentDescription = "Increase $label",
                style = JewelButtonStyle.GOLD,
                visualSize = 40.dp,
                iconSize = 16.dp,
                shape = CircleShape,
                testTag = plusTag
            )
        }
    }
}
