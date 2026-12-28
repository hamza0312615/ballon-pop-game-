package com.example.balloonpop.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.GameMode
import com.example.balloonpop.ui.components.JewelButton
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.StageWorldBackdrop
import com.example.balloonpop.ui.components.TopBar
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyIconButton
import com.example.balloonpop.ui.components.ToyPanelCard
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.CreamTextMuted
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyCyanTop
import com.example.balloonpop.ui.theme.ToyGoldHighlight
import com.example.balloonpop.ui.theme.ToyGoldTop
import com.example.balloonpop.ui.theme.ToyLimeLight
import com.example.balloonpop.ui.theme.ToyLimeMid
import com.example.balloonpop.ui.theme.ToyPinkTop
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight

private data class EndlessDoorSpec(
    val mode: GameMode,
    val title: String,
    val glyph: ToyGlyph,
    val accent: Color,
    val ruleChips: List<String>,
    val extraBadge: String? = null,
    val testTag: String
)

/**
 * Pass 32 Step 8: Endless Modes Screen.
 * StageWorldBackdrop, standard TopBar + back ToyIconButton, 4 Toy Panel door
 * cards with crisp rule chips and personal bests, gold rim on selection, and
 * one lime START hero at the bottom.
 */
@Composable
fun EndlessModeScreen(
    onStartMode: (GameMode) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    highScore: Int = 0,
    classicBest: Int = 0,
    timeRushBest: Int = 0,
    arcadeBest: Int = 0,
    zenBest: Int = 0,
    lives: Int = 3,
    coins: Int = 0,
    gems: Int = 0,
    winStreak: Int = 0,
    onOpenShop: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    var selectedMode by remember { mutableStateOf(GameMode.CLASSIC) }

    val doors = remember {
        listOf(
            EndlessDoorSpec(
                mode = GameMode.CLASSIC,
                title = "Classic Survival",
                glyph = ToyGlyph.TARGET,
                accent = ToyLimeMid,
                ruleChips = listOf("3 lives", "Miss = -1 life", "Bomb = -1 life"),
                testTag = "mode_card_classic"
            ),
            EndlessDoorSpec(
                mode = GameMode.TIME_RUSH,
                title = "Time Rush",
                glyph = ToyGlyph.CLOCK,
                accent = ToyGoldTop,
                ruleChips = listOf("60 seconds", "Score attack", "Bomb = -20 pts"),
                testTag = "mode_card_time_rush"
            ),
            EndlessDoorSpec(
                mode = GameMode.ARCADE,
                title = "Arcade Frenzy",
                glyph = ToyGlyph.FLAME,
                accent = ToyPinkTop,
                ruleChips = listOf("Fast & wild", "Bomb waves", "Misses are free"),
                testTag = "mode_card_arcade"
            ),
            EndlessDoorSpec(
                mode = GameMode.ZEN,
                title = "Zen Popping",
                glyph = ToyGlyph.LOTUS,
                accent = ToyCyanTop,
                ruleChips = listOf("No losing", "No bombs", "Just relax"),
                extraBadge = "GREAT FOR PRACTICE",
                testTag = "mode_card_zen"
            )
        )
    }

    fun bestFor(mode: GameMode): Int = when (mode) {
        GameMode.CLASSIC -> classicBest
        GameMode.TIME_RUSH -> timeRushBest
        GameMode.ARCADE -> arcadeBest
        GameMode.ZEN -> zenBest
        GameMode.CAMPAIGN -> highScore
    }

    StageWorldBackdrop(
        modifier = modifier
            .fillMaxSize()
            .testTag("endless_mode_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = DesignTokens.ScreenPadding, vertical = DesignTokens.Space12),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12)
        ) {
            TopBar(
                coins = coins,
                gems = gems,
                lives = lives,
                maxLives = 3,
                showLives = false,
                winStreak = winStreak,
                onOpenShop = onOpenShop,
                onOpenSettings = onOpenSettings,
                leadingContent = {
                    ToyIconButton(
                        glyph = ToyGlyph.BACK,
                        contentDescription = "Back",
                        style = JewelButtonStyle.PLUM,
                        size = 44.dp,
                        iconSize = 20.dp,
                        testTag = "endless_back_button",
                        onClick = onClose
                    )
                }
            )

            // Header Title
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "ENDLESS MODES",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = CreamText,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Pick an arena and chase your best score",
                    fontFamily = NunitoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamTextMuted,
                    textAlign = TextAlign.Center
                )
            }

            // 4 Toy Panel Mode Door Cards
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(doors, key = { it.mode.name }) { spec ->
                    EndlessDoorCard(
                        spec = spec,
                        bestScore = bestFor(spec.mode),
                        isSelected = selectedMode == spec.mode,
                        onSelect = { selectedMode = spec.mode }
                    )
                }
            }

            // Single Lime START Hero
            val selectedSpec = doors.first { it.mode == selectedMode }
            JewelButton(
                text = "START ${selectedSpec.title.uppercase()}",
                style = JewelButtonStyle.SUNSET,
                minHeight = 56.dp,
                testTag = "endless_start_button",
                leading = {
                    ToyIcon(glyph = ToyGlyph.PLAY, size = 18.dp, tint = JewelButtonStyle.SUNSET.textColor)
                },
                onClick = { onStartMode(selectedMode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun EndlessDoorCard(
    spec: EndlessDoorSpec,
    bestScore: Int,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "endless_door_scale"
    )

    ToyPanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onSelect
            )
            .testTag(spec.testTag),
        borderColor = if (isSelected) ToyGoldTop else ToyVioletPanelLight,
        borderWidth = if (isSelected) 2.5.dp else 2.dp,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Emblem Well
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(spec.accent.copy(alpha = 0.28f), ToyVioletPanelDark)
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isSelected) ToyGoldTop else spec.accent.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                ToyIcon(glyph = spec.glyph, size = 28.dp, tint = spec.accent)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Title + Selected check or Extra badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = spec.title,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) ToyGoldHighlight else CreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ToyGoldTop),
                            contentAlignment = Alignment.Center
                        ) {
                            ToyIcon(glyph = ToyGlyph.CHECK, size = 14.dp, tint = Color(0xFF280C40))
                        }
                    }
                }

                // Rule Chips Row (wraps cleanly on 360dp phones)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    spec.ruleChips.forEach { chipText ->
                        Box(
                            modifier = Modifier
                                .clip(DesignTokens.ShapePill)
                                .background(ToyVioletPanelDark)
                                .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.7f), DesignTokens.ShapePill)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = chipText,
                                fontFamily = NunitoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (spec.extraBadge != null) {
                        Box(
                            modifier = Modifier
                                .clip(DesignTokens.ShapePill)
                                .background(ToyLimeMid.copy(alpha = 0.22f))
                                .border(1.dp, ToyLimeLight, DesignTokens.ShapePill)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = spec.extraBadge,
                                fontFamily = Baloo2FontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyLimeLight,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Personal Best Chip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ToyIcon(
                        glyph = ToyGlyph.TROPHY,
                        size = 14.dp,
                        tint = if (bestScore > 0) ToyGoldHighlight else CreamTextMuted
                    )
                    Text(
                        text = if (bestScore > 0) {
                            "BEST ${String.format("%,d", bestScore)}"
                        } else {
                            "Set your first record!"
                        },
                        fontFamily = if (bestScore > 0) Baloo2FontFamily else NunitoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (bestScore > 0) ToyGoldHighlight else CreamTextMuted
                    )
                }
            }
        }
    }
}
