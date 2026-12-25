package com.example.balloonpop.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.balloonpop.ads.AdMobManager
import com.example.balloonpop.model.*
import com.example.balloonpop.ui.components.*
import com.example.balloonpop.ui.dialogs.*
import com.example.balloonpop.ui.game.GameCanvas
import com.example.balloonpop.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun GamePlayScreen(
    gameState: GameState,
    gameMode: GameMode,
    currentLevel: Int,
    score: Int,
    lives: Int,
    timeLeft: Int,
    poppedCount: Int,
    missedCount: Int = 0,
    maxMissesAllowed: Int = 4,
    gameOverReason: GameOverReason = GameOverReason.TIME_EXPIRED,
    targetPops: Int,
    targetScore: Int = 1000,
    combo: Int,
    maxCombo: Int,
    earnedCoins: Int,
    earnedGems: Int,
    earnedStars: Int,
    screenShake: () -> Float = { 0f },
    isFreezeActive: Boolean,
    isMultiplierActive: Boolean,
    balloons: List<Balloon>,
    particles: List<Particle>,
    floatingTexts: List<FloatingText>,
    swipeTrail: List<BladeTrailPoint>,
    hammerStrikes: List<HammerStrikeEffect>,
    shockwaves: List<PopShockwave> = emptyList(),
    ambients: List<AmbientElement> = emptyList(),
    equippedFrame: PlayFrame,
    equippedTheme: ThemeConfig = GameConstants.SHOP_THEMES.first(),
    lightningBolts: List<LightningBolt> = emptyList(),
    screenFlashAlpha: Float = 0f,
    boosterCounts: Map<String, Int> = emptyMap(),
    boosterCooldowns: Map<String, Float> = emptyMap(),
    candyPraise: String? = null,
    winStreak: Int = 0,
    assistUnlocked: Boolean = false,
    onTriggerBooster: (InGameBooster) -> Unit = {},
    onBuyBooster: (String) -> Boolean = { false },
    onBoosterBuyOpenChange: (Boolean) -> Unit = {},
    coins: Int = 0,
    equippedSkillId: String = "skill_slice",
    skillEnergy: Float = 100f,
    skillCooldownRemaining: Float = 0f,
    isHammerSlideActive: Boolean = false,
    hammerSlideTimeRemaining: Float = 0f,
    stageBoosterUsesCount: Int = 0,
    onActivateSkill: () -> Unit = {},
    onStepFrame: (Float) -> Unit,
    onPointerInput: (Float, Float, Boolean) -> Unit,
    onCanvasSizeChanged: (Float, Float) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onStageMenu: () -> Unit,
    onQuitToMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayOnRevive: (Boolean) -> Unit = {},
    onFinishRun: () -> Unit = {},
    isNewHighScore: Boolean = false,
    previousHighScore: Int = 0,
    isTransitioningLevel: Boolean = false,
    transitionTargetLevel: Int? = null,
    onFinishLevelTransition: () -> Unit = {},
    showComboHintBanner: Boolean = false,
    showRushBanner: Boolean = false,
    rushBannerIsGold: Boolean = false,
    objectiveType: StageObjectiveType = StageObjectiveType.STANDARD,
    focusColors: List<Color> = emptyList(),
    steadyHandsBonusEarned: Int = 0,
    steadyHandsMissedCount: Int = 0,
    // Pass 32 additions (all defaulted for full backwards compatibility)
    bombHitTrigger: Int = 0,
    ftueStep: Int = 4,
    activeCoachId: String? = null,
    onAdvanceFtue: (Int) -> Unit = {},
    onCompleteFtue: () -> Unit = {},
    onDismissCoach: (String) -> Unit = {},
    stageReviveUsed: Boolean = false,
    totalStars: Int = 0,
    claimedStarMilestones: Set<Int> = emptySet(),
    stageAdvancedMissions: List<DailyMissionState> = emptyList(),
    onClaimDailyMission: (Int) -> Unit = {},
    // Pass 66: gameplay feedback banner (booster/skill/revive/mission messages).
    // bannerMessage was only rendered by ShopScreen, so every banner set during
    // play sat invisible and stale until the shop next opened.
    bannerMessage: String? = null,
    onClearBanner: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var resumeCountdown by remember { mutableStateOf<Int?>(null) }

    // Pass 25: 3-2-1-GO resume countdown (game stays PAUSED until GO)
    val beginResumeCountdown: () -> Unit = {
        if (resumeCountdown == null && gameState == GameState.PAUSED) {
            resumeCountdown = 3
        }
    }

    // Cancel any in-flight resume countdown if app backgrounds or leaves PAUSED
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                resumeCountdown = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(gameState) {
        if (gameState != GameState.PAUSED && resumeCountdown != null) {
            resumeCountdown = null
        }
    }

    // Auto-dismiss NEW HIGH SCORE top banner after 3s so praise banners aren't blocked
    var showHighScoreBanner by remember { mutableStateOf(false) }
    LaunchedEffect(isNewHighScore) {
        if (isNewHighScore) {
            showHighScoreBanner = true
            delay(3000L)
            showHighScoreBanner = false
        } else {
            showHighScoreBanner = false
        }
    }

    // Pass 66: auto-dismiss the gameplay banner after 3.5s (mirrors ShopScreen)
    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(3500L)
            onClearBanner()
        }
    }

    // Score scale punch
    val scoreScale = remember { Animatable(1f) }
    LaunchedEffect(score) {
        if (score > 0) {
            scoreScale.snapTo(1.22f)
            scoreScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    // Pass 25: last-10s clock punch
    val timerScale = remember { Animatable(1f) }
    LaunchedEffect(timeLeft) {
        if (timeLeft in 1..10 && (gameMode == GameMode.CAMPAIGN || gameMode == GameMode.TIME_RUSH)) {
            timerScale.snapTo(1.28f)
            timerScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    // Pass 32 Step 5: Bomb hit lost-heart animation
    val lostHeartPop = remember { Animatable(1f) }
    var lastLostHeartIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(bombHitTrigger) {
        if (bombHitTrigger > 0) {
            lastLostHeartIndex = lives.coerceIn(0, 2)
            lostHeartPop.snapTo(1.55f)
            lostHeartPop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // Pass 32 Step 5: Goal Banner Drop (replaces StageIntroRibbon, holds 1.6s)
    var showGoalBannerDrop by remember { mutableStateOf(false) }
    val currentRecipe = remember(currentLevel) { StageRecipes.getRecipe(currentLevel.coerceAtLeast(1)) }
    val goalBannerSentence = remember(currentLevel, gameMode, targetPops) {
        if (gameMode == GameMode.CAMPAIGN && currentLevel > 0) {
            objectiveSentence(currentRecipe)
        } else {
            when (gameMode) {
                GameMode.CLASSIC -> "Pop balloons - 3 lives, don't let them escape!"
                GameMode.TIME_RUSH -> "60 seconds - beat the clock!"
                GameMode.ARCADE -> "Fast & wild - chase huge combos!"
                GameMode.ZEN -> "No losing - pop and relax!"
                GameMode.CAMPAIGN -> "Pop $targetPops balloons!"
            }
        }
    }
    LaunchedEffect(currentLevel, gameMode, isTransitioningLevel) {
        if (!isTransitioningLevel && gameState == GameState.PLAYING) {
            showGoalBannerDrop = true
            delay(1600L)
            showGoalBannerDrop = false
        }
    }

    // Pass 4 / Pass 21: one-tap booster buy dialog + run freeze
    var boosterBuyTarget by remember { mutableStateOf<InGameBooster?>(null) }
    LaunchedEffect(boosterBuyTarget) {
        onBoosterBuyOpenChange(boosterBuyTarget != null)
    }
    LaunchedEffect(gameState) {
        if (gameState != GameState.PLAYING && boosterBuyTarget != null) {
            boosterBuyTarget = null
        }
    }
    DisposableEffect(Unit) {
        onDispose { onBoosterBuyOpenChange(false) }
    }

    // CoachMark / FTUE target bounds
    var goalPillBounds by remember { mutableStateOf<Rect?>(null) }
    var heartsBounds by remember { mutableStateOf<Rect?>(null) }
    var freezeOrbBounds by remember { mutableStateOf<Rect?>(null) }
    var skillBtnBounds by remember { mutableStateOf<Rect?>(null) }
    var bossBarBounds by remember { mutableStateOf<Rect?>(null) }
    var comboPillBounds by remember { mutableStateOf<Rect?>(null) }

    val context = LocalContext.current
    val activity = context as? Activity

    // Ad policy (UNTOUCHED): interstitial ONLY after stage WIN, never before stage 5
    // Pass 42: let the victory land first — wait 1s so the player sees the
    // win dialog (stars/coins/streak) before the full-screen ad covers it.
    // The effect is keyed on gameState, so a fast Next/Replay tap restarts
    // it and cancels the pending ad instead of showing it over the next stage.
    // (AdMobManager still applies its 3-min cooldown on top.)
    LaunchedEffect(gameState) {
        if (gameState == GameState.LEVELCLEAR && gameMode == GameMode.CAMPAIGN && currentLevel >= 5) {
            delay(1000L)
            activity?.let { AdMobManager.showInterstitialAd(it) }
        }
    }

    LaunchedEffect(resumeCountdown) {
        val c = resumeCountdown
        if (c != null) {
            if (c > 0) {
                delay(650L)
                resumeCountdown = c - 1
            } else {
                delay(450L)
                resumeCountdown = null
                onResume()
            }
        }
    }

    val equippedSkill = GameConstants.AVAILABLE_SKILLS.find { it.id == equippedSkillId }
        ?: GameConstants.AVAILABLE_SKILLS.first()

    // Banner priority queue (one-at-a-time: objective > event > praise)
    val activeTopBanner: String? = when {
        gameState != GameState.PLAYING || isTransitioningLevel -> null
        showGoalBannerDrop -> "objective"
        showRushBanner -> "rush"
        showHighScoreBanner -> "highscore"
        bannerMessage != null -> "message"
        showComboHintBanner -> "combohint"
        candyPraise != null -> "praise"
        else -> null
    }

    val showHeartsHud = gameMode == GameMode.CLASSIC ||
        gameMode == GameMode.ARCADE ||
        (gameMode == GameMode.CAMPAIGN && (objectiveType == StageObjectiveType.BOMB_SURVIVAL || currentLevel >= 2 || lives < 3))

    val isBossStage = (currentLevel > 0 && currentLevel % 10 == 0 && gameMode == GameMode.CAMPAIGN)
    val activeBoss = synchronized(balloons) { balloons.find { it.type == BalloonType.MEGA_BOSS && !it.popped } }
    val isBossBarVisible = isBossStage && gameState == GameState.PLAYING && activeBoss != null
    val topBannerPadding = if (isBossBarVisible) 152.dp else 104.dp

    Box(modifier = modifier.fillMaxSize()) {
        // 1. High-performance isolated Game Canvas
        GameCanvas(
            gameState = gameState,
            balloons = balloons,
            particles = particles,
            floatingTexts = floatingTexts,
            swipeTrail = swipeTrail,
            hammerStrikes = hammerStrikes,
            shockwaves = shockwaves,
            ambients = ambients,
            equippedFrame = equippedFrame,
            equippedTheme = equippedTheme,
            lightningBolts = lightningBolts,
            screenFlashAlpha = screenFlashAlpha,
            screenShake = screenShake,
            isFreezeActive = isFreezeActive,
            isMultiplierActive = isMultiplierActive,
            currentLevel = currentLevel,
            onStepFrame = { dt ->
                if (resumeCountdown == null) {
                    onStepFrame(dt)
                } else {
                    onStepFrame(0f)
                }
            },
            onPointerInput = onPointerInput,
            onCanvasSizeChanged = onCanvasSizeChanged,
            modifier = Modifier.fillMaxSize()
        )

        // Theatrical backdrop flats overlay (curtain-dark edges, spotlight pool in middle)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x28FFD166), Color(0x0CFFD166), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.35f),
                    radius = w * 0.65f
                ),
                topLeft = Offset(w * 0.1f, 0f),
                size = Size(w * 0.8f, h * 0.7f)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        StageCurtainEdge.copy(alpha = 0.80f),
                        Color.Transparent,
                        Color.Transparent,
                        StageCurtainEdge.copy(alpha = 0.80f)
                    )
                )
            )
        }

        // 2. Top Gameplay HUD Strip (Violet Toy Panel skin)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(22.dp), spotColor = Color(0x66000000))
                    .clip(RoundedCornerShape(22.dp))
                    .background(ToyPanelGradient)
                    .border(2.dp, ToyVioletPanelLight, RoundedCornerShape(22.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT: Promoted Goal Pill (Colour Focus 18dp dots + Balloon glyph + Baloo Black 20sp + Goal bar INSIDE + Objective glyph chip)
                    Column(
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .onGloballyPositioned { goalPillBounds = it.boundsInRoot() }
                            .clip(RoundedCornerShape(16.dp))
                            .background(ToyPanelInsetGradient)
                            .border(1.5.dp, ToyVioletPanelLight.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Colour Focus dots at 18dp LEFT of the count
                            if (gameMode == GameMode.CAMPAIGN && objectiveType == StageObjectiveType.COLOUR_FOCUS && focusColors.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    focusColors.forEach { c ->
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(2.dp, Color.White, CircleShape)
                                        )
                                    }
                                }
                            }

                            ToyIcon(glyph = ToyGlyph.BALLOON, size = 18.dp, tint = Color(0xFFFF8FAB))

                            Text(
                                text = if (gameMode == GameMode.CAMPAIGN) "$poppedCount / $targetPops" else "$poppedCount",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = CreamText,
                                maxLines = 1
                            )
                        }

                        // Goal progress bar INSIDE the pill
                        if (gameMode == GameMode.CAMPAIGN && targetPops > 0) {
                            val goalProgress = (poppedCount.toFloat() / targetPops.toFloat()).coerceIn(0f, 1f)
                            val animatedGoalProgress by animateFloatAsState(
                                targetValue = goalProgress,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "goalProgress"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(min = 96.dp)
                                    .height(7.dp)
                                    .clip(DesignTokens.ShapePill)
                                    .background(ToyVioletPanelDark)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animatedGoalProgress)
                                        .clip(DesignTokens.ShapePill)
                                        .background(
                                            Brush.horizontalGradient(listOf(HeroLimeBottom, HeroLimeTop))
                                        )
                                )
                            }
                        }

                        // Objective glyph chip + Miss counter row
                        val showObjectiveChip = gameMode == GameMode.CAMPAIGN && objectiveType != StageObjectiveType.STANDARD
                        val showMissCounter = gameMode == GameMode.CAMPAIGN && currentLevel !in 1..2
                        if (showObjectiveChip || showMissCounter) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (showObjectiveChip) {
                                    val (objGlyph, objLabel) = when (objectiveType) {
                                        StageObjectiveType.COLOUR_FOCUS -> ToyGlyph.SPARKLE to "Focus"
                                        StageObjectiveType.NO_MISS_BONUS -> ToyGlyph.TARGET to "<=2 +30"
                                        StageObjectiveType.BOMB_SURVIVAL -> ToyGlyph.BOMB to "Bombs"
                                        else -> ToyGlyph.BALLOON to ""
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(DesignTokens.ShapePill)
                                            .background(ToyVioletPanel)
                                            .border(1.dp, ToyGold.copy(alpha = 0.7f), DesignTokens.ShapePill)
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        ToyIcon(glyph = objGlyph, size = 11.dp, tint = ToyGold)
                                        Text(
                                            text = objLabel,
                                            fontFamily = Baloo2FontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ToyGold
                                        )
                                    }
                                }

                                if (showMissCounter) {
                                    val isDanger = missedCount >= maxMissesAllowed - 1
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        ToyIcon(
                                            glyph = ToyGlyph.WARNING,
                                            size = 11.dp,
                                            tint = if (isDanger) Color(0xFFFF5252) else ToyGold
                                        )
                                        Text(
                                            text = "$missedCount/$maxMissesAllowed",
                                            fontFamily = Baloo2FontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDanger) Color(0xFFFF5252) else ToyGold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // CENTER: Demoted Score — number only, 18sp Baloo Bold, scale punch kept (NO "SCORE" label)
                    Text(
                        text = String.format("%,d", score),
                        fontFamily = Baloo2FontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ToyGold,
                        maxLines = 1,
                        modifier = Modifier.scale(scoreScale.value)
                    )

                    // RIGHT: Clock + 40dp Plum ToyIconButton Pause
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (gameMode == GameMode.CAMPAIGN || gameMode == GameMode.TIME_RUSH) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ToyIcon(
                                    glyph = ToyGlyph.CLOCK,
                                    size = 17.dp,
                                    tint = if (timeLeft <= 10) StoryBerry else CreamText
                                )
                                Text(
                                    text = "${timeLeft}s",
                                    modifier = Modifier.scale(timerScale.value),
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (timeLeft <= 10) StoryBerry else CreamText
                                )
                            }
                        }

                        ToyIconButton(
                            glyph = ToyGlyph.PAUSE,
                            onClick = onPause,
                            style = JewelButtonStyle.PLUM,
                            visualSize = 44.dp,
                            iconSize = 18.dp,
                            shape = CircleShape,
                            contentDescription = "Pause",
                            testTag = "pause_button"
                        )
                    }
                }
            }

            // Secondary HUD Strip: Hearts (with bomb hit scale-pop + grey transition) & Endless Finish pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showHeartsHud) {
                        Row(
                            modifier = Modifier
                                .onGloballyPositioned { heartsBounds = it.boundsInRoot() }
                                .clip(DesignTokens.ShapePill)
                                .background(ToyPanelGradient)
                                .border(1.5.dp, ToyVioletPanelLight, DesignTokens.ShapePill)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (i in 0 until 3) {
                                val alive = i < lives
                                val isAnimatingLost = !alive && i == lastLostHeartIndex
                                val heartTint by animateColorAsState(
                                    targetValue = if (alive) Color(0xFFF43F5E) else Color(0xFF6B5A7E),
                                    label = "hudHeartColor_$i"
                                )
                                Box(
                                    modifier = Modifier.scale(if (isAnimatingLost) lostHeartPop.value else 1f)
                                ) {
                                    ToyIcon(
                                        glyph = ToyGlyph.HEART,
                                        size = 16.dp,
                                        tint = heartTint
                                    )
                                }
                            }
                        }
                    }

                    if (gameMode != GameMode.CAMPAIGN && gameState == GameState.PLAYING) {
                        Box(
                            modifier = Modifier
                                .clip(DesignTokens.ShapePill)
                                .background(ToyPanelGradient)
                                .border(1.5.dp, ToyGold, DesignTokens.ShapePill)
                                .clickable { onFinishRun() }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "FINISH & SAVE",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGold
                            )
                        }
                    }
                }

                // Combo / 2x Multiplier Gold Pill (zero emoji)
                AnimatedVisibility(
                    visible = (combo >= 2 || isMultiplierActive) && gameState == GameState.PLAYING,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .onGloballyPositioned { comboPillBounds = it.boundsInRoot() }
                            .shadow(8.dp, DesignTokens.ShapePill, spotColor = ToyGold)
                            .clip(DesignTokens.ShapePill)
                            .background(Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold, ToyOrangeBottom)))
                            .border(1.5.dp, Color.White, DesignTokens.ShapePill)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ToyIcon(glyph = ToyGlyph.FLAME, size = 14.dp, tint = Color(0xFF3E1800))
                        val comboLabel = when {
                            combo >= 2 && isMultiplierActive -> "${combo}x COMBO • 2X"
                            combo >= 2 -> "${combo}x COMBO!"
                            else -> "2X POINTS"
                        }
                        Text(
                            text = comboLabel,
                            fontFamily = Baloo2FontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3E1800)
                        )
                    }
                }
            }

            // Active Boss Battle Health Bar (anchored directly below fixed HUD strip)
            if (isBossBarVisible && activeBoss != null) {
                BossBattleHealthBar(
                    currentHp = activeBoss.hp,
                    maxHp = activeBoss.maxHp,
                    modifier = Modifier.onGloballyPositioned { bossBarBounds = it.boundsInRoot() }
                )
            }
        }

        // 3. PRIORITY-QUEUED SINGLE BANNER SLOT (objective > event > praise)
        // Priority 1: Goal Banner Drop (holds 1.6s, drops from top, slides up)
        AnimatedVisibility(
            visible = activeTopBanner == "objective",
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topBannerPadding, start = 16.dp, end = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .shadow(14.dp, DesignTokens.ShapeCardStory, spotColor = Color(0x66000000))
                    .clip(DesignTokens.ShapeCardStory)
                    .background(ToyPanelGradient)
                    .border(2.dp, ToyGold, DesignTokens.ShapeCardStory)
                    .clickable { showGoalBannerDrop = false }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToyIcon(glyph = ToyGlyph.BALLOON, size = 20.dp, tint = ToyGold)
                Text(
                    text = goalBannerSentence,
                    fontFamily = Baloo2FontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = CreamText,
                    lineHeight = 19.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Priority 2a: Balloon Rush / Gold Wave Event Banner
        AnimatedVisibility(
            visible = activeTopBanner == "rush",
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topBannerPadding)
        ) {
            Row(
                modifier = Modifier
                    .shadow(12.dp, DesignTokens.ShapePill, spotColor = Color(0x66000000))
                    .clip(DesignTokens.ShapePill)
                    .background(
                        Brush.horizontalGradient(
                            if (rushBannerIsGold) listOf(ToyOrangeTop, ToyGold, ToyOrangeBottom)
                            else listOf(HeroLimeBottom, HeroLimeTop, HeroLimeBottom)
                        )
                    )
                    .border(2.dp, Color.White, DesignTokens.ShapePill)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyIcon(
                    glyph = if (rushBannerIsGold) ToyGlyph.COIN else ToyGlyph.BALLOON,
                    size = 17.dp,
                    tint = Color(0xFF1A4301)
                )
                Text(
                    text = if (rushBannerIsGold) "GOLD WAVE!" else "BALLOON RUSH!",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF1A4301)
                )
            }
        }

        // Priority 2b: New High Score Event Banner
        AnimatedVisibility(
            visible = activeTopBanner == "highscore",
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topBannerPadding)
        ) {
            Row(
                modifier = Modifier
                    .shadow(10.dp, DesignTokens.ShapePill, spotColor = ToyGold)
                    .clip(DesignTokens.ShapePill)
                    .background(Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold, ToyOrangeBottom)))
                    .border(1.5.dp, Color.White, DesignTokens.ShapePill)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToyIcon(glyph = ToyGlyph.TROPHY, size = 15.dp, tint = Color(0xFF3E1800))
                Text(
                    text = "NEW HIGH SCORE: ${String.format("%,d", score)}",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF3E1800)
                )
            }
        }

        // Priority 2c: Combo Hint Event Banner
        AnimatedVisibility(
            visible = activeTopBanner == "combohint",
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topBannerPadding)
        ) {
            Row(
                modifier = Modifier
                    .shadow(10.dp, DesignTokens.ShapePill)
                    .clip(DesignTokens.ShapePill)
                    .background(ToyPanelGradient)
                    .border(2.dp, ToyGold, DesignTokens.ShapePill)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyIcon(glyph = ToyGlyph.BALLOON, size = 16.dp, tint = Color(0xFFFF8FAB))
                Text(
                    text = "Pop 3 of the same colour for a combo!",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ToyGold
                )
            }
        }

        // Priority 2d (Pass 66): gameplay feedback banner — booster/skill
        // unleashed, not-enough-currency, no-target refusals. These were set
        // in bannerMessage but only ShopScreen rendered it, so they never
        // showed during play.
        AnimatedVisibility(
            visible = activeTopBanner == "message",
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topBannerPadding, start = 16.dp, end = 16.dp)
        ) {
            GameplayBannerPill(text = bannerMessage ?: "")
        }

        // Priority 3: Candy Praise Banner
        AnimatedVisibility(
            visible = activeTopBanner == "praise",
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topBannerPadding)
        ) {
            Box(
                modifier = Modifier
                    .shadow(10.dp, DesignTokens.ShapePill, spotColor = Color(0xFFF43F5E))
                    .clip(DesignTokens.ShapePill)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFF43F5E), ToyOrangeTop, ToyGold)
                        )
                    )
                    .border(1.5.dp, Color.White, DesignTokens.ShapePill)
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = candyPraise ?: "SWEET!",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }

        // Active Powerups Badges above bottom dock
        if ((isFreezeActive || isMultiplierActive || (isHammerSlideActive && hammerSlideTimeRemaining > 0f)) && gameState == GameState.PLAYING) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isHammerSlideActive && hammerSlideTimeRemaining > 0f) {
                    PowerupBadge(
                        icon = ToyGlyph.HAMMER,
                        label = "HAMMER SLIDE ${String.format(java.util.Locale.US, "%.1f", hammerSlideTimeRemaining)}s",
                        color = ToyGold
                    )
                }
                if (isFreezeActive) {
                    PowerupBadge(icon = ToyGlyph.SNOWFLAKE, label = "SLOW MOTION", color = Color(0xFF38BDF8))
                }
                if (isMultiplierActive) {
                    PowerupBadge(icon = ToyGlyph.STAR, label = "2X POINTS", color = ToyGold)
                }
            }
        }

        // 4. Hero Skill Button with Radial Charge Ring (bottom-right above booster dock)
        if (gameState == GameState.PLAYING) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 106.dp)
                    .onGloballyPositioned { skillBtnBounds = it.boundsInRoot() }
            ) {
                SkillPowerUpButton(
                    skill = equippedSkill,
                    skillEnergy = skillEnergy,
                    skillCooldownRemaining = skillCooldownRemaining,
                    onActivateSkill = {
                        if (activeCoachId == "skill") onDismissCoach("skill")
                        onActivateSkill()
                    }
                )
            }
        }

        // 5. Booster Dock: WOODEN TOY TRAY with labels COLOR BOMB / LIGHTNING / FREEZE / HAMMER / VORTEX
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .shadow(16.dp, RoundedCornerShape(22.dp), spotColor = Color(0x99000000))
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(ToyWoodHighlight, ToyWoodFloor, ToyWoodFloorDark)
                    )
                )
                .border(2.5.dp, ToyWoodFloorDark, RoundedCornerShape(22.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. COLOR BOMB ORB
                val bombCount = boosterCounts["booster_color_bomb"] ?: 3
                val bombCd = boosterCooldowns["booster_color_bomb"] ?: 0f
                GameOrbButton(
                    icon = ToyGlyph.SPARKLE,
                    label = "COLOR BOMB",
                    count = bombCount,
                    coins = coins,
                    cooldownRemaining = bombCd,
                    orbGradient = listOf(Color(0xFFB26BFF), Color(0xFF7E22CE), Color(0xFF3B0764)),
                    glowColor = Color(0xFFB26BFF),
                    onClick = {
                        if (bombCount > 0) onTriggerBooster(InGameBooster.COLOR_BOMB)
                        else boosterBuyTarget = InGameBooster.COLOR_BOMB
                    },
                    testTag = "booster_bomb"
                )

                // 2. LIGHTNING ORB
                val thunderCount = boosterCounts["booster_thunder"] ?: 3
                val thunderCd = boosterCooldowns["booster_thunder"] ?: 0f
                GameOrbButton(
                    icon = ToyGlyph.BOLT,
                    label = "LIGHTNING",
                    count = thunderCount,
                    coins = coins,
                    cooldownRemaining = thunderCd,
                    orbGradient = listOf(HeroLimeTop, HeroLimeBottom, Color(0xFF2E6B00)),
                    glowColor = HeroLimeTop,
                    onClick = {
                        if (thunderCount > 0) onTriggerBooster(InGameBooster.THUNDER_STRIKE)
                        else boosterBuyTarget = InGameBooster.THUNDER_STRIKE
                    },
                    testTag = "booster_lightning"
                )

                // 3. FREEZE ORB
                val freezeCount = boosterCounts["booster_freeze"] ?: 3
                val freezeCd = boosterCooldowns["booster_freeze"] ?: 0f
                GameOrbButton(
                    icon = ToyGlyph.SNOWFLAKE,
                    label = "FREEZE",
                    count = freezeCount,
                    coins = coins,
                    cooldownRemaining = freezeCd,
                    orbGradient = listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1)),
                    glowColor = Color(0xFF38BDF8),
                    onClick = {
                        if (freezeCount > 0) onTriggerBooster(InGameBooster.FREEZE_BLIZZARD)
                        else boosterBuyTarget = InGameBooster.FREEZE_BLIZZARD
                    },
                    testTag = "booster_freeze",
                    modifier = Modifier.onGloballyPositioned { freezeOrbBounds = it.boundsInRoot() }
                )

                // 4. HAMMER ORB
                val hammerCount = boosterCounts["booster_hammer"] ?: 3
                val hammerCd = boosterCooldowns["booster_hammer"] ?: 0f
                GameOrbButton(
                    icon = ToyGlyph.HAMMER,
                    label = "HAMMER",
                    count = hammerCount,
                    coins = coins,
                    cooldownRemaining = hammerCd,
                    orbGradient = listOf(ToyOrangeTop, ToyGold, Color(0xFF9A3412)),
                    glowColor = ToyGold,
                    onClick = {
                        if (hammerCount > 0) onTriggerBooster(InGameBooster.HAMMER_SMASH)
                        else boosterBuyTarget = InGameBooster.HAMMER_SMASH
                    },
                    testTag = "booster_hammer"
                )

                // 5. VORTEX ORB
                val vortexCount = boosterCounts["booster_vortex"] ?: 3
                val vortexCd = boosterCooldowns["booster_vortex"] ?: 0f
                GameOrbButton(
                    icon = ToyGlyph.SPIRAL,
                    label = "VORTEX",
                    count = vortexCount,
                    coins = coins,
                    cooldownRemaining = vortexCd,
                    orbGradient = listOf(Color(0xFF34D399), Color(0xFF0E7C61), Color(0xFF14532D)),
                    glowColor = Color(0xFF34D399),
                    onClick = {
                        if (vortexCount > 0) onTriggerBooster(InGameBooster.TORNADO_VORTEX)
                        else boosterBuyTarget = InGameBooster.TORNADO_VORTEX
                    },
                    testTag = "booster_vortex"
                )
            }
        }

        // 6. Step 9 — Interactive Stage 1 FTUE Overlay (non-blocking on canvas for steps 0..2, spotlight for step 3)
        val isStage1Ftue = gameMode == GameMode.CAMPAIGN &&
            currentLevel == 1 &&
            gameState == GameState.PLAYING &&
            !isTransitioningLevel &&
            ftueStep in 0..3 &&
            boosterBuyTarget == null

        if (isStage1Ftue) {
            Stage1FtueOverlay(
                step = ftueStep,
                balloons = balloons,
                goalPillBounds = goalPillBounds,
                freezeOrbBounds = freezeOrbBounds,
                onUseFreeze = {
                    val freezeCount = boosterCounts["booster_freeze"] ?: 0
                    if (freezeCount > 0) onTriggerBooster(InGameBooster.FREEZE_BLIZZARD)
                    else onCompleteFtue()
                },
                onSkip = onCompleteFtue
            )
        }

        // 7. Step 9 — Gameplay One-Time CoachMarks (miss, bomb, colour, boss, skill, combo)
        val gameplayCoach = if (
            gameState == GameState.PLAYING &&
            !isTransitioningLevel &&
            !isStage1Ftue &&
            boosterBuyTarget == null &&
            activeCoachId != null
        ) activeCoachId else null

        if (gameplayCoach != null) {
            val (coachText, targetRect, bubbleAtBottom) = when (gameplayCoach) {
                "miss" -> Triple("Don't let too many balloons escape!", goalPillBounds, true)
                // Pass 39: the text is mode-aware — in TIME_RUSH a bomb
                // costs 20 points, not a life (GameViewModel popBalloon
                // TIME_RUSH branch); every other bomb mode costs a heart.
                // Pass 42: the hearts HUD is never shown in TIME_RUSH
                // (showHeartsHud is CLASSIC-or-CAMPAIGN only), so heartsBounds
                // is null there and the coach spotlight fell back to the
                // middle of the screen, pointing at nothing. Target the goal
                // pill in TIME_RUSH — it is always laid out.
                "bomb" -> Triple(
                    if (gameMode == GameMode.TIME_RUSH) "Dodge dark bombs - they cost 20 points!"
                    else "Dodge dark bombs - they cost hearts!",
                    if (gameMode == GameMode.TIME_RUSH) goalPillBounds else heartsBounds, true
                )
                "colour" -> Triple("Pop only the marked colour balloons!", goalPillBounds, true)
                "boss" -> Triple("Boss stage! Tap the Mega Boss!", bossBarBounds ?: goalPillBounds, true)
                "skill" -> Triple("Skill full! Tap SKILL to unleash!", skillBtnBounds, false)
                "combo" -> Triple("Chain quick pops for big combos!", comboPillBounds, true)
                else -> Triple("", null, false)
            }
            if (coachText.isNotEmpty()) {
                CoachMarkOverlay(
                    text = coachText,
                    targetRect = targetRect,
                    bubbleAtBottom = bubbleAtBottom,
                    actionLabel = if (gameplayCoach == "skill") "USE SKILL" else "GOT IT",
                    onAction = {
                        onDismissCoach(gameplayCoach)
                        if (gameplayCoach == "skill") onActivateSkill()
                    },
                    skipLabel = "Skip",
                    onSkip = { onDismissCoach(gameplayCoach) }
                )
            }
        }

        // 8. One-tap Booster Buy Dialog (restyled to Toy Panel, zero emoji)
        val buyTarget = boosterBuyTarget
        if (buyTarget != null && gameState == GameState.PLAYING) {
            BoosterBuyDialog(
                booster = buyTarget,
                coins = coins,
                onBuy = {
                    if (onBuyBooster(buyTarget.id)) {
                        boosterBuyTarget = null
                    }
                },
                onDismiss = { boosterBuyTarget = null }
            )
        }

        // 9. Animated Resume 3-2-1-GO Countdown Overlay
        if (resumeCountdown != null && !isTransitioningLevel) {
            ResumeCountdownOverlay(count = resumeCountdown!!)
        }

        // 10. Dialog Overlays (Paused, Victory, Failed)
        when (gameState) {
            GameState.PAUSED -> {
                if (resumeCountdown == null) {
                    ToyPanelDialog(
                        onDismiss = beginResumeCountdown,
                        ribbonText = "PAUSED",
                        showClose = false,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                        usePlatformDialog = false,
                        dialogTestTag = "pause_dialog_overlay",
                        mascotSlot = {
                            PopsterMascot(mood = PopsterMood.CHEER, size = 56.dp)
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Live Goal Strip: pops a/b - ts left - hearts as glyphs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ToyPanelInsetGradient)
                                    .border(1.5.dp, ToyVioletPanelLight, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ToyIcon(glyph = ToyGlyph.BALLOON, size = 15.dp, tint = Color(0xFFFF8FAB))
                                    Text(
                                        text = if (gameMode == GameMode.CAMPAIGN) "$poppedCount/$targetPops" else "$poppedCount",
                                        fontFamily = Baloo2FontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = CreamText
                                    )
                                }

                                if (gameMode == GameMode.CAMPAIGN || gameMode == GameMode.TIME_RUSH) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ToyIcon(glyph = ToyGlyph.CLOCK, size = 15.dp, tint = ToyGold)
                                        Text(
                                            text = "${timeLeft}s left",
                                            fontFamily = Baloo2FontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            color = ToyGold
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    for (i in 0 until 3) {
                                        ToyIcon(
                                            glyph = ToyGlyph.HEART,
                                            size = 15.dp,
                                            tint = if (i < lives) Color(0xFFF43F5E) else Color(0xFF6B5A7E)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // 1. RESUME — lime SUNSET (arms 3-2-1-GO countdown)
                            JewelButton(
                                text = "RESUME",
                                onClick = beginResumeCountdown,
                                style = JewelButtonStyle.SUNSET,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "resume_game_button",
                                leading = {
                                    ToyIcon(
                                        glyph = ToyGlyph.PLAY,
                                        size = 18.dp,
                                        tint = JewelButtonStyle.SUNSET.textColor,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                            )

                            // 2. SETTINGS — fixed SKY (cyan with white text)
                            JewelButton(
                                text = "SETTINGS",
                                onClick = onOpenSettings,
                                style = JewelButtonStyle.SKY,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "pause_settings_button",
                                leading = {
                                    ToyIcon(
                                        glyph = ToyGlyph.GEAR,
                                        size = 18.dp,
                                        tint = Color.White,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                            )

                            // 3. RESTART — PLUM (two-step inline confirm)
                            var confirmRestart by remember { mutableStateOf(false) }
                            var confirmQuit by remember { mutableStateOf(false) }
                            LaunchedEffect(confirmRestart) {
                                if (confirmRestart) {
                                    delay(3000L)
                                    confirmRestart = false
                                }
                            }
                            LaunchedEffect(confirmQuit) {
                                if (confirmQuit) {
                                    delay(3000L)
                                    confirmQuit = false
                                }
                            }

                            JewelButton(
                                text = if (confirmRestart) "SURE?" else "RESTART",
                                onClick = {
                                    if (confirmRestart) {
                                        confirmRestart = false
                                        onRestart()
                                    } else {
                                        confirmRestart = true
                                        confirmQuit = false
                                    }
                                },
                                style = if (confirmRestart) JewelButtonStyle.BERRY else JewelButtonStyle.PLUM,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "restart_game_button",
                                leading = {
                                    ToyIcon(
                                        glyph = ToyGlyph.REFRESH,
                                        size = 18.dp,
                                        tint = if (confirmRestart) Color.White else ToyGold,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                            )

                            // 4. QUIT TO MAP — PLUM (two-step inline confirm)
                            JewelButton(
                                text = if (confirmQuit) "SURE?" else "QUIT TO MAP",
                                onClick = {
                                    if (confirmQuit) {
                                        confirmQuit = false
                                        if (gameMode == GameMode.CAMPAIGN) onStageMenu() else onQuitToMenu()
                                    } else {
                                        confirmQuit = true
                                        confirmRestart = false
                                    }
                                },
                                style = if (confirmQuit) JewelButtonStyle.BERRY else JewelButtonStyle.PLUM,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "quit_game_button",
                                leading = {
                                    ToyIcon(
                                        glyph = ToyGlyph.MAP,
                                        size = 18.dp,
                                        tint = if (confirmQuit) Color.White else ToyGold,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                            )

                            Text(
                                text = "Balloon Pop Deluxe v1.5 • Tap outside to resume",
                                fontFamily = NunitoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CreamText.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            GameState.LEVELCLEAR -> {
                VictoryStageDialog(
                    level = currentLevel,
                    stars = earnedStars,
                    score = score,
                    coinsEarned = earnedCoins,
                    gemsEarned = earnedGems,
                    isNewHighScore = isNewHighScore,
                    previousHighScore = previousHighScore,
                    winStreak = winStreak,
                    missedCount = missedCount,
                    steadyHandsBonusEarned = steadyHandsBonusEarned,
                    steadyHandsMissedCount = steadyHandsMissedCount,
                    totalStars = totalStars,
                    claimedStarMilestones = claimedStarMilestones,
                    stageAdvancedMissions = stageAdvancedMissions,
                    onClaimDailyMission = onClaimDailyMission,
                    onNextLevel = onNextLevel,
                    onReplay = onRestart,
                    onMap = onStageMenu,
                    onMainMenu = onQuitToMenu
                )
            }
            GameState.GAMEOVER -> {
                FailedStageDialog(
                    level = currentLevel,
                    missingPops = (targetPops - poppedCount).coerceAtLeast(1),
                    userCoins = coins,
                    poppedCount = poppedCount,
                    targetPops = targetPops,
                    livesRemaining = lives,
                    missedCount = missedCount,
                    maxMissesAllowed = maxMissesAllowed,
                    reason = gameOverReason,
                    assistUnlocked = assistUnlocked,
                    reviveAlreadyUsed = stageReviveUsed,
                    endlessMode = gameMode != GameMode.CAMPAIGN,
                    score = score,
                    onPlayOn = { onPlayOnRevive(true) },
                    onRetry = onRestart,
                    onWatchAdToRevive = {
                        activity?.let { act ->
                            AdMobManager.showRewardedAd(
                                act,
                                onRewardEarned = {
                                    onPlayOnRevive(false)
                                }
                            )
                        }
                    },
                    onMap = onStageMenu,
                    onMainMenu = onQuitToMenu
                )
            }
            else -> {}
        }

        // 11. Stage-to-Stage Transition Portal
        if (isTransitioningLevel && transitionTargetLevel != null) {
            val targetLevelData = GameConstants.CAMPAIGN_LEVELS.getOrNull(transitionTargetLevel - 1)
            val zoneIndex = ((transitionTargetLevel - 1) / 10).coerceIn(0, GameConstants.WORLD_ZONES.size - 1)
            val zone = GameConstants.WORLD_ZONES.getOrNull(zoneIndex)
            LevelTransitionPortal(
                fromLevel = currentLevel,
                toLevel = transitionTargetLevel,
                targetPops = targetLevelData?.targetPops ?: (20 + transitionTargetLevel * 3),
                timeLimit = targetLevelData?.timeLimit ?: 45,
                maxMissesAllowed = targetLevelData?.maxMissesAllowed ?: 4,
                isBossStage = (transitionTargetLevel % 10 == 0),
                isFrenzyStage = (transitionTargetLevel % 5 == 0 && transitionTargetLevel % 10 != 0),
                zone = zone,
                onAnimationFinished = onFinishLevelTransition
            )
        }

        // Pass 66: the priority queue above only runs while PLAYING, but
        // revive refusals ("Need 100 Coins to revive!") and mission claims
        // from the victory dialog set bannerMessage in GAMEOVER/LEVELCLEAR.
        // Render it over the dialog so that feedback is actually seen.
        AnimatedVisibility(
            visible = bannerMessage != null && gameState != GameState.PLAYING && !isTransitioningLevel,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = topBannerPadding, start = 16.dp, end = 16.dp)
        ) {
            GameplayBannerPill(text = bannerMessage ?: "")
        }

    }
}

/** Pass 66: shared pill for the gameplay feedback banner (queue + dialog overlay). */
@Composable
private fun GameplayBannerPill(text: String) {
    Box(
        modifier = Modifier
            .shadow(10.dp, DesignTokens.ShapePill)
            .clip(DesignTokens.ShapePill)
            .background(ToyPanelGradient)
            .border(2.dp, ToyGold, DesignTokens.ShapePill)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = Baloo2FontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = CreamText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Interactive Stage 1 FTUE overlay (Step 9):
 * - Step 0: spotlights first balloon (non-blocking canvas so tapping pops it!) + "Tap balloons to pop them!"
 * - Step 1: spotlights goal pill (non-blocking canvas so popping advances!) + "Fill this goal bar to win!"
 * - Step 2: timer starts, non-blocking tip + "Pop fast to build combos!"
 * - Step 3: spotlights FREEZE orb + "Tap FREEZE to slow balloons!" + "Later"
 */
@Composable
private fun Stage1FtueOverlay(
    step: Int,
    balloons: List<Balloon>,
    goalPillBounds: Rect?,
    freezeOrbBounds: Rect?,
    onUseFreeze: () -> Unit,
    onSkip: () -> Unit
) {
    if (step == 3) {
        CoachMarkOverlay(
            text = "Tap FREEZE to slow balloons!",
            targetRect = freezeOrbBounds,
            bubbleAtBottom = false,
            actionLabel = "USE FREEZE",
            onAction = onUseFreeze,
            skipLabel = "Later",
            onSkip = onSkip
        )
        return
    }

    val pulseTransition = rememberInfiniteTransition(label = "ftuePulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ftueRing"
    )

    val firstBalloon = synchronized(balloons) { balloons.firstOrNull { !it.popped && it.type == BalloonType.STANDARD } }
    val tipText = when (step) {
        0 -> "Tap balloons to pop them!"
        1 -> "Fill this goal bar to win!"
        else -> "Pop fast to build combos!"
    }

    // Non-blocking visual highlight + floating Popster mini Toy Panel card with Skip
    Box(modifier = Modifier.fillMaxSize()) {
        if (step == 0 && firstBalloon != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = (firstBalloon.radius * 1.35f) * ringScale
                drawCircle(
                    color = HeroLimeTop,
                    radius = r,
                    center = Offset(firstBalloon.x, firstBalloon.y),
                    style = Stroke(width = 4.dp.toPx())
                )
            }
        } else if (step == 1 && goalPillBounds != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                val pad = 8.dp.toPx()
                val rx = (goalPillBounds.left - pad).coerceAtLeast(0f)
                val ry = (goalPillBounds.top - pad).coerceAtLeast(0f)
                val rw = goalPillBounds.width + pad * 2f
                val rh = goalPillBounds.height + pad * 2f
                val expand = (ringScale - 1f) * 14.dp.toPx()
                drawRoundRect(
                    color = HeroLimeTop,
                    topLeft = Offset(rx - expand, ry - expand),
                    size = Size(rw + expand * 2f, rh + expand * 2f),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    style = Stroke(width = 3.5.dp.toPx())
                )
            }
        }

        // Compact Popster mini Toy Panel speech bubble (does not block playfield taps)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .widthIn(max = 360.dp)
                .clip(DesignTokens.ShapeCardStory)
                .background(ToyPanelGradient)
                .border(2.dp, ToyGold, DesignTokens.ShapeCardStory)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PopsterMascot(mood = PopsterMood.CHEER, size = 40.dp)
            Text(
                text = tipText,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = CreamText,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(DesignTokens.ShapePill)
                    .background(ToyVioletPanelDark)
                    .border(1.dp, ToyVioletPanelLight, DesignTokens.ShapePill)
                    .clickable(onClick = onSkip)
                    .testTag("ftue_skip_button")
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "Skip",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = CreamText
                )
            }
        }
    }
}

/**
 * One-tap Booster Buy Dialog restyled onto ToyPanelDialog (zero emoji, CurrencyArt).
 */
@Composable
private fun BoosterBuyDialog(
    booster: InGameBooster,
    coins: Int,
    onBuy: () -> Unit,
    onDismiss: () -> Unit
) {
    val price = BoosterPrices.COIN_PRICE
    val canAfford = coins >= price
    val glyph = when (booster) {
        InGameBooster.COLOR_BOMB -> ToyGlyph.SPARKLE
        InGameBooster.THUNDER_STRIKE -> ToyGlyph.BOLT
        InGameBooster.FREEZE_BLIZZARD -> ToyGlyph.SNOWFLAKE
        InGameBooster.HAMMER_SMASH -> ToyGlyph.HAMMER
        InGameBooster.TORNADO_VORTEX -> ToyGlyph.SPIRAL
    }

    ToyPanelDialog(
        onDismiss = onDismiss,
        ribbonText = booster.displayName.uppercase(),
        closeTestTag = "booster_buy_close_button",
        dialogTestTag = "booster_buy_dialog",
        heroSlot = {
            JewelButton(
                text = if (canAfford) "BUY (+1)" else "NEED $price COINS",
                onClick = onBuy,
                style = JewelButtonStyle.GOLD,
                enabled = canAfford,
                minHeight = 50.dp,
                testTag = "booster_buy_confirm_button",
                modifier = Modifier.fillMaxWidth()
            )
        },
        secondaryRowSlot = {
            JewelButton(
                text = "NOT NOW",
                onClick = onDismiss,
                style = JewelButtonStyle.PLUM,
                minHeight = 48.dp,
                testTag = "booster_buy_cancel_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ToyPanelInsetGradient)
                    .border(2.dp, ToyGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ToyIcon(glyph = glyph, size = 34.dp, tint = ToyGold)
            }
            Text(
                text = "No charges left",
                fontFamily = NunitoFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CreamText.copy(alpha = 0.85f)
            )
            Text(
                text = booster.description,
                fontFamily = NunitoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = CreamText,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier
                    .clip(DesignTokens.ShapePill)
                    .background(ToyPanelInsetGradient)
                    .border(1.5.dp, ToyGold, DesignTokens.ShapePill)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "+1 charge • $price",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = ToyGold
                )
                CurrencyArt(type = "coin", modifier = Modifier.size(16.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "You have $coins",
                    fontFamily = NunitoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (canAfford) CreamText else Color(0xFFFF5252)
                )
                CurrencyArt(type = "coin", modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun PowerupBadge(icon: ToyGlyph, label: String, color: Color) {
    Row(
        modifier = Modifier
            .shadow(4.dp, DesignTokens.ShapePill)
            .clip(DesignTokens.ShapePill)
            .background(ToyPanelGradient)
            .border(1.5.dp, color, DesignTokens.ShapePill)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ToyIcon(glyph = icon, size = 14.dp, tint = color)
        Text(
            text = label,
            fontFamily = Baloo2FontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = color
        )
    }
}

/**
 * Hero Skill Button (Step 5):
 * - Canvas radial charge ring around the button
 * - Drawn ToyIcon (zero emoji)
 * - When full: lime pulse + "SKILL" label underneath
 */
@Composable
private fun SkillPowerUpButton(
    skill: PlayerSkill,
    skillEnergy: Float,
    skillCooldownRemaining: Float,
    onActivateSkill: () -> Unit
) {
    val isReady = skillCooldownRemaining <= 0f && skillEnergy >= 99f
    val chargeFraction = (skillEnergy / 100f).coerceIn(0f, 1f)

    val infiniteTransition = rememberInfiniteTransition(label = "skill_pulse")
    val readyScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isReady) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skill_scale"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && isReady) 0.92f else 1.0f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "skill_press"
    )

    val skillGlyph = when (skill.id) {
        "skill_slice" -> ToyGlyph.BOLT
        "skill_magnet" -> ToyGlyph.SPIRAL
        "skill_freeze" -> ToyGlyph.SNOWFLAKE
        "skill_hammer" -> ToyGlyph.HAMMER
        "skill_golden" -> ToyGlyph.STAR
        else -> ToyGlyph.FLAME
    }
    // Pass 31 (review P0-4): the button used to be disabled until
    // ready — tapping it early did literally nothing, and it carried
    // no name. It now stays tappable and answers an early tap with a
    // short hint pill (auto-hidden), and carries its name label below.
    var hintText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(hintText) {
        if (hintText != null) {
            delay(1600L)
            hintText = null
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .scale(pressScale * readyScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (isReady) {
                        onActivateSkill()
                    } else {
                        hintText = if (skillCooldownRemaining > 0f) {
                            "Skill recharging…"
                        } else {
                            "Not charged yet — pop more balloons!"
                        }
                    }
                }
            )
            .testTag("skill_action_button")
    ) {
        // Fixed-min-height hint slot so button stays steady and wraps cleanly
        Box(
            modifier = Modifier.defaultMinSize(minHeight = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (hintText != null) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xE60F172A))
                        .border(1.dp, Color(0xFFFFD166), RoundedCornerShape(9.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = hintText ?: "",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFD166),
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Box(
            modifier = Modifier.size(58.dp),
            contentAlignment = Alignment.Center
        ) {
            // Radial Charge Ring Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 4.5.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawArc(
                    color = ToyVioletPanelDark.copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (isReady) HeroLimeTop else ToyGold,
                    startAngle = -90f,
                    sweepAngle = 360f * chargeFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Inner Jewel Core
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(if (isReady) 10.dp else 4.dp, CircleShape, spotColor = HeroLimeTop)
                    .clip(CircleShape)
                    .background(
                        if (isReady) {
                            Brush.verticalGradient(listOf(HeroLimeTop, HeroLimeBottom))
                        } else {
                            ToyPanelGradient
                        }
                    )
                    .border(
                        width = 1.8.dp,
                        color = if (isReady) Color.White else ToyVioletPanelLight,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    skillCooldownRemaining > 0f -> {
                        Text(
                            text = "${skillCooldownRemaining.toInt() + 1}s",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = CreamText
                        )
                    }
                    isReady -> {
                        ToyIcon(glyph = skillGlyph, size = 24.dp, tint = Color(0xFF1A4301))
                    }
                    else -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ToyIcon(glyph = skillGlyph, size = 16.dp, tint = ToyGold.copy(alpha = 0.75f))
                            Text(
                                text = "${skillEnergy.toInt()}%",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = CreamText
                            )
                        }
                    }
                }
            }
        }

        if (isReady) {
            Box(
                modifier = Modifier
                    .clip(DesignTokens.ShapePill)
                    .background(Brush.horizontalGradient(listOf(HeroLimeTop, HeroLimeBottom)))
                    .border(1.dp, Color.White, DesignTokens.ShapePill)
                    .padding(horizontal = 8.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "SKILL",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF1A4301)
                )
            }
        }

        // Pass 31 (review P0-4): name label — a new player can now
        // tell what this button actually is.
        Text(
            text = skill.name.uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            color = Color.White
        )
    }
}

/**
 * Boss Battle Health Bar (Step 5):
 * Toy Panel surface + Boss glyph at left + "BOSS" tag + HP bar.
 */
@Composable
private fun BossBattleHealthBar(
    currentHp: Int,
    maxHp: Int,
    modifier: Modifier = Modifier
) {
    val hpFraction = (currentHp.toFloat() / maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedHp by animateFloatAsState(
        targetValue = hpFraction,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "boss_hp_bar"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(16.dp), spotColor = Color(0xFFF43F5E))
            .clip(RoundedCornerShape(16.dp))
            .background(ToyPanelGradient)
            .border(2.dp, Color(0xFFFF8FAB), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Boss glyph at left + "BOSS" tag
        Row(
            modifier = Modifier
                .clip(DesignTokens.ShapePill)
                .background(Brush.horizontalGradient(listOf(Color(0xFFFF8FAB), Color(0xFFF43F5E))))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToyIcon(glyph = ToyGlyph.CROWN, size = 14.dp, tint = ToyGold)
            Text(
                text = "BOSS",
                fontFamily = Baloo2FontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(CircleShape)
                .background(ToyVioletPanelDark)
                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedHp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFF43F5E), ToyOrangeTop, ToyGold)
                        )
                    )
            )
        }

        Text(
            text = "$currentHp/$maxHp",
            fontFamily = Baloo2FontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            color = CreamText
        )
    }
}

/**
 * 3D Glossy Toy Booster Orb Button with label underneath and fat Toy Orange count badge.
 */
@Composable
private fun GameOrbButton(
    icon: ToyGlyph,
    label: String,
    count: Int,
    coins: Int,
    cooldownRemaining: Float = 0f,
    coinCost: Int = BoosterPrices.COIN_PRICE,
    orbGradient: List<Color>,
    glowColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isOnCooldown = cooldownRemaining > 0f
    val isAffordable = count > 0 || coins >= coinCost
    val isEnabled = !isOnCooldown && isAffordable

    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && isEnabled) 0.90f else 1.0f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "orb_scale"
    )

    val badgeText = when {
        isOnCooldown -> String.format(java.util.Locale.US, "%.1fs", cooldownRemaining)
        count > 0 -> "x$count"
        else -> "+"
    }

    Column(
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = !isOnCooldown,
                onClick = { if (!isOnCooldown) onClick() }
            )
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(modifier = Modifier.size(50.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(6.dp, RoundedCornerShape(14.dp), spotColor = if (isEnabled) glowColor else Color(0x66000000))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.radialGradient(orbGradient))
                    .border(
                        width = 2.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.85f), glowColor, ToyVioletPanelDark)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawOval(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                            startY = 0f,
                            endY = h * 0.45f
                        ),
                        topLeft = Offset(w * 0.15f, h * 0.05f),
                        size = Size(w * 0.70f, h * 0.35f)
                    )
                    if (isOnCooldown) {
                        val sweepProgress = (cooldownRemaining / 3.5f).coerceIn(0f, 1f)
                        drawArc(
                            color = ToyDialogScrim,
                            startAngle = -90f,
                            sweepAngle = 360f * sweepProgress,
                            useCenter = true,
                            size = Size(w, h),
                            topLeft = Offset(0f, 0f)
                        )
                    }
                }

                ToyIcon(glyph = icon, size = 24.dp, tint = Color.White)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
                    .widthIn(min = 24.dp)
                    .height(22.dp)
                    .clip(DesignTokens.ShapePill)
                    .background(Brush.verticalGradient(listOf(ToyOrangeTop, ToyOrangeBottom)))
                    .border(1.5.dp, Color.White, DesignTokens.ShapePill)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    fontFamily = Baloo2FontFamily,
                    fontSize = if (isOnCooldown) 10.sp else 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        Text(
            text = label,
            fontFamily = Baloo2FontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            color = if (isEnabled) CreamText else CreamText.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
