package com.example.balloonpop.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.audio.SoundManager
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.MiniPetRegistry
import com.example.balloonpop.model.StarMilestoneReward
import com.example.balloonpop.model.WorldZone
import com.example.balloonpop.ui.components.*
import com.example.balloonpop.ui.dialogs.PreGameStageDialog
import com.example.balloonpop.ui.dialogs.WorldMapZoneOverviewDialog
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeText
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.StageCurtainEdge
import com.example.balloonpop.ui.theme.StoryGold
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyOrangeBottom
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyVioletPanel
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import com.example.balloonpop.ui.theme.ZoneVisualTheme
import com.example.balloonpop.ui.theme.ZoneVisualThemeRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Node position data on the unified winding-path level map.
 * [xRatio] comes from ONE shared pattern ([unifiedMapXRatio]) that is identical
 * in all 20 zones.
 */
data class LadderNodePos(
    val levelIndex: Int, // 0 to 9 in the current zone
    val stageNumber: Int,
    val xRatio: Float,   // horizontal ratio from the unified pattern
    val yDp: Float,      // row offset in dp from the zone start (levelIndex * row height)
    val isMilestone: Boolean,
    val isBoss: Boolean
)

/** Height of one stage row on the unified map. Every stage gets exactly one row. */
private const val MAP_ROW_HEIGHT_DP = 120

/** Width of one node slot (orb centred inside it); must match ThemedLadderNodes. */
private const val MAP_NODE_SLOT_WIDTH_DP = 108

/**
 * The single winding-path pattern for every zone:
 * an 8-step S-curve of horizontal centre ratios, repeated by stage index.
 */
private fun unifiedMapXRatio(levelIndex: Int): Float {
    val pattern = floatArrayOf(0.50f, 0.31f, 0.21f, 0.31f, 0.50f, 0.69f, 0.79f, 0.69f)
    return pattern[levelIndex % pattern.size]
}

/**
 * Campaign World Map Screen — Pass 32 Toybox Studio Polish (Step 3).
 * - Zone gradient + spotlight pool + curtain vignette backdrop (StageWorldBackdrop)
 * - Standard TopBar + Back ToyIconButton
 * - Slimmer Toy Panel Zone Header (emblem, name, star progress bar "{zoneStars}/30");
 *   tapping header opens Zone Overview Toy Panel grid
 * - Star Chest meter pill + Star Road ToyPanelDialog + Star Chest claim celebration
 *   (chest pop + coin flight to TopBar coin pill + count-up)
 * - Floating lime "PLAY STAGE {n}" mini-hero bottom-centre
 * - Keeps ladder, road, particles, auto-scroll, and LevelDiveOverlay
 */
