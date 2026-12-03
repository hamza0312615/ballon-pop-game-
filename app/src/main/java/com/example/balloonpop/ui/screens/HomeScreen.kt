package com.example.balloonpop.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.DailyMissionState
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.StageRecipes
import com.example.balloonpop.ui.components.CoachMarkOverlay
import com.example.balloonpop.ui.components.HowToPlayDialog
import com.example.balloonpop.ui.components.JewelButton
import com.example.balloonpop.ui.components.JewelButtonContainer
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.PopsterMascot
import com.example.balloonpop.ui.components.PopsterMood
import com.example.balloonpop.ui.components.StageWorldBackdrop
import com.example.balloonpop.ui.components.TopBar
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyIconButton
import com.example.balloonpop.ui.components.ToyPanelDialog
import com.example.balloonpop.ui.components.ToyPanelGradient
import com.example.balloonpop.ui.components.ToyPanelInsetGradient
import com.example.balloonpop.ui.components.shortObjectiveGoal
import com.example.balloonpop.ui.dialogs.CustomChallengeDialog
import com.example.balloonpop.ui.dialogs.DAILY_GIFTS_TRACK
import com.example.balloonpop.ui.dialogs.PreGameStageDialog
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeText
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyOrangeBottom
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import com.example.balloonpop.ui.theme.ToyWoodFloor
import com.example.balloonpop.ui.theme.ToyWoodFloorDark
import com.example.balloonpop.ui.theme.ToyWoodHighlight

/**
 * Pass 32 (Step 2) — Home Screen Toybox Studio-Polish Overhaul.
 * - TopBar + pink streak flame chip when winStreak >= 2 (tap -> Missions)
 * - Popster mascot + wooden title plank
 * - Daily Card under title plank (unclaimed Daily Gift or Missions x/3 progress)
 * - ONE lime SUNSET PLAY hero ("PLAY" + "Stage n - short goal") opening PreGameStageDialog directly
 * - Zone progress strip on Toybox tokens (no emoji)
 * - ONE bottom dock of 5 ToyIconButtons: Map, Endless, Shop, Skills, More (zero dock badges)
 * - More opens a Toy Panel sheet: Missions & Achievements, Daily Wheel, How to Play, Custom Challenge, Settings
 * - Ranks REMOVED from navigation
 */
