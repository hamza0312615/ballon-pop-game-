package com.example.balloonpop.ui.dialogs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.StageObjectiveType
import com.example.balloonpop.model.StageRecipes
import com.example.balloonpop.ui.components.JewelButton
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.ShopItemArt
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyPanelDialog
import com.example.balloonpop.ui.components.ToyPanelInsetGradient
import com.example.balloonpop.ui.components.objectiveSentence
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyOrangeBottom
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyVioletPanel
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pass 32 (Step 4) — PreGame Stage Dialog on the unified Violet Toy Panel skin.
 * Order:
 * 1. Ribbon "STAGE {n}" + zone subtitle
 * 2. GOAL BANNER pill (ObjectiveSentence, Baloo Bold 18sp + streak line when >= 2)
 * 3. Earned stars + per-star score thresholds caption
 * 4. Stat chips (clock/time, misses, target score) as plum pills
 * 5. Booster select tray + explainer line
 * 6. Zone Chest progress line
 * 7. Lime START hero + PLUM MAP button + standard close X
 */
@Composable
fun PreGameStageDialog(
    level: Int,
    starsEarned: Int,
    targetScore: Int,
    targetPops: Int,
    timeLimit: Int = 15,
    maxMissesAllowed: Int = 4,
    userCoins: Int,
    boosterCounts: Map<String, Int> = emptyMap(),
    winStreak: Int = 0,
    zoneStars: Int = 0,
    onStartLevel: (selectedBoosters: Set<String>) -> Unit,
    onClose: () -> Unit,
    onOpenMap: (() -> Unit)? = null
) {
    var selectedBoosters by remember(level) { mutableStateOf(setOf<String>()) }
    val timeCount = (boosterCounts["booster_time"] ?: 0).coerceAtLeast(0)
    val freezeCount = (boosterCounts["booster_freeze"] ?: 0).coerceAtLeast(0)
    val rainbowCount = (boosterCounts["booster_color_bomb"] ?: 0).coerceAtLeast(0)

    val currentZone = remember(level) {
        GameConstants.WORLD_ZONES.find { level in it.startLevel..it.endLevel }
    }
    val currentZoneName = currentZone?.name ?: "Twilight Grove"
    val recipe = remember(level) {
        if (level > 0) StageRecipes.getRecipe(level) else null
    }
    val goalSentence = remember(recipe, targetPops) {
        recipe?.let { objectiveSentence(it) } ?: "Pop $targetPops balloons"
    }
    val threeStarScore = remember(targetScore) { (targetScore * 1.3).toInt() }

    val infiniteTransition = rememberInfiniteTransition(label = "pregame_hero_pulse")
    val playPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pregame_play_pulse"
    )

    val lvlConfig = remember(level) {
        GameConstants.CAMPAIGN_LEVELS.getOrNull(level - 1)
    }
    val rewardCoins = lvlConfig?.rewardCoins ?: 0
    val rewardGems = lvlConfig?.rewardGems ?: 0

    ToyPanelDialog(
        onDismiss = onClose,
        ribbonText = "STAGE $level",
        subtitle = "of 200 · $currentZoneName",
        closeTestTag = "pregame_close_button",
        dialogTestTag = "stage_intro_dialog",
        heroSlot = {
            JewelButton(
                text = "START",
                onClick = {
                    val validSelected = selectedBoosters.filter { id ->
                        (boosterCounts[id] ?: 0) > 0
                    }.toSet()
                    onStartLevel(validSelected)
                },
                style = JewelButtonStyle.SUNSET,
                minHeight = 56.dp,
                testTag = "pregame_play_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(playPulse)
            )
        },
        secondaryRowSlot = if (onOpenMap != null) {
            {
                JewelButton(
                    text = "MAP",
                    onClick = onOpenMap,
                    style = JewelButtonStyle.PLUM,
                    minHeight = 48.dp,
                    testTag = "pregame_map_button",
                    modifier = Modifier.fillMaxWidth(),
                    leading = {
                        ToyIcon(glyph = ToyGlyph.MAP, size = 18.dp, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                )
            }
        } else null
    ) {
        // 1. GOAL BANNER (full-width pill, Baloo Bold 18sp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ToyPanelInsetGradient)
                .border(1.5.dp, ToyGold.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (recipe?.objectiveType == StageObjectiveType.COLOUR_FOCUS) {
                    recipe.focusColors.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                } else {
                    val goalGlyph = when {
                        level % 10 == 0 -> ToyGlyph.CROWN
                        recipe?.objectiveType == StageObjectiveType.BOMB_SURVIVAL -> ToyGlyph.BOMB
                        recipe?.objectiveType == StageObjectiveType.NO_MISS_BONUS -> ToyGlyph.TARGET
                        else -> ToyGlyph.BALLOON
                    }
                    ToyIcon(glyph = goalGlyph, size = 20.dp, tint = ToyGold)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = goalSentence,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    color = CreamText,
                    textAlign = TextAlign.Center
                )
            }

            if (winStreak >= 2) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(DesignTokens.ShapePill)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFF8FAB), Color(0xFFF43F5E))
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ToyIcon(glyph = ToyGlyph.FLAME, size = 14.dp, tint = Color(0xFFFFF59D))
                    Text(
                        text = "Win streak x$winStreak: +5s on the clock!",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Earned Stars + per-star score thresholds (Baloo 12sp) + Reward chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 1..3) {
                PreGameStarBadge(
                    earned = i <= starsEarned,
                    size = if (i == 2) 34.dp else 28.dp
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "★ Clear · ★★ ${String.format("%,d", targetScore)} · ★★★ ${String.format("%,d", threeStarScore)}",
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = CreamText.copy(alpha = 0.88f),
            textAlign = TextAlign.Center
        )

        if (rewardCoins > 0 || rewardGems > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rewardCoins > 0) {
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyPanelInsetGradient)
                            .border(1.dp, ToyGold.copy(alpha = 0.65f), DesignTokens.ShapePill)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        com.example.balloonpop.ui.components.CurrencyArt(type = "coin", modifier = Modifier.size(14.dp))
                        Text(
                            text = "+$rewardCoins",
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = ToyGold
                        )
                    }
                }
                if (rewardGems > 0) {
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyPanelInsetGradient)
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f), DesignTokens.ShapePill)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        com.example.balloonpop.ui.components.CurrencyArt(type = "gem", modifier = Modifier.size(14.dp))
                        Text(
                            text = "+$rewardGems",
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Color(0xFF9FD8EF)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Stat Chips as Plum Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PreGameStatPill(
                glyph = ToyGlyph.CLOCK,
                label = "TIME",
                value = "${timeLimit}s",
                modifier = Modifier.weight(1f)
            )
            PreGameStatPill(
                glyph = ToyGlyph.WARNING,
                label = "MAX MISS",
                value = "$maxMissesAllowed",
                modifier = Modifier.weight(1f)
            )
            PreGameStatPill(
                glyph = ToyGlyph.STAR,
                label = "SCORE",
                value = String.format("%,d", targetScore),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Booster Select Tray
        Text(
            text = "Pick boosters to start with - or save them for later.",
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = CreamText.copy(alpha = 0.88f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreGameBoosterOrb(
                tagId = "booster_time",
                label = "+15s Time",
                artType = "clock",
                accent = ToyOrangeTop,
                ownedCount = timeCount,
                selected = timeCount > 0 && selectedBoosters.contains("booster_time"),
                onToggle = {
                    if (timeCount > 0) {
                        selectedBoosters = if (selectedBoosters.contains("booster_time")) {
                            selectedBoosters - "booster_time"
                        } else {
                            selectedBoosters + "booster_time"
                        }
                    }
                }
            )
            PreGameBoosterOrb(
                tagId = "booster_freeze",
                label = "Freeze",
                artType = "booster_freeze",
                accent = Color(0xFF38BDF8),
                ownedCount = freezeCount,
                selected = freezeCount > 0 && selectedBoosters.contains("booster_freeze"),
                onToggle = {
                    if (freezeCount > 0) {
                        selectedBoosters = if (selectedBoosters.contains("booster_freeze")) {
                            selectedBoosters - "booster_freeze"
                        } else {
                            selectedBoosters + "booster_freeze"
                        }
                    }
                }
            )
            PreGameBoosterOrb(
                tagId = "booster_rainbow",
                label = "Rainbow",
                artType = "booster_color_bomb",
                accent = HeroLimeTop,
                ownedCount = rainbowCount,
                selected = rainbowCount > 0 && selectedBoosters.contains("booster_color_bomb"),
                onToggle = {
                    if (rainbowCount > 0) {
                        selectedBoosters = if (selectedBoosters.contains("booster_color_bomb")) {
                            selectedBoosters - "booster_color_bomb"
                        } else {
                            selectedBoosters + "booster_color_bomb"
                        }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 5. Zone Chest progress bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ToyVioletPanelDark.copy(alpha = 0.7f))
                .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyIcon(glyph = ToyGlyph.CHEST, size = 16.dp, tint = ToyGold)
                    Text(
                        text = "Zone Chest · $currentZoneName",
                        fontFamily = NunitoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CreamText.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$zoneStars / 30",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = ToyGold
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(DesignTokens.ShapePill)
                    .background(ToyVioletPanel)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((zoneStars.toFloat() / 30f).coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(DesignTokens.ShapePill)
                        .background(Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold)))
                )
            }
        }
    }
}

@Composable
private fun PreGameStatPill(
    glyph: ToyGlyph,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ToyPanelInsetGradient)
            .border(1.2.dp, ToyVioletPanelLight.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(vertical = 7.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToyIcon(glyph = glyph, size = 14.dp, tint = ToyGold)
            Text(
                text = value,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                color = Color.White,
                maxLines = 1
            )
        }
        Text(
            text = label,
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = CreamText.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

@Composable
private fun PreGameBoosterOrb(
    tagId: String,
    label: String,
    artType: String,
    accent: Color,
    ownedCount: Int,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val isEnabled = ownedCount > 0
    val contentAlpha = if (isEnabled) 1f else 0.45f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(
                enabled = isEnabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .testTag("pregame_$tagId")
    ) {
        Box(
            modifier = Modifier.size(60.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            when {
                                !isEnabled -> listOf(
                                    ToyVioletPanelDark.copy(alpha = 0.75f),
                                    Color(0xFF210B33).copy(alpha = 0.85f)
                                )
                                selected -> listOf(HeroLimeTop, HeroLimeBottom)
                                else -> listOf(ToyVioletPanelLight, ToyVioletPanelDark)
                            }
                        )
                    )
                    .border(
                        width = if (selected) 2.5.dp else 1.5.dp,
                        color = when {
                            !isEnabled -> Color.White.copy(alpha = 0.22f)
                            selected -> Color.White
                            else -> accent.copy(alpha = 0.75f)
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (artType == "clock") {
                    ToyIcon(
                        glyph = ToyGlyph.CLOCK,
                        size = 26.dp,
                        tint = Color.White.copy(alpha = contentAlpha)
                    )
                } else {
                    ShopItemArt(
                        type = artType,
                        title = label,
                        primaryColor = accent.copy(alpha = contentAlpha),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(HeroLimeTop)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ToyIcon(glyph = ToyGlyph.CHECK_CIRCLE, size = 14.dp, tint = Color(0xFF153B00))
                }
            }
            // Owned inventory count pill (always honest: shows "0" when none owned)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .clip(DesignTokens.ShapePill)
                    .background(
                        if (isEnabled) ToyVioletPanelDark else Color(0xFF281938)
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (selected) HeroLimeTop else if (isEnabled) ToyGold else Color.White.copy(alpha = 0.35f),
                        shape = DesignTokens.ShapePill
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEnabled) "x$ownedCount" else "0",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = if (isEnabled) Color.White else CreamText.copy(alpha = 0.65f)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = when {
                !isEnabled -> CreamText.copy(alpha = 0.50f)
                selected -> HeroLimeTop
                else -> CreamText
            },
            maxLines = 1
        )
    }
}

@Composable
private fun PreGameStarBadge(
    earned: Boolean,
    size: androidx.compose.ui.unit.Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.48f
        val innerR = outerR * 0.46f
        val star = Path().apply {
            for (i in 0 until 10) {
                val angle = -PI / 2.0 + i * PI / 5.0
                val r = if (i % 2 == 0) outerR else innerR
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        if (earned) {
            drawPath(
                star,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF59D), ToyGold, ToyOrangeBottom))
            )
            drawPath(star, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.6.dp.toPx()))
        } else {
            drawPath(star, color = ToyVioletPanelDark)
            drawPath(star, color = ToyGold.copy(alpha = 0.55f), style = Stroke(width = 1.8.dp.toPx()))
        }
    }
}
