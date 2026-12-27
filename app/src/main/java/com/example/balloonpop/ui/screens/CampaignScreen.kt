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
import androidx.compose.ui.text.style.TextAlign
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
private const val MAP_ROW_HEIGHT_DP = 104

/** Width of one node slot (orb centred inside it); must match ThemedLadderNodes. */
private const val MAP_NODE_SLOT_WIDTH_DP = 104

/**
 * Minimum distance from either screen edge to a node's centre:
 * largest node radius (74.dp / 2 = 37.dp) + 36.dp clearance = 73.dp,
 * ensuring zero edge touching or clipping on a 360.dp-wide screen.
 */
private const val MAP_MIN_CENTER_MARGIN_DP = 73

/**
 * The single winding-path pattern for every zone:
 * an 8-step gentle S-curve of horizontal centre ratios, repeated by stage index.
 */
private fun unifiedMapXRatio(levelIndex: Int): Float {
    val pattern = floatArrayOf(0.50f, 0.32f, 0.22f, 0.32f, 0.50f, 0.68f, 0.78f, 0.68f)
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
    boosterCounts: Map<String, Int> = emptyMap(),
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
    val zoneCompletedStages = remember(selectedZoneIndex, completedLevels) {
        val start = currentZone.startLevel
        val end = currentZone.endLevel
        (start..end).count { completedLevels.containsKey(it) }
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

    // Pass 68: zone milestone chests had full backend wiring (repository,
    // GameViewModel.claimMilestoneChest guard + grant, MainActivity callback)
    // but this screen never rendered a claim control, so the reward for
    // finishing a zone was unreachable. Earliest completed-but-unclaimed zone
    // wins, whichever zone is selected, so landing on the next zone's map
    // after clearing stage 10/20/... still surfaces the chest.
    val claimableZoneChest = remember(completedLevels, claimedMilestoneChests) {
        GameConstants.WORLD_ZONES.firstOrNull { zone ->
            !claimedMilestoneChests.contains(zone.endLevel) &&
                (zone.startLevel..zone.endLevel).all { completedLevels.containsKey(it) }
        }
    }

    // Ambient transitions for ladder nodes, road flow, and hero button pulse
    val infiniteTransition = rememberInfiniteTransition(label = "toybox_campaign_ambient")

    val mascotBob by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )

    val beaconPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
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

            // Toybox Zone Header sign board (outlined white title + stages & stars progress)
            ToyZoneHeaderBar(
                zoneIndex = selectedZoneIndex,
                zoneName = currentZone.name,
                zoneCompletedStages = zoneCompletedStages,
                zoneStars = zoneStars,
                theme = zoneTheme,
                onClick = {
                    soundManager.playDialogOpen()
                    showZoneOverviewDialog = true
                }
            )

            // Star Chest Meter Pill aligned cleanly below the zone header so it never
            // overlaps the zone title or any stage node on the ladder.
            val chestLabel = when {
                hasClaimableStarChest && nextStarMilestone != null ->
                    "$totalStars ★ · Chest READY!"
                nextStarMilestone != null ->
                    "$totalStars ★ · Chest at ${nextStarMilestone.starsRequired}"
                else ->
                    "$totalStars ★ · All chests opened!"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .onGloballyPositioned { starChestBounds = it.boundsInRoot() }
                        .shadow(8.dp, DesignTokens.ShapePill, spotColor = ToyGold)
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
                        .padding(horizontal = 14.dp, vertical = 10.dp)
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
            }

            // Pass 68: Zone Chest claim pill — only while a finished zone's
            // chest is unclaimed. Reward figures mirror
            // GameViewModel.claimMilestoneChest exactly.
            claimableZoneChest?.let { chestZone ->
                val chestCoins = 350 + chestZone.endLevel * 50
                val chestGems = 5 + (chestZone.endLevel / 5) * 2
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .shadow(8.dp, DesignTokens.ShapePill, spotColor = HeroLimeTop)
                            .clip(DesignTokens.ShapePill)
                            .background(ToyPanelGradient)
                            .border(
                                width = 2.5.dp,
                                brush = Brush.verticalGradient(
                                    listOf(HeroLimeTop, ToyGold, ToyOrangeBottom)
                                ),
                                shape = DesignTokens.ShapePill
                            )
                            .clickable {
                                soundManager.playStageClear()
                                onClaimMilestoneChest(chestZone.endLevel)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("zone_chest_claim_${chestZone.endLevel}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        ToyIcon(
                            glyph = ToyGlyph.CHEST,
                            size = 18.dp,
                            tint = HeroLimeTop
                        )
                        Text(
                            text = "Zone Chest READY! +$chestCoins coins +$chestGems gems",
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = HeroLimeTop,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
            }

            // Full-Height Level Ladder Map (strictly below header + Star Chest meter)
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

                // Atmospheric Zone-Specific Floating Particle Overlay
                val mapParticleScrollOffset by remember(ladderListState) {
                    derivedStateOf {
                        (ladderListState.firstVisibleItemIndex * MAP_ROW_HEIGHT_DP +
                            ladderListState.firstVisibleItemScrollOffset).toFloat()
                    }
                }
                ZoneMapParticleOverlay(
                    theme = zoneTheme,
                    scrollOffset = mapParticleScrollOffset,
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
                boosterCounts = boosterCounts,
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
                text = "Earn stars to open Star Chests here!",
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
 * Toybox Sign-Board Zone Header:
 * Zone emblem + outlined bold white zone name + progress line ("{completed}/10 stages" & stars).
 * Tapping anywhere on the header opens the 20-zone Toy Panel Overview grid.
 */
@Composable
private fun ToyZoneHeaderBar(
    zoneIndex: Int,
    zoneName: String,
    zoneCompletedStages: Int,
    zoneStars: Int,
    theme: ZoneVisualTheme,
    onClick: () -> Unit
) {
    val progress = (zoneStars / 30f).coerceIn(0f, 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = Color.Black)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        ToyVioletPanelLight.copy(alpha = 0.92f),
                        ToyVioletPanel.copy(alpha = 0.95f),
                        ToyVioletPanelDark.copy(alpha = 0.96f)
                    )
                )
            )
            .border(2.dp, ToyVioletPanelLight, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("campaign_zone_pill_selector")
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(theme.bgSkyGradient))
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ZoneEmblemArt(
                zoneIndex = zoneIndex,
                isUnlocked = true,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                OutlinedToyText(
                    text = zoneName,
                    fontSize = 18.sp,
                    fillColor = Color.White,
                    outlineColor = Color(0xFF2A0F40),
                    outlineWidth = 1.2.dp,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$zoneCompletedStages/10 stages",
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = CreamText.copy(alpha = 0.92f),
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ToyIcon(glyph = ToyGlyph.STAR, size = 13.dp, tint = ToyGold)
                    Text(
                        text = "$zoneStars/30",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = ToyGold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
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
            tint = CreamText.copy(alpha = 0.9f)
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

    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Zone scenic background art (read listState inside draw scope to avoid recomposing the ladder per scroll pixel)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val backdropScrollOffset = (listState.firstVisibleItemIndex * MAP_ROW_HEIGHT_DP +
                listState.firstVisibleItemScrollOffset).toFloat()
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

        // 2. Readability scrim (~20% soft dark overlay) behind the ladder area only
        //    so white outlined numbers and gold stars pop cleanly on every zone.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.18f),
                            Color.Black.copy(alpha = 0.22f)
                        )
                    )
                )
        )

        // 3. Winding path + stage nodes (104.dp uniform row rhythm)
        //    Content padding: 20.dp below header (>=16.dp) and 100.dp + navBar above floating dock (>=96.dp).
        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 20.dp, bottom = 100.dp + navBarBottomPadding)
        ) {
            items(nodes, key = { it.stageNumber }) { node ->
                val isUnlocked = node.stageNumber <= currentUnlockedLevel
                val isCurrent = node.stageNumber == currentUnlockedLevel
                val isCleared = completedLevels.containsKey(node.stageNumber)
                val stars = completedLevels[node.stageNumber] ?: 0
                val prevNode = nodes.getOrNull(node.levelIndex - 1)
                val nextNode = nodes.getOrNull(node.levelIndex + 1)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MAP_ROW_HEIGHT_DP.dp)
                ) {
                    val availableWidth = maxWidth
                    val slotHalfWidth = (MAP_NODE_SLOT_WIDTH_DP / 2).dp
                    val minCenterMargin = MAP_MIN_CENTER_MARGIN_DP.dp
                    val centerX = if (availableWidth <= minCenterMargin * 2) {
                        availableWidth / 2
                    } else {
                        (availableWidth * node.xRatio).coerceIn(minCenterMargin, availableWidth - minCenterMargin)
                    }

                    // Path drawn BEHIND the nodes through exact node centres
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawUnifiedMapPath(
                            xRatio = node.xRatio,
                            prevXRatio = prevNode?.xRatio,
                            nextXRatio = nextNode?.xRatio,
                            isPrevSegmentCompleted = prevNode != null &&
                                prevNode.stageNumber <= currentUnlockedLevel && isUnlocked,
                            isNextSegmentCompleted = nextNode != null &&
                                isUnlocked && nextNode.stageNumber <= currentUnlockedLevel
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
                            (centerX - 102.dp).coerceAtLeast(10.dp)
                        } else {
                            (centerX + 48.dp).coerceAtMost((availableWidth - 64.dp).coerceAtLeast(10.dp))
                        }
                        Box(
                            modifier = Modifier.offset(x = petX, y = 18.dp)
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
 * Draws this row's share of the unified winding path through the EXACT geometric
 * centres of the nodes using a C1/C2-continuous cubic S-curve split at row boundaries.
 * - Completed segments: solid gold ribbon (~10.dp wide) with subtle outline & highlight.
 * - Upcoming segments: evenly spaced soft white dots (6.dp diameter, alpha 0.45).
 */
private fun DrawScope.drawUnifiedMapPath(
    xRatio: Float,
    prevXRatio: Float?,
    nextXRatio: Float?,
    isPrevSegmentCompleted: Boolean,
    isNextSegmentCompleted: Boolean
) {
    val w = size.width
    val h = size.height
    val minCenterPx = MAP_MIN_CENTER_MARGIN_DP.dp.toPx()

    fun centerXOf(ratio: Float): Float =
        if (w <= minCenterPx * 2f) w / 2f else (w * ratio).coerceIn(minCenterPx, w - minCenterPx)

    val cx = centerXOf(xRatio)
    val cy = h / 2f

    fun cubicPoint(p0: Offset, c1: Offset, c2: Offset, p3: Offset, t: Float): Offset {
        val u = 1f - t
        val x = u * u * u * p0.x + 3f * u * u * t * c1.x + 3f * u * t * t * c2.x + t * t * t * p3.x
        val y = u * u * u * p0.y + 3f * u * u * t * c1.y + 3f * u * t * t * c2.y + t * t * t * p3.y
        return Offset(x, y)
    }

    fun drawHalf(targetRatio: Float, toTop: Boolean, completed: Boolean) {
        val targetCx = centerXOf(targetRatio)
        val p0 = Offset(cx, cy)
        val c1 = Offset(cx, if (toTop) h * 0.25f else h * 0.75f)
        val c2 = Offset((3f * cx + targetCx) * 0.25f, if (toTop) h * 0.125f else h * 0.875f)
        val p3 = Offset((cx + targetCx) * 0.5f, if (toTop) 0f else h)

        if (completed) {
            val curve = Path().apply {
                moveTo(p0.x, p0.y)
                cubicTo(c1.x, c1.y, c2.x, c2.y, p3.x, p3.y)
            }
            // Subtle dark casing so the gold ribbon stays crisp over bright zones
            drawPath(
                path = curve,
                color = Color(0xFF3A2A20).copy(alpha = 0.48f),
                style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
            )
            // Solid 10.dp gold ribbon
            drawPath(
                path = curve,
                color = ToyGold,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            )
            // Soft inner specular gleam
            drawPath(
                path = curve,
                color = Color(0xFFFFF3C4).copy(alpha = 0.72f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            // Upcoming segment: soft 6.dp white dots (radius 3.dp), alpha 0.45
            val dotRadius = 3.dp.toPx()
            val sampleTs = floatArrayOf(0.28f, 0.58f, 0.88f)
            for (t in sampleTs) {
                val pt = cubicPoint(p0, c1, c2, p3, t)
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = dotRadius,
                    center = pt
                )
            }
        }
    }

    if (nextXRatio != null) drawHalf(nextXRatio, toTop = true, completed = isNextSegmentCompleted)
    if (prevXRatio != null) drawHalf(prevXRatio, toTop = false, completed = isPrevSegmentCompleted)
}
