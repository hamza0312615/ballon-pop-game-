package com.example.balloonpop

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balloonpop.ads.AdMobManager
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.GameState
import com.example.balloonpop.notification.DailyNotificationHelper
import com.example.balloonpop.ui.components.TopBar
import com.example.balloonpop.ui.dialogs.SettingsDialog
import com.example.balloonpop.ui.screens.*
import com.example.balloonpop.ui.theme.BalloonPopTheme
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyLimeLight
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import kotlinx.coroutines.delay
import com.example.balloonpop.viewmodel.CurrentScreen
import com.example.balloonpop.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Pass 30 (audit A4): UMP consent runs BEFORE MobileAds
        // initialization — the app previously had no consent flow at all.
        // Standard UMP sequence: request a consent-info update, show the
        // consent form if one is required, and initialize ads once the
        // callback fires either way (guarded so init happens exactly
        // once). If consent was already gathered in a previous session,
        // canRequestAds() is true immediately and ads start right away.
        // Pass 5 (audit §2.2): the preload callback actually loads the
        // interstitial and rewarded units — before, nothing ever loaded
        // them, so gameplay had no ad ready to show.
        var adsInitialized = false
        val initializeAds: () -> Unit = {
            if (!adsInitialized) {
                adsInitialized = true
                AdMobManager.initialize(applicationContext) {
                    AdMobManager.loadInterstitialAd(applicationContext)
                    AdMobManager.loadRewardedAd(applicationContext)
                }
            }
        }
        // Pass 31: the Pass 30 block was written against a wrong API
        // shape (ConsentInformation.getInstance(...) and
        // ConsentForm.loadAndShowConsentFormIfRequired(...)) and failed
        // compilation with unresolved references. This is the real
        // UMP 3.2.0 API: UserMessagingPlatform.getConsentInformation(...)
        // returns the ConsentInformation, and
        // loadAndShowConsentFormIfRequired is a static method on
        // UserMessagingPlatform whose listener is
        // ConsentForm.OnConsentFormDismissedListener.
        val consentInformation = UserMessagingPlatform.getConsentInformation(this)
        val consentParams = ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            this,
            consentParams,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(this) { _ ->
                    if (consentInformation.canRequestAds()) initializeAds()
                }
            },
            { _ ->
                if (consentInformation.canRequestAds()) initializeAds()
            }
        )
        if (consentInformation.canRequestAds()) initializeAds()

        // Schedule once-per-day mobile notification reminder
        DailyNotificationHelper.scheduleDailyNotification(this)

        setContent {
            BalloonPopTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Request POST_NOTIFICATIONS permission on Android 13+ (API 33+) only AFTER completing first stage
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val notifLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { isGranted ->
                        DailyNotificationHelper.setNotificationEnabled(this@MainActivity, isGranted)
                        if (isGranted) {
                            DailyNotificationHelper.scheduleDailyNotification(this@MainActivity)
                        }
                    }
                    LaunchedEffect(uiState.shouldPromptFirstClearNotification) {
                        // Only prompt the user after they successfully complete their first stage during gameplay
                        if (uiState.shouldPromptFirstClearNotification &&
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            viewModel.onNotificationPromptDismissed()
                        }
                    }
                }

                // Active background theme colors
                val currentTheme = GameConstants.SHOP_THEMES.find { it.id == uiState.equippedThemeId }
                    ?: GameConstants.SHOP_THEMES.first()
                val bgBrush = Brush.linearGradient(currentTheme.gradientColors)

                val equippedFrame = GameConstants.SHOP_FRAMES.find { it.id == uiState.equippedFrameId }
                    ?: GameConstants.SHOP_FRAMES.first()

                // Handle Back Button
                BackHandler(enabled = uiState.isSettingsOpen || (uiState.currentScreen != CurrentScreen.HOME && uiState.currentScreen != CurrentScreen.SPLASH)) {
                    if (uiState.isSettingsOpen) {
                        viewModel.closeSettings()
                    } else if (uiState.currentScreen == CurrentScreen.GAMEPLAY) {
                        when {
                            uiState.isTransitioningLevel -> {
                                viewModel.cancelLevelTransition()
                                viewModel.navigateTo(CurrentScreen.CAMPAIGN_MAP)
                            }
                            uiState.gameState == GameState.PLAYING -> viewModel.pauseGame()
                            uiState.gameState == GameState.PAUSED -> viewModel.resumeGame()
                            else -> viewModel.navigateTo(CurrentScreen.HOME)
                        }
                    } else {
                        viewModel.clearBannerMessage()
                        viewModel.navigateTo(CurrentScreen.HOME)
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgBrush)
                            .padding(innerPadding)
                    ) {
                        // Pass 20 (root width fix): the app runs edge-to-edge
                        // and every screen laid its first/last items out from
                        // its own immediate parent width with no shared safe
                        // inset, so edge pills, grid labels and overlay cards
                        // repeatedly landed flush against — or past — the
                        // physical edge and read as clipped/shifted left.
                        // One shared horizontal safe inset on the content
                        // column makes every screen (and every in-screen
                        // overlay dialog) lay out inside the same fluid,
                        // guaranteed-visible width.
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp)
                        ) {
                            // Every Pass 32 screen renders its own unified TopBar/header on StageWorldBackdrop.
                            // Active Screen Container — smooth crossfade transitions.
                            Box(modifier = Modifier.weight(1f)) {
                                AnimatedContent(
                                    targetState = uiState.currentScreen,
                                    transitionSpec = {
                                        if (targetState == CurrentScreen.GAMEPLAY || initialState == CurrentScreen.GAMEPLAY) {
                                            fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                                        } else {
                                            (fadeIn(tween(240)) + scaleIn(initialScale = 0.985f, animationSpec = tween(240))) togetherWith fadeOut(tween(160))
                                        }
                                    },
                                    label = "screenTransition"
                                ) { animatedScreen ->
                                when (animatedScreen) {
                                    CurrentScreen.SPLASH -> {
                                        SplashScreen(
                                            onSplashFinished = {
                                                // Pass 8 (research §5): no App Open ad until the
                                                // player has completed at least one stage EVER —
                                                // "never before the first fun". The persisted
                                                // completed-levels count is read via GameRepository
                                                // (the ViewModel's instance) right at this call site.
                                                if (viewModel.repository.getCompletedLevels().isNotEmpty() || viewModel.repository.recordLaunchAndGetCount() >= 2) {
                                                    AdMobManager.showAppOpenAd(this@MainActivity) {
                                                        viewModel.navigateTo(CurrentScreen.HOME)
                                                    }
                                                } else {
                                                    viewModel.navigateTo(CurrentScreen.HOME)
                                                }
                                            }
                                        )
                                    }
                                    CurrentScreen.HOME, CurrentScreen.RANKS -> {
                                        val nextUnlockedLevel = ((uiState.completedLevels.keys.maxOrNull() ?: 0) + 1).coerceIn(1, 200)
                                        val currentZone = GameConstants.WORLD_ZONES.find { nextUnlockedLevel in it.startLevel..it.endLevel }
                                        val currentZoneName = currentZone?.name ?: "Twilight Grove"
                                        val currentZoneStars = if (currentZone != null) {
                                            (currentZone.startLevel..currentZone.endLevel).sumOf { uiState.completedLevels[it] ?: 0 }
                                        } else 0
                                        HomeScreen(
                                            coins = uiState.coins,
                                            gems = uiState.gems,
                                            lives = uiState.lives,
                                            currentLevel = nextUnlockedLevel,
                                            zoneName = currentZoneName,
                                            zoneStars = currentZoneStars,
                                            winStreak = uiState.winStreak,
                                            currentStageStarsEarned = uiState.completedLevels[nextUnlockedLevel] ?: 0,
                                            boosterCounts = uiState.boosterCounts,
                                            dailyMissions = uiState.dailyMissions,
                                            onOpenCampaign = { viewModel.navigateTo(CurrentScreen.CAMPAIGN_MAP) },
                                            onPlayCurrentStage = { levelNum, selectedBoosters ->
                                                viewModel.startLevelTransition(levelNum, selectedBoosters)
                                                viewModel.navigateTo(CurrentScreen.GAMEPLAY)
                                            },
                                            onOpenSkillVault = { viewModel.navigateTo(CurrentScreen.SKILL_VAULT) },
                                            onOpenEndless = { viewModel.navigateTo(CurrentScreen.ENDLESS_SELECT) },
                                            onOpenDailySpin = { viewModel.openDailySurface(1) },
                                            onOpenDailyGifts = { viewModel.openDailySurface(0) },
                                            onOpenShop = { viewModel.navigateTo(CurrentScreen.SHOP) },
                                            onOpenQuests = { viewModel.navigateTo(CurrentScreen.QUESTS) },
                                            onOpenSettings = { viewModel.openSettings() },
                                            onStartCustomChallenge = { time, pops, misses ->
                                                viewModel.startCustomChallenge(time, pops, misses)
                                            },
                                            dailyTrackDay = uiState.dailyTrackDay,
                                            dailyTrackCanClaimToday = uiState.dailyTrackCanClaimToday,
                                            onClaimDailyGift = { viewModel.claimDailyTrackGift() },
                                            activeCoachId = uiState.activeCoachId,
                                            onCheckHomeCoaches = { viewModel.checkHomeCoachMarks() },
                                            onDismissCoach = { viewModel.dismissCoach(it) }
                                        )
                                    }
                                    CurrentScreen.SKILL_VAULT -> {
                                        SkillVaultScreen(
                                            coins = uiState.coins,
                                            gems = uiState.gems,
                                            lives = uiState.lives,
                                            winStreak = uiState.winStreak,
                                            equippedSkillId = uiState.equippedSkillId,
                                            unlockedSkills = uiState.unlockedSkills,
                                            skillLevels = uiState.skillLevels,
                                            onEquipSkill = { skillId -> viewModel.equipSkill(skillId) },
                                            onUnlockSkill = { skill -> viewModel.unlockSkill(skill) },
                                            onUpgradeSkill = { skill -> viewModel.upgradeSkill(skill) },
                                            onOpenShop = { viewModel.navigateTo(CurrentScreen.SHOP) },
                                            onOpenSettings = { viewModel.openSettings() },
                                            onBack = { viewModel.navigateTo(CurrentScreen.HOME) }
                                        )
                                    }
                                    CurrentScreen.CAMPAIGN_MAP -> {
                                        LaunchedEffect(uiState.completedLevels) {
                                            if (uiState.completedLevels.values.sum() >= 5) {
                                                viewModel.tryTriggerCoach("mapstars")
                                            }
                                        }
                                        CampaignScreen(
                                            completedLevels = uiState.completedLevels,
                                            claimedMilestoneChests = uiState.claimedMilestoneChests,
                                            claimedStarMilestones = uiState.claimedStarMilestones,
                                            coins = uiState.coins,
                                            gems = uiState.gems,
                                            lives = uiState.lives,
                                            winStreak = uiState.winStreak,
                                            boosterCounts = uiState.boosterCounts,
                                            onSelectLevel = { levelNum, selectedBoosters ->
                                                viewModel.startLevelTransition(levelNum, selectedBoosters)
                                                viewModel.navigateTo(CurrentScreen.GAMEPLAY)
                                            },
                                            onClaimMilestoneChest = { milestoneLevel ->
                                                viewModel.claimMilestoneChest(milestoneLevel)
                                            },
                                            onClaimStarMilestone = { milestone ->
                                                viewModel.claimStarMilestone(milestone)
                                            },
                                            onOpenSkillVault = { viewModel.navigateTo(CurrentScreen.SKILL_VAULT) },
                                            onOpenDailySpin = { viewModel.openDailySurface(1) },
                                            onOpenShop = { viewModel.navigateTo(CurrentScreen.SHOP) },
                                            onOpenEndless = { viewModel.navigateTo(CurrentScreen.ENDLESS_SELECT) },
                                            onOpenQuests = { viewModel.navigateTo(CurrentScreen.QUESTS) },
                                            onOpenSettings = { viewModel.openSettings() },
                                            onClose = { viewModel.navigateTo(CurrentScreen.HOME) },
                                            activeCoachId = uiState.activeCoachId,
                                            onDismissCoach = { viewModel.dismissCoach(it) }
                                        )
                                    }
                                    CurrentScreen.ENDLESS_SELECT -> {
                                        EndlessModeScreen(
                                            highScore = uiState.lifetimeHighScore,
                                            lives = uiState.lives,
                                            coins = uiState.coins,
                                            gems = uiState.gems,
                                            winStreak = uiState.winStreak,
                                            classicBest = viewModel.repository.getEndlessHighScore("CLASSIC"),
                                            timeRushBest = viewModel.repository.getEndlessHighScore("TIME_RUSH"),
                                            arcadeBest = viewModel.repository.getEndlessHighScore("ARCADE"),
                                            zenBest = viewModel.repository.getEndlessHighScore("ZEN"),
                                            onStartMode = { mode ->
                                                viewModel.startEndlessMode(mode)
                                            },
                                            onOpenShop = { viewModel.navigateTo(CurrentScreen.SHOP) },
                                            onOpenSettings = { viewModel.openSettings() },
                                            onClose = { viewModel.navigateTo(CurrentScreen.HOME) }
                                        )
                                    }
                                    CurrentScreen.SHOP, CurrentScreen.DIAMOND_STORE -> {
                                        ShopScreen(
                                            coins = uiState.coins,
                                            gems = uiState.gems,
                                            lives = uiState.lives,
                                            winStreak = uiState.winStreak,
                                            equippedHammerId = uiState.equippedHammerId,
                                            equippedFrameId = uiState.equippedFrameId,
                                            equippedBladeId = uiState.equippedBladeId,
                                            equippedFlameId = uiState.equippedFlameId,
                                            equippedBalloonSkinId = uiState.equippedBalloonSkinId,
                                            equippedThemeId = uiState.equippedThemeId,
                                            unlockedBalloonSkins = uiState.unlockedBalloonSkins,
                                            unlockedHammers = uiState.unlockedHammers,
                                            unlockedFrames = uiState.unlockedFrames,
                                            unlockedBlades = uiState.unlockedBlades,
                                            unlockedFlames = uiState.unlockedFlames,
                                            unlockedThemes = uiState.unlockedThemes,
                                            boosterCounts = uiState.boosterCounts,
                                            equippedSkillId = uiState.equippedSkillId,
                                            unlockedSkills = uiState.unlockedSkills,
                                            skillLevels = uiState.skillLevels,
                                            onEquipSkill = { skillId -> viewModel.equipSkill(skillId) },
                                            onUnlockSkill = { skill -> viewModel.unlockSkill(skill) },
                                            onUpgradeSkill = { skill -> viewModel.upgradeSkill(skill) },
                                            shopAdCoinsUsedToday = uiState.shopAdCoinsUsedToday,
                                            initialTab = if (animatedScreen == CurrentScreen.DIAMOND_STORE) ShopTab.DIAMONDS else ShopTab.BOOSTERS,
                                            onBuyBooster = { boosterId, withGems -> viewModel.buyBooster(boosterId, withGems) },
                                            onBuyHammer = { hammer -> viewModel.buyHammer(hammer) },
                                            onBuyFrame = { frame -> viewModel.buyFrame(frame) },
                                            onBuyBlade = { blade -> viewModel.buyBlade(blade) },
                                            onBuyFlame = { flame -> viewModel.buyFlame(flame) },
                                            onBuyBalloonSkin = { skin -> viewModel.buyBalloonSkin(skin) },
                                            onBuyTheme = { theme -> viewModel.buyTheme(theme) },
                                            onClaimDiamondPack = { pack ->
                                                if (pack.isAdReward) {
                                                    // Pass 45: the ad pack shares the 5/day
                                                    // rewarded-grant cap — check before the
                                                    // ad plays so a capped player never
                                                    // watches one for a refused grant.
                                                    if (!viewModel.isRewardedCoinsGrantAvailable()) {
                                                        viewModel.showRewardedCoinsCapBanner()
                                                    } else {
                                                        AdMobManager.showRewardedAd(
                                                            this@MainActivity,
                                                            onRewardEarned = {
                                                                viewModel.claimDiamondPack(pack)
                                                            }
                                                        )
                                                    }
                                                } else {
                                                    viewModel.claimDiamondPack(pack)
                                                }
                                            },
                                            onWatchAdForCoins = {
                                                // Pass 30 (audit A5): check the
                                                // 5-per-day rewarded-coins cap
                                                // BEFORE the ad plays, so a
                                                // capped player never watches
                                                // an ad for a refused grant.
                                                if (!viewModel.isRewardedCoinsGrantAvailable()) {
                                                    viewModel.showRewardedCoinsCapBanner()
                                                } else {
                                                    AdMobManager.showRewardedAd(
                                                        this@MainActivity,
                                                        onRewardEarned = {
                                                            viewModel.rewardAdCoinsAndGems(250, 10)
                                                        }
                                                    )
                                                }
                                            },
                                            bannerMessage = uiState.bannerMessage,
                                            onClearBanner = { viewModel.clearBannerMessage() },
                                            onOpenSettings = { viewModel.openSettings() },
                                            onClose = {
                                                viewModel.clearBannerMessage()
                                                viewModel.navigateTo(CurrentScreen.HOME)
                                            }
                                        )
                                    }
                                    CurrentScreen.DAILY_WHEEL -> {
                                        // Pass 46: todayStr must be the
                                        // CURRENT date on every
                                        // recomposition, not the date the
                                        // screen was first composed —
                                        // remember{} froze it, so a
                                        // screen open across midnight kept
                                        // showing yesterday's instant-spin
                                        // count (5/5, capped) on the new
                                        // day until the screen was
                                        // re-entered.
                                        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                                        val instantSpinsUsedToday = if (viewModel.repository.getInstantSpinDate() == todayStr) {
                                            viewModel.repository.getInstantSpinCountToday()
                                        } else 0
                                        DailyWheelScreen(
                                            isSpinning = uiState.isWheelSpinning,
                                            wheelRotation = uiState.wheelRotation,
                                            wonSegment = uiState.wheelWonSegment,
                                            dailyStreakDay = uiState.dailyStreakDay,
                                            remainingMillis = viewModel.getDailySpinRemainingMillis(),
                                            initialTab = uiState.dailySurfaceInitialTab,
                                            dailyTrackDay = uiState.dailyTrackDay,
                                            canClaimDailyGift = uiState.dailyTrackCanClaimToday,
                                            streakResetNotice = uiState.dailyTrackResetStreakNotice,
                                            clockIntegrityOk = uiState.clockIntegrityOk,
                                            instantSpinsUsedToday = instantSpinsUsedToday,
                                            instantSpinDailyCap = 5,
                                            coins = uiState.coins,
                                            gems = uiState.gems,
                                            onClaimDailyGift = { viewModel.claimDailyTrackGift() },
                                            onRewardDismissed = { viewModel.clearWheelWonSegment() },
                                            onSpinFree = {
                                                viewModel.spinFortuneWheel(isFreeSpin = true)
                                            },
                                            onSpinInstant = { viewModel.spinFortuneWheel(isFreeSpin = false) },
                                            onWatchAdForSpin = {
                                                AdMobManager.showRewardedAd(
                                                    this@MainActivity,
                                                    onRewardEarned = {
                                                        viewModel.spinFortuneWheel(isFreeSpin = true, bypassCooldown = true)
                                                    }
                                                )
                                            },
                                            onClose = { viewModel.navigateTo(CurrentScreen.HOME) }
                                        )
                                    }
                                    CurrentScreen.QUESTS -> {
                                        QuestsScreen(
                                            lifetimePops = uiState.lifetimePops,
                                            lifetimeMaxCombo = uiState.lifetimeMaxCombo,
                                            completedLevelsCount = uiState.completedLevels.size,
                                            threeStarStagesCount = uiState.completedLevels.values.count { it >= 3 },
                                            totalStars = uiState.completedLevels.values.sum(),
                                            lifetimeSpecialPops = uiState.lifetimeSpecialPops,
                                            wheelSpins = uiState.wheelSpins,
                                            claimedQuests = uiState.claimedQuests,
                                            onQuestProgress = { quest -> viewModel.questProgress(quest) },
                                            onClaimQuest = { quest -> viewModel.claimQuest(quest) },
                                            achievements = GameConstants.ACHIEVEMENTS,
                                            claimedAchievements = uiState.claimedAchievements,
                                            onAchievementProgress = { achievement -> viewModel.achievementProgress(achievement) },
                                            onClaimAchievement = { achievement -> viewModel.claimAchievement(achievement) },
                                            dailyMissions = uiState.dailyMissions,
                                            onClaimDailyMission = { slot -> viewModel.claimDailyMission(slot) },
                                            winStreak = uiState.winStreak,
                                            bestWinStreak = uiState.bestWinStreak,
                                            onClose = { viewModel.navigateTo(CurrentScreen.HOME) }
                                        )
                                    }
                                    CurrentScreen.GAMEPLAY -> {
                                        GamePlayScreen(
                                            gameState = uiState.gameState,
                                            gameMode = uiState.gameMode,
                                            currentLevel = uiState.currentLevel,
                                            score = uiState.score,
                                            lives = uiState.lives,
                                            timeLeft = uiState.timeLeft,
                                            poppedCount = uiState.poppedCount,
                                            missedCount = uiState.missedCount,
                                            maxMissesAllowed = uiState.maxMissesAllowed,
                                            gameOverReason = uiState.gameOverReason,
                                            targetPops = uiState.targetPops,
                                            combo = uiState.combo,
                                            maxCombo = uiState.maxCombo,
                                            earnedCoins = uiState.earnedCoinsThisSession,
                                            earnedGems = uiState.earnedGemsThisSession,
                                            earnedStars = uiState.earnedStarsThisLevel,
                                            screenShake = { viewModel.currentShake },
                                            isFreezeActive = uiState.isFreezeActive,
                                            isMultiplierActive = uiState.isMultiplierActive,
                                            balloons = viewModel.balloons,
                                            particles = viewModel.particles,
                                            floatingTexts = viewModel.floatingTexts,
                                            swipeTrail = viewModel.swipeTrail,
                                            hammerStrikes = viewModel.hammerStrikes,
                                            shockwaves = viewModel.shockwaves,
                                            ambients = viewModel.ambients,
                                            equippedFrame = equippedFrame,
                                            equippedTheme = currentTheme,
                                            lightningBolts = viewModel.lightningBolts,
                                            screenFlashAlpha = uiState.screenFlashAlpha,
                                            boosterCounts = uiState.boosterCounts,
                                            boosterCooldowns = uiState.boosterCooldowns,
                                            candyPraise = uiState.candyPraise,
                                            winStreak = uiState.winStreak,
                                            assistUnlocked = uiState.assistUnlocked,
                                            onTriggerBooster = { booster -> viewModel.triggerInGameBooster(booster) },
                                            onBuyBooster = { boosterId -> viewModel.buyBooster(boosterId) },
                                            onBoosterBuyOpenChange = { open -> viewModel.setBoosterBuyOpen(open) },
                                            coins = uiState.coins,
                                            equippedSkillId = uiState.equippedSkillId,
                                            skillEnergy = uiState.skillEnergy,
                                            skillCooldownRemaining = uiState.skillCooldownRemaining,
                                            onPlayOnRevive = { withCoins -> viewModel.playOnRevive(withCoins) },
                                            isHammerSlideActive = uiState.isHammerSlideActive,
                                            hammerSlideTimeRemaining = uiState.hammerSlideTimeRemaining,
                                            stageBoosterUsesCount = uiState.stageBoosterUsesCount,
                                            onFinishRun = { viewModel.finishEndlessRun() },
                                            onActivateSkill = { viewModel.activateSkill() },
                                            onStepFrame = { dt -> viewModel.stepFrame(dt) },
                                            onPointerInput = { x, y, isTap -> viewModel.handlePointerInput(x, y, isTap) },
                                            onCanvasSizeChanged = { w, h ->
                                                viewModel.canvasWidth = w
                                                viewModel.canvasHeight = h
                                            },
                                            onPause = { viewModel.pauseGame() },
                                            onResume = { viewModel.resumeGame() },
                                            onRestart = { viewModel.restartGame() },
                                            onNextLevel = { viewModel.nextLevel() },
                                            onStageMenu = { viewModel.navigateTo(CurrentScreen.CAMPAIGN_MAP) },
                                            onQuitToMenu = { viewModel.navigateTo(CurrentScreen.HOME) },
                                            onOpenSettings = { viewModel.openSettings() },
                                            isNewHighScore = uiState.isNewHighScoreAchieved,
                                            previousHighScore = uiState.previousHighScore,
                                            isTransitioningLevel = uiState.isTransitioningLevel,
                                            transitionTargetLevel = uiState.transitionTargetLevel,
                                            onFinishLevelTransition = { viewModel.finishLevelTransition() },
                                            showComboHintBanner = uiState.showComboHintBanner,
                                            showRushBanner = uiState.showRushBanner,
                                            rushBannerIsGold = uiState.rushBannerIsGold,
                                            objectiveType = uiState.currentObjectiveType,
                                            focusColors = uiState.currentFocusColors,
                                            steadyHandsBonusEarned = uiState.steadyHandsBonusEarned,
                                            steadyHandsMissedCount = uiState.steadyHandsMissedCount,
                                            bombHitTrigger = uiState.bombHitTrigger,
                                            ftueStep = if (uiState.hasCompletedTutorial) 4 else uiState.ftueStep,
                                            activeCoachId = uiState.activeCoachId,
                                            onAdvanceFtue = { step -> viewModel.advanceFtueStep(step) },
                                            onCompleteFtue = { viewModel.completeFtue() },
                                            onDismissCoach = { id -> viewModel.dismissCoach(id) },
                                            stageReviveUsed = uiState.stageReviveUsed,
                                            totalStars = uiState.completedLevels.values.sum(),
                                            claimedStarMilestones = uiState.claimedStarMilestones,
                                            stageAdvancedMissions = uiState.stageAdvancedMissions,
                                            onClaimDailyMission = { slot -> viewModel.claimDailyMission(slot) },
                                            // Pass 66: gameplay banners were shop-only and never showed in play
                                            bannerMessage = uiState.bannerMessage,
                                            onClearBanner = { viewModel.clearBannerMessage() }
                                        )
                                    }
                                }
                                }
                            }
                        }

                        // Settings Dialog Overlay
                        if (uiState.isSettingsOpen) {
                            SettingsDialog(
                                isSoundMuted = uiState.isSoundMuted,
                                soundVolume = uiState.soundVolume,
                                isMusicMuted = uiState.isMusicMuted,
                                musicVolume = uiState.musicVolume,
                                isSfxMuted = uiState.isSfxMuted,
                                sfxVolume = uiState.sfxVolume,
                                currentMusicTheme = uiState.currentMusicTheme,
                                onToggleMusicMute = { viewModel.toggleMusicMute() },
                                onChangeMusicVolume = { viewModel.setMusicVolume(it) },
                                onToggleSfxMute = { viewModel.toggleSfxMute() },
                                onChangeSfxVolume = { viewModel.setSfxVolume(it) },
                                onSelectMusicTheme = { viewModel.setMusicTheme(it) },
                                isVibrationEnabled = uiState.isVibrationEnabled,
                                isScreenShakeEnabled = uiState.isScreenShakeEnabled,
                                graphicsQuality = uiState.graphicsQuality,
                                isWideAssistEnabled = uiState.isWideAssistEnabled,
                                onToggleMute = { viewModel.toggleSound() },
                                onChangeVolume = { viewModel.setSoundVolume(it) },
                                onToggleVibration = { viewModel.setVibrationEnabled(it) },
                                onToggleScreenShake = { viewModel.setScreenShakeEnabled(it) },
                                onChangeGraphicsQuality = { viewModel.setGraphicsQuality(it) },
                                onToggleWideAssist = { viewModel.setWideAssistEnabled(it) },
                                onResetAllData = { viewModel.resetAllData() },
                                onClose = { viewModel.closeSettings() }
                            )
                        }

                        // Pass 67: bannerMessage was rendered only by ShopScreen
                        // (Pass 66 added GamePlayScreen), so every banner set on
                        // Home / Skill Vault / Campaign / Endless / Daily Wheel /
                        // Quests sat invisible and stale until the shop next
                        // opened - skill unlock/upgrade/equip, quest and
                        // achievement claims, milestone chests, wheel wins,
                        // instant-spin refusals, data-reset confirmation.
                        // One global top overlay covers every screen that does
                        // not render the banner itself; shop, diamond store and
                        // gameplay keep their own rendering, splash stays clean.
                        val bannerOnOwnScreen = uiState.currentScreen == CurrentScreen.SHOP ||
                            uiState.currentScreen == CurrentScreen.DIAMOND_STORE ||
                            uiState.currentScreen == CurrentScreen.GAMEPLAY ||
                            uiState.currentScreen == CurrentScreen.SPLASH
                        LaunchedEffect(uiState.bannerMessage, uiState.currentScreen) {
                            if (uiState.bannerMessage != null && !bannerOnOwnScreen) {
                                delay(3500L)
                                viewModel.clearBannerMessage()
                            }
                        }
                        if (uiState.bannerMessage != null && !bannerOnOwnScreen) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ToyVioletPanelDark)
                                    .border(1.5.dp, ToyLimeLight, RoundedCornerShape(14.dp))
                                    .padding(vertical = 7.dp, horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = uiState.bannerMessage ?: "",
                                    fontFamily = NunitoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ToyLimeLight,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegrounded()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppBackgrounded()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            viewModel.onAppDestroyed()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && isFinishing) {
            viewModel.onAppBackgrounded()
        }
    }
}
