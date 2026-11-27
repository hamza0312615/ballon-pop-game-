package com.example.balloonpop.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.DailyMissionState
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.GameOverReason
import com.example.balloonpop.model.StageRecipes
import com.example.balloonpop.ui.components.*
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
import kotlinx.coroutines.delay

/**
 * Goal Banner Drop (Step 5) — replaces old StageIntroRibbon.
 * Displays objectiveSentence(recipe) on a Toy Panel ribbon, drops from top,
 * holds 1.6s, and slides back up.
 */
@Composable
fun StageIntroRibbon(
    level: Int,
    targetPops: Int,
    targetScore: Int,
    timeLimit: Int = 15,
    maxMissesAllowed: Int = 4,
    onDismiss: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val recipe = remember(level) { StageRecipes.getRecipe(level.coerceAtLeast(1)) }
    val goalLine = remember(level, targetPops) {
        if (level > 0) objectiveSentence(recipe) else "Pop $targetPops balloons in ${timeLimit}s"
    }

    LaunchedEffect(level) {
        visible = true
        delay(1600L)
        visible = false
        delay(280L)
        onDismiss()
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 74.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .shadow(14.dp, DesignTokens.ShapeCardStory, spotColor = Color(0x66000000))
                    .clip(DesignTokens.ShapeCardStory)
                    .background(ToyPanelGradient)
                    .border(2.dp, ToyGold, DesignTokens.ShapeCardStory)
                    .clickable { onDismiss() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ToyPanelInsetGradient)
                        .border(1.5.dp, ToyGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ToyIcon(glyph = ToyGlyph.BALLOON, size = 20.dp, tint = ToyGold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    val zoneName = if (level > 0) {
                        GameConstants.WORLD_ZONES.find { level in it.startLevel..it.endLevel }?.name ?: ""
                    } else "Custom Challenge"
                    Text(
                        text = if (level > 0) "STAGE $level • $zoneName" else "CUSTOM CHALLENGE",
                        fontFamily = NunitoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ToyGold
                    )
                    Text(
                        text = goalLine,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = CreamText,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}

/**
 * Victory Results Dialog — Pass 32 Step 6 (Toy Panel):
 * - Keeps confetti, sunburst, coin flight, star sequence, and count-ups
 * - "PERFECT!" ribbon variant when missedCount == 0
 * - Pink flame streak badge (x{n}) on the ribbon when winStreak >= 2
 * - Rewards as two count-up chips (coin, gem) + gold Steady Hands chip
 * - Next-stage preview pill above NEXT (hidden after stage 200)
 * - Progress teasers (max 2): Star Chest mini-meter within 10 stars &
 *   stage-advanced daily mission chip with in-place gold CLAIM + coin flight
 */
@Composable
fun VictoryStageDialog(
    level: Int,
    stars: Int,
    score: Int,
    coinsEarned: Int,
    gemsEarned: Int,
    isNewHighScore: Boolean = false,
    previousHighScore: Int = 0,
    winStreak: Int = 0,
    missedCount: Int = 0,
    steadyHandsBonusEarned: Int = 0,
    steadyHandsMissedCount: Int = 0,
    totalStars: Int = 0,
    claimedStarMilestones: Set<Int> = emptySet(),
    stageAdvancedMissions: List<DailyMissionState> = emptyList(),
    onClaimDailyMission: (Int) -> Unit = {},
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onMap: () -> Unit,
    onMainMenu: () -> Unit = onMap
) {
    val nextLevelNum = GameConstants.CAMPAIGN_LEVELS.getOrNull(level)?.level ?: (level + 1)
    val hasNextLevel = level in 1..199 && nextLevelNum <= 200
    val nextRecipe = remember(nextLevelNum) {
        if (hasNextLevel) StageRecipes.getRecipe(nextLevelNum) else null
    }
    val nextZoneName = remember(nextLevelNum) {
        GameConstants.WORLD_ZONES.find { nextLevelNum in it.startLevel..it.endLevel }?.name ?: ""
    }

    val animatedScoreText = AnimatedScoreCounter(score)
    val animatedCoinsText = AnimatedScoreCounter(coinsEarned, formatPrefix = "+")
    val animatedGemsText = AnimatedScoreCounter(gemsEarned, formatPrefix = "+")

    val coinFlight = remember { Animatable(0f) }
    var missionFlightTrigger by remember { mutableIntStateOf(0) }
    val missionCoinFlight = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        coinFlight.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(missionFlightTrigger) {
        if (missionFlightTrigger > 0) {
            missionCoinFlight.snapTo(0f)
            missionCoinFlight.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }
    }

    // Track locally claimed mission slots so UI flips immediately to CLAIMED
    var locallyClaimedSlots by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val isPerfect = missedCount == 0
    val ribbonTitle = if (isPerfect) "PERFECT!" else "STAGE $level CLEARED!"
    val ribbonBrush = if (isPerfect) {
        Brush.horizontalGradient(listOf(HeroLimeTop, ToyGold, HeroLimeBottom))
    } else {
        Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold, ToyOrangeBottom))
    }

    // Progress teasers (max 2)
    val nextChest = remember(totalStars, claimedStarMilestones) {
        GameConstants.STAR_MILESTONES.firstOrNull { !claimedStarMilestones.contains(it.starsRequired) }
    }
    val showStarChestTeaser = nextChest != null && (nextChest.starsRequired - totalStars) <= 10
    val missionTeasers = remember(stageAdvancedMissions, showStarChestTeaser) {
        val maxMissions = if (showStarChestTeaser) 1 else 2
        stageAdvancedMissions.take(maxMissions)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Rotating Sunburst God Rays Background
        SunburstBackground(
            beamColor = Color(0x35FFD700),
            centerColor = Color(0x60FFA500)
        )

        // Celebratory Falling Confetti Cannon
        ConfettiCelebrationView(particleCount = 50)

        ToyPanelDialog(
            onDismiss = {},
            ribbonText = ribbonTitle,
            ribbonBrush = ribbonBrush,
            ribbonTextColor = if (isPerfect) Color(0xFF1A4301) else Color(0xFF3E1800),
            ribbonBadge = if (winStreak >= 2) {
                {
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFFFF8FAB), Color(0xFFF43F5E)))
                            )
                            .border(1.2.dp, Color.White, DesignTokens.ShapePill)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ToyIcon(glyph = ToyGlyph.FLAME, size = 13.dp, tint = Color(0xFFFFF59D))
                        Text(
                            text = "x$winStreak",
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            } else null,
            showClose = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDialog = false,
            heroSlot = {
                if (hasNextLevel) {
                    JewelButton(
                        text = "NEXT",
                        onClick = onNextLevel,
                        style = JewelButtonStyle.SUNSET,
                        minHeight = 54.dp,
                        leading = {
                            ToyIcon(glyph = ToyGlyph.PLAY, size = 18.dp, tint = JewelButtonStyle.SUNSET.textColor)
                        },
                        testTag = "victory_next_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    JewelButton(
                        text = "FINISH",
                        onClick = onMap,
                        style = JewelButtonStyle.SUNSET,
                        minHeight = 54.dp,
                        testTag = "victory_complete_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            secondaryRowSlot = {
                JewelButton(
                    text = "REPLAY",
                    onClick = onReplay,
                    style = JewelButtonStyle.PLUM,
                    minHeight = 46.dp,
                    leading = { ToyIcon(glyph = ToyGlyph.REFRESH, size = 16.dp, tint = ToyGold) },
                    testTag = "victory_replay_button",
                    modifier = Modifier.weight(1f)
                )
                JewelButton(
                    text = "MAP",
                    onClick = onMap,
                    style = JewelButtonStyle.PLUM,
                    minHeight = 46.dp,
                    leading = { ToyIcon(glyph = ToyGlyph.MAP, size = 16.dp, tint = ToyGold) },
                    testTag = "victory_map_button",
                    modifier = Modifier.weight(1f)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StarsDisplay3D(
                    starsCount = stars,
                    size = 54.dp,
                    animated = true
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = animatedScoreText,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = CreamText,
                        textAlign = TextAlign.Center
                    )
                    if (isNewHighScore) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ToyIcon(glyph = ToyGlyph.TROPHY, size = 14.dp, tint = ToyGold)
                            Text(
                                text = "NEW BEST SCORE!",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGold
                            )
                        }
                    }
                }

                // Rewards as TWO count-up chips (coin, gem)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyPanelInsetGradient)
                            .border(1.5.dp, ToyGold, DesignTokens.ShapePill)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CurrencyArt(type = "coin", modifier = Modifier.size(18.dp))
                        Text(
                            text = animatedCoinsText,
                            fontFamily = Baloo2FontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = ToyGold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyPanelInsetGradient)
                            .border(1.5.dp, Color(0xFF38BDF8), DesignTokens.ShapePill)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CurrencyArt(type = "gem", modifier = Modifier.size(18.dp))
                        Text(
                            text = animatedGemsText,
                            fontFamily = Baloo2FontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF9FD8EF)
                        )
                    }
                }

                // Steady Hands gold chip
                if (steadyHandsBonusEarned > 0) {
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold)))
                            .border(1.5.dp, Color.White.copy(alpha = 0.8f), DesignTokens.ShapePill)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToyIcon(glyph = ToyGlyph.TARGET, size = 14.dp, tint = Color(0xFF3E1800))
                        Text(
                            text = "Steady Hands +$steadyHandsBonusEarned",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3E1800)
                        )
                        CurrencyArt(type = "coin", modifier = Modifier.size(14.dp))
                    }
                }

                // Progress Teaser 1: Star Chest mini-meter when within 10 stars
                if (showStarChestTeaser && nextChest != null) {
                    val remaining = (nextChest.starsRequired - totalStars).coerceAtLeast(0)
                    val pct = (totalStars.toFloat() / nextChest.starsRequired.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ToyPanelInsetGradient)
                            .border(1.5.dp, ToyGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ToyIcon(glyph = ToyGlyph.CHEST, size = 16.dp, tint = ToyGold)
                                Text(
                                    text = if (remaining == 0) "Star Chest READY on Map!" else "Star Chest: $remaining stars to go",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ToyGold
                                )
                            }
                            Text(
                                text = "$totalStars/${nextChest.starsRequired}",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CreamText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(DesignTokens.ShapePill)
                                .background(ToyVioletPanelDark)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(pct)
                                    .clip(DesignTokens.ShapePill)
                                    .background(Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold)))
                            )
                        }
                    }
                }

                // Progress Teaser 2: Stage-advanced daily mission chip(s) with in-place gold CLAIM
                missionTeasers.forEach { mission ->
                    val claimedNow = mission.claimed || locallyClaimedSlots.contains(mission.slotIndex)
                    val canClaimNow = mission.isComplete && !claimedNow
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ToyPanelInsetGradient)
                            .border(
                                width = if (canClaimNow) 1.8.dp else 1.dp,
                                color = if (canClaimNow) ToyGold else ToyVioletPanelLight.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToyIcon(glyph = ToyGlyph.CHECKLIST, size = 16.dp, tint = ToyGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mission.def.sentence,
                                fontFamily = NunitoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${mission.progress}/${mission.def.target}",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (mission.isComplete) HeroLimeTop else ToyGold
                            )
                        }
                        if (canClaimNow) {
                            JewelButton(
                                text = "CLAIM",
                                onClick = {
                                    locallyClaimedSlots = locallyClaimedSlots + mission.slotIndex
                                    onClaimDailyMission(mission.slotIndex)
                                    missionFlightTrigger++
                                },
                                style = JewelButtonStyle.GOLD,
                                minHeight = 36.dp,
                                testTag = "victory_mission_claim_${mission.slotIndex}",
                                modifier = Modifier.width(78.dp)
                            )
                        } else if (claimedNow) {
                            Text(
                                text = "CLAIMED",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = HeroLimeTop
                            )
                        }
                    }
                }

                // Next-stage preview pill above NEXT (hidden after stage 200)
                if (hasNextLevel && nextRecipe != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ToyPanelInsetGradient)
                            .border(1.2.dp, ToyVioletPanelLight, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToyIcon(glyph = ToyGlyph.BALLOON, size = 15.dp, tint = HeroLimeTop)
                        Text(
                            text = "NEXT: Stage $nextLevelNum - ${shortObjectiveGoal(nextRecipe)} - $nextZoneName",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CreamText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Coin flight ceremony (win + in-place mission claim)
        val activeFlight = if (coinFlight.value < 1f) coinFlight.value else if (missionCoinFlight.value < 1f) missionCoinFlight.value else null
        if (activeFlight != null) {
            val sinArc = kotlin.math.sin(activeFlight * Math.PI.toFloat())
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                for (i in 0 until 6) {
                    val spread = ((i - 2.5f) / 2.5f)
                    val arcX = spread * (85f * sinArc)
                    val arcY = 60f - (activeFlight * 210f)
                    val alpha = (1f - activeFlight * activeFlight).coerceIn(0f, 1f)
                    val scale = (0.75f + 0.35f * sinArc).coerceIn(0.5f, 1.25f)
                    Box(
                        modifier = Modifier
                            .offset(x = arcX.dp, y = arcY.dp)
                            .scale(scale)
                            .alpha(alpha)
                    ) {
                        CurrencyArt(type = "coin", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/**
 * Failed Stage Dialog — Pass 32 Step 6 (Toy Panel):
 * - Near-miss check -> "SO CLOSE!" + "Just {k} pops away!", else "LEVEL FAILED" / "RUN OVER!"
 * - Goal progress bar under headline (campaign)
 * - BOMB_DETONATION: 3 hearts (lost greyed) + "Bombs cost 1 heart each - dodge them!"
 * - MISSED_LIMIT: "{n} balloons escaped (max {m})"
 * - Assist: gold-rimmed gift chip with snowflake + "Popster's Help: +10s and a FREE Freeze next try"
 * - Revive row (hidden when reviveAlreadyUsed): GOLD Ad pill + PLUM 100-coin pill
 * - Lime TRY AGAIN hero (+ gold tag "with +10s & Freeze" when assist pending)
 * - Secondary MAP & HOME plum buttons
 */
@Composable
fun FailedStageDialog(
    level: Int,
    missingPops: Int,
    userCoins: Int,
    poppedCount: Int = 0,
    targetPops: Int = 20,
    livesRemaining: Int = 0,
    missedCount: Int = 0,
    maxMissesAllowed: Int = 4,
    reason: GameOverReason = GameOverReason.TIME_EXPIRED,
    assistUnlocked: Boolean = false,
    reviveAlreadyUsed: Boolean = false,
    endlessMode: Boolean = false,
    score: Int = 0,
    onPlayOn: () -> Unit,
    onRetry: () -> Unit,
    onWatchAdToRevive: (() -> Unit)? = null,
    onMap: () -> Unit,
    onMainMenu: () -> Unit = onMap
) {
    val isNearMiss = !endlessMode && (
        (reason == GameOverReason.TIME_EXPIRED && missingPops in 1..5) ||
            (reason == GameOverReason.MISSED_LIMIT && targetPops > 0 && poppedCount >= (targetPops * 0.8f).toInt())
        )

    val ribbonTitle = when {
        endlessMode -> "RUN OVER!"
        isNearMiss -> "SO CLOSE!"
        else -> "LEVEL FAILED"
    }
    val ribbonBrush = when {
        isNearMiss -> Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold, ToyOrangeBottom))
        else -> Brush.horizontalGradient(listOf(Color(0xFFFF8FAB), Color(0xFFF43F5E)))
    }
    val ribbonTextColor = if (isNearMiss) Color(0xFF3E1800) else Color.White

    val reasonLine = if (endlessMode) {
        val scoreText = "Final score: %,d".format(score)
        when (reason) {
            GameOverReason.LIVES_DEPLETED -> "Out of lives • $scoreText"
            GameOverReason.TIME_EXPIRED -> "Time up • $scoreText"
            GameOverReason.BOMB_DETONATION -> "Bombs cost 1 heart each - dodge them! • $scoreText"
            GameOverReason.MANUAL_QUIT -> "Run saved - nice popping! • $scoreText"
            GameOverReason.MISSED_LIMIT -> "$missedCount balloons escaped (max $maxMissesAllowed) • $scoreText"
        }
    } else {
        when {
            isNearMiss -> "Just $missingPops pops away!"
            reason == GameOverReason.BOMB_DETONATION -> "Bombs cost 1 heart each - dodge them!"
            reason == GameOverReason.MISSED_LIMIT -> "$missedCount balloons escaped (max $maxMissesAllowed)"
            reason == GameOverReason.TIME_EXPIRED -> "Needed $missingPops more pops"
            reason == GameOverReason.LIVES_DEPLETED -> "Out of lives"
            else -> "Run saved - nice popping!"
        }
    }

    val goalFraction = if (targetPops > 0) (poppedCount.toFloat() / targetPops.toFloat()).coerceIn(0f, 1f) else 0f
    val showAssist = assistUnlocked && !endlessMode
    val canReviveWithCoins = userCoins >= 100

    ToyPanelDialog(
        onDismiss = {},
        ribbonText = ribbonTitle,
        ribbonBrush = ribbonBrush,
        ribbonTextColor = ribbonTextColor,
        showClose = false,
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        usePlatformDialog = false,
        mascotSlot = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PopsterMascot(mood = PopsterMood.ENCOURAGE, size = 56.dp)
                DefeatHazardArt(reason = reason, modifier = Modifier.size(44.dp))
            }
        },
        heroSlot = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showAssist) {
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold)))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ToyIcon(glyph = ToyGlyph.SNOWFLAKE, size = 12.dp, tint = Color(0xFF3E1800))
                        Text(
                            text = "with +10s & Freeze",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3E1800)
                        )
                    }
                }
                JewelButton(
                    text = "TRY AGAIN",
                    onClick = onRetry,
                    style = JewelButtonStyle.SUNSET,
                    minHeight = 54.dp,
                    leading = {
                        ToyIcon(glyph = ToyGlyph.REFRESH, size = 18.dp, tint = JewelButtonStyle.SUNSET.textColor)
                    },
                    testTag = "failed_retry_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        secondaryRowSlot = {
            JewelButton(
                text = "MAP",
                onClick = onMap,
                style = JewelButtonStyle.PLUM,
                minHeight = 46.dp,
                leading = { ToyIcon(glyph = ToyGlyph.MAP, size = 16.dp, tint = ToyGold) },
                testTag = "failed_map_button",
                modifier = Modifier.weight(1f)
            )
            JewelButton(
                text = "HOME",
                onClick = onMainMenu,
                style = JewelButtonStyle.PLUM,
                minHeight = 46.dp,
                leading = { ToyIcon(glyph = ToyGlyph.HOME, size = 16.dp, tint = ToyGold) },
                testTag = "failed_menu_button",
                modifier = Modifier.weight(1f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = reasonLine,
                fontFamily = Baloo2FontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CreamText,
                textAlign = TextAlign.Center
            )

            // Bomb detonation: 3 hearts row (lost hearts greyed out)
            if (reason == GameOverReason.BOMB_DETONATION) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until 3) {
                        val alive = i < livesRemaining
                        ToyIcon(
                            glyph = ToyGlyph.HEART,
                            size = 24.dp,
                            tint = if (alive) Color(0xFFF43F5E) else Color(0xFF6B5A7E)
                        )
                    }
                }
            }

            // Goal progress bar under headline (Campaign)
            if (!endlessMode && targetPops > 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ToyPanelInsetGradient)
                        .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            ToyIcon(glyph = ToyGlyph.BALLOON, size = 15.dp, tint = Color(0xFFFF8FAB))
                            Text(
                                text = "Stage Goal",
                                fontFamily = NunitoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CreamText.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = "$poppedCount / $targetPops",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isNearMiss) ToyGold else CreamText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(DesignTokens.ShapePill)
                            .background(ToyVioletPanelDark)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(goalFraction)
                                .clip(DesignTokens.ShapePill)
                                .background(
                                    Brush.horizontalGradient(
                                        if (isNearMiss) listOf(ToyOrangeTop, ToyGold)
                                        else listOf(HeroLimeTop, HeroLimeBottom)
                                    )
                                )
                        )
                    }
                }
            }

            // Assist gold-rimmed gift chip
            if (showAssist) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ToyPanelInsetGradient)
                        .border(2.dp, ToyGold, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(ToyVioletPanel),
                        contentAlignment = Alignment.Center
                    ) {
                        ToyIcon(glyph = ToyGlyph.SNOWFLAKE, size = 18.dp, tint = Color(0xFF38BDF8))
                    }
                    Text(
                        text = "Popster's Help: +10s and a FREE Freeze next try",
                        fontFamily = NunitoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ToyGold,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Revive row (hidden when reviveAlreadyUsed or manual quit)
            if (!reviveAlreadyUsed && reason != GameOverReason.MANUAL_QUIT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onWatchAdToRevive != null) {
                        JewelButtonContainer(
                            onClick = onWatchAdToRevive,
                            style = JewelButtonStyle.GOLD,
                            minHeight = 46.dp,
                            shape = DesignTokens.ShapePill,
                            testTag = "failed_watch_ad_revive_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ToyIcon(glyph = ToyGlyph.PLAY, size = 13.dp, tint = JewelButtonStyle.GOLD.textColor)
                                Text(
                                    text = if (endlessMode) "Continue - FREE (Ad)" else "Play +15s - FREE (Ad)",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = JewelButtonStyle.GOLD.textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    JewelButtonContainer(
                        onClick = onPlayOn,
                        style = JewelButtonStyle.PLUM,
                        minHeight = 46.dp,
                        shape = DesignTokens.ShapePill,
                        enabled = canReviveWithCoins,
                        testTag = "failed_play_on_button",
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (endlessMode) "Continue - 100" else "Timer +15s - 100",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            CurrencyArt(type = "coin", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