@Composable
fun CampaignScreen(
    completedLevels: Map<Int, Int>,
    claimedMilestoneChests: Set<Int> = emptySet(),
    claimedStarMilestones: Set<Int> = emptySet(),
    coins: Int = 150,
    gems: Int = 10,
    lives: Int = 3,
    winStreak: Int = 0,
    onSelectLevel: (Int, Set<String>) -> Unit,
    onClaimMilestoneChest: (Int) -> Unit = {},
    onClaimStarMilestone: (StarMilestoneReward) -> Unit = {},
    onOpenSkillVault: () -> Unit = {},
    onOpenDailySpin: () -> Unit = {},
    onOpenShop: () -> Unit = {},
    onOpenEndless: () -> Unit = {},
    onOpenQuests: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onClose: () -> Unit = {},
    activeCoachId: String? = null,
    onDismissCoach: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val soundManager = remember { SoundManager.getInstance(context) }
    val coroutineScope = rememberCoroutineScope()

    val maxCompleted = completedLevels.keys.maxOrNull() ?: 0
    val currentUnlockedLevel = (maxCompleted + 1).coerceAtMost(200)

    val defaultZoneIndex = ((currentUnlockedLevel - 1) / 10).coerceIn(0, GameConstants.WORLD_ZONES.size - 1)
    var selectedZoneIndex by remember { mutableIntStateOf(defaultZoneIndex) }
    val currentZone = GameConstants.WORLD_ZONES.getOrElse(selectedZoneIndex) { GameConstants.WORLD_ZONES.first() }
    val zoneTheme = remember(selectedZoneIndex, currentZone) {
        ZoneVisualThemeRegistry.getThemeForZone(selectedZoneIndex, currentZone)
    }

    var showZoneOverviewDialog by remember { mutableStateOf(false) }
    var showStarRoadDialog by remember { mutableStateOf(false) }
    val totalStars = completedLevels.values.sum()

    // Star Chest celebration state (chest pop + coin flight + count-up)
    var celebratingChestMilestone by remember { mutableStateOf<StarMilestoneReward?>(null) }

    // Pre-game dialog and level dive state
    var selectedLevelForDialog by remember { mutableStateOf<Int?>(null) }
    var levelDivingTarget by remember { mutableStateOf<Pair<Int, Set<String>>?>(null) }

    // CoachMark target bounds for Star Chest meter
    var starChestBounds by remember { mutableStateOf<Rect?>(null) }

    val currentIndexInZone = (currentUnlockedLevel - currentZone.startLevel).coerceIn(0, 9)
    val initialMapIndex = when {
        currentUnlockedLevel in currentZone.startLevel..currentZone.endLevel -> currentIndexInZone
        selectedZoneIndex > defaultZoneIndex -> 0
        else -> 9
    }
    val ladderListState = remember(selectedZoneIndex) {
        LazyListState(
            firstVisibleItemIndex = initialMapIndex,
            firstVisibleItemScrollOffset = 0
        )
    }

    val zoneStars = remember(selectedZoneIndex, completedLevels) {
        val start = currentZone.startLevel
        val end = currentZone.endLevel
        (start..end).sumOf { completedLevels[it] ?: 0 }
    }

    // Next unclaimed or upcoming Star Chest milestone
    val nextStarMilestone = remember(totalStars, claimedStarMilestones) {
        GameConstants.STAR_MILESTONES.firstOrNull { !claimedStarMilestones.contains(it.starsRequired) }
    }
    val hasClaimableStarChest = remember(totalStars, claimedStarMilestones) {
        GameConstants.STAR_MILESTONES.any {
            totalStars >= it.starsRequired && !claimedStarMilestones.contains(it.starsRequired)
        }
    }

    // Ambient transitions for ladder nodes, road flow, and hero button pulse
    val infiniteTransition = rememberInfiniteTransition(label = "toybox_campaign_ambient")

    val mascotBob by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )

    val beaconPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beacon_pulse"
    )

    val haloBreath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_breath"
    )

    val heroPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "map_play_pulse"
    )

    val riverFlow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "river_flow"
    )

    val particleTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3600f,
        animationSpec = infiniteRepeatable(
            animation = tween(3_600_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zone_particle_time"
    )

    // Auto-scroll so the current stage is visible when the zone changes or screen opens
    LaunchedEffect(selectedZoneIndex, currentUnlockedLevel) {
        when {
            currentUnlockedLevel in currentZone.startLevel..currentZone.endLevel ->
                ladderListState.animateScrollToItem(currentIndexInZone)
            selectedZoneIndex > defaultZoneIndex ->
                ladderListState.animateScrollToItem(0)
            else ->
                ladderListState.animateScrollToItem(9)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Theatrical Zone Gradient + Spotlight Pool + Curtain Vignette
        StageWorldBackdrop(
            worldBrush = Brush.verticalGradient(zoneTheme.bgSkyGradient),
            showFloor = false
        )

        // 2. Main Vertical Structure
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Standard TopBar + Back ToyIconButton
            TopBar(
                coins = coins,
                gems = gems,
                lives = lives,
                maxLives = 3,
                winStreak = winStreak,
                onStreakClick = {
                    soundManager.playMenuClick()
                    onOpenQuests()
                },
                onOpenShop = {
                    soundManager.playMenuClick()
                    onOpenShop()
                },
                onOpenSettings = {
                    soundManager.playMenuClick()
                    onOpenSettings()
                },
                leadingContent = {
                    ToyIconButton(
                        glyph = ToyGlyph.BACK,
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            soundManager.playDialogClose()
                            onClose()
                        },
                        style = JewelButtonStyle.PLUM,
                        visualSize = 44.dp,
                        iconSize = 20.dp,
                        contentDescription = "Back to Home",
                        testTag = "campaign_green_back_btn"
                    )
                }
            )

            // Slimmer Toy Panel Zone Header (emblem, name, star progress bar "{zoneStars}/30")
            ToyZoneHeaderBar(
                zoneIndex = selectedZoneIndex,
                zoneName = currentZone.name,
                zoneStars = zoneStars,
                theme = zoneTheme,
                onClick = {
                    soundManager.playDialogOpen()
                    showZoneOverviewDialog = true
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Full-Height Level Ladder Map
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                VerticalLevelLadder(
                    theme = zoneTheme,
                    modifier = Modifier.fillMaxSize(),
                    listState = ladderListState,
                    startLevel = currentZone.startLevel,
                    endLevel = currentZone.endLevel,
                    currentUnlockedLevel = currentUnlockedLevel,
                    completedLevels = completedLevels,
                    currentZone = currentZone,
                    selectedZoneIndex = selectedZoneIndex,
                    mascotBob = mascotBob,
                    beaconPulse = beaconPulse,
                    haloBreath = haloBreath,
                    riverFlow = riverFlow,
                    particleTime = particleTime,
                    onLevelClick = { lvl ->
                        soundManager.playLevelSelect()
                        selectedLevelForDialog = lvl
                    }
                )

                // Star Chest Meter Pill at top-center
                val chestLabel = when {
                    hasClaimableStarChest && nextStarMilestone != null ->
                        "$totalStars ★ · Chest READY!"
                    nextStarMilestone != null ->
                        "$totalStars ★ · Chest at ${nextStarMilestone.starsRequired}"
                    else ->
                        "$totalStars ★ · All chests opened!"
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .onGloballyPositioned { starChestBounds = it.boundsInRoot() }
                        .shadow(10.dp, DesignTokens.ShapePill, spotColor = ToyGold)
                        .clip(DesignTokens.ShapePill)
                        .background(ToyPanelGradient)
                        .border(
                            width = if (hasClaimableStarChest) 2.5.dp else 2.dp,
                            brush = Brush.verticalGradient(
                                if (hasClaimableStarChest) {
                                    listOf(HeroLimeTop, ToyGold, ToyOrangeBottom)
                                } else {
                                    listOf(Color(0xFFFFE9A8), ToyGold, Color(0xFFB8860B))
                                }
                            ),
                            shape = DesignTokens.ShapePill
                        )
                        .clickable {
                            soundManager.playMenuClick()
                            if (activeCoachId == "mapstars") onDismissCoach("mapstars")
                            showStarRoadDialog = true
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("star_road_open_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ToyIcon(
                        glyph = ToyGlyph.CHEST,
                        size = 18.dp,
                        tint = if (hasClaimableStarChest) HeroLimeTop else ToyGold
                    )
                    Text(
                        text = chestLabel,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = if (hasClaimableStarChest) HeroLimeTop else ToyGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasClaimableStarChest) {
                        Box(
                            modifier = Modifier
                                .scale(heroPulse)
                                .clip(DesignTokens.ShapePill)
                                .background(HeroLimeTop)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "CLAIM",
                                fontFamily = Baloo2FontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = HeroLimeText
                            )
                        }
                    }
                }

                // Atmospheric Zone-Specific Floating Particle Overlay
                ZoneMapParticleOverlay(
                    theme = zoneTheme,
                    scrollOffset = (ladderListState.firstVisibleItemIndex * MAP_ROW_HEIGHT_DP +
                        ladderListState.firstVisibleItemScrollOffset).toFloat(),
                    modifier = Modifier.fillMaxSize()
                )

                // Floating Lime "PLAY STAGE {n}" mini-hero bottom-centre
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                        .scale(heroPulse)
                ) {
                    JewelButton(
                        text = "PLAY STAGE $currentUnlockedLevel",
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            soundManager.playLevelSelect()
                            selectedLevelForDialog = currentUnlockedLevel
                        },
                        style = JewelButtonStyle.SUNSET,
                        minHeight = 56.dp,
                        leading = {
                            ToyIcon(
                                glyph = ToyGlyph.PLAY,
                                size = 18.dp,
                                tint = JewelButtonStyle.SUNSET.textColor,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        },
                        testTag = "bottom_center_play_btn",
                        modifier = Modifier.widthIn(min = 216.dp, max = 264.dp)
                    )
                }
            }
        }

        // 3. Pre-Game Stage Lobby Modal
        selectedLevelForDialog?.let { level ->
            val starsEarned = completedLevels[level] ?: 0
            val lvlConfig = GameConstants.CAMPAIGN_LEVELS.getOrNull(level - 1)
            val targetPops = lvlConfig?.targetPops ?: (15 + level * 2)
            val targetScore = lvlConfig?.targetScore ?: (level * 1000)
            val timeLimit = lvlConfig?.timeLimit ?: 15
            val maxMissesAllowed = lvlConfig?.maxMissesAllowed ?: 4
            val stageZone = GameConstants.WORLD_ZONES.find { level in it.startLevel..it.endLevel } ?: currentZone
            val stageZoneStars = (stageZone.startLevel..stageZone.endLevel).sumOf { completedLevels[it] ?: 0 }

            PreGameStageDialog(
                level = level,
                starsEarned = starsEarned,
                targetScore = targetScore,
                targetPops = targetPops,
                timeLimit = timeLimit,
                maxMissesAllowed = maxMissesAllowed,
                userCoins = coins,
                winStreak = winStreak,
                zoneStars = stageZoneStars,
                onStartLevel = { boosters ->
                    selectedLevelForDialog = null
                    soundManager.playLevelWarp()
                    levelDivingTarget = Pair(level, boosters)
                },
                onClose = {
                    soundManager.playDialogClose()
                    selectedLevelForDialog = null
                }
            )
        }

        // 4. Cinematic Level Dive Transition Overlay
        levelDivingTarget?.let { (targetLvl, boosters) ->
            val targetZone = GameConstants.WORLD_ZONES.find { targetLvl in it.startLevel..it.endLevel } ?: currentZone
            LevelDiveOverlay(
                level = targetLvl,
                zoneName = targetZone.name,
                onDiveFinished = {
                    levelDivingTarget = null
                    onSelectLevel(targetLvl, boosters)
                }
            )
        }

        // 5. World Map Realm Selection Overview Modal (Toy Panel Grid)
        if (showZoneOverviewDialog) {
            WorldMapZoneOverviewDialog(
                selectedZoneIndex = selectedZoneIndex,
                currentUnlockedLevel = currentUnlockedLevel,
                completedLevels = completedLevels,
                onSelectZone = { newZoneIndex ->
                    soundManager.playMenuTabSwitch()
                    selectedZoneIndex = newZoneIndex
                },
                onClose = {
                    soundManager.playDialogClose()
                    showZoneOverviewDialog = false
                }
            )
        }

        // 6. Star Chests / Star Road Toy Panel Dialog
        if (showStarRoadDialog) {
            StarRoadToyDialog(
                totalStars = totalStars,
                claimedStarMilestones = claimedStarMilestones,
                onClaim = { milestone ->
                    soundManager.playStageClear()
                    onClaimStarMilestone(milestone)
                    showStarRoadDialog = false
                    celebratingChestMilestone = milestone
                },
                onDismiss = {
                    soundManager.playDialogClose()
                    showStarRoadDialog = false
                }
            )
        }

        // 7. Star Chest Claim Celebration (chest pop + coin flight to TopBar coin pill + count-up)
        celebratingChestMilestone?.let { milestone ->
            StarChestClaimCelebration(
                milestone = milestone,
                onFinished = { celebratingChestMilestone = null }
            )
        }

        // 8. One-time CoachMark for Star Chest meter ("mapstars")
        if (activeCoachId == "mapstars" && !showStarRoadDialog && !showZoneOverviewDialog && selectedLevelForDialog == null) {
            CoachMarkOverlay(
                text = "Tap here to claim Star Chests!",
                targetRect = starChestBounds,
                bubbleAtBottom = true,
                actionLabel = "OPEN CHESTS",
                onAction = {
                    onDismissCoach("mapstars")
                    showStarRoadDialog = true
                },
                skipLabel = "Got it",
                onSkip = { onDismissCoach("mapstars") }
            )
        }
    }
}

