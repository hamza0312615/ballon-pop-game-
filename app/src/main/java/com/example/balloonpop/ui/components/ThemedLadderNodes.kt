package com.example.balloonpop.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.ui.theme.CoralPrimary
import com.example.balloonpop.ui.theme.DesignTokens
import androidx.compose.ui.draw.rotate
import com.example.balloonpop.ui.theme.SunsetBottom
import com.example.balloonpop.ui.theme.StoryGold
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyGoldGlow
import com.example.balloonpop.ui.theme.ToyGoldShelf
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeShelf
import com.example.balloonpop.ui.theme.HeroLimeText
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.ZoneVisualTheme

/**
 * UNIFIED LEVEL-MAP NODE SYSTEM (Quality Pass 4) — the ONLY node renderer for the
 * campaign map, identical in every one of the 20 zones (Candy Crush / Royal Match style).
 * Zone themes only tint the (separate) scenic background; nodes never change shape,
 * size or colour logic per zone.
 *
 * Fixed slot: 108dp x 120dp, orb centred exactly on the slot centre so the winding
 * path drawn by CampaignScreen always meets the orb centre.
 * - Cleared  -> 62dp gold orb (DesignTokens.GoldGradient), stage number inside,
 *               earned stars (gold) / unearned stars (grey) in a row beneath it.
 * - Unlocked -> 62dp coral orb with the stage number (reachable but not cleared).
 * - Locked   -> 62dp grey orb with a lock glyph, stage number in a muted pill beneath.
 * - Current  -> see [ThemedLadderActiveHeroNode]: 68dp pulsing coral orb + Popster.
 * Boss stages (every 10th) get a small crown badge; milestone stages a tiny gold dot.
 */
private val MapNodeSlotWidth = 108.dp
private val MapNodeSlotHeight = 120.dp
private val MapOrbSize = 62.dp
private val MapHeroOrbSize = 68.dp