@Composable
fun HomeScreen(
    coins: Int = 1450,
    gems: Int = 320,
    lives: Int = 3,
    currentLevel: Int = 1,
    zoneName: String = "Twilight Grove",
    zoneStars: Int = 0,
    winStreak: Int = 0,
    currentStageStarsEarned: Int = 0,
    boosterCounts: Map<String, Int> = emptyMap(),
    dailyMissions: List<DailyMissionState> = emptyList(),
    onOpenCampaign: () -> Unit,
    onPlayCurrentStage: (level: Int, selectedBoosters: Set<String>) -> Unit = { _, _ -> onOpenCampaign() },
    onOpenSkillVault: () -> Unit,
    onOpenEndless: () -> Unit,
    onOpenDailySpin: () -> Unit,
    onOpenDailyGifts: () -> Unit = onOpenDailySpin,
    onOpenShop: () -> Unit,
    onOpenQuests: () -> Unit,
    onOpenRanks: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onStartCustomChallenge: (timeSeconds: Int, targetPops: Int, maxMisses: Int) -> Unit = { _, _, _ -> },
    dailyTrackDay: Int = 1,
    dailyTrackCanClaimToday: Boolean = true,
    dailyTrackResetStreakNotice: Boolean = false,
    onClaimDailyGift: () -> Unit = {},
    activeCoachId: String? = null,
    onCheckHomeCoaches: () -> Unit = {},
    onDismissCoach: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showHowToPlay by remember { mutableStateOf(false) }
    var showCustomChallenge by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showPreGame by remember { mutableStateOf(false) }

    var dailyCardBounds by remember { mutableStateOf<Rect?>(null) }
    var endlessBtnBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(Unit) {
        onCheckHomeCoaches()
    }

    val currentRecipe = remember(currentLevel) { StageRecipes.getRecipe(currentLevel) }
    val currentLevelDef = remember(currentLevel) {
        GameConstants.CAMPAIGN_LEVELS.getOrNull(currentLevel - 1) ?: GameConstants.CAMPAIGN_LEVELS.first()
    }
    val shortGoal = remember(currentRecipe) { shortObjectiveGoal(currentRecipe) }
    val doneMissions = remember(dailyMissions) { dailyMissions.count { it.isComplete } }
    val todayGiftLabel = remember(dailyTrackDay) {
        val item = DAILY_GIFTS_TRACK.getOrNull((dailyTrackDay - 1).coerceIn(0, 6))
        when (item?.day) {
            7 -> "Royal Chest (500 Coins, 25 Gems, 5 Boosters)"
            else -> item?.rewardSummary ?: "Daily Reward"
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "home_animations")
    val mascotBob by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )
    val playPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_pulse"
    )
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_float"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Theatrical Toybox Stage World + Wooden Floor
        StageWorldBackdrop(showFloor = true)

        // Subtle decorative balloons flanking the spotlight
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bobPx = (floatPhase - 0.5f) * 26f
            val balloons = listOf(
                Triple(Offset(w * 0.12f, h * 0.25f + bobPx), 26.dp.toPx(), Color(0xFFFF5C8A).copy(alpha = 0.26f)),
                Triple(Offset(w * 0.89f, h * 0.22f - bobPx), 24.dp.toPx(), Color(0xFF38BDF8).copy(alpha = 0.25f)),
                Triple(Offset(w * 0.10f, h * 0.56f - bobPx * 0.8f), 20.dp.toPx(), ToyGold.copy(alpha = 0.24f)),
                Triple(Offset(w * 0.91f, h * 0.54f + bobPx * 0.8f), 22.dp.toPx(), HeroLimeTop.copy(alpha = 0.22f))
            )
            balloons.forEach { (center, r, c) ->
                drawOval(
                    color = c,
                    topLeft = Offset(center.x - r * 0.88f, center.y - r),
                    size = Size(r * 1.76f, r * 2f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = DesignTokens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // 2. TopBar + Streak Flame Chip (>= 2)
            TopBar(
                coins = coins,
                gems = gems,
                lives = lives,
                onOpenShop = onOpenShop,
                onOpenSettings = onOpenSettings,
                winStreak = winStreak,
                onStreakClick = onOpenQuests
            )

            Spacer(modifier = Modifier.weight(0.6f))

            // 3. Popster Mascot + Wooden Title Plank
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.widthIn(max = 380.dp)
            ) {
                PopsterMascot(
                    mood = PopsterMood.CHEER,
                    size = 92.dp,
                    modifier = Modifier.offset(y = mascotBob.dp)
                )

                // Wooden Title Plank tucked below Popster
                Column(
                    modifier = Modifier
                        .padding(top = 74.dp)
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0x8819061F))
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(ToyWoodHighlight, ToyWoodFloor, ToyWoodFloorDark)
                            )
                        )
                        .border(2.5.dp, ToyGold, RoundedCornerShape(22.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "BALLOON POP",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        letterSpacing = 1.sp,
                        color = Color.White,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color(0xAA3D165C),
                                offset = Offset(0f, 3.5f),
                                blurRadius = 4f
                            )
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "DELUXE",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        letterSpacing = 3.5.sp,
                        color = Color(0xFFFFF59D)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. NEW Daily Card under the title plank
            HomeDailyCard(
                canClaimGift = dailyTrackCanClaimToday,
                giftRewardLabel = todayGiftLabel,
                missionsDone = doneMissions,
                missionsTotal = dailyMissions.size.coerceAtLeast(3),
                onCardClick = {
                    if (dailyTrackCanClaimToday) onOpenDailyGifts() else onOpenQuests()
                },
                onActionClick = {
                    if (dailyTrackCanClaimToday) {
                        onClaimDailyGift()
                    } else {
                        onOpenQuests()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .onGloballyPositioned { coords -> dailyCardBounds = coords.boundsInRoot() }
            )

            Spacer(modifier = Modifier.weight(0.8f))

            // 5. PLAY Hero (ONLY lime SUNSET button on Home, pulse 1.0 -> 1.035, 1000ms)
            JewelButtonContainer(
                onClick = { showPreGame = true },
                style = JewelButtonStyle.SUNSET,
                minHeight = 68.dp,
                shape = RoundedCornerShape(24.dp),
                testTag = "home_play_campaign_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .scale(playPulse)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "PLAY",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        letterSpacing = 1.2.sp,
                        color = HeroLimeText,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.White.copy(alpha = 0.45f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 1f
                            )
                        )
                    )
                    Text(
                        text = "Stage $currentLevel - $shortGoal",
                        fontFamily = NunitoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = HeroLimeText.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 6. Zone Progress Strip (Toybox tokens only, zero emoji)
            HomeZoneProgressStrip(
                zoneName = zoneName,
                zoneStars = zoneStars,
                onClick = onOpenCampaign,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
            )

            Spacer(modifier = Modifier.weight(0.7f))

            // 7. ONE Bottom Dock of 5 ToyIconButtons (no dock badges, Ranks removed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ToyPanelGradient)
                    .border(2.dp, ToyVioletPanelLight, RoundedCornerShape(24.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToyIconButton(
                    glyph = ToyGlyph.MAP,
                    label = "Map",
                    contentDescription = "Open Campaign Map",
                    style = JewelButtonStyle.PLUM,
                    visualSize = 48.dp,
                    iconSize = 22.dp,
                    testTag = "home_dock_map",
                    onClick = onOpenCampaign
                )
                ToyIconButton(
                    glyph = ToyGlyph.INFINITY,
                    label = "Endless",
                    contentDescription = "Open Endless Modes",
                    style = JewelButtonStyle.GOLD,
                    visualSize = 48.dp,
                    iconSize = 22.dp,
                    testTag = "home_endless_rush_button",
                    onClick = onOpenEndless,
                    modifier = Modifier.onGloballyPositioned { coords ->
                        endlessBtnBounds = coords.boundsInRoot()
                    }
                )
                ToyIconButton(
                    glyph = ToyGlyph.SHOP,
                    label = "Shop",
                    contentDescription = "Open Shop",
                    style = JewelButtonStyle.PINK,
                    visualSize = 48.dp,
                    iconSize = 22.dp,
                    testTag = "home_quick_shop",
                    onClick = onOpenShop
                )
                ToyIconButton(
                    glyph = ToyGlyph.BOLT,
                    label = "Skills",
                    contentDescription = "Open Skills",
                    style = JewelButtonStyle.SKY,
                    visualSize = 48.dp,
                    iconSize = 22.dp,
                    testTag = "home_skill_vault_button",
                    onClick = onOpenSkillVault
                )
                ToyIconButton(
                    glyph = ToyGlyph.MORE,
                    label = "More",
                    contentDescription = "Open More Menu",
                    style = JewelButtonStyle.PLUM,
                    visualSize = 48.dp,
                    iconSize = 22.dp,
                    testTag = "home_dock_more",
                    onClick = { showMoreSheet = true }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        // PreGame Stage Dialog launched directly from Home PLAY
        if (showPreGame) {
            PreGameStageDialog(
                level = currentLevel,
                starsEarned = currentStageStarsEarned,
                targetScore = currentLevelDef.targetScore,
                targetPops = currentRecipe.targetPops,
                timeLimit = currentRecipe.timeLimit,
                maxMissesAllowed = currentRecipe.maxMisses,
                userCoins = coins,
                boosterCounts = boosterCounts,
                winStreak = winStreak,
                zoneStars = zoneStars,
                onStartLevel = { selectedBoosters ->
                    showPreGame = false
                    onPlayCurrentStage(currentLevel, selectedBoosters)
                },
                onClose = { showPreGame = false },
                onOpenMap = {
                    showPreGame = false
                    onOpenCampaign()
                }
            )
        }

        // More Toy Panel Sheet
        if (showMoreSheet) {
            HomeMoreSheetDialog(
                onDismiss = { showMoreSheet = false },
                onOpenMissions = {
                    showMoreSheet = false
                    onOpenQuests()
                },
                onOpenDailyWheel = {
                    showMoreSheet = false
                    onOpenDailySpin()
                },
                onOpenHowToPlay = {
                    showMoreSheet = false
                    showHowToPlay = true
                },
                onOpenCustomChallenge = {
                    showMoreSheet = false
                    showCustomChallenge = true
                },
                onOpenSettings = {
                    showMoreSheet = false
                    onOpenSettings()
                }
            )
        }

        if (showHowToPlay) {
            HowToPlayDialog(onDismiss = { showHowToPlay = false })
        }

        if (showCustomChallenge) {
            CustomChallengeDialog(
                onStartChallenge = { timeSec, targetPops, maxMiss ->
                    showCustomChallenge = false
                    onStartCustomChallenge(timeSec, targetPops, maxMiss)
                },
                onClose = { showCustomChallenge = false }
            )
        }

        // Step 9 Home One-Time Coach Marks ("daily", "endless")
        when (activeCoachId) {
            "daily" -> {
                CoachMarkOverlay(
                    text = "Check Daily Gifts and Missions here!",
                    targetRect = dailyCardBounds,
                    bubbleAtBottom = true,
                    actionLabel = "OPEN",
                    onAction = {
                        onDismissCoach("daily")
                        if (dailyTrackCanClaimToday) onOpenDailyGifts() else onOpenQuests()
                    },
                    onSkip = { onDismissCoach("daily") }
                )
            }
            "endless" -> {
                CoachMarkOverlay(
                    text = "Try Endless modes for new records!",
                    targetRect = endlessBtnBounds,
                    bubbleAtBottom = false,
                    actionLabel = "TRY IT",
                    onAction = {
                        onDismissCoach("endless")
                        onOpenEndless()
                    },
                    onSkip = { onDismissCoach("endless") }
                )
            }
        }
    }
}

@Composable
private fun HomeDailyCard(
    canClaimGift: Boolean,
    giftRewardLabel: String,
    missionsDone: Int,
    missionsTotal: Int,
    onCardClick: () -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ToyPanelGradient)
            .border(
                width = 2.dp,
                color = if (canClaimGift) ToyGold else ToyVioletPanelLight,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCardClick
            )
            .testTag("home_daily_card")
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        if (canClaimGift) listOf(Color(0xFFFF8FAB), Color(0xFFF43F5E))
                        else listOf(ToyOrangeTop, ToyOrangeBottom)
                    )
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ToyIcon(
                glyph = if (canClaimGift) ToyGlyph.GIFT else ToyGlyph.CHECKLIST,
                size = 22.dp,
                tint = Color.White
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (canClaimGift) "Daily Gift: $giftRewardLabel" else "Missions $missionsDone/$missionsTotal",
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = CreamText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (canClaimGift) "Tap to claim today's gift" else "Tap to view today's missions",
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (canClaimGift) ToyGold else CreamText.copy(alpha = 0.78f),
                maxLines = 1
            )
        }

        JewelButton(
            text = if (canClaimGift) "CLAIM" else "VIEW",
            onClick = onActionClick,
            style = if (canClaimGift) JewelButtonStyle.SUNSET else JewelButtonStyle.PLUM,
            minHeight = 48.dp,
            shape = RoundedCornerShape(14.dp),
            testTag = if (canClaimGift) "home_daily_gifts_button" else "home_quick_quests",
            modifier = Modifier.width(92.dp)
        )
    }
}