/**
 * Slimmer Toy Panel Zone Header (Step 3):
 * Zone emblem + Zone name (Baloo 2) + star progress bar "{zoneStars}/30".
 * Tapping anywhere on the header opens the 20-zone Toy Panel Overview grid.
 */
@Composable
private fun ToyZoneHeaderBar(
    zoneIndex: Int,
    zoneName: String,
    zoneStars: Int,
    theme: ZoneVisualTheme,
    onClick: () -> Unit
) {
    val progress = (zoneStars / 30f).coerceIn(0f, 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ToyPanelGradient)
            .border(2.dp, ToyVioletPanelLight, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("campaign_zone_pill_selector")
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(theme.bgSkyGradient))
                .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ZoneEmblemArt(
                zoneIndex = zoneIndex,
                isUnlocked = true,
                modifier = Modifier.size(26.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = zoneName,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp,
                    color = CreamText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ToyIcon(glyph = ToyGlyph.STAR, size = 14.dp, tint = ToyGold)
                    Text(
                        text = "$zoneStars/30",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = ToyGold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(DesignTokens.ShapePill)
                    .background(ToyVioletPanelDark)
                    .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.6f), DesignTokens.ShapePill)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .clip(DesignTokens.ShapePill)
                        .background(Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold)))
                )
            }
        }

        ToyIcon(
            glyph = ToyGlyph.MAP,
            size = 18.dp,
            tint = CreamText.copy(alpha = 0.85f)
        )
    }
}