@Composable
fun ThemedLadderTileNode(
    theme: ZoneVisualTheme,
    stageNumber: Int,
    stars: Int,
    isUnlocked: Boolean,
    isCleared: Boolean,
    isMilestone: Boolean,
    isBoss: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "node_press"
    )

    // Gentle bob for the earned-stars row only (kept from the previous design).
    val infiniteTransition = rememberInfiniteTransition(label = "star_float")
    val starBob by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_bob"
    )

    val isHardSpike = (stageNumber % 10 == 9)

    Box(
        modifier = Modifier
            .size(width = MapNodeSlotWidth, height = MapNodeSlotHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = isUnlocked
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // --- Orb (Toybox Stage Star Medallion) ---
        Box(
            modifier = Modifier
                .size(MapOrbSize)
                .scale(pressScale)
                .shadow(
                    elevation = DesignTokens.ElevationMedium,
                    shape = CircleShape,
                    spotColor = when {
                        isHardSpike -> Color(0xFFFF5252)
                        isCleared -> ToyGoldGlow
                        isUnlocked -> HeroLimeBottom
                        else -> Color(0x66000000)
                    }
                )
                .clip(CircleShape)
                .background(
                    when {
                        isCleared -> DesignTokens.GoldFaceGradient
                        isUnlocked -> DesignTokens.HeroLimeGradient
                        else -> Brush.verticalGradient(
                            listOf(Color(0xFF45196E), Color(0xFF2E0F4D), Color(0xFF1E0836))
                        )
                    }
                )
                .border(
                    width = if (isHardSpike || isBoss) 3.5.dp else 2.2.dp,
                    brush = Brush.verticalGradient(
                        when {
                            isHardSpike -> listOf(Color(0xFFFF8A8A), Color(0xFFFF5252), Color(0xFF991B1B))
                            isBoss -> listOf(Color(0xFFFFEA00), ToyGold, ToyGoldShelf)
                            isCleared -> listOf(Color.White, ToyGold, ToyGoldShelf)
                            isUnlocked -> listOf(Color.White, HeroLimeBottom)
                            else -> listOf(Color(0x887E38B3), Color(0xFF381454))
                        }
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Top gloss crescent for the chunky 3D orb look.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.78f)
                    .height(15.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
            )

            if (isUnlocked) {
                Text(
                    text = "$stageNumber",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isCleared) Color(0xFF381454) else HeroLimeText,
                    textAlign = TextAlign.Center
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = Color(0xFF9F72D6),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Hard spike flaming badge
        if (isHardSpike && isUnlocked) {
            ToyIcon(
                glyph = ToyGlyph.FLAME,
                size = 16.dp,
                tint = Color(0xFFFF7A3D),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = (-27).dp, y = (-27).dp)
            )
        }

        // Boss crown badge (stage % 10 == 0)
        if (isBoss) {
            NodeCornerBadge(
                glyph = ToyGlyph.CROWN,
                tint = ToyGold,
                bgColor = Color(0xFF55277D),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 26.dp, y = (-26).dp)
            )
        } else {
            val recipe = remember(stageNumber) { com.example.balloonpop.model.StageRecipes.getRecipe(stageNumber) }
            val objectiveSpec = when (recipe.objectiveType) {
                com.example.balloonpop.model.StageObjectiveType.COLOUR_FOCUS -> ToyGlyph.PALETTE to Color(0xFFFF8FAB)
                com.example.balloonpop.model.StageObjectiveType.NO_MISS_BONUS -> ToyGlyph.TARGET to ToyGold
                com.example.balloonpop.model.StageObjectiveType.BOMB_SURVIVAL -> ToyGlyph.BOMB to Color(0xFFFF4D6D)
                com.example.balloonpop.model.StageObjectiveType.STANDARD -> null
            }
            if (objectiveSpec != null) {
                NodeCornerBadge(
                    glyph = objectiveSpec.first,
                    tint = objectiveSpec.second,
                    bgColor = Color(0xFF3D165C),
                    badgeSize = 16.dp,
                    iconSize = 10.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = (-24).dp, y = 22.dp)
                )
            }
        }

        // --- Beneath the orb: earned stars (cleared) or minimal stage number (locked) ---
        if (isCleared) {
            val earnedStars = if (stars in 1..3) stars else 0
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .offset(y = starBob.dp)
            ) {
                repeat(3) { starIdx ->
                    ToyIcon(
                        glyph = ToyGlyph.STAR,
                        size = if (starIdx == 1) 15.dp else 12.dp,
                        tint = if (starIdx < earnedStars) {
                            DesignTokens.StarGoldFilled
                        } else {
                            DesignTokens.StarEmptyGray
                        }
                    )
                }
            }
        } else if (!isUnlocked) {
            Text(
                text = "Stage $stageNumber",
                fontFamily = Baloo2FontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF9F0).copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun NodeCornerBadge(
    glyph: ToyGlyph,
    tint: Color,
    bgColor: Color,
    badgeSize: androidx.compose.ui.unit.Dp = 22.dp,
    iconSize: androidx.compose.ui.unit.Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(badgeSize)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        ToyIcon(glyph = glyph, size = iconSize, tint = tint)
    }
}

@Composable
fun ThemedLadderActiveHeroNode(
    theme: ZoneVisualTheme,
    stageNumber: Int,
    stars: Int,
    mascotBob: Float,
    beaconPulse: Float,
    haloBreath: Float = 0.5f,
    isMilestone: Boolean,
    isBoss: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1.0f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "hero_press"
    )

    val isHardSpike = (stageNumber % 10 == 9)

    Box(
        modifier = Modifier
            .size(width = MapNodeSlotWidth, height = MapNodeSlotHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
            .testTag("active_hero_level_tile"),
        contentAlignment = Alignment.Center
    ) {
        val haloBrush = remember {
            Brush.radialGradient(
                listOf(ToyGold.copy(alpha = 0.42f), ToyGold.copy(alpha = 0f))
            )
        }
        Box(
            modifier = Modifier
                .size(96.dp)
                .scale(0.94f + haloBreath * 0.10f)
                .alpha(0.55f + haloBreath * 0.45f)
                .background(haloBrush, CircleShape)
        )

        Box(
            modifier = Modifier
                .size(88.dp)
                .scale(beaconPulse)
                .clip(CircleShape)
                .border(2.5.dp, ToyGold.copy(alpha = 0.65f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(76.dp)
                .scale(beaconPulse * 0.88f)
                .clip(CircleShape)
                .border(2.dp, ToyGold.copy(alpha = 0.40f), CircleShape)
        )

        Box(
            modifier = Modifier
                .size(MapHeroOrbSize)
                .scale(pressScale)
                .shadow(
                    elevation = DesignTokens.ElevationActive,
                    shape = CircleShape,
                    spotColor = if (isHardSpike) Color(0xFFFF5252) else HeroLimeBottom
                )
                .clip(CircleShape)
                .background(DesignTokens.HeroLimeGradient)
                .border(
                    width = if (isBoss || isHardSpike) 3.5.dp else 2.8.dp,
                    brush = Brush.verticalGradient(
                        if (isHardSpike) listOf(Color(0xFFFF8A8A), Color(0xFFFF5252), Color(0xFF991B1B))
                        else listOf(Color.White, ToyGold, ToyGoldShelf)
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.78f)
                    .height(17.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.60f), Color.Transparent)
                        )
                    )
            )

            Text(
                text = "$stageNumber",
                fontFamily = Baloo2FontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = HeroLimeText,
                textAlign = TextAlign.Center
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 40.dp)
                .size(13.dp)
                .rotate(45f)
                .clip(RoundedCornerShape(3.dp))
                .background(HeroLimeShelf)
                .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
        )

        if (isBoss) {
            NodeCornerBadge(
                glyph = ToyGlyph.CROWN,
                tint = ToyGold,
                bgColor = Color(0xFF55277D),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 30.dp, y = (-30).dp)
            )
        } else {
            val recipe = remember(stageNumber) { com.example.balloonpop.model.StageRecipes.getRecipe(stageNumber) }
            val objectiveSpec = when (recipe.objectiveType) {
                com.example.balloonpop.model.StageObjectiveType.COLOUR_FOCUS -> ToyGlyph.PALETTE to Color(0xFFFF8FAB)
                com.example.balloonpop.model.StageObjectiveType.NO_MISS_BONUS -> ToyGlyph.TARGET to ToyGold
                com.example.balloonpop.model.StageObjectiveType.BOMB_SURVIVAL -> ToyGlyph.BOMB to Color(0xFFFF4D6D)
                com.example.balloonpop.model.StageObjectiveType.STANDARD -> null
            }
            if (objectiveSpec != null) {
                NodeCornerBadge(
                    glyph = objectiveSpec.first,
                    tint = objectiveSpec.second,
                    bgColor = Color(0xFF3D165C),
                    badgeSize = 16.dp,
                    iconSize = 10.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = (-28).dp, y = 24.dp)
                )
            }
        }

        MascotCharacter(
            mood = MascotMood.JOYFUL,
            size = 44.dp,
            showGoldRing = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = mascotBob.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .shadow(6.dp, RoundedCornerShape(14.dp), spotColor = SunsetBottom)
                .clip(RoundedCornerShape(14.dp))
                .background(DesignTokens.SunsetGradient)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "NOW",
                fontFamily = Baloo2FontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = HeroLimeText,
                letterSpacing = 0.5.sp
            )
        }
    }
}