@Composable
private fun HomeZoneProgressStrip(
    zoneName: String,
    zoneStars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = (zoneStars / 30f).coerceIn(0f, 1f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ToyVioletPanelDark.copy(alpha = 0.85f))
            .border(1.5.dp, ToyVioletPanelLight.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_zone_progress_strip")
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToyIcon(glyph = ToyGlyph.MAP, size = 15.dp, tint = ToyGold)
                Text(
                    text = zoneName,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = CreamText,
                    maxLines = 1
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ToyIcon(glyph = ToyGlyph.STAR, size = 14.dp, tint = ToyGold)
                Text(
                    text = "$zoneStars / 30",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = ToyGold
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(DesignTokens.ShapePill)
                .background(Color(0x5519061F))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(DesignTokens.ShapePill)
                    .background(Brush.horizontalGradient(listOf(HeroLimeTop, ToyGold)))
            )
        }
    }
}

@Composable
private fun HomeMoreSheetDialog(
    onDismiss: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenDailyWheel: () -> Unit,
    onOpenHowToPlay: () -> Unit,
    onOpenCustomChallenge: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ToyPanelDialog(
        onDismiss = onDismiss,
        ribbonText = "MORE",
        closeTestTag = "home_more_close_button",
        dialogTestTag = "home_more_sheet"
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MoreMenuRow(
                glyph = ToyGlyph.CHECKLIST,
                title = "Missions & Achievements",
                subtitle = "Daily goals and milestone rewards",
                accent = ToyOrangeTop,
                testTag = "home_quick_quests",
                onClick = onOpenMissions
            )
            MoreMenuRow(
                glyph = ToyGlyph.WHEEL,
                title = "Daily Gifts & Wheel",
                subtitle = "7-day calendar and free daily spin",
                accent = Color(0xFFF43F5E),
                testTag = "home_quick_daily_spin",
                onClick = onOpenDailyWheel
            )
            MoreMenuRow(
                glyph = ToyGlyph.HELP,
                title = "How to Play",
                subtitle = "Quick rules, combos, and boosters",
                accent = Color(0xFF38BDF8),
                testTag = "how_to_play_button",
                onClick = onOpenHowToPlay
            )
            MoreMenuRow(
                glyph = ToyGlyph.DICE,
                title = "Custom Challenge",
                subtitle = "Build your own timed balloon run",
                accent = HeroLimeBottom,
                testTag = "custom_challenge_button",
                onClick = onOpenCustomChallenge
            )
            MoreMenuRow(
                glyph = ToyGlyph.GEAR,
                title = "Settings",
                subtitle = "Audio, vibration, graphics & data",
                accent = ToyVioletPanelLight,
                testTag = "home_settings_button",
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun MoreMenuRow(
    glyph: ToyGlyph,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ToyPanelInsetGradient)
            .border(1.5.dp, ToyVioletPanelLight.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent)
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ToyIcon(glyph = glyph, size = 20.dp, tint = Color.White)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = CreamText,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = CreamText.copy(alpha = 0.76f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