/**
 * Star Road / Star Chests dialog restyled onto ToyPanelDialog (zero emoji).
 */
@Composable
private fun StarRoadToyDialog(
    totalStars: Int,
    claimedStarMilestones: Set<Int>,
    onClaim: (StarMilestoneReward) -> Unit,
    onDismiss: () -> Unit
) {
    val nextStarMilestone = GameConstants.STAR_MILESTONES.firstOrNull { totalStars < it.starsRequired }
    val subtitle = if (nextStarMilestone != null) {
        "$totalStars Stars • Next chest in ${nextStarMilestone.starsRequired - totalStars} stars"
    } else {
        "$totalStars Stars • All chests unlocked!"
    }

    ToyPanelDialog(
        onDismiss = onDismiss,
        ribbonText = "STAR CHESTS",
        subtitle = subtitle,
        closeTestTag = "star_road_close_button",
        dialogTestTag = "star_road_dialog",
        secondaryRowSlot = {
            JewelButton(
                text = "CLOSE",
                onClick = onDismiss,
                style = JewelButtonStyle.PLUM,
                minHeight = 48.dp,
                testTag = "star_road_bottom_close_btn",
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 390.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GameConstants.STAR_MILESTONES) { milestone ->
                val isClaimed = claimedStarMilestones.contains(milestone.starsRequired)
                val isEarned = totalStars >= milestone.starsRequired
                val progress = (totalStars.toFloat() / milestone.starsRequired.coerceAtLeast(1)).coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ToyPanelInsetGradient)
                        .border(
                            width = if (isEarned && !isClaimed) 2.dp else 1.dp,
                            color = if (isEarned && !isClaimed) ToyGold else ToyVioletPanelLight.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ToyVioletPanel),
                        contentAlignment = Alignment.Center
                    ) {
                        ToyIcon(
                            glyph = if (isClaimed) ToyGlyph.CHECK else ToyGlyph.CHEST,
                            size = 20.dp,
                            tint = when {
                                isClaimed -> HeroLimeTop
                                isEarned -> ToyGold
                                else -> CreamText.copy(alpha = 0.55f)
                            }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = milestone.bonusTitle,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = CreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                ToyIcon(glyph = ToyGlyph.STAR, size = 12.dp, tint = ToyGold)
                                Text(
                                    text = "${minOf(totalStars, milestone.starsRequired)}/${milestone.starsRequired}",
                                    fontFamily = Baloo2FontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = ToyGold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                CurrencyArt(type = "coin", modifier = Modifier.size(13.dp))
                                Text(
                                    text = "+${milestone.rewardCoins}",
                                    fontFamily = Baloo2FontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = CreamText
                                )
                            }
                            if (milestone.rewardGems > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    CurrencyArt(type = "gem", modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "+${milestone.rewardGems}",
                                        fontFamily = Baloo2FontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = CreamText
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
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
                                    .fillMaxWidth(progress)
                                    .clip(DesignTokens.ShapePill)
                                    .background(
                                        Brush.horizontalGradient(
                                            if (isEarned) listOf(HeroLimeTop, HeroLimeBottom)
                                            else listOf(ToyOrangeTop, ToyGold)
                                        )
                                    )
                            )
                        }
                    }

                    when {
                        isClaimed -> {
                            Box(
                                modifier = Modifier
                                    .clip(DesignTokens.ShapePill)
                                    .background(ToyVioletPanelDark)
                                    .border(1.dp, ToyGold.copy(alpha = 0.6f), DesignTokens.ShapePill)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "CLAIMED",
                                    fontFamily = Baloo2FontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    color = ToyGold
                                )
                            }
                        }
                        isEarned -> {
                            JewelButton(
                                text = "CLAIM",
                                onClick = { onClaim(milestone) },
                                style = JewelButtonStyle.SUNSET,
                                minHeight = 48.dp,
                                testTag = "star_road_claim_${milestone.starsRequired}",
                                modifier = Modifier.width(86.dp)
                            )
                        }
                        else -> {
                            ToyIcon(
                                glyph = ToyGlyph.LOCK,
                                size = 18.dp,
                                tint = CreamText.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Star Chest Claim Celebration overlay:
 * Chest scale pop + animated gold coin flight arc up to the TopBar coin pill + reward count-up.
 */
@Composable
private fun StarChestClaimCelebration(
    milestone: StarMilestoneReward,
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val chestPop = remember { Animatable(0.4f) }

    LaunchedEffect(milestone) {
        launch {
            chestPop.animateTo(
                targetValue = 1.15f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            chestPop.animateTo(1.0f, animationSpec = spring(stiffness = Spring.StiffnessLow))
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
        )
        delay(550)
        onFinished()
    }

    val displayedCoins = (milestone.rewardCoins * progress.value).toInt()
    val displayedGems = (milestone.rewardGems * progress.value).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ToyDialogScrim)
            .clickable { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Coin flight arcs from center chest up toward TopBar coin pill
        Canvas(modifier = Modifier.fillMaxSize()) {
            val start = Offset(size.width * 0.5f, size.height * 0.46f)
            val target = Offset(size.width * 0.54f, size.height * 0.06f)
            val coinCount = 10
            for (i in 0 until coinCount) {
                val stagger = i * 0.06f
                val t = ((progress.value - stagger) / (1f - stagger).coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                if (t > 0f && t < 1f) {
                    val spreadX = ((i - coinCount / 2f) * 32.dp.toPx())
                    val ctrl = Offset(start.x + spreadX, (start.y + target.y) * 0.45f)
                    val inv = 1f - t
                    val x = inv * inv * start.x + 2f * inv * t * ctrl.x + t * t * target.x
                    val y = inv * inv * start.y + 2f * inv * t * ctrl.y + t * t * target.y
                    drawCircle(
                        color = ToyGold,
                        radius = 10.dp.toPx(),
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = Color(0xFFFFF59D),
                        radius = 6.dp.toPx(),
                        center = Offset(x - 2.dp.toPx(), y - 2.dp.toPx())
                    )
                }
            }
        }

        ToyPanelCard(
            borderColor = ToyGold,
            borderWidth = 2.5.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .scale(chestPop.value)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ToyIcon(glyph = ToyGlyph.CHEST, size = 56.dp, tint = ToyGold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "CHEST OPENED!",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = ToyGold
                )
                Text(
                    text = milestone.bonusTitle,
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = CreamText.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyPanelInsetGradient)
                            .border(1.5.dp, ToyGold, DesignTokens.ShapePill)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        CurrencyArt(type = "coin", modifier = Modifier.size(18.dp))
                        Text(
                            text = "+$displayedCoins",
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            color = ToyGold
                        )
                    }
                    if (milestone.rewardGems > 0) {
                        Row(
                            modifier = Modifier
                                .clip(DesignTokens.ShapePill)
                                .background(ToyPanelInsetGradient)
                                .border(1.5.dp, Color(0xFF38BDF8), DesignTokens.ShapePill)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CurrencyArt(type = "gem", modifier = Modifier.size(18.dp))
                            Text(
                                text = "+$displayedGems",
                                fontFamily = Baloo2FontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                color = Color(0xFF9FD8EF)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Unified Level Map — ONE winding-path system for all 20 zones.
 */
@Composable
private fun VerticalLevelLadder(
    theme: ZoneVisualTheme,
    listState: LazyListState,
    startLevel: Int,
    endLevel: Int,
    currentUnlockedLevel: Int,
    completedLevels: Map<Int, Int>,
    currentZone: WorldZone,
    selectedZoneIndex: Int,
    mascotBob: Float,
    beaconPulse: Float,
    haloBreath: Float,
    riverFlow: Float,
    particleTime: Float = riverFlow * 25f,
    onLevelClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val nodes = remember(startLevel, endLevel) {
        (0 until 10).map { i ->
            LadderNodePos(
                levelIndex = i,
                stageNumber = startLevel + i,
                xRatio = unifiedMapXRatio(i),
                yDp = (i * MAP_ROW_HEIGHT_DP).toFloat(),
                isMilestone = (i == 4),
                isBoss = (i == 9)
            )
        }
    }

    val zonePet = remember(selectedZoneIndex) { MiniPetRegistry.getPetForZone(selectedZoneIndex) }
    val backdropScrollOffset = (listState.firstVisibleItemIndex * MAP_ROW_HEIGHT_DP +
        listState.firstVisibleItemScrollOffset).toFloat()

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            with(ZoneEnvironmentRenderer) {
                drawScenicBackground(
                    theme = theme,
                    scrollOffset = backdropScrollOffset,
                    riverFlow = riverFlow,
                    density = this@Canvas,
                    timeSeconds = particleTime
                )
            }
        }

        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 86.dp, bottom = 64.dp)
        ) {
            items(nodes, key = { it.stageNumber }) { node ->
                val isUnlocked = node.stageNumber <= currentUnlockedLevel
                val isCurrent = node.stageNumber == currentUnlockedLevel
                val isCleared = completedLevels.containsKey(node.stageNumber)
                val stars = completedLevels[node.stageNumber] ?: 0
                val prevNode = nodes.getOrNull(node.levelIndex - 1)
                val nextNode = nodes.getOrNull(node.levelIndex + 1)
                val animateNextFlow = nextNode != null &&
                    nextNode.stageNumber == currentUnlockedLevel &&
                    node.stageNumber < currentUnlockedLevel

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MAP_ROW_HEIGHT_DP.dp)
                ) {
                    val availableWidth = maxWidth
                    val slotHalfWidth = (MAP_NODE_SLOT_WIDTH_DP / 2).dp
                    val centerX = (availableWidth * node.xRatio)
                        .coerceIn(slotHalfWidth, availableWidth - slotHalfWidth)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawUnifiedMapPath(
                            xRatio = node.xRatio,
                            prevXRatio = prevNode?.xRatio,
                            nextXRatio = nextNode?.xRatio,
                            isPrevSegmentTraversed = prevNode != null &&
                                prevNode.stageNumber <= currentUnlockedLevel && isUnlocked,
                            isNextSegmentTraversed = nextNode != null &&
                                isUnlocked && nextNode.stageNumber <= currentUnlockedLevel,
                            accentColor = theme.primaryAccent,
                            flowPhase = if (isCurrent || animateNextFlow) particleTime else 0f,
                            animatePrevFlow = isCurrent,
                            animateNextFlow = animateNextFlow
                        )
                    }

                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .offset(x = centerX - slotHalfWidth, y = 0.dp)
                                .testTag("ladder_node_${node.stageNumber}")
                        ) {
                            ThemedLadderActiveHeroNode(
                                theme = theme,
                                stageNumber = node.stageNumber,
                                stars = stars,
                                mascotBob = mascotBob,
                                beaconPulse = beaconPulse,
                                haloBreath = haloBreath,
                                isMilestone = node.isMilestone,
                                isBoss = node.isBoss,
                                onClick = { onLevelClick(node.stageNumber) }
                            )
                        }

                        val petX = if (node.xRatio > 0.5f) {
                            (centerX - 104.dp).coerceAtLeast(4.dp)
                        } else {
                            (centerX + 56.dp).coerceAtMost(availableWidth - 52.dp)
                        }
                        Box(
                            modifier = Modifier.offset(x = petX, y = 8.dp)
                        ) {
                            MiniPetMapCompanion(
                                pet = zonePet,
                                isBossZone = node.isBoss
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .offset(x = centerX - slotHalfWidth, y = 0.dp)
                                .testTag("ladder_node_${node.stageNumber}")
                        ) {
                            ThemedLadderTileNode(
                                theme = theme,
                                stageNumber = node.stageNumber,
                                stars = stars,
                                isUnlocked = isUnlocked,
                                isCleared = isCleared,
                                isMilestone = node.isMilestone,
                                isBoss = node.isBoss,
                                onClick = { if (isUnlocked) onLevelClick(node.stageNumber) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws this row's share of the unified winding path.
 */
private fun DrawScope.drawUnifiedMapPath(
    xRatio: Float,
    prevXRatio: Float?,
    nextXRatio: Float?,
    isPrevSegmentTraversed: Boolean,
    isNextSegmentTraversed: Boolean,
    accentColor: Color,
    flowPhase: Float = 0f,
    animatePrevFlow: Boolean = false,
    animateNextFlow: Boolean = false
) {
    val w = size.width
    val h = size.height
    val slotHalfPx = (MAP_NODE_SLOT_WIDTH_DP / 2).dp.toPx()

    fun centerXOf(ratio: Float): Float =
        (w * ratio).coerceIn(slotHalfPx, w - slotHalfPx)

    val cx = centerXOf(xRatio)
    val cy = h / 2f

    fun drawHalf(targetRatio: Float, toTop: Boolean, traversed: Boolean, flow: Boolean) {
        val edgeX = (cx + centerXOf(targetRatio)) / 2f
        val edgeY = if (toTop) 0f else h
        val sag = 7.dp.toPx()
        val curve = Path().apply {
            moveTo(cx, cy)
            quadraticBezierTo(
                (cx + edgeX) / 2f,
                (cy + edgeY) / 2f + sag,
                edgeX,
                edgeY
            )
        }
        val ribbonColor = if (traversed) StoryGold else accentColor.copy(alpha = 0.62f)
        drawPath(
            path = curve,
            color = (if (traversed) StoryGold else accentColor).copy(alpha = 0.16f),
            style = Stroke(width = 34.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = curve,
            color = StageCurtainEdge.copy(alpha = 0.55f),
            style = Stroke(width = 26.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = curve,
            color = ribbonColor,
            style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = curve,
            color = if (traversed) Color(0xFFFFE9A8).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f),
            style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
        )
        if (flow) {
            val dashPx = 11.dp.toPx()
            val gapPx = 12.dp.toPx()
            val phase = (flowPhase * 70f) % (dashPx + gapPx)
            drawPath(
                path = curve,
                color = Color(0xFFFFF3C4),
                style = Stroke(
                    width = 4.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), phase)
                )
            )
        }
        drawCircle(
            color = ribbonColor,
            radius = 5.dp.toPx(),
            center = Offset(edgeX, edgeY)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = 2.dp.toPx(),
            center = Offset(edgeX, edgeY)
        )
    }

    if (nextXRatio != null) drawHalf(nextXRatio, toTop = true, traversed = isNextSegmentTraversed, flow = animateNextFlow)
    if (prevXRatio != null) drawHalf(prevXRatio, toTop = false, traversed = isPrevSegmentTraversed, flow = animatePrevFlow)
}
