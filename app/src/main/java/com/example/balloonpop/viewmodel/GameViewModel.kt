package com.example.balloonpop.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.balloonpop.audio.BackgroundMusicPlayer
import com.example.balloonpop.audio.MusicTheme
import com.example.balloonpop.audio.SoundManager
import com.example.balloonpop.data.GameRepository
import com.example.balloonpop.model.*
import com.example.balloonpop.util.ScreenShakeUtility
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class CurrentScreen {
    SPLASH,
    HOME,
    CAMPAIGN_MAP,
    SKILL_VAULT,
    ENDLESS_SELECT,
    SHOP,
    DIAMOND_STORE,
    DAILY_WHEEL,
    QUESTS,
    RANKS,
    GAMEPLAY
}

data class UiState(
    val currentScreen: CurrentScreen = CurrentScreen.SPLASH,
    val gameState: GameState = GameState.MENU,
    val gameMode: GameMode = GameMode.CAMPAIGN,
    val currentLevel: Int = 1,
    val coins: Int = 150,
    val gems: Int = 10,
    val equippedHammerId: String = "hammer_wood",
    val equippedFrameId: String = "frame_minimal",
    val equippedBladeId: String = "blade_classic",
    val equippedFlameId: String = "flame_ember",
    val equippedThemeId: String = "theme_sunset_twilight",
    val unlockedHammers: Set<String> = setOf("hammer_wood"),
    val unlockedFrames: Set<String> = setOf("frame_minimal"),
    val unlockedBlades: Set<String> = setOf("blade_classic"),
    val unlockedFlames: Set<String> = setOf("flame_ember"),
    val unlockedBalloonSkins: Set<String> = setOf("balloon_classic"),
    val equippedBalloonSkinId: String = "balloon_classic",
    val unlockedThemes: Set<String> = setOf("theme_sunset_twilight", "theme_obsidian"),
    val claimedStarMilestones: Set<Int> = emptySet(),
    // Skills State
    val equippedSkillId: String = "skill_slice",
    val unlockedSkills: Set<String> = setOf("skill_slice"),
    val skillLevels: Map<String, Int> = mapOf("skill_slice" to 1),
    val skillEnergy: Float = 100f,
    val isSkillActive: Boolean = false,
    val isHammerSlideActive: Boolean = false,
    val hammerSlideTimeRemaining: Float = 0f,
    val stageSkillUsesCount: Int = 0,
    val stageBoosterUsesCount: Int = 0,
    val skillCooldownRemaining: Float = 0f,
    // Daily Timeline & Fortune Wheel
    val lastDailySpinTimestamp: Long = 0L,
    val dailyStreakDay: Int = 1,
    val isWheelSpinning: Boolean = false,
    val wheelRotation: Float = 0f,
    val wheelWonSegment: WheelSegment? = null,
    val claimedMilestoneChests: Set<Int> = emptySet(),
    val completedLevels: Map<Int, Int> = emptyMap(),
    val score: Int = 0,
    val lives: Int = 3,
    val timeLeft: Int = 60,
    val poppedCount: Int = 0,
    val targetPops: Int = 20,
    val targetScore: Int = 350,
    val combo: Int = 0,
    val maxCombo: Int = 1,
    val isFreezeActive: Boolean = false,
    val isMultiplierActive: Boolean = false,
    val screenShake: Float = 0f,
    // Settings
    val isSoundMuted: Boolean = false,
    val soundVolume: Float = 1.0f,
    val isMusicMuted: Boolean = false,
    val musicVolume: Float = 0.50f,
    val isSfxMuted: Boolean = false,
    val sfxVolume: Float = 1.0f,
    val currentMusicTheme: MusicTheme = MusicTheme.MEADOW_JOY,
    val isVibrationEnabled: Boolean = true,
    val isScreenShakeEnabled: Boolean = true,
    val graphicsQuality: String = "BALANCED", // "ULTRA", "BALANCED", "BATTERY_SAVER"
    val isWideAssistEnabled: Boolean = false,
    val isSettingsOpen: Boolean = false,
    // Lifetime stats
    val lifetimePops: Int = 0,
    // Pass 29: lifetime pops of special (non-STANDARD/GOLDEN) balloons.
    val lifetimeSpecialPops: Int = 0,
    val lifetimeHighScore: Int = 0,
    val lifetimeMaxCombo: Int = 1,
    val wheelSpins: Int = 0,
    val claimedQuests: Set<String> = emptySet(),
    // Game Over / Stage Clear summaries
    val earnedCoinsThisSession: Int = 0,
    val earnedGemsThisSession: Int = 0,
    val earnedStarsThisLevel: Int = 0,
    val missedCount: Int = 0,
    val maxMissesAllowed: Int = 4,
    val gameOverReason: GameOverReason = GameOverReason.TIME_EXPIRED,
    // Banner Message / Toast
    val bannerMessage: String? = null,
    // In-Game Boosters (Candy Crush Style)
    val boosterCounts: Map<String, Int> = mapOf(
        "booster_thunder" to 3,
        "booster_color_bomb" to 3,
        "booster_hammer" to 3,
        "booster_freeze" to 3,
        "booster_vortex" to 3
    ),
    val boosterCooldowns: Map<String, Float> = emptyMap(),
    val candyPraise: String? = null,
    val screenFlashAlpha: Float = 0f,
    // Onboarding & Milestones
    val claimedAchievements: Set<String> = emptySet(),
    val showTutorial: Boolean = false,
    val tutorialStep: Int = 0,
    // Stage Transitions & High Score Celebrations
    val isNewHighScoreAchieved: Boolean = false,
    val previousHighScore: Int = 0,
    val isTransitioningLevel: Boolean = false,
    val transitionTargetLevel: Int? = null,
    val shouldPromptFirstClearNotification: Boolean = false,
    val showComboHintBanner: Boolean = false,
    // Pass 14: Balloon Rush event banner (bonus formation every ~18s).
    val showRushBanner: Boolean = false,
    // Pass 23: true when the event banner is a GOLD WAVE, not a Balloon Rush
    val rushBannerIsGold: Boolean = false,
    // Pass 21: true while the in-game booster buy dialog is open. The frame
    // step and the stage timer both check it and freeze, so the run waits
    // while the player decides whether to buy. gameState deliberately stays
    // PLAYING — flipping to PAUSED would unmount the dialog, which renders
    // only while PLAYING, and would pop the pause overlay up behind it.
    val boosterBuyOpen: Boolean = false,
    // Pass 8: win-streak fuel (persisted) + kindness-assist flag for the
    // stage currently being attempted (drives the fail-dialog help line).
    val winStreak: Int = 0,
    val assistUnlocked: Boolean = false,
    // Pass 9: Stage Objective Variety & Daily Gifts track
    val currentObjectiveType: StageObjectiveType = StageObjectiveType.STANDARD,
    val currentFocusColors: List<Color> = emptyList(),
    val steadyHandsBonusEarned: Int = 0,
    val steadyHandsMissedCount: Int = 0,
    val dailyTrackDay: Int = 1,
    val dailyTrackCanClaimToday: Boolean = true,
    val dailyTrackResetStreakNotice: Boolean = false,
    // Pass 50: clock-integrity flag for the Daily Wheel free-spin CTA.
    // isDailySpinReady() is false when the 24h cooldown is live OR the
    // clock check fails, but the wheel screen only knew the cooldown —
    // so after a clock change it advertised "FREE DAILY SPIN" for a spin
    // the ViewModel would always refuse. Published here from
    // checkDailyTrackStatus() (init / foreground / surface open), so the
    // CTA can show the blocked state instead of a dead promise.
    val clockIntegrityOk: Boolean = true,
    // Pass 32: Presentation & Engagement state (backed by plain unsigned prefs keys)
    val bestWinStreak: Int = 0,
    val dailyMissions: List<DailyMissionState> = emptyList(),
    val stageAdvancedMissions: List<DailyMissionState> = emptyList(),
    val ftueStep: Int = 0,
    val hasCompletedTutorial: Boolean = false,
    val activeCoachId: String? = null,
    val dailySurfaceInitialTab: Int = 0,
    val shopAdCoinsUsedToday: Int = 0,
    val stageReviveUsed: Boolean = false,
    val bombHitTrigger: Int = 0
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    val repository = GameRepository(application)
    val sound = SoundManager.getInstance(application)
    val musicPlayer: BackgroundMusicPlayer get() = sound.musicPlayer

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    private val hasHardwareVibrator: Boolean by lazy {
        try {
            vibrator?.hasVibrator() == true
        } catch (_: Throwable) {
            false
        }
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Game Entities
    val balloons = mutableListOf<Balloon>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()
    val swipeTrail = mutableListOf<BladeTrailPoint>()
    val hammerStrikes = mutableListOf<HammerStrikeEffect>()
    val shockwaves = mutableListOf<PopShockwave>()
    val ambients = mutableListOf<AmbientElement>()
    val lightningBolts = mutableListOf<LightningBolt>()

    private var balloonIdCounter = 0L
    private var hammerEffectCounter = 0L
    private var shockwaveIdCounter = 0L
    private var ambientIdCounter = 0L
    private var lightningIdCounter = 0L
    private var spawnAccumulator = 0f
    private var spawnIntervalSeconds = 0.75f
    // Pass 14: seconds of active play since the last Balloon Rush wave.
    private var rushAccumulator = 0f
    // Pass 23: within-stage escalation + event alternation state
    private var stageElapsedSeconds = 0f
    private var rushEventCount = 0
    // Pass 18: the pending "hide the rush banner" timer, so a stale timer
    // can never hide a fresh banner early.
    private var rushBannerJob: Job? = null
    // Pass 18: horizontal centre (0..1 of canvas width) of the most recent
    // spawn formation, so consecutive formations don't stack in one lane.
    private var lastFormationCenterRatio = -1f
    // Pass 20: Endless/Zen formation anti-repeat + special-shape cycler.
    // The re-test saw a dozen IDENTICAL yellow stars in a row: GOLDEN and
    // MULTIPLIER always mapped to STAR_SHAPE, and the random formation
    // picker could serve GOLD_RUSH twice back-to-back.
    private var lastRandomFormation: SpawnFormation? = null
    private var specialShapeCycle = 0
    private var freezeTimeRemaining = 0f
    // Pass 8 juice: hit-stop — while > 0, balloon motion and the spawner
    // pause for a beat (bomb detonations, gold-rush burst completions).
    private var hitStopRemaining = 0f
    private var multiplierTimeRemaining = 0f
    private var currentScreenShake = 0f
    private var internalSkillEnergy = 0f
    private var internalSkillCooldown = 0f
    private var hammerSlideTimeRemaining = 0f
    // Pass 28 (audit B3): Magnet Pull duration — activation used to set
    // isSkillActive with no countdown anywhere, so the flag never cleared.
    private var magnetTimeRemaining = 0f
    private var stageBoosterUsesCount = 0
    private var stageSkillUsesCount = 0
    // Pass 5 (audit L12): playOnRevive is capped at once per stage attempt.
    private var stageReviveUsesCount = 0
    private var stageBombTapCount = 0
    private var stageConsolationPaid = false
    private var bossSpawnedThisStage = false
    private var pendingPreGameBoosters: Set<String> = emptySet()
    private var pendingPreGameRainbow = false
    private var customChallengeTimeLimit: Int = 60
    private var uiSyncAccumulator = 0f
    private var sessionBaselineHighScore = 0
    private var preStageMissionProgress: Map<String, Int> = emptyMap()

    data class PendingSpawn(
        var delayRemaining: Float,
        val x: Float,
        val y: Float,
        val radius: Float,
        val vy: Float,
        val type: BalloonType,
        val color: Color,
        val shapeStyle: BalloonShapeStyle,
        val hp: Int = 1,
        val isRingFormation: Boolean = false,
        val ringAngle: Float = 0f,
        val ringCenterX: Float = 0f,
        val ringCenterY: Float = 0f,
        val ringTargetRadius: Float = 135f,
        val isGoldRush: Boolean = false,
        val isFocusTarget: Boolean = false
    )

    private val pendingSpawns = mutableListOf<PendingSpawn>()
    private var patternCycleIndex = 0
    // Pass 30 (audit m3): last campaign formation, for the
    // no-immediate-repeat rule in triggerNextFormation().
    private var lastCampaignFormation: SpawnFormation? = null
    private var hasShownComboHint = false
    private var goldRushParticleAccumulator = 0f

    val currentShake: Float
        get() = if (_uiState.value.isScreenShakeEnabled) currentScreenShake else 0f
    private var timerJob: Job? = null
    private var wheelSpinJob: Job? = null
    private var lastPopTime = 0L
    // Pass 52: when the active gameplay coach appeared, so dismissCoach
    // can shift lastPopTime forward by the held duration (see below).
    private var coachShownAtMs = 0L

    // Pass 25: pure-bonus balloons are gifts, not obligations — letting one
    // float away must not cost a miss (campaign) or a life (Endless Classic).
    // Hazards and core targets (STANDARD, FAST_ROCKET, SHIELDED, SPLITTER,
    // GHOST_PHANTOM, ELECTRIC_STORM) still count when they escape; BOMB was
    // already exempt and MEGA_BOSS loops back instead of escaping.
    private val bonusEscapeExemptTypes = setOf(
        BalloonType.GOLDEN, BalloonType.GOLDEN_PIGGY, BalloonType.RAINBOW,
        BalloonType.FREEZE, BalloonType.MULTIPLIER, BalloonType.HEART,
        BalloonType.MYSTERY_GIFT
    )
    private val internalBoosterCooldowns = mutableMapOf<String, Float>()
    private var lastPraiseTime = 0L
    private var lastComboFloatingTextTime = 0L

    var canvasWidth: Float = 1080f
    var canvasHeight: Float = 1920f

    init {
        loadSavedData()
    }

    private fun loadSavedData() {
        val muted = repository.isSoundMuted()
        val vol = repository.getSoundVolume()
        val musicMuted = repository.isMusicMuted()
        val musicVol = repository.getMusicVolume()
        val sfxMuted = repository.isSfxMuted()
        val sfxVol = repository.getSfxVolume()

        sound.setMasterVolume(vol)
        sound.setMuted(muted)
        sound.setMusicVolume(musicVol)
        sound.setMusicMuted(musicMuted)
        sound.setSfxVolume(sfxVol)
        sound.setSfxMuted(sfxMuted)

        val unlockedSkills = repository.getUnlockedSkills()
        val skillLevels = GameConstants.AVAILABLE_SKILLS.associate { it.id to repository.getSkillLevel(it.id) }

        _uiState.update {
            it.copy(
                coins = repository.getCoins(),
                gems = repository.getGems(),
                equippedHammerId = repository.getEquippedHammer(),
                equippedFrameId = repository.getEquippedFrame(),
                equippedBladeId = repository.getEquippedBlade(),
                equippedFlameId = repository.getEquippedFlame(),
                equippedThemeId = repository.getEquippedTheme(),
                unlockedHammers = repository.getUnlockedHammers(),
                unlockedFrames = repository.getUnlockedFrames(),
                unlockedBlades = repository.getUnlockedBlades(),
                unlockedFlames = repository.getUnlockedFlames(),
                unlockedBalloonSkins = repository.getUnlockedBalloonSkins(),
                equippedBalloonSkinId = repository.getEquippedBalloonSkin(),
                unlockedThemes = repository.getUnlockedThemes(),
                claimedStarMilestones = repository.getClaimedStarMilestones(),
                equippedSkillId = repository.getEquippedSkill(),
                unlockedSkills = unlockedSkills,
                skillLevels = skillLevels,
                lastDailySpinTimestamp = repository.getLastDailySpinTimestamp(),
                dailyStreakDay = repository.getDailyStreakDay(),
                claimedMilestoneChests = repository.getClaimedMilestoneChests(),
                completedLevels = repository.getCompletedLevels(),
                lifetimePops = repository.getLifetimePops(),
                // Pass 29: load the special-pops counter with the other stats.
                lifetimeSpecialPops = repository.getLifetimeSpecialPops(),
                lifetimeHighScore = repository.getLifetimeHighScore(),
                lifetimeMaxCombo = repository.getLifetimeMaxCombo(),
                wheelSpins = repository.getWheelSpins(),
                claimedQuests = repository.getClaimedQuests(),
                claimedAchievements = repository.getClaimedAchievements(),
                winStreak = repository.getWinStreak(),
                bestWinStreak = repository.getBestWinStreak(),
                ftueStep = repository.getFtueStep(),
                hasCompletedTutorial = repository.hasCompletedTutorial(),
                shopAdCoinsUsedToday = maxOf(
                    rewardedCoinsUsedToday(),
                    repository.getShopAdCoinsUsedToday(todayDateString())
                ),
                isSoundMuted = muted,
                soundVolume = vol,
                isMusicMuted = musicMuted,
                musicVolume = musicVol,
                isSfxMuted = sfxMuted,
                sfxVolume = sfxVol,
                currentMusicTheme = sound.currentMusicTheme,
                isVibrationEnabled = repository.isVibrationEnabled(),
                isScreenShakeEnabled = repository.isScreenShakeEnabled(),
                graphicsQuality = repository.getGraphicsQuality(),
                isWideAssistEnabled = repository.isWideAssistEnabled(),
                boosterCounts = repository.getAllBoosterCounts()
            )
        }
        repository.ensureFirstLaunchDate(todayDateString())
        checkDailyTrackStatus()
        refreshDailyMissions()
    }

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun refreshDailyMissions() {
        val todayStr = todayDateString()
        val completed = repository.getCompletedLevels()
        val totalStars = completed.values.sum()
        val totalStages = completed.size
        val totalPops = repository.getLifetimePops()
        val totalSpecials = repository.getLifetimeSpecialPops()

        val ids = repository.ensureDailyMissionsForDate(
            todayDateStr = todayStr,
            poolIds = DailyMissionsCatalog.POOL.map { it.id },
            currentPops = totalPops,
            currentSpecials = totalSpecials,
            currentStars = totalStars,
            currentStages = totalStages
        )

        val basePops = repository.getMissionsBasePops()
        val baseSpecials = repository.getMissionsBaseSpecials()
        val baseStars = repository.getMissionsBaseStars()
        val baseStages = repository.getMissionsBaseStages()

        val states = ids.mapIndexedNotNull { slot, id ->
            val def = DailyMissionsCatalog.findById(id) ?: return@mapIndexedNotNull null
            val stored = repository.getMissionProgress(slot)
            val computed = when (id) {
                "pop100" -> (totalPops - basePops).coerceAtLeast(0)
                "specials15" -> (totalSpecials - baseSpecials).coerceAtLeast(0)
                "stars5" -> (totalStars - baseStars).coerceAtLeast(0)
                "clear2" -> (totalStages - baseStages).coerceAtLeast(0)
                else -> stored
            }
            val effective = maxOf(stored, computed).coerceAtMost(def.target)
            if (effective != stored) {
                repository.setMissionProgress(slot, effective)
            }
            DailyMissionState(
                slotIndex = slot,
                def = def,
                progress = effective,
                isClaimed = repository.isMissionClaimed(slot)
            )
        }
        _uiState.update { it.copy(dailyMissions = states) }
    }

    private fun recordDailyMissionProgress(missionId: String, increment: Int = 0, setAtLeast: Int? = null) {
        refreshDailyMissions()
        val current = _uiState.value.dailyMissions
        var changed = false
        current.forEach { m ->
            if (m.def.id == missionId) {
                val nextVal = when {
                    setAtLeast != null -> maxOf(m.progress, setAtLeast)
                    increment > 0 -> m.progress + increment
                    else -> m.progress
                }.coerceAtMost(m.def.target)
                if (nextVal != m.progress) {
                    repository.setMissionProgress(m.slotIndex, nextVal)
                    changed = true
                }
            }
        }
        if (changed) {
            refreshDailyMissions()
        }
    }

    fun claimDailyMission(slotIndex: Int): Boolean {
        refreshDailyMissions()
        val mission = _uiState.value.dailyMissions.find { it.slotIndex == slotIndex } ?: return false
        if (!mission.isClaimable) return false

        val newCoins = _uiState.value.coins + mission.def.rewardCoins.coerceAtLeast(0)
        val newGems = _uiState.value.gems + mission.def.rewardGems.coerceAtLeast(0)
        // Pass 56: claimed-flag + reward land in ONE editor — the old
        // flag-first, coins/gems/booster-after sequence permanently ate
        // the reward if the process died between flushes.
        repository.grantClaimReward(
            newCoins = if (mission.def.rewardCoins > 0) newCoins else null,
            newGems = if (mission.def.rewardGems > 0) newGems else null,
            boosterGrants = mission.def.rewardBoosterId?.let { mapOf(it to 1) } ?: emptyMap()
        ) {
            putBoolean("bp_mission_claimed_$slotIndex", true)
        }

        sound.playClaimReward()
        triggerVibration(40L)
        refreshDailyMissions()
        _uiState.update { state ->
            state.copy(
                coins = newCoins,
                gems = newGems,
                boosterCounts = repository.getAllBoosterCounts(),
                stageAdvancedMissions = state.stageAdvancedMissions.map { adv ->
                    if (adv.slotIndex == slotIndex) adv.copy(isClaimed = true) else adv
                },
                bannerMessage = "Mission claimed: ${mission.def.title}!"
            )
        }
        return true
    }

    fun openDailySurface(initialTab: Int = 0) {
        // Pass 46: re-check the 7-day track every time the surface opens.
        // checkDailyTrackStatus() used to run only in init, so a process
        // alive across midnight kept yesterday's day/claim state and the
        // new day's gift stayed locked ("COME BACK TOMORROW") until a
        // cold restart. The check is idempotent — same-day values are
        // identical — so opening the surface never changes anything else.
        checkDailyTrackStatus()
        _uiState.update { it.copy(dailySurfaceInitialTab = initialTab.coerceIn(0, 1)) }
        navigateTo(CurrentScreen.DAILY_WHEEL)
    }

    // --- Interactive FTUE & One-Time Coach Marks ---
    fun advanceFtueStep(nextStep: Int) {
        repository.setFtueStep(nextStep)
        _uiState.update { it.copy(ftueStep = nextStep) }
    }

    fun completeFtue() {
        repository.setCompletedTutorial(true)
        repository.setFtueStep(3)
        _uiState.update {
            it.copy(
                hasCompletedTutorial = true,
                ftueStep = 3,
                showTutorial = false
            )
        }
    }

    fun tryTriggerCoach(id: String) {
        if (!repository.hasSeenCoach(id) && _uiState.value.activeCoachId == null) {
            coachShownAtMs = System.currentTimeMillis()
            _uiState.update { it.copy(activeCoachId = id) }
        }
    }

    // Pass 52: a gameplay coach is a full-screen blocking overlay, but
    // nothing froze the run behind it — the countdown kept ticking and
    // balloons kept escaping (costing misses/lives) while the player
    // read a tip like "Don't let too many balloons escape!". The skill
    // and combo coaches fire mid-action, so the overlay also ate the
    // 1100ms combo window. Mirror GamePlayScreen's render gate exactly
    // (PLAYING, not transitioning, not Stage-1 FTUE, no buy dialog) so
    // the hold only applies while the overlay is actually on screen —
    // a coach queued behind the buy dialog or the FTUE must not freeze
    // a run the player can still see and play.
    fun isGameplayCoachHolding(): Boolean {
        val st = _uiState.value
        if (st.activeCoachId !in setOf("miss", "bomb", "colour", "boss", "skill", "combo")) return false
        if (st.gameState != GameState.PLAYING || st.isTransitioningLevel || st.boosterBuyOpen) return false
        val stage1FtueShowing = isFtueStage1Active() && st.ftueStep in 0..3
        return !stage1FtueShowing
    }

    fun dismissCoach(id: String) {
        // Pass 52: preserve the combo window across the coach hold —
        // the frame step was frozen, so shift the last-pop timestamp
        // forward by the held duration instead of letting the combo
        // expire while the player was reading.
        if (_uiState.value.activeCoachId == id && coachShownAtMs > 0L) {
            if (lastPopTime > 0L) {
                lastPopTime += System.currentTimeMillis() - coachShownAtMs
            }
            coachShownAtMs = 0L
        }
        repository.setSeenCoach(id, true)
        _uiState.update {
            if (it.activeCoachId == id) it.copy(activeCoachId = null) else it
        }
    }

    fun checkHomeCoachMarks() {
        val state = _uiState.value
        if (state.currentScreen != CurrentScreen.HOME) return
        val today = todayDateString()
        val firstDay = repository.getFirstLaunchDate()
        val clearedCount = state.completedLevels.size
        when {
            (clearedCount >= 3 || (firstDay.isNotEmpty() && firstDay != today)) && !repository.hasSeenCoach("daily") ->
                tryTriggerCoach("daily")
            (state.completedLevels.containsKey(5) || clearedCount >= 5) && !repository.hasSeenCoach("endless") ->
                tryTriggerCoach("endless")
        }
    }

    fun isFtueStage1Active(): Boolean {
        val st = _uiState.value
        return st.gameMode == GameMode.CAMPAIGN && st.currentLevel == 1 && !st.hasCompletedTutorial
    }

    fun isFtueTimerHeld(): Boolean {
        val st = _uiState.value
        // Pass 52: step 3 is the blocking FREEZE-orb coach overlay —
        // hold the countdown for it too (steps 0/1 already held).
        return isFtueStage1Active() && (st.ftueStep in 0..1 || st.ftueStep == 3)
    }

    /**
     * Pass 9: 7-Day Daily Gifts track calendar check.
     * Stored in plain prefs keys outside signed payload.
     */
    fun checkDailyTrackStatus() {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastClaim = repository.getDailyTrackLastClaimDate()
        val savedDay = repository.getDailyTrackDay()

        var currentDay = savedDay
        var canClaim = false
        var resetNotice = false

        if (lastClaim.isEmpty()) {
            currentDay = 1
            canClaim = true
        } else if (lastClaim == todayStr) {
            canClaim = false
        } else {
            val daysDiff = try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                val d1 = sdf.parse(lastClaim)
                val d2 = sdf.parse(todayStr)
                if (d1 != null && d2 != null) {
                    TimeUnit.MILLISECONDS.toDays(d2.time - d1.time)
                } else Long.MAX_VALUE
            } catch (e: Exception) {
                Long.MAX_VALUE
            }

            if (daysDiff == 1L) {
                // Consecutive day: streak intact
                canClaim = true
            } else if (daysDiff > 1L) {
                // Missed at least one calendar day: reset to day 1
                currentDay = 1
                repository.setDailyTrackDay(1)
                canClaim = true
                resetNotice = true
            }
        }

        _uiState.update {
            it.copy(
                dailyTrackDay = currentDay,
                dailyTrackCanClaimToday = canClaim,
                dailyTrackResetStreakNotice = resetNotice,
                // Pass 50: publish the clock-integrity flag with the rest of
                // the daily state, so the Daily Wheel screen can stop
                // advertising a free spin the guard will refuse. The check
                // is cheap and idempotent (advances the anchor only on a
                // pass, per Pass 49), and this runs on init, foreground
                // and every surface open — the same refresh points as the
                // track itself.
                clockIntegrityOk = repository.isTimeIntegrityValid()
            )
        }
    }

    /**
     * Pass 9: Claim today's Daily Gift.
     * All coin, gem, and booster updates go through GameRepository setters so the integrity
     * signature is preserved.
     */
    fun claimDailyTrackGift() {
        if (!_uiState.value.dailyTrackCanClaimToday) return
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val currentDay = _uiState.value.dailyTrackDay

        // Pass 56: reward + claim date + next day land in ONE editor.
        // The old order paid the reward first and wrote the claim date
        // after, so a process kill between flushes let the same day's
        // gift be claimed again on relaunch (Day 7 paid 500 coins,
        // 25 gems and 5 boosters twice).
        val nextDay = if (currentDay < 7) currentDay + 1 else 1
        var rewardCoins: Int? = null
        var rewardGems: Int? = null
        var rewardBoosters: Map<String, Int> = emptyMap()
        val banner = when (currentDay) {
            1 -> { rewardCoins = _uiState.value.coins + 50; "Day 1: +50 Coins claimed!" }
            2 -> { rewardCoins = _uiState.value.coins + 100; "Day 2: +100 Coins claimed!" }
            3 -> { rewardBoosters = mapOf("booster_freeze" to 1); "Day 3: +1 Freeze Booster claimed!" }
            4 -> { rewardCoins = _uiState.value.coins + 150; "Day 4: +150 Coins claimed!" }
            5 -> { rewardGems = _uiState.value.gems + 10; "Day 5: +10 Gems claimed!" }
            6 -> { rewardCoins = _uiState.value.coins + 250; "Day 6: +250 Coins claimed!" }
            else -> {
                rewardCoins = _uiState.value.coins + 500
                rewardGems = _uiState.value.gems + 25
                rewardBoosters = mapOf(
                    "booster_thunder" to 1,
                    "booster_color_bomb" to 1,
                    "booster_hammer" to 1,
                    "booster_freeze" to 1,
                    "booster_vortex" to 1
                )
                "Day 7 Royal Chest: +500 Coins, +25 Gems & 5 Boosters!"
            }
        }
        repository.grantClaimReward(
            newCoins = rewardCoins,
            newGems = rewardGems,
            boosterGrants = rewardBoosters
        ) {
            putString("bp_daily_track_last_claim_date", todayStr)
            putInt("bp_daily_track_day", nextDay)
        }
        _uiState.update {
            it.copy(
                coins = rewardCoins ?: it.coins,
                gems = rewardGems ?: it.gems,
                boosterCounts = repository.getAllBoosterCounts()
            )
        }
        showBannerMessage(banner)

        sound.playRewardClaim()

        _uiState.update {
            it.copy(
                dailyTrackDay = nextDay,
                dailyTrackCanClaimToday = false,
                dailyTrackResetStreakNotice = false
            )
        }
    }

    fun triggerVibration(durationMs: Long = 25L) {
        if (!_uiState.value.isVibrationEnabled || !hasHardwareVibrator) return
        try {
            val v = vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Throwable) {}
    }

    /**
     * Triggers intensity-weighted vibrations and visual displacements for popping special balloons.
     */
    fun triggerSpecialBalloonShake(type: BalloonType) {
        val profile = ScreenShakeUtility.getProfileForBalloon(type)
        if (profile.visualDisplacement > 0f) {
            currentScreenShake = maxOf(currentScreenShake, profile.visualDisplacement)
            if (_uiState.value.isScreenShakeEnabled) {
                _uiState.update {
                    it.copy(
                        screenShake = currentScreenShake,
                        screenFlashAlpha = if (profile.screenFlashAlpha > 0f) maxOf(it.screenFlashAlpha, profile.screenFlashAlpha) else it.screenFlashAlpha
                    )
                }
            }
        }
        ScreenShakeUtility.triggerHapticFeedback(
            vibrator = vibrator,
            profile = profile,
            isVibrationEnabled = _uiState.value.isVibrationEnabled,
            hasHardwareVibrator = hasHardwareVibrator
        )
    }

    // --- Settings Methods ---
    // Pass 43: opening Settings mid-stage used to leave the game
    // running behind the overlay — the timer kept ticking and
    // balloons kept escaping (and costing lives/misses) while the
    // player adjusted volume or graphics. Pause first; pauseGame()
    // is a no-op unless PLAYING, so menus are unaffected, and the
    // player resumes from the pause menu's 3-2-1 countdown after
    // closing Settings — the same flow as the pause button.
    fun openSettings() {
        if (_uiState.value.gameState == GameState.PLAYING) {
            pauseGame() // plays the click, freezes timer + balloons
        } else {
            sound.playClick()
        }
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        sound.playClick()
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun toggleSound() {
        val newMuted = sound.toggleMute()
        repository.setSoundMuted(newMuted)
        _uiState.update { it.copy(isSoundMuted = newMuted) }
    }

    fun setSoundVolume(volume: Float) {
        sound.setMasterVolume(volume)
        repository.setSoundVolume(volume)
        _uiState.update { it.copy(soundVolume = volume) }
    }

    fun toggleMusicMute() {
        val newMuted = sound.toggleMusicMute()
        repository.setMusicMuted(newMuted)
        _uiState.update { it.copy(isMusicMuted = newMuted) }
    }

    fun setMusicVolume(volume: Float) {
        sound.setMusicVolume(volume)
        repository.setMusicVolume(volume)
        _uiState.update { it.copy(musicVolume = volume) }
    }

    fun toggleSfxMute() {
        val newMuted = sound.toggleSfxMute()
        repository.setSfxMuted(newMuted)
        _uiState.update { it.copy(isSfxMuted = newMuted) }
    }

    fun setSfxVolume(volume: Float) {
        sound.setSfxVolume(volume)
        repository.setSfxVolume(volume)
        _uiState.update { it.copy(sfxVolume = volume) }
    }

    fun setMusicTheme(theme: MusicTheme) {
        sound.setMusicTheme(theme)
        _uiState.update { it.copy(currentMusicTheme = theme) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        repository.setVibrationEnabled(enabled)
        _uiState.update { it.copy(isVibrationEnabled = enabled) }
        if (enabled) triggerVibration(30L)
    }

    fun setScreenShakeEnabled(enabled: Boolean) {
        repository.setScreenShakeEnabled(enabled)
        _uiState.update { it.copy(isScreenShakeEnabled = enabled) }
    }

    fun setGraphicsQuality(quality: String) {
        sound.playClick()
        repository.setGraphicsQuality(quality)
        _uiState.update { it.copy(graphicsQuality = quality) }
    }

    fun setWideAssistEnabled(enabled: Boolean) {
        sound.playClick()
        repository.setWideAssistEnabled(enabled)
        _uiState.update { it.copy(isWideAssistEnabled = enabled) }
    }

    fun resetAllData() {
        timerJob?.cancel()
        rushBannerJob?.cancel()
        wheelSpinJob?.cancel()
        wheelSpinJob = null
        synchronized(balloons) { balloons.clear() }
        synchronized(pendingSpawns) { pendingSpawns.clear() }
        synchronized(particles) { particles.clear() }
        synchronized(floatingTexts) { floatingTexts.clear() }
        synchronized(swipeTrail) { swipeTrail.clear() }
        synchronized(hammerStrikes) { hammerStrikes.clear() }
        synchronized(shockwaves) { shockwaves.clear() }
        synchronized(lightningBolts) { lightningBolts.clear() }
        internalSkillEnergy = 0f
        internalSkillCooldown = 0f
        stageReviveUsesCount = 0
        bossSpawnedThisStage = false
        pendingPreGameBoosters = emptySet()
        pendingPreGameRainbow = false
        repository.resetAllData()
        loadSavedData()
        sound.playStageClear()
        _uiState.update {
            it.copy(
                currentScreen = CurrentScreen.HOME,
                gameState = GameState.MENU,
                isTransitioningLevel = false,
                transitionTargetLevel = null,
                isWheelSpinning = false,
                wheelWonSegment = null,
                activeCoachId = null,
                stageReviveUsed = false,
                boosterBuyOpen = false,
                coins = 150,
                gems = 10,
                equippedHammerId = "hammer_wood",
                equippedFrameId = "frame_minimal",
                equippedBladeId = "blade_classic",
                unlockedHammers = setOf("hammer_wood"),
                unlockedFrames = setOf("frame_minimal"),
                unlockedBlades = setOf("blade_classic"),
                unlockedBalloonSkins = setOf("balloon_classic"),
                equippedBalloonSkinId = "balloon_classic",
                completedLevels = emptyMap(),
                boosterCounts = repository.getAllBoosterCounts(),
                lifetimePops = 0,
                // Pass 29: reset the special-pops counter with the other stats.
                lifetimeSpecialPops = 0,
                lifetimeHighScore = 0,
                lifetimeMaxCombo = 1,
                wheelSpins = 0,
                claimedQuests = emptySet(),
                claimedAchievements = emptySet(),
                isSettingsOpen = false,
                bannerMessage = "All Game Data Reset Successfully!"
            )
        }
    }

    fun navigateTo(screen: CurrentScreen) {
        val state = _uiState.value
        val leavingGameplay = state.currentScreen == CurrentScreen.GAMEPLAY && screen != CurrentScreen.GAMEPLAY
        if (leavingGameplay) {
            timerJob?.cancel()
            rushBannerJob?.cancel()
            pendingPreGameBoosters = emptySet()
            pendingPreGameRainbow = false
            repository.flushLifetimePops()
            if ((state.gameState == GameState.PLAYING || state.gameState == GameState.PAUSED) &&
                state.gameMode != GameMode.CAMPAIGN
            ) {
                finishEndlessRun(saveBest = true)
            } else if ((state.gameState == GameState.PLAYING || state.gameState == GameState.PAUSED) &&
                state.gameMode == GameMode.CAMPAIGN
            ) {
                // Pass 71: quitting a campaign stage mid-run flushed
                // lifetime pops (above) but discarded the run's max
                // combo — stat_max_combo only landed on stage
                // clear/fail — so a 12x combo earned then quit never
                // counted toward the combo quests/achievements,
                // while its pops did. Bank it the same way, and
                // refresh the state copy the Quests tab reads.
                repository.updateLifetimeMaxCombo(state.maxCombo)
                _uiState.update {
                    it.copy(lifetimeMaxCombo = repository.getLifetimeMaxCombo())
                }
            }
        }
        if (screen == CurrentScreen.HOME) {
            sound.playDialogClose()
        } else {
            sound.playDialogOpen()
        }
        val shouldResetCampaignSession = leavingGameplay &&
            state.gameMode == GameMode.CAMPAIGN &&
            (state.gameState == GameState.PLAYING || state.gameState == GameState.PAUSED)
        _uiState.update {
            it.copy(
                currentScreen = screen,
                activeCoachId = null,
                gameState = if (shouldResetCampaignSession) GameState.MENU else it.gameState,
                isTransitioningLevel = if (leavingGameplay) false else it.isTransitioningLevel,
                transitionTargetLevel = if (leavingGameplay) null else it.transitionTargetLevel,
                boosterBuyOpen = if (leavingGameplay) false else it.boosterBuyOpen
            )
        }
        // Pass 52: match MainActivity's mapstars gate (>= 5 stars).
        // This path fired after the very first completed level (1-3
        // stars), long before the first Star Chest at 15 stars, while
        // the coach text promised a claimable chest.
        if (screen == CurrentScreen.CAMPAIGN_MAP && _uiState.value.completedLevels.values.sum() >= 5) {
            tryTriggerCoach("mapstars")
        } else if (screen == CurrentScreen.HOME) {
            checkHomeCoachMarks()
        } else if (screen == CurrentScreen.QUESTS) {
            // Pass 47: the Quests tab reads _uiState.dailyMissions, which
            // is only refreshed at init / stage boundaries / progress
            // events — opening the tab after midnight would otherwise show
            // yesterday's missions (possibly already claimed) until the
            // next stage. Idempotent on the same day.
            refreshDailyMissions()
        }
    }

    // --- Hammer System ---
    fun setEquippedHammer(hammerId: String) {
        sound.playEquipSound()
        repository.setEquippedHammer(hammerId)
        _uiState.update { it.copy(equippedHammerId = hammerId) }
    }

    fun buyHammer(hammer: HammerSkin) {
        val state = _uiState.value
        if (state.unlockedHammers.contains(hammer.id)) {
            setEquippedHammer(hammer.id)
            return
        }
        if (hammer.currency == CurrencyType.COINS && state.coins >= hammer.cost) {
            val newCoins = state.coins - hammer.cost
            // Pass 57: charge + unlock + equip in ONE editor (see
            // grantClaimReward) — separate flushes meant a kill after
            // the charge took the payment and never gave the item.
            repository.grantClaimReward(newCoins = newCoins) {
                putStringSet("bp_hammers", repository.getUnlockedHammers() + hammer.id)
                putString("bp_eq_hammer", hammer.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    coins = newCoins,
                    unlockedHammers = repository.getUnlockedHammers(),
                    equippedHammerId = hammer.id,
                    bannerMessage = "Unlocked ${hammer.name}! 🎉"
                )
            }
        } else if (hammer.currency == CurrencyType.GEMS && state.gems >= hammer.cost) {
            val newGems = state.gems - hammer.cost
            repository.grantClaimReward(newGems = newGems) {
                putStringSet("bp_hammers", repository.getUnlockedHammers() + hammer.id)
                putString("bp_eq_hammer", hammer.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    gems = newGems,
                    unlockedHammers = repository.getUnlockedHammers(),
                    equippedHammerId = hammer.id,
                    bannerMessage = "Unlocked ${hammer.name}! 💎"
                )
            }
        } else {
            sound.playPurchaseFail()
            _uiState.update { it.copy(bannerMessage = "Not enough currency for ${hammer.name}!") }
        }
    }

    // --- Frame System ---
    fun setEquippedFrame(frameId: String) {
        sound.playEquipSound()
        repository.setEquippedFrame(frameId)
        _uiState.update { it.copy(equippedFrameId = frameId) }
    }

    fun buyFrame(frame: PlayFrame) {
        val state = _uiState.value
        if (state.unlockedFrames.contains(frame.id)) {
            setEquippedFrame(frame.id)
            return
        }
        if (frame.currency == CurrencyType.COINS && state.coins >= frame.cost) {
            val newCoins = state.coins - frame.cost
            // Pass 57: charge + unlock + equip in ONE editor (see
            // grantClaimReward) — separate flushes meant a kill after
            // the charge took the payment and never gave the item.
            repository.grantClaimReward(newCoins = newCoins) {
                putStringSet("bp_frames", repository.getUnlockedFrames() + frame.id)
                putString("bp_eq_frame", frame.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    coins = newCoins,
                    unlockedFrames = repository.getUnlockedFrames(),
                    equippedFrameId = frame.id,
                    bannerMessage = "Unlocked ${frame.name} Frame! ✨"
                )
            }
        } else if (frame.currency == CurrencyType.GEMS && state.gems >= frame.cost) {
            val newGems = state.gems - frame.cost
            repository.grantClaimReward(newGems = newGems) {
                putStringSet("bp_frames", repository.getUnlockedFrames() + frame.id)
                putString("bp_eq_frame", frame.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    gems = newGems,
                    unlockedFrames = repository.getUnlockedFrames(),
                    equippedFrameId = frame.id,
                    bannerMessage = "Unlocked ${frame.name} Frame! 💎"
                )
            }
        } else {
            sound.playPurchaseFail()
            _uiState.update { it.copy(bannerMessage = "Not enough currency for ${frame.name}!") }
        }
    }

    // --- Diamond / Store ---
    fun claimDiamondPack(pack: DiamondStorePack, isPurchased: Boolean = false) {
        val state = _uiState.value
        if (pack.id == "coin_convert_pack") {
            if (state.coins >= 500) {
                val newCoins = state.coins - 500
                val newGems = state.gems + pack.diamondsAmount
                // Pass 57: both legs of the conversion in one editor —
                // a kill between flushes took the 500 coins and never
                // paid the gems.
                repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {}
                sound.playCoin()
                _uiState.update {
                    it.copy(
                        coins = newCoins,
                        gems = newGems,
                        bannerMessage = "Converted 500🪙 into +${pack.diamondsAmount}💎!"
                    )
                }
            } else {
                _uiState.update { it.copy(bannerMessage = "Not enough coins! Need 500🪙") }
            }
            return
        }

        if (pack.isAdReward) {
            // Pass 45: the ad pack is a rewarded-ad gem grant, so it shares
            // the A5 5/day rewarded-grant cap with the shop banner reward —
            // without this it was uncapped: +10 gems per ad, unlimited,
            // which devalues every gem-priced item. Choke-point re-check
            // mirrors rewardAdCoinsAndGems(); MainActivity pre-checks
            // before the ad plays so a capped player never watches one
            // for a refused grant.
            if (!isRewardedCoinsGrantAvailable()) {
                showRewardedCoinsCapBanner()
                return
            }
            val todayStr = todayDateString()
            val newUsedCount = rewardedCoinsUsedToday() + 1
            val newGems = state.gems + pack.diamondsAmount
            // Pass 57: cap counters + gem grant in one editor — a kill
            // between flushes burned one of the 5 daily ad slots and
            // never paid the gems.
            val nextShopAdCount = repository.getShopAdCoinsUsedToday(todayStr) + 1
            repository.grantClaimReward(newGems = newGems) {
                putInt("bp_rewarded_coins_count", newUsedCount.coerceAtLeast(0))
                putString("bp_rewarded_coins_date", todayStr)
                putString("bp_shop_ad_coins_date", todayStr)
                putInt("bp_shop_ad_coins_count", nextShopAdCount)
            }
            sound.playStageClear()
            triggerVibration(40L)
            _uiState.update {
                it.copy(
                    gems = newGems,
                    shopAdCoinsUsedToday = newUsedCount,
                    bannerMessage = "Ad Completed! Claimed +${pack.diamondsAmount} 💎!"
                )
            }
            return
        }

        // Real-money packs ($0.99, $2.99, $8.99, $19.99). Pass 30
        // (audit M9): there is NO Play Billing anywhere in the app, so
        // these packs cannot be sold — the old banner ("requires Google
        // Play In-App Billing") pretended a purchase flow existed. The
        // honest state: not yet purchasable, nothing granted or charged.
        // The cards are re-badged "Coming Soon" in ShopScreen to match.
        if (!isPurchased) {
            _uiState.update {
                it.copy(
                    bannerMessage = "Diamond packs are coming soon — not yet purchasable"
                )
            }
            return
        }

        val newGems = state.gems + pack.diamondsAmount
        repository.setGems(newGems)
        sound.playStageClear()
        triggerVibration(40L)
        _uiState.update {
            it.copy(
                gems = newGems,
                bannerMessage = "Purchased +${pack.diamondsAmount} 💎 successfully!"
            )
        }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    /** Pass 5: small helper for the claim-guard messages (the codebase
     *  otherwise sets bannerMessage inline). */
    private fun showBannerMessage(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    // Pass 30 (audit A5): rewarded-ad coin/gem grants are capped at 5
    // per day (repository daily counter, Pass 28 instant-spin pattern).
    // MainActivity checks isRewardedCoinsGrantAvailable() BEFORE showing
    // the ad; this function re-checks at the grant itself (the choke
    // point — its only caller is that call site) so no path can grant
    // past the cap.
    private fun rewardedCoinsUsedToday(): Int {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return if (repository.getRewardedCoinsDate() == todayStr) repository.getRewardedCoinsCountToday() else 0
    }

    fun isRewardedCoinsGrantAvailable(): Boolean = rewardedCoinsUsedToday() < 5

    fun showRewardedCoinsCapBanner() {
        _uiState.update { it.copy(bannerMessage = "Daily ad reward limit reached (5/day) — come back tomorrow!") }
    }

    fun rewardAdCoinsAndGems(coins: Int = 250, gems: Int = 10) {
        if (!isRewardedCoinsGrantAvailable()) {
            showRewardedCoinsCapBanner()
            return
        }
        val todayStr = todayDateString()
        val newUsedCount = rewardedCoinsUsedToday() + 1
        val state = _uiState.value
        val newCoins = state.coins + coins
        val newGems = state.gems + gems
        // Pass 57: cap counters + coin/gem grant in one editor (same
        // burned-slot / half-paid kill window as the ad pack above).
        val nextShopAdCount = repository.getShopAdCoinsUsedToday(todayStr) + 1
        repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
            putInt("bp_rewarded_coins_count", newUsedCount.coerceAtLeast(0))
            putString("bp_rewarded_coins_date", todayStr)
            putString("bp_shop_ad_coins_date", todayStr)
            putInt("bp_shop_ad_coins_count", nextShopAdCount)
        }
        sound.playStageClear()
        triggerVibration(50L)
        val msg = if (gems > 0) "Ad Reward Claimed: +$coins Coins & +$gems Gems!" else "Ad Reward Claimed: +$coins Coins!"
        _uiState.update {
            it.copy(
                coins = newCoins,
                gems = newGems,
                shopAdCoinsUsedToday = newUsedCount,
                bannerMessage = msg
            )
        }
    }

    // --- Blade & Theme ---
    fun setEquippedBlade(bladeId: String) {
        sound.playEquipSound()
        repository.setEquippedBlade(bladeId)
        _uiState.update { it.copy(equippedBladeId = bladeId) }
    }

    fun buyBlade(blade: BladeItem) {
        val state = _uiState.value
        if (state.unlockedBlades.contains(blade.id)) {
            setEquippedBlade(blade.id)
            return
        }
        if (blade.currency == CurrencyType.COINS && state.coins >= blade.cost) {
            val newCoins = state.coins - blade.cost
            // Pass 57: charge + unlock + equip in ONE editor (see
            // grantClaimReward) — separate flushes meant a kill after
            // the charge took the payment and never gave the item.
            repository.grantClaimReward(newCoins = newCoins) {
                putStringSet("bp_blades", repository.getUnlockedBlades() + blade.id)
                putString("bp_eq_blade", blade.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    coins = newCoins,
                    unlockedBlades = repository.getUnlockedBlades(),
                    equippedBladeId = blade.id
                )
            }
        } else if (blade.currency == CurrencyType.GEMS && state.gems >= blade.cost) {
            val newGems = state.gems - blade.cost
            repository.grantClaimReward(newGems = newGems) {
                putStringSet("bp_blades", repository.getUnlockedBlades() + blade.id)
                putString("bp_eq_blade", blade.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    gems = newGems,
                    unlockedBlades = repository.getUnlockedBlades(),
                    equippedBladeId = blade.id
                )
            }
        } else {
            // Pass 45: the failure branch used to play the fail sound with
            // no message — a tap on an unaffordable blade looked like a
            // dead button. Mirrors the hammer/frame/flame/skin branches.
            sound.playPurchaseFail()
            _uiState.update { it.copy(bannerMessage = "Not enough currency for ${blade.name}!") }
        }
    }

    fun setEquippedTheme(themeId: String) {
        sound.playEquipSound()
        repository.setEquippedTheme(themeId)
        _uiState.update { it.copy(equippedThemeId = themeId) }
    }

    // --- Flame Items ---
    fun setEquippedFlame(flameId: String) {
        sound.playEquipSound()
        repository.setEquippedFlame(flameId)
        _uiState.update { it.copy(equippedFlameId = flameId) }
    }

    fun buyFlame(flame: FlameItem) {
        val state = _uiState.value
        if (state.unlockedFlames.contains(flame.id)) {
            setEquippedFlame(flame.id)
            return
        }
        if (flame.currency == CurrencyType.COINS && state.coins >= flame.cost) {
            val newCoins = state.coins - flame.cost
            // Pass 57: charge + unlock + equip in ONE editor (see
            // grantClaimReward) — separate flushes meant a kill after
            // the charge took the payment and never gave the item.
            repository.grantClaimReward(newCoins = newCoins) {
                putStringSet("bp_flames", repository.getUnlockedFlames() + flame.id)
                putString("bp_eq_flame", flame.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    coins = newCoins,
                    unlockedFlames = repository.getUnlockedFlames(),
                    equippedFlameId = flame.id,
                    bannerMessage = "Unlocked ${flame.name}! 🔥"
                )
            }
        } else if (flame.currency == CurrencyType.GEMS && state.gems >= flame.cost) {
            val newGems = state.gems - flame.cost
            repository.grantClaimReward(newGems = newGems) {
                putStringSet("bp_flames", repository.getUnlockedFlames() + flame.id)
                putString("bp_eq_flame", flame.id)
            }
            sound.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    gems = newGems,
                    unlockedFlames = repository.getUnlockedFlames(),
                    equippedFlameId = flame.id,
                    bannerMessage = "Unlocked ${flame.name}! 🔥"
                )
            }
        } else {
            sound.playPurchaseFail()
            _uiState.update { it.copy(bannerMessage = "Not enough currency for ${flame.name}!") }
        }
    }

    // --- Star Road Milestones ---
    fun claimStarMilestone(milestone: StarMilestoneReward) {
        // Pass 5 (audit L8): verify the player actually EARNED the stars —
        // previously any claim paid out regardless of progress.
        val totalStars = _uiState.value.completedLevels.values.sum()
        if (totalStars < milestone.starsRequired) {
            showBannerMessage("⭐ Earn ${milestone.starsRequired} total stars to claim ${milestone.bonusTitle}!")
            return
        }
        val claimed = repository.getClaimedStarMilestones()
        if (claimed.contains(milestone.starsRequired)) return

        val newCoins = _uiState.value.coins + milestone.rewardCoins
        val newGems = _uiState.value.gems + milestone.rewardGems
        // Pass 56: claimed set + coins + gems in one editor (see
        // grantClaimReward) — no claimed-but-unpaid snapshot.
        repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
            putStringSet(
                "bp_claimed_star_milestones",
                (claimed + milestone.starsRequired).map { it.toString() }.toSet()
            )
        }

        sound.playClaimReward()
        triggerVibration(60L)
        _uiState.update {
            it.copy(
                claimedStarMilestones = repository.getClaimedStarMilestones(),
                coins = newCoins,
                gems = newGems,
                bannerMessage = "Claimed ${milestone.bonusTitle}! +${milestone.rewardCoins} Coins, +${milestone.rewardGems} Gems"
            )
        }
    }

    // Pass 5 (audit L12): the dead free `reviveSession()` was deleted — it was
    // never called, and its logic would have revived for free when the player
    // could not afford the cost. The single live revive is playOnRevive()
    // (100 coins / +15s), capped once per stage attempt.

    fun buyTheme(theme: ThemeConfig) {
        val state = _uiState.value
        if (state.unlockedThemes.contains(theme.id)) {
            setEquippedTheme(theme.id)
            return
        }
        if (theme.currency == CurrencyType.COINS && state.coins >= theme.cost) {
            val newCoins = state.coins - theme.cost
            // Pass 57: charge + unlock + equip in ONE editor (see
            // grantClaimReward) — separate flushes meant a kill after
            // the charge took the payment and never gave the item.
            repository.grantClaimReward(newCoins = newCoins) {
                putStringSet("bp_themes", repository.getUnlockedThemes() + theme.id)
                putString("bp_eq_theme", theme.id)
            }
            sound.playCoin()
            _uiState.update {
                it.copy(
                    coins = newCoins,
                    unlockedThemes = repository.getUnlockedThemes(),
                    equippedThemeId = theme.id
                )
            }
        } else if (theme.currency == CurrencyType.GEMS && state.gems >= theme.cost) {
            // Pass 5 (audit §6): the GEMS branch was missing — gem-priced
            // themes could never be bought. Mirrors the COINS branch.
            val newGems = state.gems - theme.cost
            repository.grantClaimReward(newGems = newGems) {
                putStringSet("bp_themes", repository.getUnlockedThemes() + theme.id)
                putString("bp_eq_theme", theme.id)
            }
            sound.playCoin()
            _uiState.update {
                it.copy(
                    gems = newGems,
                    unlockedThemes = repository.getUnlockedThemes(),
                    equippedThemeId = theme.id
                )
            }
        } else {
            // Pass 45: buyTheme had no failure branch at all — an
            // unaffordable tap did nothing (no sound, no message) and
            // looked like a dead button. Mirrors the other shop buys.
            sound.playPurchaseFail()
            _uiState.update { it.copy(bannerMessage = "Not enough currency for ${theme.name}!") }
        }
    }

    // --- Gameplay Navigation ---
    /**
     * Pass 8: campaign stage-start bonuses. Must run AFTER the stage's base
     * state (timeLeft etc.) is set and BEFORE initGameSession() (which reads
     * timeLeft for spawn calibration and refreshes booster counts):
     * - Win-streak fuel: a streak of 2+ grants +5s on the timer.
     * - Kindness assist: a pending assist for this stage is consumed —
     *   +10s and +1 Freeze charge. The charge goes through
     *   [GameRepository.addBooster], the sanctioned setter that re-saves
     *   the integrity signature (booster totals are signed); the assist
     *   flag itself is an unsigned key, cleared with a plain write.
     */
    private fun applyCampaignStartBonuses(levelNum: Int) {
        if (levelNum <= 0) return
        var bonusSeconds = 0
        var reduceTargetForAssist = false
        if (repository.getWinStreak() >= 2) {
            bonusSeconds += 5
        }
        if (repository.isAssistPending(levelNum)) {
            repository.setAssistPending(levelNum, false)
            repository.addBooster("booster_freeze", 1)
            bonusSeconds += 10
            reduceTargetForAssist = true
            showBannerMessage("Popster's Help: +10s, -15% goal & free Freeze!")
        }
        if (bonusSeconds > 0 || reduceTargetForAssist) {
            _uiState.update { current ->
                current.copy(
                    timeLeft = current.timeLeft + bonusSeconds,
                    targetPops = if (reduceTargetForAssist) {
                        (current.targetPops * 0.85f).roundToInt().coerceAtLeast(5)
                    } else {
                        current.targetPops
                    }
                )
            }
        }
    }

    private fun applySelectedPreGameBoosters(selectedBoosters: Set<String>) {
        if (selectedBoosters.isEmpty()) return
        var bonusTimeSeconds = 0
        var applyFreeze = false
        var applyRainbow = false

        if (selectedBoosters.contains("booster_time") && repository.consumeBooster("booster_time")) {
            bonusTimeSeconds += 15
        }
        if (selectedBoosters.contains("booster_freeze") && repository.consumeBooster("booster_freeze")) {
            applyFreeze = true
        }
        if (selectedBoosters.contains("booster_color_bomb") && repository.consumeBooster("booster_color_bomb")) {
            applyRainbow = true
        }

        if (bonusTimeSeconds == 0 && !applyFreeze && !applyRainbow) return

        val cx = canvasWidth / 2f
        val cy = canvasHeight * 0.42f
        if (applyFreeze) {
            // Pass 60: never shorten a longer freeze already running
            // (e.g. a levelled TIME_FREEZE skill) — paid charges were
            // cutting 10.5s of freeze down to 6s.
            freezeTimeRemaining = maxOf(freezeTimeRemaining, 6.0f)
            sound.playFreeze()
            createShockwave(cx, cy, Color(0xFF4A90C4), maxRadius = 280f)
            addFloatingText(cx, cy, "❄️ FREEZE ACTIVE!", Color(0xFF38BDF8))
        }
        if (bonusTimeSeconds > 0) {
            addFloatingText(cx, cy - 48f, "+${bonusTimeSeconds}s TIME BOOST!", Color(0xFFFFB703))
        }
        if (applyRainbow) {
            pendingPreGameRainbow = true
        }
        _uiState.update { current ->
            current.copy(
                timeLeft = current.timeLeft + bonusTimeSeconds,
                isFreezeActive = current.isFreezeActive || applyFreeze,
                boosterCounts = repository.getAllBoosterCounts()
            )
        }
    }

    fun startCampaignStage(levelNum: Int, preGameBoosters: Set<String> = emptySet()) {
        val lvl = GameConstants.CAMPAIGN_LEVELS.getOrNull(levelNum - 1)
            ?: GameConstants.CAMPAIGN_LEVELS.first()
        val zoneNum = ((lvl.level - 1) / 10) + 1
        val isBoss = lvl.isBossStage || lvl.level % 10 == 0

        musicPlayer.setThemeForZone(zoneNum, isBoss)
        musicPlayer.resume()
        initAmbientsForZone(zoneNum)

        val recipe = StageRecipes.getRecipe(lvl.level)
        refreshDailyMissions()
        preStageMissionProgress = _uiState.value.dailyMissions.associate { it.def.id to it.progress }

        _uiState.update {
            it.copy(
                gameMode = GameMode.CAMPAIGN,
                currentLevel = lvl.level,
                targetPops = recipe.targetPops,
                targetScore = lvl.targetScore,
                timeLeft = recipe.timeLimit,
                maxMissesAllowed = recipe.maxMisses,
                missedCount = 0,
                currentObjectiveType = recipe.objectiveType,
                currentFocusColors = recipe.focusColors,
                steadyHandsBonusEarned = 0,
                steadyHandsMissedCount = 0,
                stageAdvancedMissions = emptyList(),
                activeCoachId = null,
                currentScreen = CurrentScreen.GAMEPLAY
            )
        }
        applyCampaignStartBonuses(lvl.level)
        initGameSession()
        applySelectedPreGameBoosters(preGameBoosters)

        // Step 9 one-time contextual coach marks on debut stages
        when {
            lvl.level == 1 && !repository.hasCompletedTutorial() -> advanceFtueStep(0)
            lvl.level == 3 -> tryTriggerCoach("miss")
            lvl.level == 10 || isBoss -> tryTriggerCoach("boss")
            recipe.objectiveType == StageObjectiveType.COLOUR_FOCUS -> tryTriggerCoach("colour")
        }
    }

    /**
     * Custom Challenge Lab where players can input custom seconds, balloon target, and missed balloon limit.
     */
    fun startCustomChallenge(timeSeconds: Int, targetBalloons: Int, maxMisses: Int) {
        musicPlayer.setTheme(MusicTheme.TROPICAL_BOP)
        musicPlayer.resume()
        initAmbientsForZone(1)

        val clampedTime = timeSeconds.coerceIn(5, 120)
        val clampedPops = targetBalloons.coerceIn(5, 150)
        val clampedMisses = maxMisses.coerceIn(1, 20)
        customChallengeTimeLimit = clampedTime

        _uiState.update {
            it.copy(
                gameMode = GameMode.CAMPAIGN,
                currentLevel = 0, // 0 denotes Custom Challenge
                targetPops = clampedPops,
                targetScore = clampedPops * 25,
                timeLeft = clampedTime,
                maxMissesAllowed = clampedMisses,
                missedCount = 0,
                currentObjectiveType = StageObjectiveType.STANDARD,
                currentFocusColors = emptyList(),
                steadyHandsBonusEarned = 0,
                steadyHandsMissedCount = 0,
                stageAdvancedMissions = emptyList(),
                activeCoachId = null,
                currentScreen = CurrentScreen.GAMEPLAY
            )
        }
        initGameSession()
    }

    fun startEndlessMode(mode: GameMode) {
        when (mode) {
            GameMode.TIME_RUSH -> musicPlayer.setTheme(MusicTheme.CYBER_PULSE)
            GameMode.ZEN -> musicPlayer.setTheme(MusicTheme.COSMIC_DREAM)
            GameMode.ARCADE -> musicPlayer.setTheme(MusicTheme.TROPICAL_BOP)
            else -> musicPlayer.setTheme(MusicTheme.MEADOW_JOY)
        }
        musicPlayer.resume()
        initAmbientsForZone(1)

        _uiState.update {
            it.copy(
                gameMode = mode,
                currentLevel = 1,
                timeLeft = if (mode == GameMode.TIME_RUSH) 60 else 0,
                missedCount = 0,
                currentObjectiveType = StageObjectiveType.STANDARD,
                currentFocusColors = emptyList(),
                steadyHandsBonusEarned = 0,
                steadyHandsMissedCount = 0,
                stageAdvancedMissions = emptyList(),
                activeCoachId = null,
                currentScreen = CurrentScreen.GAMEPLAY
            )
        }
        initGameSession()
    }

    fun resumeGame() {
        sound.playClick()
        musicPlayer.resume()
        _uiState.update { it.copy(gameState = GameState.PLAYING) }
    }

    // Pass 21: hold/release for the booster buy dialog freeze. Driven by
    // GamePlayScreen whenever its boosterBuyTarget changes; also cleared
    // defensively in initGameSession so the hold can never leak into a
    // new run.
    fun setBoosterBuyOpen(open: Boolean) {
        if (_uiState.value.boosterBuyOpen != open) {
            _uiState.update { it.copy(boosterBuyOpen = open) }
        }
    }

    // Pass 26: pause only from PLAYING. All current callers already
    // guard on PLAYING (back handler, pause button, onAppBackgrounded),
    // so this changes no live behaviour — it is hardening so a stray
    // call can never flip a finished stage (GAMEOVER / LEVELCLEAR) back
    // to PAUSED, or re-play the click + music-pause on an already
    // paused game.
    fun pauseGame() {
        if (_uiState.value.gameState != GameState.PLAYING) return
        sound.playClick()
        musicPlayer.pause()
        // Pass 30 (audit P4): pause is a flush point for buffered pops.
        repository.flushLifetimePops()
        _uiState.update { it.copy(gameState = GameState.PAUSED) }
    }

    fun restartGame() {
        sound.playClick()
        musicPlayer.resume()
        val state = _uiState.value
        // Pass 71: same loss as quitting (see navigateTo) — restarting
        // a live stage threw away its max combo before initGameSession
        // reset it to 1. Only a live run counts; restarting from the
        // clear/fail dialog already banked it at stage end.
        if (state.gameState == GameState.PLAYING || state.gameState == GameState.PAUSED) {
            repository.updateLifetimeMaxCombo(state.maxCombo)
        }
        val levelNum = state.currentLevel
        val lvl = GameConstants.CAMPAIGN_LEVELS.getOrNull(levelNum - 1)
        if (state.gameMode == GameMode.CAMPAIGN && lvl != null && levelNum > 0) {
            val recipe = StageRecipes.getRecipe(lvl.level)
            refreshDailyMissions()
            preStageMissionProgress = _uiState.value.dailyMissions.associate { it.def.id to it.progress }
            _uiState.update {
                it.copy(
                    timeLeft = recipe.timeLimit,
                    maxMissesAllowed = recipe.maxMisses,
                    targetPops = recipe.targetPops,
                    missedCount = 0,
                    currentObjectiveType = recipe.objectiveType,
                    currentFocusColors = recipe.focusColors,
                    steadyHandsBonusEarned = 0,
                    steadyHandsMissedCount = 0,
                    stageAdvancedMissions = emptyList(),
                    activeCoachId = null
                )
            }
            // Pass 8: a Retry is also a "next try" — streak +5s and a
            // pending kindness assist apply here exactly as on a fresh start.
            applyCampaignStartBonuses(levelNum)
        } else {
            val resetTime = when {
                state.gameMode == GameMode.TIME_RUSH -> 60
                state.gameMode == GameMode.CAMPAIGN && levelNum == 0 -> customChallengeTimeLimit
                else -> 0
            }
            _uiState.update {
                it.copy(
                    timeLeft = resetTime,
                    missedCount = 0,
                    stageAdvancedMissions = emptyList(),
                    activeCoachId = null
                )
            }
        }
        initGameSession()
    }

    fun playOnRevive(withCoins: Boolean = false) {
        // Pass 41 (audit): revive only from GAMEOVER. The dialog only
        // renders in GAMEOVER, but the rewarded-ad reward callback is
        // async — if the player retries or quits while an ad is in
        // flight, a late onRewardEarned must not revive a fresh PLAYING
        // stage (+15s, lives reset to 3, miss count zeroed, revive budget
        // burned). The once-per-attempt cap alone cannot catch that: a
        // new attempt resets the cap. The state guard can.
        if (_uiState.value.gameState != GameState.GAMEOVER) return
        // Pass 5 (audit L12): one revive per stage attempt — previously the
        // 100-coin/+15s revive could be farmed without limit on a rich save.
        if (stageReviveUsesCount >= 1) {
            sound.playPurchaseFail()
            _uiState.update { it.copy(bannerMessage = "Revive already used this attempt!") }
            return
        }
        if (withCoins) {
            val cost = 100
            val cur = _uiState.value.coins
            if (cur >= cost) {
                val newCoins = cur - cost
                repository.setCoins(newCoins)
                _uiState.update { it.copy(coins = newCoins) }
                addFloatingText(canvasWidth / 2f, 220f, "-100 Coins", Color(0xFFF59E0B))
            } else {
                sound.playPurchaseFail()
                _uiState.update { it.copy(bannerMessage = "Need 100 Coins to revive!") }
                return
            }
        }
        stageReviveUsesCount++
        // Clear any lingering bombs on screen so the player gets a fair revive
        synchronized(balloons) {
            val iter = balloons.iterator()
            while (iter.hasNext()) {
                val b = iter.next()
                if (b.type == BalloonType.BOMB) {
                    createParticleBurst(b.x, b.y, Color(0xFFFFD700), count = 8)
                    iter.remove()
                }
            }
        }
        sound.playRainbowBlast()
        musicPlayer.resume()
        _uiState.update {
            val isTimedMode = it.gameMode == GameMode.CAMPAIGN || it.gameMode == GameMode.TIME_RUSH
            it.copy(
                gameState = GameState.PLAYING,
                timeLeft = if (isTimedMode) it.timeLeft + 15 else it.timeLeft,
                missedCount = 0,
                lives = 3,
                stageReviveUsed = true
            )
        }
        // Pass 34 merge note: the +15s revive bonus lands in timeLeft
        // before startTimer() restarts (Pass 32 timer kept; Pass 30 M8
        // deadline timer NOT ported — see merge notes).
        startTimer()
    }

    fun nextLevel() {
        sound.playLevelWarp()
        val nextLvl = _uiState.value.currentLevel + 1
        if (nextLvl <= com.example.balloonpop.data.SecurityGuard.MAX_CAMPAIGN_LEVEL) {
            startLevelTransition(nextLvl)
        } else {
            navigateTo(CurrentScreen.CAMPAIGN_MAP)
        }
    }

    fun startLevelTransition(levelNum: Int, selectedBoosters: Set<String> = emptySet()) {
        sound.playLevelWarp()
        pendingPreGameBoosters = selectedBoosters
        _uiState.update {
            it.copy(
                isTransitioningLevel = true,
                transitionTargetLevel = levelNum
            )
        }
    }

    fun cancelLevelTransition() {
        pendingPreGameBoosters = emptySet()
        _uiState.update {
            it.copy(
                isTransitioningLevel = false,
                transitionTargetLevel = null
            )
        }
    }

    fun finishLevelTransition() {
        val target = _uiState.value.transitionTargetLevel ?: (_uiState.value.currentLevel + 1)
        val boostersToApply = pendingPreGameBoosters
        pendingPreGameBoosters = emptySet()
        _uiState.update {
            it.copy(
                isTransitioningLevel = false,
                transitionTargetLevel = null
            )
        }
        startCampaignStage(target, boostersToApply)
    }

    private fun initAmbientsForZone(zoneNum: Int) {
        synchronized(ambients) {
            ambients.clear()
            // Pass 5 (audit L13): 10-based zone indexing to match the
            // 10-stages-per-zone structure (was % 5, which mismatched the
            // zone's music theme and map art).
            val ambientType = when ((zoneNum - 1) % 10) {
                0 -> AmbientType.CHERRY_PETAL
                1 -> AmbientType.EMBER
                2 -> AmbientType.BUBBLE
                3 -> AmbientType.STAR
                4 -> AmbientType.GOLD_SPARKLE
                5 -> AmbientType.SNOWFLAKE
                6 -> AmbientType.CLOUD
                7 -> AmbientType.CHERRY_PETAL
                8 -> AmbientType.EMBER
                else -> AmbientType.GOLD_SPARKLE
            }
            val count = when (_uiState.value.graphicsQuality) {
                "ULTRA" -> 35
                "BATTERY_SAVER" -> 10
                else -> 22
            }
            for (i in 0 until count) {
                ambients.add(
                    AmbientElement(
                        x = Random.nextFloat() * canvasWidth,
                        y = Random.nextFloat() * canvasHeight,
                        vx = (Random.nextFloat() * 1.5f - 0.75f),
                        vy = (Random.nextFloat() * 1.2f + 0.5f),
                        size = Random.nextFloat() * 10f + 4f,
                        alpha = Random.nextFloat() * 0.6f + 0.2f,
                        color = when (ambientType) {
                            AmbientType.CHERRY_PETAL -> Color(0xFFFFB7B2)
                            AmbientType.EMBER -> Color(0xFFFF7A00)
                            AmbientType.BUBBLE -> Color(0x8038BDF8)
                            AmbientType.STAR -> Color(0xCCFFFFFF)
                            AmbientType.GOLD_SPARKLE -> Color(0xFFFFD700)
                            AmbientType.SNOWFLAKE -> Color(0xFFBDE0FE)
                            AmbientType.CLOUD -> Color(0xCCFFFFFF)
                            else -> Color.White
                        },
                        type = ambientType
                    )
                )
            }
        }
    }

    private fun initGameSession() {
        val state = _uiState.value
        synchronized(balloons) { balloons.clear() }
        synchronized(particles) { particles.clear() }
        synchronized(floatingTexts) { floatingTexts.clear() }
        synchronized(swipeTrail) { swipeTrail.clear() }
        synchronized(hammerStrikes) { hammerStrikes.clear() }
        synchronized(shockwaves) { shockwaves.clear() }
        synchronized(lightningBolts) { lightningBolts.clear() }
        synchronized(pendingSpawns) { pendingSpawns.clear() }

        patternCycleIndex = 0
        hasShownComboHint = false
        goldRushParticleAccumulator = 0f
        spawnAccumulator = 0f
        rushAccumulator = 0f
        stageElapsedSeconds = 0f
        rushEventCount = 0
        rushBannerJob?.cancel()
        rushBannerJob = null
        lastFormationCenterRatio = -1f
        lastRandomFormation = null
        lastCampaignFormation = null
        specialShapeCycle = 0
        spawnIntervalSeconds = when {
            state.gameMode == GameMode.CAMPAIGN -> {
                // Calibrate spawn tempo so target balloon count spawns comfortably within the time limit
                val popsNeeded = state.targetPops.coerceAtLeast(10)
                val seconds = state.timeLeft.coerceAtLeast(10)
                val (minInterval, maxInterval) = if (state.currentLevel <= 20) {
                    0.30f to 0.55f
                } else {
                    0.25f to 0.45f
                }
                val ideal = (seconds.toFloat() / (popsNeeded.toFloat() * 1.95f)).coerceIn(minInterval, maxInterval)
                ideal
            }
            state.gameMode == GameMode.TIME_RUSH -> 0.30f
            else -> 0.42f
        }
        freezeTimeRemaining = 0f
        hitStopRemaining = 0f
        multiplierTimeRemaining = 0f
        currentScreenShake = 0f
        // Pass 29 (audit M2): skill energy is NO longer reset per stage —
        // at 0.25–1.0 energy per pop and a 99 threshold, a single stage
        // could almost never fill the gauge, making the whole skill
        // system unreachable in campaign. Energy now persists across
        // stages (internalSkillEnergy keeps its earned value).
        internalSkillCooldown = 0f
        hammerSlideTimeRemaining = 0f
        magnetTimeRemaining = 0f
        stageBoosterUsesCount = 0
        stageSkillUsesCount = 0
        stageReviveUsesCount = 0
        stageBombTapCount = 0
        stageConsolationPaid = false
        bossSpawnedThisStage = false
        pendingPreGameRainbow = false
        uiSyncAccumulator = 0f
        lastPopTime = 0L
        sessionBaselineHighScore = repository.getLifetimeHighScore()

        _uiState.update {
            it.copy(
                gameState = GameState.PLAYING,
                score = 0,
                lives = 3,
                poppedCount = 0,
                missedCount = 0,
                combo = 0,
                maxCombo = 1,
                isFreezeActive = false,
                isMultiplierActive = false,
                isHammerSlideActive = false,
                isSkillActive = false,
                hammerSlideTimeRemaining = 0f,
                stageSkillUsesCount = 0,
                stageBoosterUsesCount = 0,
                // Pass 29: revive budget resets with each new attempt (M4).
                // Pass 29 (audit M2): show the persisted skill energy at
                // session start instead of a stale/zeroed gauge.
                skillEnergy = internalSkillEnergy,
                screenShake = 0f,
                screenFlashAlpha = 0f,
                candyPraise = null,
                boosterCounts = repository.getAllBoosterCounts(),
                earnedCoinsThisSession = 0,
                earnedGemsThisSession = 0,
                isNewHighScoreAchieved = false,
                previousHighScore = sessionBaselineHighScore,
                showComboHintBanner = false,
                showRushBanner = false,
                rushBannerIsGold = false,
                assistUnlocked = false,
                stageReviveUsed = false,
                // Pass 21: a new run never starts under the buy-dialog hold.
                boosterBuyOpen = false
            )
        }

        // Pass 18: seed the field so a stage never opens on an empty
        // playfield (playtest: "almost empty for the first seconds").
        seedInitialField()

        startTimer()
    }

    /**
     * Pass 18: schedule two formations immediately and lift their balloons
     * into the visible field at staggered heights, so the first seconds of
     * a stage already meet the Pass 14 density floor instead of waiting
     * for balloons to rise from below the screen.
     */
    private fun seedInitialField() {
        if (canvasWidth <= 0f || canvasHeight <= 0f) return
        repeat(2) { triggerNextFormation() }
        synchronized(pendingSpawns) {
            val n = pendingSpawns.size
            if (n == 0) return
            val seeded = pendingSpawns.mapIndexed { i, p ->
                val frac = if (n == 1) 0.5f else i.toFloat() / (n - 1)
                val targetY = canvasHeight * (0.88f - 0.55f * frac)
                if (p.isRingFormation) {
                    p.copy(delayRemaining = 0f, y = targetY, ringCenterY = targetY)
                } else {
                    p.copy(delayRemaining = 0f, y = targetY)
                }
            }
            pendingSpawns.clear()
            pendingSpawns.addAll(seeded)
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        val mode = _uiState.value.gameMode
        if (mode == GameMode.CAMPAIGN || mode == GameMode.TIME_RUSH) {
            timerJob = viewModelScope.launch {
                while (_uiState.value.gameState == GameState.PLAYING || _uiState.value.gameState == GameState.PAUSED) {
                    delay(1000L)
                    // Pass 21: boosterBuyOpen freezes the countdown while
                    // the buy dialog is open (same pattern as isAdShowing).
                    // The while condition is unchanged, so the loop survives
                    // the hold and resumes ticking when the dialog closes.
                    if (_uiState.value.gameState == GameState.PLAYING && !com.example.balloonpop.ads.AdMobManager.isAdShowing && !_uiState.value.boosterBuyOpen && !isFtueTimerHeld() && !isGameplayCoachHolding()) {
                        val current = _uiState.value.timeLeft
                        if (current > 1) {
                            _uiState.update { it.copy(timeLeft = current - 1) }
                            // Pass 25: final-seconds urgency — a soft tick
                            // and a 15ms buzz as the clock lands on 5..1, so
                            // the end of a stage is FELT as well as seen.
                            // triggerVibration already honours the player's
                            // vibration setting and hardware check.
                            if (current - 1 in 1..5) {
                                sound.playWheelTick()
                                triggerVibration(15L)
                            }
                        } else {
                            _uiState.update { it.copy(timeLeft = 0) }
                            checkGameEndOnTimer()
                            break
                        }
                    }
                }
            }
        }
    }

    private fun checkGameEndOnTimer() {
        val state = _uiState.value
        // Pass 5 (audit L2): a custom challenge (CAMPAIGN mode, currentLevel
        // 0) must never reach stageClear() — it ends as a plain game over.
        if (state.gameMode == GameMode.CAMPAIGN && state.currentLevel > 0) {
            if (state.poppedCount >= state.targetPops) {
                stageClear()
            } else {
                gameOver(GameOverReason.TIME_EXPIRED)
            }
        } else {
            gameOver(GameOverReason.TIME_EXPIRED)
        }
    }

    /**
     * Synchronous frame step driven by withFrameNanos.
     * Guarantees perfectly smooth 60/120 FPS without race conditions or stuttering.
     */
    fun stepFrame(dtSeconds: Float) {
        val state = _uiState.value
        // Pass 21: boosterBuyOpen freezes the whole frame step (spawns,
        // balloon motion, misses, cooldowns) while the buy dialog is open.
        // Pass 30 (audit U1): showTutorial holds gameplay the same way
        // while the first-run tutorial overlay is up.
        // Pass 52: a gameplay coach overlay (and the Stage-1 FTUE step-3
        // FREEZE tip, the one blocking FTUE step) holds the frame step
        // the same way — balloons must not escape behind a tip the
        // player is still reading. FTUE steps 0-2 stay non-blocking.
        if (state.gameState != GameState.PLAYING || com.example.balloonpop.ads.AdMobManager.isAdShowing || state.boosterBuyOpen || state.showTutorial || isGameplayCoachHolding()) return
        if (isFtueStage1Active() && state.ftueStep == 3) return

        val step = dtSeconds * 60f // Normalized to 60fps unit

        // Pass 30 (audit P2): the UiState sync gate now lives at the top
        // of the frame. Booster cooldowns (section 0) and the hammer
        // slide countdown (section 3) used to copy state into _uiState
        // EVERY frame while active; they now publish on the same ~0.12s
        // cadence the skill-energy sync already used. The internal
        // countdowns still tick every frame — only the state emission is
        // quantised. Completion transitions (a cooldown emptying, the
        // slide ending) still emit immediately.
        uiSyncAccumulator += dtSeconds
        val syncDue = uiSyncAccumulator >= 0.12f
        if (syncDue) uiSyncAccumulator = 0f

        // 0. Booster Cooldowns Countdown
        if (internalBoosterCooldowns.isNotEmpty()) {
            val it = internalBoosterCooldowns.iterator()
            var changed = false
            while (it.hasNext()) {
                val entry = it.next()
                val nextVal = (entry.value - dtSeconds).coerceAtLeast(0f)
                if (nextVal <= 0f) {
                    it.remove()
                    changed = true
                } else {
                    entry.setValue(nextVal)
                    changed = true
                }
            }
            // Pass 30 (audit P2): quantised through syncDue; the final
            // empty-map state still publishes immediately.
            if (changed && (syncDue || internalBoosterCooldowns.isEmpty())) {
                _uiState.update { it.copy(boosterCooldowns = internalBoosterCooldowns.toMap()) }
            }
        }

        // 1. Freeze Countdown
        if (freezeTimeRemaining > 0f) {
            freezeTimeRemaining -= dtSeconds
            if (freezeTimeRemaining <= 0f) {
                freezeTimeRemaining = 0f
                _uiState.update { it.copy(isFreezeActive = false) }
            }
        }

        // 1b. Pass 8: Hit-stop Countdown — decremented by real frame dt,
        // mirroring the freeze pattern. While hitStopped, balloon motion
        // (section 6) and the spawner (section 5 + trigger block) pause;
        // particles, timers' visual effects and rendering continue.
        if (hitStopRemaining > 0f) {
            hitStopRemaining -= dtSeconds
            if (hitStopRemaining < 0f) hitStopRemaining = 0f
        }
        val hitStopped = hitStopRemaining > 0f

        // 2. Multiplier Countdown
        if (multiplierTimeRemaining > 0f) {
            multiplierTimeRemaining -= dtSeconds
            if (multiplierTimeRemaining <= 0f) {
                multiplierTimeRemaining = 0f
                _uiState.update { it.copy(isMultiplierActive = false) }
            }
        }

        // 3. Hammer Slide Duration Countdown (5 seconds active duration)
        if (hammerSlideTimeRemaining > 0f) {
            hammerSlideTimeRemaining -= dtSeconds
            if (hammerSlideTimeRemaining <= 0f) {
                hammerSlideTimeRemaining = 0f
                _uiState.update { it.copy(isHammerSlideActive = false, hammerSlideTimeRemaining = 0f) }
            } else if (syncDue) {
                // Pass 30 (audit P2): mid-slide countdown publishes on
                // the quantised cadence, not every frame.
                _uiState.update { it.copy(isHammerSlideActive = true, hammerSlideTimeRemaining = hammerSlideTimeRemaining) }
            }
        }

        // 3b. Pass 28 (audit B3): Magnet Pull Duration Countdown (6s) —
        // when it expires, the isSkillActive flag finally clears (before
        // this, nothing in the codebase ever reset it).
        if (magnetTimeRemaining > 0f) {
            magnetTimeRemaining -= dtSeconds
            if (magnetTimeRemaining <= 0f) {
                magnetTimeRemaining = 0f
                _uiState.update { it.copy(isSkillActive = false) }
            }
        }

        // 3. Skill Cooldown Recovery (Skill energy is strictly earned via popping balloons to make skills rare!)
        var triggerSync = false
        if (internalSkillCooldown > 0f) {
            internalSkillCooldown = (internalSkillCooldown - dtSeconds).coerceAtLeast(0f)
            if (internalSkillCooldown == 0f) triggerSync = true
        }

        // Pass 30 (audit P2): accumulator advanced once at the top of
        // stepFrame; this section just consumes the shared syncDue flag.
        if (syncDue || triggerSync) {
            if (_uiState.value.skillEnergy != internalSkillEnergy || _uiState.value.skillCooldownRemaining != internalSkillCooldown) {
                _uiState.update {
                    it.copy(
                        skillEnergy = internalSkillEnergy,
                        skillCooldownRemaining = internalSkillCooldown
                    )
                }
            }
        }

        // 4. Screen Shake Decay (High-performance float decay read directly by GameCanvas)
        if (currentScreenShake > 0.3f) {
            currentScreenShake *= kotlin.math.max(0f, 1f - (dtSeconds * 8f))
        } else {
            currentScreenShake = 0f
        }

        // 5. Spawning Formations & Pending Balloons
        // Pass 8: hit-stop pauses the spawner too (pending emissions wait).
        if (!hitStopped) synchronized(pendingSpawns) {
            if (pendingSpawns.isNotEmpty()) {
                val it = pendingSpawns.iterator()
                while (it.hasNext()) {
                    val pending = it.next()
                    pending.delayRemaining -= dtSeconds
                    if (pending.delayRemaining <= 0f) {
                        it.remove()
                        // Pass 8: a GOLD_RUSH burst completes when its last
                        // staggered balloon is emitted — mark it with a
                        // beat of hit-stop.
                        if (pending.isGoldRush && pendingSpawns.none { other -> other.isGoldRush }) {
                            hitStopRemaining = 0.06f
                        }
                        val skin = equippedBalloonSkin()
                        synchronized(balloons) {
                            if (balloons.size < 32) {
                                balloons.add(
                                    Balloon(
                                        id = ++balloonIdCounter,
                                        x = pending.x,
                                        y = pending.y,
                                        radius = pending.radius,
                                        vy = pending.vy,
                                        type = pending.type,
                                        color = pending.color,
                                        wobblePhase = Random.nextFloat() * 6.28f,
                                        shapeStyle = pending.shapeStyle,
                                        hp = pending.hp,
                                        maxHp = pending.hp,
                                        pattern = if (pending.type == BalloonType.STANDARD) skin.pattern else BalloonPattern.SOLID,
                                        glossStrength = if (pending.type == BalloonType.STANDARD) skin.glossStrength else 1.0f,
                                        isRingFormation = pending.isRingFormation,
                                        ringAngle = pending.ringAngle,
                                        ringCenterX = pending.ringCenterX,
                                        ringCenterY = pending.ringCenterY,
                                        ringTargetRadius = pending.ringTargetRadius,
                                        isGoldRush = pending.isGoldRush,
                                        isFocusTarget = pending.isFocusTarget
                                    )
                                )
                            }
                        }
                        if (pending.type == BalloonType.BOMB) {
                            tryTriggerCoach("bomb")
                        }
                    }
                }
            }
        }

        if (pendingPreGameRainbow && state.gameState == GameState.PLAYING) {
            // Pass 51: the gate must match executeColorBombEffect's filter,
            // which skips MEGA_BOSS — otherwise the pending rainbow is
            // consumed for a no-op when the boss is the only balloon left.
            val hasTargets = synchronized(balloons) {
                balloons.any { !it.popped && it.type != BalloonType.BOMB && it.type != BalloonType.MEGA_BOSS }
            }
            if (hasTargets) {
                pendingPreGameRainbow = false
                executeColorBombEffect()
            }
        }

        if (!hitStopped) spawnAccumulator += dtSeconds
        val effectiveInterval = if (freezeTimeRemaining > 0f) spawnIntervalSeconds * 2f else spawnIntervalSeconds
        val activeBalloons = synchronized(balloons) { balloons.count { !it.popped } }
        val pendingCount = synchronized(pendingSpawns) { pendingSpawns.size }
        // Pass 14: fuller screens (floor 9/10/11 campaign, 10 endless) with a
        // hard active cap so low-end phones stay smooth — density is generous
        // but never unbounded.
        val densityFloor = if (state.gameMode == GameMode.CAMPAIGN) {
            when {
                state.currentLevel <= 20 -> 7   // zones 1-2 (stages 1-20)
                state.currentLevel <= 80 -> 9   // zones 3-8
                else -> 11                      // zones 9-20
            }
        } else {
            10 // endless modes
        }
        val spawnCap = if (state.gameMode == GameMode.CAMPAIGN) {
            when {
                state.currentLevel <= 20 -> 20  // zones 1-2 (stages 1-20)
                state.currentLevel <= 80 -> 24  // zones 3-8
                else -> 26                      // zones 9-20
            }
        } else {
            26
        }

        if (!hitStopped) {
            if (activeBalloons + pendingCount < densityFloor && activeBalloons + pendingCount < spawnCap) {
                spawnAccumulator = 0f
                triggerNextFormation()
            } else if (spawnAccumulator >= effectiveInterval && pendingCount == 0 && activeBalloons + pendingCount < spawnCap) {
                spawnAccumulator = 0f
                triggerNextFormation()
            }
        }

        // Pass 14: Balloon Rush — every ~18s of active play a bonus formation
        // bursts in under a banner. Event peaks are what stretch sessions:
        // there is always a next rush to play toward. Zen stays calm by design.
        // Pass 18: the banner now stays up 2.6s (was 1.6s — with the slide-in
        // animation that left ~1s of readable time, and a full 43-minute
        // playtest never caught it once). The hide timer is also job-guarded
        // so it can only ever hide the banner that scheduled it.
        if (!hitStopped && state.gameState == GameState.PLAYING && state.gameMode != GameMode.ZEN) {
            stageElapsedSeconds += dtSeconds
            if (isFtueStage1Active() && state.ftueStep == 2 && stageElapsedSeconds >= 10f) {
                advanceFtueStep(3)
            }
            val rushAllowed = !(state.gameMode == GameMode.CAMPAIGN && state.currentLevel in 1..4) &&
                !(state.gameMode == GameMode.CAMPAIGN && state.currentLevel > 0 && rushEventCount >= 2)
            if (rushAllowed) {
                rushAccumulator += dtSeconds
                if (rushAccumulator >= 24f) {
                    rushAccumulator = 0f
                    rushEventCount++
                    // Alternate the mid-stage event: odd = Balloon Rush, even = GOLD WAVE.
                    val goldWave = rushEventCount % 2 == 0
                    if (goldWave) {
                        val evtRecipe = if (state.gameMode == GameMode.CAMPAIGN && state.currentLevel > 0) {
                            StageRecipes.getRecipe(state.currentLevel)
                        } else {
                            null
                        }
                        scheduleFormation(SpawnFormation.GOLD_RUSH, evtRecipe)
                    } else {
                        triggerNextFormation()
                    }
                    _uiState.update { it.copy(showRushBanner = true, rushBannerIsGold = goldWave) }
                    rushBannerJob?.cancel()
                    rushBannerJob = viewModelScope.launch {
                        delay(2600L)
                        _uiState.update { it.copy(showRushBanner = false, rushBannerIsGold = false) }
                    }
                }
            }
        }

        // Check for first-stage combo hint: 3 same-colour balloons on screen
        if (state.gameMode == GameMode.CAMPAIGN && state.currentLevel <= 2 && !hasShownComboHint && state.gameState == GameState.PLAYING) {
            val maxSameColor = synchronized(balloons) {
                balloons.filter { !it.popped && it.type == BalloonType.STANDARD }
                    .groupBy { it.color }
                    .values.maxOfOrNull { it.size } ?: 0
            }
            if (maxSameColor >= 3) {
                hasShownComboHint = true
                _uiState.update { it.copy(showComboHintBanner = true) }
                viewModelScope.launch {
                    delay(4500L)
                    _uiState.update { it.copy(showComboHintBanner = false) }
                }
            }
        }

        // 6. Update Balloons (motion, scale-in, ring expansion, sway tilt, and gold rush sparkle trail)
        // Pass 8: during hit-stop the whole motion update is skipped —
        // balloons hang frozen for the beat while rendering continues.
        // Difficulty pass: +3% per 15s capped at +15%, disabled on campaign stages 1-9;
        // Classic Survival ramps smoothly from 0.8x -> 1.0x across the first 30s.
        val intensityMult = when {
            state.gameMode == GameMode.CAMPAIGN && state.currentLevel in 1..9 -> 1f
            state.gameMode == GameMode.CLASSIC && stageElapsedSeconds < 30f ->
                0.8f + (stageElapsedSeconds / 30f) * 0.2f
            state.gameMode == GameMode.CLASSIC ->
                1f + (((stageElapsedSeconds - 30f).coerceAtLeast(0f)) / 15f * 0.03f).coerceAtMost(0.15f)
            else ->
                1f + (stageElapsedSeconds / 15f * 0.03f).coerceAtMost(0.15f)
        }
        val speedFactor = (if (freezeTimeRemaining > 0f) 0.35f else 1.0f) * intensityMult
        if (!hitStopped) synchronized(balloons) {
            val it = balloons.iterator()
            while (it.hasNext()) {
                val b = it.next()
                if (b.popped) {
                    it.remove()
                    continue
                }
                b.spawnAge += dtSeconds
                if (b.squashTimer > 0f) {
                    b.squashTimer = (b.squashTimer - dtSeconds).coerceAtLeast(0f)
                }

                val speedMult = if (b.type == BalloonType.FAST_ROCKET) 1.25f else 1.0f
                val deltaY = b.vy * speedFactor * speedMult * step

                if (b.isRingFormation) {
                    // RING formation expands outward from center while drifting up
                    b.ringCenterY -= deltaY
                    val expansionProgress = (b.spawnAge / 0.60f).coerceIn(0.20f, 1.0f)
                    val currentRingR = b.ringTargetRadius * expansionProgress
                    b.x = b.ringCenterX + kotlin.math.cos(b.ringAngle) * currentRingR
                    b.y = b.ringCenterY + kotlin.math.sin(b.ringAngle) * currentRingR
                } else {
                    b.y -= deltaY
                    b.wobblePhase += 0.045f * step
                    b.x += sin(b.wobblePhase) * 0.95f * step
                }

                // Sway tilt
                b.tiltAngle = sin(b.wobblePhase) * 6.5f

                // Gold rush sparkle trails
                if (b.isGoldRush && b.y < canvasHeight + 10f) {
                    goldRushParticleAccumulator += dtSeconds
                    if (goldRushParticleAccumulator >= 0.07f) {
                        goldRushParticleAccumulator = 0f
                        createSparks(
                            b.x + (Random.nextFloat() - 0.5f) * (b.radius * 0.7f),
                            b.y + b.radius * 0.85f,
                            Color(0xFFFFD700),
                            count = 2
                        )
                    }
                }

                // Ghost Phantom alpha shimmer
                // Pass 31 (review P0-8): the shimmer floor was 0.15 —
                // a balloon whose escape counts as a miss was
                // periodically near-invisible, which reads as an
                // unfair miss. Floor raised to 0.45: the ghost still
                // visibly fades, but never below a clearly-seeable
                // alpha.
                if (b.type == BalloonType.GHOST_PHANTOM) {
                    b.alpha = (0.5f + 0.45f * sin(b.wobblePhase * 1.8f)).coerceIn(0.45f, 1f)
                }

                // Missed balloon out of screen
                if (b.y + b.radius < -30f) {
                    if (b.type == BalloonType.MEGA_BOSS) {
                        // Boss swoops back with thunderous fury so the battle continues!
                        b.y = canvasHeight + b.radius + 15f
                        b.x = canvasWidth * (0.25f + Random.nextFloat() * 0.5f)
                        addFloatingText(b.x, canvasHeight - 80f, "⚠️ BOSS RETURNING! 👑", Color(0xFFFF3366))
                        currentScreenShake = 16f
                    } else {
                        it.remove()
                        // Pass 25: bonus balloons (see bonusEscapeExemptTypes)
                        // float away free — no miss, no life lost.
                        // Difficulty pass: on Colour Focus stages, non-focus balloons
                        // also escape free so only target-colour escapes cost a miss.
                        val isColourFocusStage = state.gameMode == GameMode.CAMPAIGN &&
                            state.currentLevel > 0 &&
                            state.currentObjectiveType == StageObjectiveType.COLOUR_FOCUS
                        val countsAsMiss = b.type != BalloonType.BOMB &&
                            b.type !in bonusEscapeExemptTypes &&
                            (!isColourFocusStage || b.isFocusTarget)
                        if (countsAsMiss) {
                            onMissBalloon(b.x)
                        }
                    }
                }
            }
        }

        // 7. Update Ambients
        synchronized(ambients) {
            for (amb in ambients) {
                amb.x += amb.vx * step
                amb.y += amb.vy * step
                if (amb.y > canvasHeight + 20f) amb.y = -20f
                if (amb.x > canvasWidth + 20f) amb.x = -20f
                if (amb.x < -20f) amb.x = canvasWidth + 20f
            }
        }

        // 8. Update Shockwaves
        synchronized(shockwaves) {
            val it = shockwaves.iterator()
            while (it.hasNext()) {
                val sw = it.next()
                sw.radius += 10f * step
                sw.alpha -= 0.06f * step
                if (sw.alpha <= 0f) {
                    it.remove()
                }
            }
        }

        // 9. Update Hammer Strikes
        synchronized(hammerStrikes) {
            val it = hammerStrikes.iterator()
            while (it.hasNext()) {
                val strike = it.next()
                strike.progress += 0.12f * step
                if (strike.progress >= 1.0f) {
                    it.remove()
                }
            }
        }

        // 10. Update Particles
        synchronized(particles) {
            val it = particles.iterator()
            while (it.hasNext()) {
                val p = it.next()
                p.x += p.vx * step
                p.y += p.vy * step
                p.rotation += p.vRot * step
                p.vx *= (1f - 0.02f * step)
                val gravityFactor = when (p.particleType) {
                    ParticleType.RUBBER_SHRED -> 0.22f
                    ParticleType.CONFETTI_RIBBON -> 0.12f
                    ParticleType.ICE_CRYSTAL -> 0.18f
                    ParticleType.GLOW_SPARK -> 0.08f
                    else -> 0.16f
                }
                p.vy += gravityFactor * step
                val decayRate = when (p.particleType) {
                    ParticleType.GLOW_SPARK -> 0.065f
                    ParticleType.SPARKLE_STAR -> 0.045f
                    ParticleType.RUBBER_SHRED -> 0.032f
                    else -> 0.038f
                }
                p.alpha -= decayRate * step
                if (p.alpha <= 0f) {
                    it.remove()
                }
            }
        }

        // 11. Update Floating Texts (bounce in and fade)
        synchronized(floatingTexts) {
            val it = floatingTexts.iterator()
            while (it.hasNext()) {
                val ft = it.next()
                ft.age += dtSeconds
                ft.y += ft.vy * step
                ft.alpha -= 0.035f * step
                val t = (ft.age / 0.22f).coerceIn(0f, 1f)
                ft.scale = if (t < 0.6f) 0.5f + 0.75f * (t / 0.6f) else 1.25f - 0.25f * ((t - 0.6f) / 0.4f)
                if (ft.alpha <= 0f) {
                    it.remove()
                }
            }
        }

        // 12. Update Swipe Trail
        synchronized(swipeTrail) {
            val it = swipeTrail.iterator()
            while (it.hasNext()) {
                val t = it.next()
                t.alpha -= 0.12f * step
                if (t.alpha <= 0f) {
                    it.remove()
                }
            }
        }

        // 13. Update Lightning Bolts
        synchronized(lightningBolts) {
            val it = lightningBolts.iterator()
            while (it.hasNext()) {
                val bolt = it.next()
                bolt.alpha -= 0.07f * step
                if (bolt.alpha <= 0f) {
                    it.remove()
                }
            }
        }

        // 14. Screen Flash decay
        if (_uiState.value.screenFlashAlpha > 0f) {
            val nextFlash = (_uiState.value.screenFlashAlpha - 0.05f * step).coerceAtLeast(0f)
            _uiState.update { it.copy(screenFlashAlpha = nextFlash) }
        }
    }

    private fun spawnBalloon() {
        triggerNextFormation()
    }

    private fun triggerNextFormation() {
        val mode = _uiState.value.gameMode
        val lvl = _uiState.value.currentLevel
        val recipe = if (mode == GameMode.CAMPAIGN && lvl > 0) StageRecipes.getRecipe(lvl) else null

        val formation: SpawnFormation = if (recipe != null) {
            val allowed = recipe.allowedFormations
            if (allowed.contains(SpawnFormation.GOLD_RUSH) && Random.nextFloat() < recipe.goldRushChance) {
                SpawnFormation.GOLD_RUSH
            } else {
                // Pass 30 (audit m3): shuffled pick with a
                // no-immediate-repeat rule (mirrors the ZEN / endless
                // branches below) instead of fixed cycling through
                // allowedFormations in recipe order, which made every
                // stage's formation sequence predictable. GOLD_RUSH
                // handling above is unchanged.
                var pick = allowed.random()
                if (allowed.size > 1 && pick == lastCampaignFormation) {
                    pick = allowed[(allowed.indexOf(pick) + 1) % allowed.size]
                }
                lastCampaignFormation = pick
                pick
            }
        } else if (mode == GameMode.ZEN) {
            val options = listOf(SpawnFormation.CLUSTER, SpawnFormation.STREAM, SpawnFormation.RING, SpawnFormation.MIXED_RAIN)
            var pick = options.random()
            if (pick == lastRandomFormation) {
                pick = options[(options.indexOf(pick) + 1) % options.size]
            }
            lastRandomFormation = pick
            pick
        } else {
            val unlockedBombsInCampaign = _uiState.value.completedLevels.containsKey(4) ||
                (_uiState.value.completedLevels.keys.maxOrNull() ?: 0) >= 4
            val options = buildList {
                add(SpawnFormation.CLUSTER)
                add(SpawnFormation.STREAM)
                add(SpawnFormation.RING)
                // Pass 69: Arcade always gets bomb waves. Bombs are its
                // ONLY lose condition (misses are free, there is no
                // timer), so gating BOMB_DODGE behind campaign level 4
                // made Arcade literally unterminable for a new player —
                // no bombs ever spawned, the run could never game-over,
                // and the mode card's "Bomb waves" chip was false.
                // Classic/Time Rush keep the campaign gate (their runs
                // end via lives/timer either way); the one-time bomb
                // coach still teaches the rule on first spawn.
                if (unlockedBombsInCampaign || mode == GameMode.ARCADE) add(SpawnFormation.BOMB_DODGE)
                add(SpawnFormation.MIXED_RAIN)
                add(SpawnFormation.GOLD_RUSH)
            }
            var pick = options.random()
            if (options.size > 1 && pick == lastRandomFormation) {
                pick = options[(options.indexOf(pick) + 1) % options.size]
            }
            lastRandomFormation = pick
            pick
        }

        scheduleFormation(formation, recipe)
    }

    /**
     * Pass 18: pick a formation centre as a ratio of canvas width, biased
     * away from the previous formation's lane. Playtest showed formations
     * stacking in one spot (tight overlapping clumps) while other parts of
     * the field stayed empty for long stretches.
     */
    private fun pickFormationCenterRatio(minRatio: Float, maxRatio: Float): Float {
        var r = minRatio + Random.nextFloat() * (maxRatio - minRatio)
        if (lastFormationCenterRatio >= 0f && kotlin.math.abs(r - lastFormationCenterRatio) < 0.18f) {
            r = (1f - r).coerceIn(minRatio, maxRatio)
        }
        lastFormationCenterRatio = r
        return r
    }

    private fun scheduleFormation(formation: SpawnFormation, recipe: StageRecipe?) {
        val skin = equippedBalloonSkin()
        when (formation) {
            SpawnFormation.CLUSTER -> {
                // CLUSTER: 6–8 balloons of one colour in a loose bunch
                // Pass 30 (audit m1): the comment said 5–7; the code has
                // always spawned Random.nextInt(6, 9) = 6–8. Comment fixed
                // to match the code (behaviour unchanged).
                val count = Random.nextInt(6, 9)
                val (clusterColor, clusterIsFocus) = pickBalloonColorAndFocus(
                    type = BalloonType.STANDARD,
                    skin = skin,
                    recipe = recipe,
                    focusBias = 0.85f
                )
                val cx = canvasWidth * pickFormationCenterRatio(0.15f, 0.85f)
                val cy = canvasHeight + radiusBase() + 30f
                val clusterSpeed = computeBaseSpeed(BalloonType.STANDARD)
                // Pass 18: spread the bunch by balloon size — the old fixed
                // 150x130px box was smaller than two balloon diameters, so
                // cluster balloons spawned stacked on top of each other.
                // Pass 20: horizontal spread widened again (3.4x -> 4.8x of
                // balloon radius) — clusters still read as one tight bunch
                // in the middle with the field's outer thirds empty.
                val spreadR = radiusBase()

                synchronized(pendingSpawns) {
                    for (i in 0 until count) {
                        val ox = (Random.nextFloat() - 0.5f) * spreadR * 4.8f
                        val oy = (Random.nextFloat() - 0.5f) * spreadR * 2.4f
                        val r = computeBalloonRadius(BalloonType.STANDARD)
                        pendingSpawns.add(
                            PendingSpawn(
                                delayRemaining = i * 0.06f,
                                x = (cx + ox).coerceIn(r + 15f, canvasWidth - r - 15f),
                                y = cy + oy,
                                radius = r,
                                vy = clusterSpeed * (0.94f + Random.nextFloat() * 0.12f),
                                type = BalloonType.STANDARD,
                                color = clusterColor,
                                shapeStyle = skin.faceStyles.random(),
                                isFocusTarget = clusterIsFocus
                            )
                        )
                    }
                }
            }
            SpawnFormation.STREAM -> {
                // STREAM: 6–8 balloons along a diagonal, released in quick sequence
                val count = Random.nextInt(7, 10)
                val goRight = Random.nextBoolean()
                // Pass 20: the diagonal now runs ~8% -> ~92% of the field
                // (was 16% -> 84%), so streams stop reading as one tight
                // central chain with empty sides.
                val startX = if (goRight) canvasWidth * 0.08f else canvasWidth * 0.92f
                val dx = if (goRight) (canvasWidth * 0.84f / count) else (-canvasWidth * 0.84f / count)
                val streamSpeed = computeBaseSpeed(BalloonType.STANDARD)

                synchronized(pendingSpawns) {
                    for (i in 0 until count) {
                        val type = pickBalloonType(recipe)
                        val (color, isFocus) = pickBalloonColorAndFocus(type, skin, recipe)
                        val r = computeBalloonRadius(type)
                        val maxHp = computeBalloonHp(type)
                        val speed = if (type == BalloonType.MEGA_BOSS) computeBaseSpeed(type) else streamSpeed
                        pendingSpawns.add(
                            PendingSpawn(
                                delayRemaining = i * 0.14f,
                                x = (startX + i * dx).coerceIn(r + 15f, canvasWidth - r - 15f),
                                y = canvasHeight + r + 20f,
                                radius = r,
                                vy = speed,
                                type = type,
                                color = color,
                                shapeStyle = getBalloonShape(type, skin),
                                hp = maxHp,
                                isFocusTarget = isFocus
                            )
                        )
                        if (type == BalloonType.MEGA_BOSS) {
                            addFloatingText(canvasWidth / 2f, canvasHeight * 0.38f, "👑 BOSS! Counts as 1 pop — big score!", Color(0xFFFFD700))
                        }
                    }
                }
            }
            SpawnFormation.RING -> {
                // RING: 8 balloons in a circle drifting up together
                // Pass 18: centre range widened (was the middle 30% of the
                // width only) and lane-varied via pickFormationCenterRatio.
                val cx = canvasWidth * pickFormationCenterRatio(0.24f, 0.76f)
                val cy = canvasHeight + 115f
                val ringSpeed = computeBaseSpeed(BalloonType.STANDARD)
                // Pass 20: ring radius scales with field width (was fixed 135px)
                val targetR = (canvasWidth * 0.17f).coerceIn(125f, 175f)
                synchronized(pendingSpawns) {
                    for (i in 0 until 8) {
                        val angle = (i.toFloat() / 8f) * 6.2831853f
                        val type = pickBalloonType(recipe, allowBoss = false)
                        val (color, isFocus) = pickBalloonColorAndFocus(type, skin, recipe)
                        val r = computeBalloonRadius(type)
                        val maxHp = computeBalloonHp(type)
                        pendingSpawns.add(
                            PendingSpawn(
                                delayRemaining = 0f,
                                x = cx + 25f * kotlin.math.cos(angle),
                                y = cy + 25f * kotlin.math.sin(angle),
                                radius = r,
                                vy = ringSpeed,
                                type = type,
                                color = color,
                                shapeStyle = getBalloonShape(type, skin),
                                hp = maxHp,
                                isRingFormation = true,
                                ringAngle = angle,
                                ringCenterX = cx,
                                ringCenterY = cy,
                                ringTargetRadius = targetR,
                                isFocusTarget = isFocus
                            )
                        )
                    }
                }
            }
            SpawnFormation.BOMB_DODGE -> {
                // BOMB DODGE: 6 normal balloons arranged around 1 bomb balloon (never before stage 7 in campaign)
                val cx = canvasWidth * pickFormationCenterRatio(0.24f, 0.76f)
                val cy = canvasHeight + 120f
                val dodgeSpeed = computeBaseSpeed(BalloonType.STANDARD)
                // Pass 20: surround radius scales with field width (was fixed 125px)
                val surroundR = (canvasWidth * 0.16f).coerceIn(115f, 165f)

                // Pass 31 (review P1-18): this formation's centre bomb
                // is created directly, bypassing pickBalloonType — so
                // it also bypassed the maxBombs cap. At cap the centre
                // spawns as a normal balloon instead; the ring of six
                // around it is unchanged.
                val centerIsBomb = !isBombCapReached()
                val (centerColor, centerIsFocus) = if (centerIsBomb) {
                    Color(0xFF222226) to false
                } else {
                    pickBalloonColorAndFocus(BalloonType.STANDARD, skin, recipe)
                }
                synchronized(pendingSpawns) {
                    // Center Bomb (a normal balloon when the bomb cap is reached)
                    pendingSpawns.add(
                        PendingSpawn(
                            delayRemaining = 0f,
                            x = cx,
                            y = cy,
                            radius = computeBalloonRadius(if (centerIsBomb) BalloonType.BOMB else BalloonType.STANDARD),
                            vy = dodgeSpeed,
                            type = if (centerIsBomb) BalloonType.BOMB else BalloonType.STANDARD,
                            color = centerColor,
                            shapeStyle = if (centerIsBomb) BalloonShapeStyle.ANGRY else skin.faceStyles.random(),
                            isFocusTarget = centerIsFocus
                        )
                    )
                    // 6 normal balloons arranged around it
                    for (k in 0 until 6) {
                        val angle = (k.toFloat() / 6f) * 6.2831853f
                        val (color, isFocus) = pickBalloonColorAndFocus(BalloonType.STANDARD, skin, recipe)
                        val r = computeBalloonRadius(BalloonType.STANDARD)
                        pendingSpawns.add(
                            PendingSpawn(
                                delayRemaining = 0f,
                                x = cx + surroundR * kotlin.math.cos(angle),
                                y = cy + surroundR * kotlin.math.sin(angle),
                                radius = r,
                                vy = dodgeSpeed,
                                type = BalloonType.STANDARD,
                                color = color,
                                shapeStyle = skin.faceStyles.random(),
                                isFocusTarget = isFocus
                            )
                        )
                    }
                }
            }
            SpawnFormation.GOLD_RUSH -> {
                // GOLD RUSH: a short burst of 4–6 golden balloons (rare, celebratory)
                val count = Random.nextInt(5, 8)
                val cx = canvasWidth * pickFormationCenterRatio(0.25f, 0.75f)
                val cy = canvasHeight + 90f
                val goldSpeed = computeBaseSpeed(BalloonType.GOLDEN)
                // Pass 18: spread scaled to balloon size (was a fixed
                // 180x120px box, smaller than two balloon diameters).
                val spreadR = radiusBase()

                synchronized(pendingSpawns) {
                    for (i in 0 until count) {
                        val ox = (Random.nextFloat() - 0.5f) * spreadR * 4.4f
                        val oy = (Random.nextFloat() - 0.5f) * spreadR * 2.2f
                        val r = computeBalloonRadius(BalloonType.GOLDEN)
                        pendingSpawns.add(
                            PendingSpawn(
                                delayRemaining = i * 0.08f,
                                x = (cx + ox).coerceIn(r + 20f, canvasWidth - r - 20f),
                                y = cy + oy,
                                radius = r,
                                vy = goldSpeed * (0.94f + Random.nextFloat() * 0.12f),
                                type = BalloonType.GOLDEN,
                                color = Color(0xFFFFD700),
                                // Pass 20: gold balloons cycle faces —
                                // a whole rush of identical STAR_SHAPE
                                // balloons read as a copy-paste error.
                                shapeStyle = variedSpecialShape(),
                                isGoldRush = true
                            )
                        )
                    }
                }
            }
            SpawnFormation.MIXED_RAIN -> {
                // MIXED RAIN: standard single balloon (used sparingly as filler between patterns)
                scheduleSingleBalloon(recipe, skin)
            }
        }
    }

    private fun computeBalloonHp(type: BalloonType): Int = when (type) {
        // Difficulty pass: boss HP starts at 10 on L10, +2 per zone capped at 28 (L10=10, L20=12, L30=14)
        BalloonType.MEGA_BOSS -> (8 + (_uiState.value.currentLevel / 10) * 2).coerceIn(10, 28)
        BalloonType.SHIELDED -> 2
        else -> 1
    }

    private fun scheduleSingleBalloon(recipe: StageRecipe?, skin: BalloonSkin) {
        val type = pickBalloonType(recipe)
        val radius = computeBalloonRadius(type)
        val x = radius + Random.nextFloat() * (canvasWidth - radius * 2).coerceAtLeast(100f)
        val y = canvasHeight + radius + 15f
        val vy = computeBaseSpeed(type)
        val (color, isFocus) = pickBalloonColorAndFocus(type, skin, recipe)
        val shape = getBalloonShape(type, skin)
        val maxHp = computeBalloonHp(type)
        synchronized(pendingSpawns) {
            pendingSpawns.add(
                PendingSpawn(
                    delayRemaining = 0f,
                    x = x,
                    y = y,
                    radius = radius,
                    vy = vy,
                    type = type,
                    color = color,
                    shapeStyle = shape,
                    hp = maxHp,
                    isFocusTarget = isFocus
                )
            )
        }
        if (type == BalloonType.MEGA_BOSS) {
            // Pass 31 (review P0-9): first-encounter explainer — the
            // boss takes many taps but counts as only 1 pop toward the
            // target, so a new player shouldn't burn the stage's clock
            // on it unknowingly; its payoff is the big score.
            addFloatingText(canvasWidth / 2f, canvasHeight * 0.38f, "👑 BOSS! Counts as 1 pop — big score!", Color(0xFFFFD700))
        }
    }

    private fun radiusBase(): Float {
        val mode = _uiState.value.gameMode
        val lvl = _uiState.value.currentLevel
        val isEarlyStage = mode == GameMode.CAMPAIGN && lvl in 1..2
        return if (isEarlyStage) (68f + Random.nextFloat() * 20f) else (56f + Random.nextFloat() * 24f)
    }

    private fun computeBalloonRadius(type: BalloonType): Float {
        val baseR = radiusBase()
        return if (type == BalloonType.MEGA_BOSS) baseR * 1.6f else baseR
    }

    private fun computeBaseSpeed(type: BalloonType): Float {
        val mode = _uiState.value.gameMode
        val lvl = _uiState.value.currentLevel
        val rawSpeed = when {
            type == BalloonType.MEGA_BOSS -> 2.4f
            type == BalloonType.FAST_ROCKET -> 7.0f + Random.nextFloat() * 2.5f
            mode == GameMode.TIME_RUSH -> 6.2f + Random.nextFloat() * 3.0f
            mode == GameMode.ARCADE -> 5.5f + Random.nextFloat() * 3.0f
            mode == GameMode.ZEN -> 2.6f + Random.nextFloat() * 1.5f
            mode == GameMode.CLASSIC -> 4.2f + Random.nextFloat() * 2.4f
            else -> 4.2f + (lvl * 0.05f).coerceAtMost(4.5f) + Random.nextFloat() * 2.4f
        }
        return when {
            mode == GameMode.CAMPAIGN && lvl in 1..2 -> rawSpeed * 0.70f
            mode == GameMode.CAMPAIGN && lvl in 3..30 -> rawSpeed * 0.82f
            else -> rawSpeed
        }
    }

    /**
     * Pass 31 (review P1-18): CampaignLevel.maxBombs was computed for
     * all 200 levels but read nowhere — bomb pressure was governed
     * only by spawn weights. It is now a hard cap on SIMULTANEOUS
     * bombs in campaign stages: live + queued bombs are counted, and
     * once the cap is reached no new bomb spawns until one leaves the
     * field. Non-campaign modes are uncapped (their levels have no
     * CampaignLevel row semantics).
     */
    private fun isBombCapReached(): Boolean {
        if (_uiState.value.gameMode != GameMode.CAMPAIGN) return false
        val lvl = _uiState.value.currentLevel
        val cap = GameConstants.CAMPAIGN_LEVELS.getOrNull(lvl - 1)?.maxBombs ?: return false
        if (cap <= 0) return true
        val liveBombs = synchronized(balloons) { balloons.count { it.type == BalloonType.BOMB && !it.popped } }
        val queuedBombs = synchronized(pendingSpawns) { pendingSpawns.count { it.type == BalloonType.BOMB } }
        return liveBombs + queuedBombs >= cap
    }

    private fun pickBalloonType(recipe: StageRecipe?, allowBoss: Boolean = true): BalloonType {
        val mode = _uiState.value.gameMode
        val lvl = _uiState.value.currentLevel

        val isBossLevel = allowBoss && mode == GameMode.CAMPAIGN && lvl > 0 && (lvl % 10 == 0)
        val bossAlreadyActive = bossSpawnedThisStage
            || synchronized(balloons) { balloons.any { it.type == BalloonType.MEGA_BOSS && !it.popped } }
            || synchronized(pendingSpawns) { pendingSpawns.any { it.type == BalloonType.MEGA_BOSS } }
        if (isBossLevel && !bossAlreadyActive && (balloons.size <= 2 || Random.nextInt(100) < 50)) {
            bossSpawnedThisStage = true
            return BalloonType.MEGA_BOSS
        }

        if (mode == GameMode.ZEN) {
            val nonBombs = listOf(
                BalloonType.STANDARD, BalloonType.GOLDEN, BalloonType.RAINBOW,
                BalloonType.FREEZE, BalloonType.MULTIPLIER, BalloonType.MYSTERY_GIFT,
                BalloonType.GOLDEN_PIGGY
            )
            return nonBombs.random()
        }

        if (recipe == null) {
            // Pass 30 (audit m4): endless used to spawn ONLY STANDARD
            // (70%) / GOLDEN (30%) — no specials ever. A 12% special
            // slice (FREEZE / HEART / MULTIPLIER / SPLITTER, weighted by
            // BalloonType.weight via the same roulette as the Pass 29 M7
            // fix) keeps endless varied; STANDARD / GOLDEN keep roughly
            // their old proportions of the remainder (~62% / ~26%).
            val roll = Random.nextInt(100)
            return when {
                roll < 12 -> {
                    val specials = listOf(
                        BalloonType.FREEZE, BalloonType.HEART,
                        BalloonType.MULTIPLIER, BalloonType.SPLITTER
                    )
                    val totalWeight = specials.sumOf { it.weight }
                    if (totalWeight <= 0) {
                        specials.random()
                    } else {
                        var rollW = Random.nextInt(totalWeight)
                        var picked = specials.last()
                        for (type in specials) {
                            rollW -= type.weight
                            if (rollW < 0) {
                                picked = type
                                break
                            }
                        }
                        picked
                    }
                }
                roll < 74 -> BalloonType.STANDARD
                else -> BalloonType.GOLDEN
            }
        }

        // Pass 9: Bomb Survival elevated bomb spawn rate
        // Pass 31 (review P1-18): flat rate cut 28% -> 20%, and the
        // maxBombs simultaneous cap applies here too — at 28% with no
        // cap, three stray taps (a lost run) were always on screen.
        if (recipe.objectiveType == StageObjectiveType.BOMB_SURVIVAL) {
            if (Random.nextFloat() < 0.20f && !isBombCapReached()) {
                return BalloonType.BOMB
            }
        }

        val roll = Random.nextFloat()
        if (roll >= recipe.specialChance || recipe.unlockedBalloonTypes.size <= 1) {
            return BalloonType.STANDARD
        }

        // Pass 31 (review P1-18/P1-19): two spawn-pool exclusions —
        // BOMB drops out once the level's simultaneous-bomb cap is
        // reached, and SHIELDED drops out on Colour Focus stages: a
        // 2-tap balloon whose grey body can never count toward the
        // colour target only ate the player's time and miss budget.
        val bombCapped = isBombCapReached()
        val availableSpecials = recipe.unlockedBalloonTypes.filter {
            it != BalloonType.STANDARD && it != BalloonType.MEGA_BOSS &&
                !(bombCapped && it == BalloonType.BOMB) &&
                !(recipe.objectiveType == StageObjectiveType.COLOUR_FOCUS && it == BalloonType.SHIELDED)
        }
        // Pass 29 (audit M7): pick among the unlocked specials weighted by
        // BalloonType.weight (the designed distribution: HEART 3, FREEZE 4,
        // BOMB 10, ...) instead of uniformly — a uniform pick made a BOMB
        // exactly as likely as a HEART once specials unlocked.
        return if (availableSpecials.isNotEmpty()) {
            val totalWeight = availableSpecials.sumOf { it.weight }
            if (totalWeight <= 0) {
                availableSpecials.random()
            } else {
                var rollW = Random.nextInt(totalWeight)
                var picked = availableSpecials.last()
                for (type in availableSpecials) {
                    rollW -= type.weight
                    if (rollW < 0) {
                        picked = type
                        break
                    }
                }
                picked
            }
        } else BalloonType.STANDARD
    }

    /**
     * Difficulty pass (item 18): returns both the spawn color and whether this balloon
     * is an explicitly assigned Colour Focus target, so scoring and escape-miss rules
     * never depend on brittle RGB-distance checks against arbitrary skin palettes.
     */
    private fun pickBalloonColorAndFocus(
        type: BalloonType,
        skin: BalloonSkin,
        recipe: StageRecipe? = null,
        focusBias: Float = 0.75f
    ): Pair<Color, Boolean> {
        if (type == BalloonType.STANDARD &&
            recipe != null &&
            recipe.objectiveType == StageObjectiveType.COLOUR_FOCUS &&
            recipe.focusColors.isNotEmpty()
        ) {
            return if (Random.nextFloat() < focusBias) {
                recipe.focusColors.random() to true
            } else {
                val nonFocusPalette = skin.palette.filter { !StageRecipes.isFocusColorMatch(it, recipe.focusColors) }
                val fallback = listOf(Color(0xFF43A047), Color(0xFFFDD835), Color(0xFFAB47BC))
                (if (nonFocusPalette.isNotEmpty()) nonFocusPalette else fallback).random() to false
            }
        }
        return getBalloonColor(type, skin, recipe) to false
    }

    private fun getBalloonColor(type: BalloonType, skin: BalloonSkin, recipe: StageRecipe? = null): Color {
        return when (type) {
            BalloonType.GOLDEN -> Color(0xFFFFD700)
            BalloonType.BOMB -> Color(0xFF222226)
            BalloonType.FREEZE -> Color(0xFF38BDF8)
            BalloonType.HEART -> Color(0xFFE5484D)
            BalloonType.MULTIPLIER -> Color(0xFFFFB703)
            BalloonType.RAINBOW -> Color(0xFF7C4DBD)
            BalloonType.FAST_ROCKET -> Color(0xFFFF0055)
            BalloonType.SPLITTER -> Color(0xFF2F6DB3)
            BalloonType.SHIELDED -> Color(0xFF94A3B8)
            BalloonType.MYSTERY_GIFT -> Color(0xFFEC4899)
            BalloonType.GHOST_PHANTOM -> Color(0xFFE2E8F0)
            BalloonType.GOLDEN_PIGGY -> Color(0xFFF59E0B)
            BalloonType.ELECTRIC_STORM -> Color(0xFF38BDF8)
            BalloonType.MEGA_BOSS -> Color(0xFF7C3AED)
            else -> {
                // Pass 9: Colour Focus stages bias 75% of standard balloon spawns to the focus colors
                if (recipe != null && recipe.objectiveType == StageObjectiveType.COLOUR_FOCUS && recipe.focusColors.isNotEmpty()) {
                    if (Random.nextFloat() < 0.75f) {
                        recipe.focusColors.random()
                    } else {
                        skin.palette.random()
                    }
                } else {
                    skin.palette.random()
                }
            }
        }
    }

    /**
     * Pass 20: cycle through the face pool for special balloons so
     * consecutive spawns never repeat one face — GOLDEN / MULTIPLIER used
     * to be hard-wired to STAR_SHAPE, producing long runs of identical
     * yellow stars. Colour still identifies the type; the face varies.
     */
    private fun variedSpecialShape(): BalloonShapeStyle {
        val pool = listOf(
            BalloonShapeStyle.STAR_SHAPE,
            BalloonShapeStyle.SMILEY,
            BalloonShapeStyle.COOL,
            BalloonShapeStyle.FUNNY,
            BalloonShapeStyle.CAT_FACE,
            BalloonShapeStyle.SHOCKED
        )
        specialShapeCycle = (specialShapeCycle + 1) % pool.size
        return pool[specialShapeCycle]
    }

    private fun getBalloonShape(type: BalloonType, skin: BalloonSkin): BalloonShapeStyle {
        return when (type) {
            BalloonType.BOMB -> BalloonShapeStyle.ANGRY
            BalloonType.GOLDEN, BalloonType.GOLDEN_PIGGY -> variedSpecialShape()
            BalloonType.HEART -> BalloonShapeStyle.HEART_SHAPE
            BalloonType.FREEZE -> BalloonShapeStyle.SHOCKED
            BalloonType.MULTIPLIER -> variedSpecialShape()
            BalloonType.RAINBOW -> listOf(BalloonShapeStyle.COOL, BalloonShapeStyle.FUNNY, BalloonShapeStyle.CAT_FACE).random()
            BalloonType.MEGA_BOSS -> BalloonShapeStyle.ANGRY
            else -> skin.faceStyles.random()
        }
    }

    fun handlePointerInput(x: Float, y: Float, isTap: Boolean = false) {
        if (_uiState.value.gameState != GameState.PLAYING) return

        val hammer = GameConstants.SHOP_HAMMERS.find { it.id == _uiState.value.equippedHammerId }
            ?: GameConstants.SHOP_HAMMERS.first()

        val isHammerSlideActive = _uiState.value.isHammerSlideActive && hammerSlideTimeRemaining > 0f

        if (isTap) {
            // TAP ONLY ACTION: Hammer strike at tap location
            // Pass 30 (audit m1): the lastHammerTapTime write is gone —
            // the field was written on every tap and never read anywhere.
            sound.playHammerSmash(hammer.tier)
            synchronized(hammerStrikes) {
                if (hammerStrikes.size < 6) {
                    hammerStrikes.add(
                        HammerStrikeEffect(
                            id = ++hammerEffectCounter,
                            x = x,
                            y = y,
                            progress = 0f,
                            hammerSkin = hammer
                        )
                    )
                }
            }
            val sparkMultiplier = when (_uiState.value.graphicsQuality) {
                "ULTRA" -> 16
                "BATTERY_SAVER" -> 5
                else -> 10
            }
            val equippedFlame = GameConstants.SHOP_FLAMES.find { it.id == _uiState.value.equippedFlameId }
                ?: GameConstants.SHOP_FLAMES.first()

            createSparks(x, y, hammer.sparkColor, count = sparkMultiplier + hammer.tier * 2)
            createSparks(x, y, equippedFlame.primaryColor, count = 4)

            // Hit detection for tap strike
            val wideAssistBonus = if (_uiState.value.isWideAssistEnabled) 20f else 0f
            val hitRadius = 26f + (hammer.tier * 4f) + wideAssistBonus

            synchronized(balloons) {
                for (i in balloons.indices.reversed()) {
                    val b = balloons.getOrNull(i) ?: continue
                    if (b.popped) continue

                    val dist = hypot(x - b.x, y - b.y)
                    val effectiveRadius = if (b.type == BalloonType.BOMB) b.radius else b.radius + hitRadius
                    if (dist <= effectiveRadius) {
                        popBalloon(b)
                    }
                }
            }
        } else {
            // Pass 28 (audit B3): the magnetic pull runs FIRST, independent
            // of the Hammer Slide gate below — it used to sit behind that
            // gate's early return, so Magnet on its own did literally
            // nothing when the player slid a finger.
            if (_uiState.value.equippedSkillId == "skill_magnet" && _uiState.value.isSkillActive) {
                synchronized(balloons) {
                    for (b in balloons) {
                        if (b.type == BalloonType.GOLDEN || b.type == BalloonType.RAINBOW || b.type == BalloonType.MULTIPLIER) {
                            b.x += (x - b.x) * 0.08f
                            b.y += (y - b.y) * 0.08f
                        }
                    }
                }
            }

            // SLIDING / DRAGGING ACTION (!isTap):
            // The hammer ONLY works on tap option, NOT sliding!
            // Sliding is strictly restricted unless the 5-second Hammer Slide skill is ACTIVE!
            if (!isHammerSlideActive) {
                return // Ignore sliding gesture! No trail, no popping balloons!
            }

            // Hammer Slide Skill IS ACTIVE: slide hammer across the screen for 5s!
            synchronized(swipeTrail) {
                if (swipeTrail.size < 35) {
                    swipeTrail.add(BladeTrailPoint(x, y, 1.0f, hammer.sparkColor))
                }
            }

            // Hit Detection along sliding trail during active Hammer Slide
            val wideAssistBonus = if (_uiState.value.isWideAssistEnabled) 20f else 0f
            val slideHitRadius = 30f + (hammer.tier * 5f) + wideAssistBonus

            synchronized(balloons) {
                for (i in balloons.indices.reversed()) {
                    val b = balloons.getOrNull(i) ?: continue
                    if (b.popped) continue

                    val dist = hypot(x - b.x, y - b.y)
                    val effectiveRadius = if (b.type == BalloonType.BOMB) b.radius else b.radius + slideHitRadius
                    if (dist <= effectiveRadius) {
                        popBalloon(b)
                        createSparks(x, y, hammer.sparkColor, count = 4)
                    }
                }
            }
        }
    }

    fun popBalloon(b: Balloon) {
        // Pass 61: terminal-state guard at the pop entry point. The tap /
        // hammer-slide loops in handlePointerInput keep iterating every
        // balloon inside the radius after the first pop ends the stage
        // (stageClear / gameOver) — applyScoreAndPop already refused to
        // score those late pops (Pass 28 B1), but everything before it
        // still ran: a bomb in the same tap cost a life AFTER the stage
        // was cleared, GOLDEN / MYSTERY_GIFT / crit still paid coins and
        // gems after game over, HEART still granted a life, and a boss
        // hit still added +50 score. Both call sites are inside
        // handlePointerInput, which only enters while PLAYING, so a
        // non-PLAYING state here always means the stage just ended
        // mid-loop and this pop must not happen.
        if (_uiState.value.gameState != GameState.PLAYING) return

        if (b.hp > 1) {
            b.hp -= 1
            b.squashTimer = 0.15f
            sound.playShieldHit()
            triggerVibration(35L)
            if (b.type == BalloonType.MEGA_BOSS) {
                currentScreenShake = 16f
                val damageText = "BOSS -1 HP! 👑 (${b.hp}/${b.maxHp})"
                addFloatingText(b.x, b.y - 25f, damageText, Color(0xFFFFD700))
                createParticleBurst(b.x, b.y, Color(0xFFFFD700), count = 8)
                // Pass 25: a boss HIT is not a pop. This branch used to add
                // +1 to poppedCount per hit — with 15-45 HP that handed the
                // player up to roughly a third of the stage's pop goal (and
                // it was farmable every time the boss swooped back) without
                // popping a single balloon, and it never touched lifetime
                // pops, so the two counters disagreed. Score still rewards
                // the hit; only the boss's final pop (applyScoreAndPop in
                // the MEGA_BOSS branch below) counts toward the goal.
                _uiState.update { it.copy(score = it.score + 50) }
            } else {
                addFloatingText(b.x, b.y - 15f, "HIT! 🛡️", Color(0xFF38BDF8))
                createSparks(b.x, b.y, Color(0xFF4A90C4), count = 8)
            }
            return
        }

        b.popped = true
        b.squashTimer = 0.12f
        triggerSpecialBalloonShake(b.type)

        // Spawn visual pop shockwave
        synchronized(shockwaves) {
            if (shockwaves.size < 8) {
                shockwaves.add(
                    PopShockwave(
                        x = b.x,
                        y = b.y,
                        radius = 12f,
                        maxRadius = b.radius * 2.2f,
                        color = b.color
                    )
                )
            }
        }

        // Pass 27: a bomb is a mistake, not a pop — handle it here and
        // return BEFORE the combo/praise/crit section below. That section
        // used to run for bombs too, so popping a bomb could fire a praise
        // banner ("Great! 🔥"), a "COMBO Nx!" callout, candy praise, and
        // even a crit +5🪙 roll, while the combo itself survived the blast
        // (the next pop inside 750ms continued the old streak). A bomb now
        // breaks the combo like a miss does, banks no energy, and pays no
        // reward; only the life loss (never in ZEN), hit-stop, shake and
        // burst remain.
        if (b.type == BalloonType.BOMB) {
            sound.playBomb()
            // Pass 8 juice: a bomb detonation earns a beat of hit-stop.
            hitStopRemaining = 0.06f
            stageBombTapCount++
            internalSkillEnergy = (internalSkillEnergy - 20f).coerceAtLeast(0f)
            lastPopTime = 0L
            val burstCount = when (_uiState.value.graphicsQuality) {
                "ULTRA" -> 16
                "BATTERY_SAVER" -> 6
                else -> 10
            }
            createExplosionBurst(b.x, b.y, b.color, b.type, b.radius, count = burstCount)
            val currentState = _uiState.value
            val isEarlyStageFirstBombWarning = currentState.gameMode == GameMode.CAMPAIGN &&
                currentState.currentLevel in 4..9 &&
                stageBombTapCount == 1
            when {
                currentState.gameMode == GameMode.ZEN -> {
                    addFloatingText(b.x, b.y, "BOMB!", Color(0xFFFF5C8A))
                    _uiState.update { it.copy(combo = 0, skillEnergy = internalSkillEnergy) }
                }
                currentState.gameMode == GameMode.TIME_RUSH -> {
                    addFloatingText(b.x, b.y, "BOMB! -20 PTS", Color(0xFFFF5C8A))
                    _uiState.update {
                        it.copy(
                            score = (it.score - 20).coerceAtLeast(0),
                            combo = 0,
                            skillEnergy = internalSkillEnergy,
                            bombHitTrigger = it.bombHitTrigger + 1
                        )
                    }
                }
                isEarlyStageFirstBombWarning -> {
                    addFloatingText(b.x, b.y, "CAREFUL! BOMB!", Color(0xFFFFB703))
                    showBannerMessage("Watch out for bombs! Next one costs a life")
                    _uiState.update {
                        it.copy(
                            combo = 0,
                            skillEnergy = internalSkillEnergy,
                            bombHitTrigger = it.bombHitTrigger + 1
                        )
                    }
                }
                else -> {
                    addFloatingText(b.x, b.y, "BOMB!", Color(0xFFFF5C8A))
                    val remainingLives = currentState.lives - 1
                    _uiState.update {
                        it.copy(
                            lives = remainingLives,
                            combo = 0,
                            skillEnergy = internalSkillEnergy,
                            bombHitTrigger = it.bombHitTrigger + 1
                        )
                    }
                    if (remainingLives <= 0) {
                        gameOver(GameOverReason.BOMB_DETONATION)
                    }
                }
            }
            return
        }

        // Pass 74: the special-pops increment used to live here, in
        // popBalloon only — so special balloons popped by Electric
        // Storm chains, boosters and skills (all of which score via
        // applyScoreAndPop directly) never counted toward
        // quest_special_pop_10 or the specials15 daily mission, even
        // though their lifetime pops and score did. The increment now
        // lives in applyScoreAndPop, the single scoring choke point.

        val now = System.currentTimeMillis()
        var newCombo = _uiState.value.combo
        if (now - lastPopTime < 1100) {
            newCombo++
        } else {
            newCombo = 1
        }
        lastPopTime = now

        val prevCombo = _uiState.value.combo
        val praiseText = when {
            newCombo == 5 && prevCombo < 5 -> "Great!"
            newCombo == 10 && prevCombo < 10 -> "Amazing!"
            newCombo == 15 && prevCombo < 15 -> "Incredible!"
            newCombo >= 20 && newCombo % 10 == 0 && prevCombo < newCombo -> "UNSTOPPABLE!"
            else -> null
        }
        // Pass 65: praise banner + combo coach are DEFERRED until after
        // scoring (below the type when-block). Fired here, the pop that
        // CLEARS the stage stacked a praise banner/candy over the clear
        // dialog (praise sound on top of the fanfare) and queued the
        // combo coach into the NEXT stage (initGameSession never clears
        // activeCoachId, and the render gate hides it while LEVELCLEAR).
        // Mission progress below is real even on the clearing pop, so it
        // stays here.
        if (newCombo >= 8) {
            recordDailyMissionProgress("combo8", setAtLeast = 1)
        }

        // Flame Aura Critical Pop Bonus (Psychological variable ratio reward)
        val flame = GameConstants.SHOP_FLAMES.find { it.id == _uiState.value.equippedFlameId }
            ?: GameConstants.SHOP_FLAMES.first()
        // Pass 65: the crit coin flush stays BEFORE scoring on purpose —
        // published to _uiState here, the +5 is inside the balance
        // stageClear() reads, so a crit on the clearing pop is banked in
        // the stage total instead of being overwritten by it. Only the
        // celebration (sparks + floating text, frozen over the clear
        // dialog since stepFrame stops at terminal state) is deferred.
        var critLanded = false
        if (Random.nextInt(100) < flame.critPopBonusPercent) {
            critLanded = true
            val newCoins = _uiState.value.coins + 5
            repository.setCoins(newCoins)
            _uiState.update { it.copy(coins = newCoins) }
        }

        // Recharge skill energy rare & earned: requires high combos and deliberate pops!
        val prevSkillEnergy = internalSkillEnergy
        val energyGain = if (newCombo >= 8) 1.0f else if (newCombo >= 4) 0.5f else 0.25f
        internalSkillEnergy = (internalSkillEnergy + energyGain).coerceAtMost(100f)
        // Pass 65: deferred with the other celebrations below — a skill
        // coach queued by the clearing pop would open over the next stage.
        val skillCoachDue = prevSkillEnergy < 99f && internalSkillEnergy >= 99f

        val newMaxCombo = maxOf(_uiState.value.maxCombo, newCombo)
        val multMultiplier = if (_uiState.value.isMultiplierActive) 2 else 1
        val comboMult = min(newCombo, 5) * multMultiplier

        when (b.type) {
            // Pass 27: BOMB is handled by the early return before the combo
            // section above — it must never reach the pop scoring below.
            BalloonType.FREEZE -> {
                sound.playFreeze()
                freezeTimeRemaining = maxOf(freezeTimeRemaining, 4.0f) // Pass 60: never shorten
                _uiState.update { it.copy(isFreezeActive = true) }
                addFloatingText(b.x, b.y, "FREEZE! ❄️", Color(0xFF38BDF8))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.MULTIPLIER -> {
                sound.playMultiplierPop()
                multiplierTimeRemaining = maxOf(multiplierTimeRemaining, 5.0f) // Pass 60: never shorten
                _uiState.update { it.copy(isMultiplierActive = true) }
                addFloatingText(b.x, b.y, "2X BONUS! ⭐", Color(0xFFFFD700))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.HEART -> {
                sound.playHeartPop()
                val currentLives = _uiState.value.lives
                if (currentLives < 3) {
                    _uiState.update { it.copy(lives = currentLives + 1) }
                    addFloatingText(b.x, b.y, "+1 LIFE ❤️", Color(0xFFFF5C8A))
                } else {
                    // Pass 27: show the true earned points (10 x combo),
                    // like the standard pop text does.
                    addFloatingText(b.x, b.y, "+${b.type.points * comboMult} ❤️", Color(0xFFFF5C8A))
                }
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.GOLDEN -> {
                sound.playGoldenPop()
                val addedCoins = 5
                val newCoins = _uiState.value.coins + addedCoins
                repository.setCoins(newCoins)
                // Pass 37: publish the award to _uiState — applyScoreAndPop
                // copies score, not coins, so without this the HUD stays
                // stale and a second special pop recomputes from stale
                // coins and overwrites this award in prefs.
                _uiState.update { it.copy(coins = newCoins) }
                // Pass 27: the popup used to claim a flat +50 even when the
                // combo/multiplier paid up to 5x that. Show the true points.
                addFloatingText(b.x, b.y, "+${b.type.points * comboMult} ⭐ +5🪙", Color(0xFFFFD700))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.RAINBOW -> {
                sound.playRainbowPop()
                val newCoins = _uiState.value.coins + 2
                repository.setCoins(newCoins)
                // Pass 37: publish the award to _uiState (see GOLDEN).
                _uiState.update { it.copy(coins = newCoins) }
                // Pass 27: show the true earned points, not a flat +30.
                addFloatingText(b.x, b.y, "+${b.type.points * comboMult} 🌈 +2🪙", Color(0xFFB388FF))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.FAST_ROCKET -> {
                sound.playRocketSwoosh()
                val newCoins = _uiState.value.coins + 3
                repository.setCoins(newCoins)
                // Pass 37: publish the award to _uiState (see GOLDEN).
                _uiState.update { it.copy(coins = newCoins) }
                // Pass 27: the label said +45 but this type pays 35 points —
                // and the combo/multiplier scales it. Show the true points.
                addFloatingText(b.x, b.y, "SPEED BONUS! 🚀 +${b.type.points * comboMult}", Color(0xFFFFB703))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.SPLITTER -> {
                sound.playPop(b.radius)
                addFloatingText(b.x, b.y, "SPLIT! 🫧", Color(0xFF38BDF8))
                // Spawn 2 mini-balloons
                synchronized(balloons) {
                    if (balloons.size < 26) {
                        balloons.add(
                            Balloon(
                                id = ++balloonIdCounter,
                                x = (b.x - 30f).coerceAtLeast(40f),
                                y = b.y,
                                radius = b.radius * 0.65f,
                                vy = b.vy * 1.2f,
                                type = BalloonType.STANDARD,
                                color = b.color,
                                wobblePhase = 1f,
                                isFocusTarget = b.isFocusTarget
                            )
                        )
                        balloons.add(
                            Balloon(
                                id = ++balloonIdCounter,
                                x = (b.x + 30f).coerceAtMost(canvasWidth - 40f),
                                y = b.y,
                                radius = b.radius * 0.65f,
                                vy = b.vy * 1.2f,
                                type = BalloonType.STANDARD,
                                color = b.color,
                                wobblePhase = 4f,
                                isFocusTarget = b.isFocusTarget
                            )
                        )
                    }
                }
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.SHIELDED -> {
                sound.playShieldCrack()
                val newCoins = _uiState.value.coins + 3
                repository.setCoins(newCoins)
                // Pass 37: publish the award to _uiState (see GOLDEN).
                _uiState.update { it.copy(coins = newCoins) }
                // Pass 27: the label said +35 but this type pays 45 points —
                // and the combo/multiplier scales it. Show the true points.
                addFloatingText(b.x, b.y, "ARMOR BROKEN! 🛡️ +${b.type.points * comboMult}", Color(0xFFE2E8F0))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.MYSTERY_GIFT -> {
                sound.playMystery()
                val prizeRoll = Random.nextInt(3)
                when (prizeRoll) {
                    0 -> {
                        val newGems = _uiState.value.gems + 3
                        repository.setGems(newGems)
                        addFloatingText(b.x, b.y, "GIFT: +3 💎!", Color(0xFFEC4899))
                        _uiState.update { it.copy(gems = newGems) }
                    }
                    1 -> {
                        val newCoins = _uiState.value.coins + 25
                        repository.setCoins(newCoins)
                        addFloatingText(b.x, b.y, "GIFT: +25 🪙!", Color(0xFFFFD700))
                        _uiState.update { it.copy(coins = newCoins) }
                    }
                    else -> {
                        freezeTimeRemaining = maxOf(freezeTimeRemaining, 3.5f) // Pass 60: never shorten
                        _uiState.update { it.copy(isFreezeActive = true) }
                        addFloatingText(b.x, b.y, "GIFT: BLIZZARD! ❄️", Color(0xFF38BDF8))
                    }
                }
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.GHOST_PHANTOM -> {
                sound.playGhostChime()
                // Pass 27: show the true earned points, not a flat +40.
                addFloatingText(b.x, b.y, "GHOST POP! 👻 +${b.type.points * comboMult}", Color(0xFFE2E8F0))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.GOLDEN_PIGGY -> {
                sound.playPiggyJackpot()
                val newCoins = _uiState.value.coins + 15
                repository.setCoins(newCoins)
                // Pass 37: publish the award to _uiState (see GOLDEN).
                _uiState.update { it.copy(coins = newCoins) }
                addFloatingText(b.x, b.y, "JACKPOT! 🐷 +15🪙", Color(0xFFF59E0B))
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            BalloonType.ELECTRIC_STORM -> {
                sound.playZap()
                createLightningBolt(startX = b.x, startY = 0f, endX = b.x, endY = b.y)
                addFloatingText(b.x, b.y, "THUNDER ZAP! ⚡", Color(0xFF38BDF8))
                // Pass 62: score the tapped balloon FIRST, then chain.
                // The chain used to score first and this balloon last —
                // when a chained pop reached the stage target,
                // applyScoreAndPop's terminal guard (Pass 28 B1) then
                // refused this balloon entirely: the pop the player
                // actually tapped earned no score and did not count,
                // while balloons they never touched did. Scoring b
                // first keeps totals identical when the stage stays
                // live (same points, same final combo), and if b itself
                // clears the stage the chain simply does not run —
                // the same terminal rule Pass 61 set for tap loops.
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
                var chainCombo = newCombo
                var chainMaxCombo = newMaxCombo
                synchronized(balloons) {
                    for (other in balloons) {
                        // Pass 62: stop chaining the moment a chained pop
                        // ends the stage — remaining balloons used to be
                        // marked popped (vanishing unscored behind the
                        // clear dialog) even though applyScoreAndPop
                        // refused to count them.
                        if (_uiState.value.gameState != GameState.PLAYING) break
                        if (!other.popped && other != b && hypot(other.x - b.x, other.y - b.y) <= 280f) {
                            if (other.type != BalloonType.BOMB && other.type != BalloonType.MEGA_BOSS) {
                                other.popped = true
                                createLightningBolt(startX = b.x, startY = b.y, endX = other.x, endY = other.y)
                                createParticleBurst(other.x, other.y, other.color, 8)
                                chainCombo++
                                if (chainCombo > chainMaxCombo) chainMaxCombo = chainCombo
                                applyScoreAndPop(other, comboMult, chainCombo, chainMaxCombo)
                            }
                        }
                    }
                }
            }
            BalloonType.MEGA_BOSS -> {
                sound.playMegaBossDefeat()
                val newCoins = _uiState.value.coins + 30
                val newGems = _uiState.value.gems + 5
                // Pass 62: both legs of the boss reward in one editor
                // (grantClaimReward, Pass 57) — separate setCoins /
                // setGems flushes meant a kill between them kept the
                // +30 coins and silently ate the +5 gems.
                repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {}
                // Pass 27: show the true earned points, not a flat +500.
                addFloatingText(b.x, b.y, "BOSS DEFEATED! 👑 +${b.type.points * comboMult}", Color(0xFFFFD700))
                _uiState.update { it.copy(coins = newCoins, gems = newGems) }
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
            else -> {
                sound.playBalloonPop(b.type, b.radius)
                val pts = b.type.points * comboMult
                // Pass 6: score pops are white — balloon colours include dark
                // navy/purple skin palettes that rendered near-black.
                addFloatingText(b.x, b.y, "+$pts", Color.White)
                applyScoreAndPop(b, comboMult, newCombo, newMaxCombo)
            }
        }

        // Pass 65: deferred celebrations — only while the stage is still
        // live. On the clearing pop the clear dialog + fanfare are the
        // celebration; banner/candy/combo/crit callouts fired on top of
        // it froze there (stepFrame stops at terminal state) and the
        // praise/combo sounds stacked on the fanfare. Same rule Pass 64
        // set for booster/skill mass effects, now for the direct pop.
        if (_uiState.value.gameState == GameState.PLAYING) {
            if (praiseText != null) showBannerMessage(praiseText)
            if (newCombo >= 3 && prevCombo < 3) {
                tryTriggerCoach("combo")
            }
            if (skillCoachDue) {
                tryTriggerCoach("skill")
            }
            if (critLanded) {
                createSparks(b.x, b.y, flame.primaryColor, count = 10)
                addFloatingText(b.x, b.y - 30f, "CRIT POP! +5", flame.glowColor)
            }
            if (newCombo >= 2) {
                if (_uiState.value.showComboHintBanner) {
                    _uiState.update { it.copy(showComboHintBanner = false) }
                }
                sound.playCombo(newCombo)
                addFloatingText(b.x, b.y - 20f, "COMBO ${newCombo}x!", Color(0xFFFFB703))
                when (newCombo) {
                    3 -> triggerCandyPraise("NICE!")
                    5 -> triggerCandyPraise("SWEET!")
                    8 -> triggerCandyPraise("TASTY!")
                    12 -> triggerCandyPraise("DIVINE!")
                }
            }
        }

        // Particle burst according to performance settings
        val particleCount = when (_uiState.value.graphicsQuality) {
            "ULTRA" -> 16
            "BATTERY_SAVER" -> 6
            else -> 10
        }
        createExplosionBurst(b.x, b.y, b.color, b.type, b.radius, count = particleCount)
    }

    private fun applyScoreAndPop(
        b: Balloon,
        comboMultiplier: Int,
        newCombo: Int = _uiState.value.combo,
        newMaxCombo: Int = _uiState.value.maxCombo
    ) {
        // Pass 28 (audit B1): once the stage has ended (LEVELCLEAR /
        // GAMEOVER), late batch pops must not score or count toward the
        // goal. The pop that TRIGGERS the clear still counts in full:
        // this function is entered while gameState is PLAYING, and the
        // state only changes inside stageClear() at the end of the call.
        if (_uiState.value.gameState != GameState.PLAYING) return

        val earnedScore = b.type.points * comboMultiplier
        val wasHighScoreBroken = !_uiState.value.isNewHighScoreAchieved && sessionBaselineHighScore > 0 && (_uiState.value.score + earnedScore) > sessionBaselineHighScore
        // Pass 65: the high-score celebration is deferred to after the
        // clear check at the end of this function. Fired here, a record
        // broken BY the clearing pop played the fanfare + candy praise
        // and then stageClear() immediately played the high-score
        // fanfare again over the clear dialog — two fanfares in one call
        // stack. stageClear's fanfare covers the clearing case.

        // Pass 30 (audit P4): in-memory only now — the repository buffers
        // pops and flushes to prefs on stage end / pause / background.
        repository.addLifetimePops(1)
        // Pass 74: count special pops here, not in popBalloon — every
        // scored pop passes through this function (direct tap, Electric
        // Storm chain, Thunder/Hammer/Color Bomb boosters, Shockwave
        // skill), while only direct taps pass through popBalloon.
        // Bombs never reach this function (defused separately, never
        // scored), so non-STANDARD here always means a real special.
        // The terminal-state guard above already refused late pops, so
        // a special that did not score is not counted either.
        if (b.type != BalloonType.STANDARD) {
            repository.addLifetimeSpecialPops(1)
        }

        // Pass 30 (audit P4): the high-score write used to run INSIDE the
        // _uiState.update lambda below (a prefs write + possible SHA-256
        // re-sign inside a state transaction, once per pop). updatedScore
        // is deterministic from the pre-update state, so it is computed
        // and written here instead, before the state transaction.
        val updatedScore = maxOf(0, _uiState.value.score + earnedScore)
        repository.updateLifetimeHighScore(updatedScore)

        var shouldClearStage = false
        var shouldClearCustomChallenge = false
        _uiState.update { current ->
            val isCampaign = current.gameMode == GameMode.CAMPAIGN && current.currentLevel > 0
            val isCustomChallenge = current.gameMode == GameMode.CAMPAIGN && current.currentLevel == 0
            val countsTowardGoal = if (isCampaign && current.currentObjectiveType == StageObjectiveType.COLOUR_FOCUS) {
                b.isFocusTarget
            } else {
                true
            }
            val updatedPopped = if (countsTowardGoal) maxOf(current.poppedCount + 1, current.poppedCount) else current.poppedCount
            // Pass 5 (audit L2): currentLevel > 0 keeps custom challenges
            // (CAMPAIGN mode, level 0) out of the campaign clear path.
            if (isCampaign && updatedPopped >= current.targetPops) {
                shouldClearStage = true
            } else if (isCustomChallenge && updatedPopped >= current.targetPops) {
                shouldClearCustomChallenge = true
            }
            current.copy(
                score = updatedScore,
                poppedCount = updatedPopped,
                combo = newCombo,
                maxCombo = newMaxCombo,
                skillEnergy = internalSkillEnergy,
                lifetimePops = repository.getLifetimePops(),
                // Pass 29: keep the special-pops counter fresh in state.
                lifetimeSpecialPops = repository.getLifetimeSpecialPops(),
                lifetimeHighScore = repository.getLifetimeHighScore(),
                isNewHighScoreAchieved = current.isNewHighScoreAchieved || wasHighScoreBroken
            )
        }

        // Interactive Stage 1 FTUE progression on pop
        if (isFtueStage1Active()) {
            when (_uiState.value.ftueStep) {
                0 -> {
                    // Pass 65: progression always advances; the praise
                    // only fires while live (not over the clear dialog).
                    if (!shouldClearStage && !shouldClearCustomChallenge) {
                        triggerCandyPraise("YOU DID IT!")
                    }
                    advanceFtueStep(1)
                }
                1 -> advanceFtueStep(2)
                2 -> if (_uiState.value.poppedCount >= 5) advanceFtueStep(3)
            }
        }

        // Campaign Stage / Custom Challenge Win Check
        if (shouldClearStage) {
            stageClear()
        } else if (shouldClearCustomChallenge) {
            customChallengeClear()
        } else if (wasHighScoreBroken) {
            // Pass 65: deferred high-score celebration (see above) —
            // only when this pop did not also clear the stage.
            sound.playHighScoreFanfare()
            triggerVibration(60L)
            triggerCandyPraise("NEW HIGH SCORE! 🏆")
            createSparks(b.x, b.y, Color(0xFFFFD700), count = 16)
            addFloatingText(b.x, b.y - 35f, "🏆 NEW RECORD!", Color(0xFFFFD700))
        }
    }

    private fun onMissBalloon(escapeX: Float = 150f) {
        if (_uiState.value.gameState != GameState.PLAYING || com.example.balloonpop.ads.AdMobManager.isAdShowing) return
        val currentMode = _uiState.value.gameMode
        val newMissed = _uiState.value.missedCount + 1
        val maxAllowed = _uiState.value.maxMissesAllowed
        val clampedX = escapeX.coerceIn(60f, (canvasWidth - 60f).coerceAtLeast(100f))

        if (currentMode == GameMode.CAMPAIGN) {
            sound.playMiss()
            triggerVibration(35L)
            // Pass 8 FTUE kindness: stage 1 can NOT be failed by misses —
            // the counter still ticks and warns, but reaching the limit
            // never ends the stage (it can still end on the timer).
            val isFirstStage = _uiState.value.currentLevel == 1
            currentScreenShake = if (newMissed >= maxAllowed && !isFirstStage) 26f else 16f

            if (newMissed >= maxAllowed && !isFirstStage) {
                // Pass 6: the miss that REACHES the displayed limit ends the
                // stage (was `>`, so the HUD could sit at 6/6 for ~30s with
                // the stage still alive — user's recording).
                sound.playMissWarning()
                addFloatingText(clampedX, 70f, "❌ MISS LIMIT REACHED! ($newMissed/$maxAllowed)", Color(0xFFEF4444))
                _uiState.update {
                    it.copy(
                        missedCount = newMissed,
                        combo = 0,
                        screenFlashAlpha = 0.35f
                    )
                }
                gameOver(GameOverReason.MISSED_LIMIT)
            } else {
                // Pass 6: orange warning now fires on the LAST safe miss
                // (one before the limit), since the limit miss ends the stage.
                val warningColor = if (newMissed == maxAllowed - 1) Color(0xFFF97316) else Color(0xFFFFD166)
                val text = "💨 MISSED ($newMissed/$maxAllowed)"
                addFloatingText(clampedX, 70f, text, warningColor)
                _uiState.update {
                    it.copy(
                        missedCount = newMissed,
                        combo = 0,
                        screenFlashAlpha = 0.2f
                    )
                }
            }
        } else if (currentMode == GameMode.CLASSIC) {
            val currentLives = _uiState.value.lives - 1
            sound.playMiss()
            triggerVibration(40L)
            currentScreenShake = 18f
            addFloatingText(clampedX, 70f, "💔 -1 LIFE", Color(0xFFEF4444))
            _uiState.update {
                it.copy(
                    lives = currentLives,
                    missedCount = newMissed,
                    combo = 0,
                    screenFlashAlpha = 0.25f
                )
            }
            if (currentLives <= 0) {
                gameOver(GameOverReason.LIVES_DEPLETED)
            }
        } else {
            currentScreenShake = 12f
            _uiState.update {
                it.copy(
                    missedCount = newMissed,
                    combo = 0
                )
            }
        }
    }

    private fun createShockwave(x: Float, y: Float, color: Color, maxRadius: Float = 140f) {
        synchronized(shockwaves) {
            if (shockwaves.size < 12) {
                shockwaves.add(
                    PopShockwave(
                        x = x,
                        y = y,
                        radius = 12f,
                        maxRadius = maxRadius,
                        color = color
                    )
                )
            }
        }
    }

    private fun createLightningBolt(startX: Float, startY: Float, endX: Float, endY: Float) {
        val points = mutableListOf<Pair<Float, Float>>()
        points.add(Pair(startX, startY))
        val segments = 8
        val dx = (endX - startX) / segments
        val dy = (endY - startY) / segments

        for (i in 1 until segments) {
            val jitterX = (Random.nextFloat() * 48f - 24f)
            val jitterY = (Random.nextFloat() * 16f - 8f)
            val curX = startX + dx * i + jitterX
            val curY = startY + dy * i + jitterY
            points.add(Pair(curX, curY))
        }
        points.add(Pair(endX, endY))

        // Create 1-2 branch forks
        val branches = mutableListOf<List<Pair<Float, Float>>>()
        if (points.size >= 4) {
            val forkStart = points[points.size / 2]
            val branch = mutableListOf<Pair<Float, Float>>()
            branch.add(forkStart)
            var bx = forkStart.first
            var by = forkStart.second
            for (j in 0..2) {
                bx += (Random.nextFloat() * 50f - 25f)
                by += 20f + Random.nextFloat() * 20f
                branch.add(Pair(bx, by))
            }
            branches.add(branch)
        }

        synchronized(lightningBolts) {
            if (lightningBolts.size < 16) {
                lightningBolts.add(
                    LightningBolt(
                        id = ++lightningIdCounter,
                        points = points,
                        alpha = 1.0f,
                        color = Color(0xFF2F6DB3),
                        branchPoints = branches
                    )
                )
            }
        }
    }

    fun triggerCandyPraise(text: String) {
        val now = System.currentTimeMillis()
        if (now - lastPraiseTime < 3500L) return
        lastPraiseTime = now
        sound.playPraise()
        _uiState.update { it.copy(candyPraise = text) }
        viewModelScope.launch {
            delay(900L)
            _uiState.update {
                if (it.candyPraise == text) it.copy(candyPraise = null) else it
            }
        }
    }

    fun triggerInGameBooster(booster: InGameBooster) {
        if (_uiState.value.gameState != GameState.PLAYING) return

        // 1. Cooldown check (3.5s cooldown)
        val activeCd = internalBoosterCooldowns[booster.id] ?: 0f
        if (activeCd > 0f) {
            sound.playClick()
            return
        }

        // 1b. Pass 5 (audit L14): boosters that act on on-screen balloons
        //     must not consume a charge when there is nothing to act on
        //     (e.g. Thunder with an empty screen burned the charge, played
        //     the bolt and silently did nothing).
        val needsTargets = booster == InGameBooster.THUNDER_STRIKE ||
            booster == InGameBooster.HAMMER_SMASH ||
            booster == InGameBooster.TORNADO_VORTEX ||
            booster == InGameBooster.COLOR_BOMB
        if (needsTargets) {
            val hasTargets = synchronized(balloons) {
                // Pass 51 fixed this gate for COLOR_BOMB only; Pass 60
                // matches every booster's gate to its effect filter.
                // THUNDER defuses bombs but leaves the tap-only boss, so
                // a boss-only screen burned the charge for a no-op.
                // HAMMER/TORNADO skip bombs AND the boss, so a screen of
                // only bombs/boss did the same — and HAMMER only pops
                // within 320px of centre, so targets outside the blast
                // radius also burned the charge for nothing.
                when (booster) {
                    InGameBooster.THUNDER_STRIKE ->
                        balloons.any { !it.popped && it.type != BalloonType.MEGA_BOSS }
                    InGameBooster.HAMMER_SMASH ->
                        balloons.any {
                            !it.popped && it.type != BalloonType.BOMB &&
                                it.type != BalloonType.MEGA_BOSS &&
                                hypot(it.x - canvasWidth / 2f, it.y - canvasHeight / 2f) < 320f
                        }
                    else ->
                        balloons.any { !it.popped && it.type != BalloonType.BOMB && it.type != BalloonType.MEGA_BOSS }
                }
            }
            if (!hasTargets) {
                sound.playPurchaseFail()
                _uiState.update { it.copy(bannerMessage = "No balloons on screen for ${booster.name.replace('_', ' ')}!") }
                return
            }
        }

        // 2. Persistent inventory: consume exactly ONE persisted charge.
        //    Counts live in the repository (SharedPreferences), so a charge
        //    used here is gone everywhere — and remaining charges stay fully
        //    usable in every later level; nothing is per-level any more.
        //    (The gameplay UI intercepts 0-count taps first and offers the
        //    one-tap buy dialog; this coin fallback only covers other callers.)
        val counts = _uiState.value.boosterCounts.toMutableMap()
        val currentCharges = counts[booster.id] ?: 3

        if (currentCharges > 0) {
            // Pass 5 (audit L14): if the repository refuses the consume
            // (count race), the booster must NOT fire — previously its
            // effects ran anyway, granting a free use.
            if (repository.consumeBooster(booster.id)) {
                counts[booster.id] = repository.getBoosterCount(booster.id)
            } else {
                sound.playPurchaseFail()
                return
            }
        } else {
            // Charges depleted: requires BoosterPrices.DEPLETED_USE_COIN_COST coins to activate!
            val useCost = BoosterPrices.DEPLETED_USE_COIN_COST
            if (_uiState.value.coins >= useCost) {
                val newCoins = _uiState.value.coins - useCost
                repository.setCoins(newCoins)
                _uiState.update { it.copy(coins = newCoins) }
                addFloatingText(canvasWidth / 2f, 220f, "-$useCost 🪙", Color(0xFFF59E0B))
                sound.playCoinEarn()
            } else {
                sound.playPurchaseFail()
                _uiState.update { it.copy(bannerMessage = "Need $useCost 🪙 to use ${booster.name.replace('_', ' ')}!") }
                return
            }
        }

        internalBoosterCooldowns[booster.id] = 3.5f
        stageBoosterUsesCount++
        recordDailyMissionProgress("boosters3", increment = 1)
        if (isFtueStage1Active() && _uiState.value.ftueStep == 3) {
            completeFtue()
        }
        _uiState.update {
            it.copy(
                boosterCounts = counts,
                boosterCooldowns = internalBoosterCooldowns.toMap(),
                stageBoosterUsesCount = stageBoosterUsesCount
            )
        }
        triggerVibration(45L)

        when (booster) {
            InGameBooster.THUNDER_STRIKE -> {
                sound.playThunder()
                currentScreenShake = 22f
                _uiState.update {
                    it.copy(
                        screenShake = 22f,
                        screenFlashAlpha = 0.55f,
                        bannerMessage = "⚡ THUNDER STRIKE UNLEASHED!"
                    )
                }

                val bombTargets = mutableListOf<Balloon>()
                val otherTargets = mutableListOf<Balloon>()
                // Pass 51: MEGA_BOSS is tap-only — its HP lives in
                // popBalloon, and applyScoreAndPop below has no HP check,
                // so a boss drawn into chosenOthers was one-shot (and the
                // +30 coins / +5 gems defeat reward was skipped). Bombs
                // still defuse; the boss is simply left standing.
                synchronized(balloons) {
                    for (b in balloons) {
                        if (!b.popped) {
                            if (b.type == BalloonType.BOMB) bombTargets.add(b)
                            else if (b.type != BalloonType.MEGA_BOSS) otherTargets.add(b)
                        }
                    }
                }

                for (b in bombTargets) {
                    createLightningBolt(startX = b.x + (Random.nextFloat() * 80f - 40f), startY = 0f, endX = b.x, endY = b.y)
                    b.popped = true
                    createParticleBurst(b.x, b.y, Color(0xFF2F6DB3), count = 16)
                    createShockwave(b.x, b.y, Color(0xFF38BDF8), maxRadius = 180f)
                    addFloatingText(b.x, b.y, "⚡ DEFUSED! +50🪙", Color(0xFFFFD700))
                }
                // Pass 64: one coin flush for every defused bomb instead
                // of a prefs write + re-sign per bomb on the main thread
                // mid-effect (SHOCKWAVE already batches its defuse pay
                // this way). The total is identical: 50 coins per bomb,
                // published before the scoring loop so a stage clear in
                // that loop still banks it in commitStageClear.
                if (bombTargets.isNotEmpty()) {
                    val newCoins = _uiState.value.coins + bombTargets.size * 50
                    repository.setCoins(newCoins)
                    _uiState.update { it.copy(coins = newCoins) }
                }

                // Pass 29 (audit M5): measure the score before the loop so
                // the popup can print the points actually paid (the loop
                // pays points x3 per balloon via applyScoreAndPop) instead
                // of the invented flat "+120".
                val thunderScoreBefore = _uiState.value.score
                val chosenOthers = otherTargets.shuffled().take(8)
                // Pass 30 (audit P5, conservative): selection happened
                // inside synchronized(balloons) above but the popped
                // flags were only set later, OUTSIDE the lock, in the
                // scoring loops — a frame step interleaving there could
                // re-select a balloon this booster was about to score.
                // Mark every chosen target inside the lock first; the
                // in-loop writes below stay as harmless idempotent
                // re-writes so the scoring flow is otherwise untouched.
                synchronized(balloons) {
                    for (b in bombTargets) b.popped = true
                    for (b in chosenOthers) b.popped = true
                }
                for (b in chosenOthers) {
                    // Pass 63: targets were pre-marked popped above, so
                    // when an earlier strike clears the stage the rest
                    // vanished unscored (applyScoreAndPop's terminal
                    // guard refuses them, Pass 28 B1). Un-mark any
                    // target the loop never scored so it stays on
                    // screen behind the clear dialog, like Pass 62's
                    // Electric Storm chain break.
                    if (_uiState.value.gameState != GameState.PLAYING) {
                        b.popped = false
                        continue
                    }
                    createLightningBolt(startX = Random.nextFloat() * canvasWidth, startY = 0f, endX = b.x, endY = b.y)
                    b.popped = true
                    applyScoreAndPop(b, comboMultiplier = 3)
                    createParticleBurst(b.x, b.y, Color(0xFF38BDF8), count = 14)
                    createShockwave(b.x, b.y, Color(0xFF4A90C4), maxRadius = 120f)
                }
                // Pass 64: no celebration over the clear/game-over
                // dialog — when a strike ended the stage mid-loop the
                // total popup and praise still fired on top of it
                // (frozen there, since stepFrame stops at terminal
                // state), and the praise sound stacked on the fanfare.
                if (_uiState.value.gameState == GameState.PLAYING) {
                    val thunderTotal = _uiState.value.score - thunderScoreBefore
                    if (thunderTotal > 0) {
                        addFloatingText(canvasWidth / 2f, 260f, "+$thunderTotal ⚡ THUNDER!", Color(0xFF38BDF8))
                    }
                    triggerCandyPraise("THUNDERBOLT! ⚡")
                }

                if (bombTargets.isEmpty() && chosenOthers.isEmpty()) {
                    createLightningBolt(startX = canvasWidth / 2f, startY = 0f, endX = canvasWidth / 2f, endY = canvasHeight / 2f)
                }
            }

            InGameBooster.COLOR_BOMB -> {
                executeColorBombEffect()
            }

            InGameBooster.HAMMER_SMASH -> {
                sound.playHammerSmash(5)
                currentScreenShake = 24f
                val cx = canvasWidth / 2f
                val cy = canvasHeight / 2f
                createShockwave(cx, cy, Color(0xFFF59E0B), maxRadius = 320f)
                createShockwave(cx, cy, Color.White, maxRadius = 240f)

                // Pass 29 (audit M5): print the points actually paid
                // (points x3 per balloon via applyScoreAndPop) instead of
                // the invented flat "+300".
                val hammerScoreBefore = _uiState.value.score
                synchronized(balloons) {
                    for (b in balloons) {
                        // Pass 63: stop at stage end — remaining targets
                        // were marked popped then refused by
                        // applyScoreAndPop, vanishing unscored.
                        if (_uiState.value.gameState != GameState.PLAYING) break
                        // Pass 51: MEGA_BOSS is tap-only (see THUNDER_STRIKE
                        // above) — a boss inside the blast radius was
                        // one-shot by applyScoreAndPop, HP bypassed.
                        if (!b.popped && b.type != BalloonType.BOMB && b.type != BalloonType.MEGA_BOSS) {
                            val dist = hypot(b.x - cx, b.y - cy)
                            if (dist < 320f) {
                                b.popped = true
                                applyScoreAndPop(b, comboMultiplier = 3)
                                createParticleBurst(b.x, b.y, Color(0xFFF59E0B), count = 12)
                            }
                        }
                    }
                }
                // Pass 64: skip the popup/praise if the smash ended
                // the stage (see THUNDER_STRIKE); also never print +0.
                val hammerTotal = _uiState.value.score - hammerScoreBefore
                if (_uiState.value.gameState == GameState.PLAYING && hammerTotal > 0) {
                    addFloatingText(cx, cy - 80f, "🔨 SMASH! +$hammerTotal", Color(0xFFFACC15))
                    triggerCandyPraise("SMASHING! 🔨")
                }
            }

            InGameBooster.FREEZE_BLIZZARD -> {
                sound.playFreeze()
                freezeTimeRemaining = maxOf(freezeTimeRemaining, 6.0f) // Pass 60: never shorten
                _uiState.update {
                    it.copy(
                        isFreezeActive = true,
                        bannerMessage = "❄️ BLIZZARD CHRONO STASIS!"
                    )
                }
                val cx = canvasWidth / 2f
                val cy = canvasHeight / 2f
                createShockwave(cx, cy, Color(0xFF4A90C4), maxRadius = 280f)
                addFloatingText(cx, cy, "❄️ TIME FROZEN!", Color(0xFF38BDF8))
                triggerCandyPraise("ICE COLD! ❄️")
            }

            InGameBooster.TORNADO_VORTEX -> {
                sound.playRocketSwoosh()
                currentScreenShake = 18f
                val cx = canvasWidth / 2f
                val cy = canvasHeight / 2f
                _uiState.update {
                    it.copy(
                        screenShake = 18f,
                        bannerMessage = "🌀 TORNADO VORTEX ACTIVE!"
                    )
                }
                createShockwave(cx, cy, Color(0xFF2FA36B), maxRadius = 300f)

                // Pass 29 (audit M5): print the points actually paid
                // (points x5 per balloon via applyScoreAndPop) instead of
                // the invented flat "+400".
                val tornadoScoreBefore = _uiState.value.score
                synchronized(balloons) {
                    for (b in balloons) {
                        // Pass 63: stop at stage end (see HAMMER_SMASH).
                        if (_uiState.value.gameState != GameState.PLAYING) break
                        // Pass 51: MEGA_BOSS is tap-only (see THUNDER_STRIKE
                        // above) — the vortex used to one-shot the boss
                        // whenever it was on screen.
                        if (!b.popped && b.type != BalloonType.BOMB && b.type != BalloonType.MEGA_BOSS) {
                            b.popped = true
                            applyScoreAndPop(b, comboMultiplier = 5)
                            createParticleBurst(b.x, b.y, Color(0xFF2FA36B), count = 10)
                        }
                    }
                }
                // Pass 64: skip the popup/praise if the vortex ended
                // the stage (see THUNDER_STRIKE); also never print +0.
                val tornadoTotal = _uiState.value.score - tornadoScoreBefore
                if (_uiState.value.gameState == GameState.PLAYING && tornadoTotal > 0) {
                    addFloatingText(cx, cy, "🌀 VORTEX! +$tornadoTotal", Color(0xFF3ED6A5))
                    triggerCandyPraise("VORTEX! 🌀")
                }
            }
        }
    }

    private fun executeColorBombEffect() {
        sound.playRainbowBlast()
        currentScreenShake = 16f
        _uiState.update {
            it.copy(
                screenShake = 16f,
                bannerMessage = "🌈 COLOR BOMB DISCO CASCADE!"
            )
        }

        val activeBalloons = synchronized(balloons) {
            balloons.filter { !it.popped && it.type != BalloonType.BOMB && it.type != BalloonType.MEGA_BOSS }
        }
        if (activeBalloons.isNotEmpty()) {
            val grouped = activeBalloons.groupBy { it.color }
            val mostCommonColor = grouped.maxByOrNull { it.value.size }?.key ?: activeBalloons.first().color
            val targets = activeBalloons.filter { it.color == mostCommonColor }

            synchronized(balloons) {
                for (b in targets) b.popped = true
            }

            val colorScoreBefore = _uiState.value.score
            for (b in targets) {
                // Pass 63: targets were pre-marked popped above —
                // un-mark any the loop never scored after a mid-loop
                // stage clear instead of vanishing them unscored
                // (see THUNDER_STRIKE).
                if (_uiState.value.gameState != GameState.PLAYING) {
                    b.popped = false
                    continue
                }
                b.popped = true
                applyScoreAndPop(b, comboMultiplier = 4)
                createParticleBurst(b.x, b.y, b.color, count = 18)
                createShockwave(b.x, b.y, Color(0xFFFFD700), maxRadius = 130f)
            }
            // Pass 64: skip the popup/praise if the cascade ended
            // the stage (see THUNDER_STRIKE).
            if (_uiState.value.gameState == GameState.PLAYING) {
                val colorTotal = _uiState.value.score - colorScoreBefore
                if (colorTotal > 0) {
                    addFloatingText(canvasWidth / 2f, canvasHeight / 2f, "+$colorTotal 🌈 COLOR CRUSH!", Color(0xFFFFB703))
                }
                triggerCandyPraise("COLOR CRUSH! 🌈")
            }
        } else {
            addFloatingText(canvasWidth / 2f, canvasHeight / 2f, "🌈 RAINBOW BURST!", Color(0xFFFF5C8A))
        }
    }

    // Pass 21: returns true when the purchase actually went through, so a
    // caller (the in-game buy dialog) can keep the dialog open on failure
    // instead of silently closing and eating the tap.
    fun buyBooster(boosterId: String, withGems: Boolean = false): Boolean {
        // Pass 4: prices come from the single BoosterPrices constants place and
        // the purchase itself goes through the repository's one purchase path,
        // so balance + inventory can never drift apart between shop & gameplay.
        val coinPrice = BoosterPrices.COIN_PRICE
        val gemPrice = BoosterPrices.GEM_PRICE

        return if (withGems) {
            if (repository.purchaseBoosterWithGems(boosterId, gemPrice)) {
                _uiState.update {
                    it.copy(
                        gems = repository.getGems(),
                        boosterCounts = repository.getAllBoosterCounts()
                    )
                }
                sound.playRewardClaim()
                true
            } else {
                _uiState.update { it.copy(bannerMessage = "Need $gemPrice 💎 to buy this booster!") }
                false
            }
        } else {
            if (repository.purchaseBoosterWithCoins(boosterId, coinPrice)) {
                _uiState.update {
                    it.copy(
                        coins = repository.getCoins(),
                        boosterCounts = repository.getAllBoosterCounts()
                    )
                }
                sound.playRewardClaim()
                true
            } else {
                _uiState.update { it.copy(bannerMessage = "Need $coinPrice 🪙 to buy this booster!") }
                false
            }
        }
    }

    private fun stageClear() {
        // Pass 28 (audit B1): terminal-state guard — batch pop paths
        // (hammer radius loop, boosters, skills) keep calling
        // applyScoreAndPop after the first clear fires; without this,
        // every repeat re-paid the stage reward and re-incremented the
        // win streak. The FIRST legitimate call always arrives while
        // gameState is still PLAYING (the state only becomes LEVELCLEAR
        // at the end of this function), so it passes; repeats return.
        if (_uiState.value.gameState != GameState.PLAYING) return

        // Pass 5 (audit L2): hard guard — custom challenges run in CAMPAIGN
        // mode with currentLevel 0 and must never touch campaign progress
        // or rewards. (The fallback level lookup previously paid stage-1
        // rewards for a custom run and even wrote stage-1 stars.)
        if (_uiState.value.currentLevel <= 0) return

        timerJob?.cancel()

        val lvl = GameConstants.CAMPAIGN_LEVELS.getOrNull(_uiState.value.currentLevel - 1)
            ?: GameConstants.CAMPAIGN_LEVELS.first()

        val currentScore = _uiState.value.score
        // Pass 5 (audit L10): the old score floor
        // (maxOf(score, poppedCount * 35 + level * 25)) is removed — score
        // and stars now reflect actual play, not a guaranteed minimum.
        val finalScore = currentScore

        val isHighScore = _uiState.value.isNewHighScoreAchieved || (finalScore > sessionBaselineHighScore && sessionBaselineHighScore > 0)
        if (isHighScore) {
            sound.playHighScoreFanfare()
        } else {
            sound.playStageClear()
        }

        val stars = when {
            finalScore >= lvl.targetScore * 1.3 -> 3
            finalScore >= lvl.targetScore -> 2
            else -> 1
        }

        // Pass 5 (audit L10): replay taper — the FIRST clear pays the full
        // stage reward; replays of an already-cleared stage pay 25%, so
        // re-running stage 1 is no longer the game's best economy.
        val recipe = StageRecipes.getRecipe(lvl.level)
        val steadyHandsBonus = if (recipe.objectiveType == StageObjectiveType.NO_MISS_BONUS && _uiState.value.missedCount <= 2) 30 else 0
        val isReplay = _uiState.value.completedLevels.containsKey(lvl.level)
        val basePaidCoins = if (isReplay) (lvl.rewardCoins * 0.25f).toInt() else lvl.rewardCoins
        val paidCoins = basePaidCoins + steadyHandsBonus
        val paidGems = if (isReplay) (lvl.rewardGems * 0.25f).toInt() else lvl.rewardGems

        val newCoins = _uiState.value.coins + paidCoins
        val newGems = _uiState.value.gems + paidGems

        // Pass 58: stars + reward + streak + fail/assist reset + high
        // score/max combo + buffered lifetime pops land in ONE editor
        // (commitStageClear). Separate flushes meant a process kill after
        // the stars but before the coins marked the stage cleared — so a
        // re-clear paid only the 25% replay taper — with the full
        // first-clear reward never paid.
        val newWinStreak = repository.commitStageClear(
            level = lvl.level,
            stars = stars,
            score = finalScore,
            maxCombo = _uiState.value.maxCombo,
            newCoins = newCoins,
            newGems = newGems
        )

        val wasFirstLevelCompleted = _uiState.value.completedLevels.isEmpty()
        val updatedCompletedLevels = repository.getCompletedLevels()

        if (lvl.level == 1 && !repository.hasCompletedTutorial()) {
            completeFtue()
        }

        refreshDailyMissions()
        val advancedMissions = _uiState.value.dailyMissions.filter { m ->
            val before = preStageMissionProgress[m.def.id] ?: 0
            (m.progress > before || m.isClaimable) && !m.isClaimed
        }

        _uiState.update {
            it.copy(
                gameState = GameState.LEVELCLEAR,
                score = finalScore,
                coins = newCoins,
                gems = newGems,
                completedLevels = updatedCompletedLevels,
                earnedCoinsThisSession = paidCoins,
                earnedGemsThisSession = paidGems,
                earnedStarsThisLevel = stars,
                lifetimeHighScore = repository.getLifetimeHighScore(),
                lifetimeMaxCombo = repository.getLifetimeMaxCombo(),
                isNewHighScoreAchieved = isHighScore,
                previousHighScore = sessionBaselineHighScore,
                shouldPromptFirstClearNotification = wasFirstLevelCompleted,
                winStreak = newWinStreak,
                bestWinStreak = repository.getBestWinStreak(),
                stageAdvancedMissions = advancedMissions,
                steadyHandsBonusEarned = steadyHandsBonus,
                steadyHandsMissedCount = _uiState.value.missedCount
            )
        }
    }

    private fun customChallengeClear() {
        if (_uiState.value.gameState != GameState.PLAYING) return
        if (_uiState.value.gameMode != GameMode.CAMPAIGN || _uiState.value.currentLevel != 0) return

        timerJob?.cancel()

        val finalScore = _uiState.value.score
        // Pass 59: pops + lifetime high + max combo in ONE editor
        // (commitRunEnd) instead of three separate flushes.
        repository.commitRunEnd(
            endlessMode = null,
            score = finalScore,
            maxCombo = _uiState.value.maxCombo
        )

        val isHighScore = _uiState.value.isNewHighScoreAchieved ||
            (finalScore > sessionBaselineHighScore && sessionBaselineHighScore > 0)
        if (isHighScore) {
            sound.playHighScoreFanfare()
        } else {
            sound.playStageClear()
        }

        _uiState.update {
            it.copy(
                gameState = GameState.LEVELCLEAR,
                score = finalScore,
                earnedCoinsThisSession = 0,
                earnedGemsThisSession = 0,
                earnedStarsThisLevel = 3,
                lifetimeHighScore = repository.getLifetimeHighScore(),
                lifetimeMaxCombo = repository.getLifetimeMaxCombo(),
                isNewHighScoreAchieved = isHighScore,
                previousHighScore = sessionBaselineHighScore,
                stageAdvancedMissions = emptyList(),
                steadyHandsBonusEarned = 0
            )
        }
    }

    fun onNotificationPromptDismissed() {
        _uiState.update { it.copy(shouldPromptFirstClearNotification = false) }
    }

    private fun gameOver(reason: GameOverReason = GameOverReason.TIME_EXPIRED) {
        // Pass 28 (audit B1): terminal-state guard — two bombs inside one
        // tap radius (or a miss racing a bomb) called gameOver() twice,
        // double-incrementing the stage fail counter. The first call
        // arrives while PLAYING and passes; the state only becomes
        // GAMEOVER at the end of this function, so repeats return here.
        if (_uiState.value.gameState != GameState.PLAYING) return

        timerJob?.cancel()
        triggerVibration(80L)

        val failState = _uiState.value
        val currentScore = failState.score
        val isCampaignStageFail = failState.gameMode == GameMode.CAMPAIGN && failState.currentLevel > 0
        var consolationCoins = 0
        var updatedCoins = failState.coins
        var assistNowPending = false
        if (isCampaignStageFail) {
            // Pass 8: campaign fail bookkeeping. ANY campaign fail breaks
            // the win streak. Consecutive fails on this stage feed the
            // kindness assist (pending from the 2nd consecutive fail,
            // consumed at its next start — see applyCampaignStartBonuses)
            // and the fail dialog shows the unlock line. A revived attempt
            // is the SAME attempt, so a post-revive game over doesn't
            // double-count.
            // Pass 58: streak reset + fail count + assist + consolation
            // coins + high score/max combo + buffered lifetime pops land
            // in ONE editor (commitStageFail). Separate flushes meant a
            // kill after the fail count counted the fail while eating the
            // assist and the consolation.
            if (!stageConsolationPaid) {
                stageConsolationPaid = true
                consolationCoins = 10
                updatedCoins = failState.coins + consolationCoins
            }
            assistNowPending = repository.commitStageFail(
                level = failState.currentLevel,
                countFail = stageReviveUsesCount == 0,
                score = currentScore,
                maxCombo = failState.maxCombo,
                newCoins = if (consolationCoins > 0) updatedCoins else null
            )
            refreshDailyMissions()
        } else {
            // Pass 59: buffered pops + lifetime high + endless best +
            // max combo land in ONE editor (commitRunEnd) instead of
            // four separate flushes a kill could split.
            // Pass 5 (audit L4): only genuine endless modes record an
            // endless best — the old code also wrote a junk "CAMPAIGN"
            // entry on every campaign fail.
            repository.commitRunEnd(
                endlessMode = if (failState.gameMode != GameMode.CAMPAIGN) failState.gameMode.name else null,
                score = currentScore,
                maxCombo = failState.maxCombo
            )
            if (failState.gameMode != GameMode.CAMPAIGN) {
                recordDailyMissionProgress("endless1", setAtLeast = 1)
            } else {
                refreshDailyMissions()
            }
        }

        _uiState.update {
            it.copy(
                gameState = GameState.GAMEOVER,
                gameOverReason = reason,
                coins = updatedCoins,
                earnedCoinsThisSession = consolationCoins,
                lifetimeHighScore = repository.getLifetimeHighScore(),
                lifetimeMaxCombo = repository.getLifetimeMaxCombo(),
                winStreak = if (isCampaignStageFail) 0 else it.winStreak,
                assistUnlocked = assistNowPending
            )
        }
    }

    /**
     * Pass 5 (audit L3): finalize an endless run WITHOUT a game over — used
     * by the pause-menu quit, by navigation away from gameplay, and by the
     * in-game "Finish & Save" button (the only way a Zen run, which has no
     * timer and no lives, can ever end and record its BEST). The run's best
     * is persisted; campaign/custom runs are simply abandoned.
     */
    fun finishEndlessRun(saveBest: Boolean = true) {
        val state = _uiState.value
        if (state.gameMode == GameMode.CAMPAIGN) return
        // Pass 59: terminal-state guard, matching stageClear/gameOver.
        // This had none, so a Finish tap (or navigation) after a natural
        // game over re-ran the whole finish: it overwrote the real
        // game-over reason with MANUAL_QUIT and re-recorded the endless
        // mission for a run that had already ended. A live run is
        // PLAYING or PAUSED (pause-menu quit); anything else is done.
        if (state.gameState != GameState.PLAYING && state.gameState != GameState.PAUSED) return
        timerJob?.cancel()
        // Pass 59: pops + bests + max combo in ONE editor. saveBest=false
        // keeps the old semantics exactly: no endless best, no lifetime
        // high — only buffered pops and max combo land.
        repository.commitRunEnd(
            endlessMode = if (saveBest && state.score > 0) state.gameMode.name else null,
            score = state.score,
            maxCombo = state.maxCombo,
            updateLifetimeHigh = saveBest && state.score > 0
        )
        recordDailyMissionProgress("endless1", setAtLeast = 1)
        _uiState.update {
            it.copy(
                gameState = GameState.GAMEOVER,
                gameOverReason = GameOverReason.MANUAL_QUIT,
                lifetimeHighScore = repository.getLifetimeHighScore(),
                lifetimeMaxCombo = repository.getLifetimeMaxCombo()
            )
        }
    }

    private fun addFloatingText(x: Float, y: Float, text: String, color: Color) {
        val now = System.currentTimeMillis()
        if (text.startsWith("COMBO")) {
            if (now - lastComboFloatingTextTime < 300L) return
            lastComboFloatingTextTime = now
        }
        val clampedX = x.coerceIn(80f, (canvasWidth - 80f).coerceAtLeast(160f))
        synchronized(floatingTexts) {
            // Prevent double-rendered floating text by deduplicating identical nearby text
            val isDuplicate = floatingTexts.any { it.text == text && kotlin.math.abs(it.x - clampedX) < 30f && kotlin.math.abs(it.y - y) < 30f }
            if (isDuplicate) return
            if (floatingTexts.size < 12) {
                val laneOffset = (floatingTexts.size % 3) * 22f
                floatingTexts.add(FloatingText(clampedX, y - laneOffset, text, color))
            }
        }
    }

    private fun createExplosionBurst(
        x: Float,
        y: Float,
        color: Color,
        type: BalloonType = BalloonType.STANDARD,
        radius: Float = 48f,
        count: Int = 14
    ) {
        val maxCap = when (_uiState.value.graphicsQuality) {
            "ULTRA" -> 160
            "BATTERY_SAVER" -> 35
            else -> 90
        }
        synchronized(particles) {
            if (particles.size >= maxCap) return

            // 1. Torn Rubber Shreds (Balloon membrane shreds flying outwards with flutter and rotation)
            val shredCount = (count * 0.75f).toInt().coerceAtLeast(6)
            for (i in 0 until shredCount) {
                val angle = Random.nextFloat() * 6.283f
                val speed = 2.5f + Random.nextFloat() * 5.5f
                val shredColor = if (i % 3 == 0) color.copy(alpha = 0.9f) else color
                particles.add(
                    Particle(
                        x = x,
                        y = y,
                        vx = kotlin.math.cos(angle) * speed,
                        vy = kotlin.math.sin(angle) * speed - 1.2f,
                        radius = 4f + Random.nextFloat() * 4.5f,
                        color = shredColor,
                        alpha = 1.0f,
                        rotation = Random.nextFloat() * 360f,
                        vRot = (Random.nextFloat() - 0.5f) * 24f,
                        particleType = ParticleType.RUBBER_SHRED,
                        length = radius * (0.28f + Random.nextFloat() * 0.35f)
                    )
                )
            }

            // 2. High-speed Glow Sparks (Bright hot core radiating outward)
            val sparkCount = (count * 0.65f).toInt().coerceAtLeast(5)
            for (i in 0 until sparkCount) {
                val angle = Random.nextFloat() * 6.283f
                val speed = 4.5f + Random.nextFloat() * 6.5f
                particles.add(
                    Particle(
                        x = x,
                        y = y,
                        vx = kotlin.math.cos(angle) * speed,
                        vy = kotlin.math.sin(angle) * speed - 2.0f,
                        radius = 2.5f + Random.nextFloat() * 3.5f,
                        color = Color.White,
                        alpha = 1.0f,
                        rotation = 0f,
                        vRot = 0f,
                        particleType = ParticleType.GLOW_SPARK
                    )
                )
            }

            // 3. Radiant Star Glints (Sparkle twinkle stars)
            val starCount = 3 + Random.nextInt(3)
            for (i in 0 until starCount) {
                val angle = Random.nextFloat() * 6.283f
                val speed = 1.5f + Random.nextFloat() * 3.5f
                particles.add(
                    Particle(
                        x = x,
                        y = y,
                        vx = kotlin.math.cos(angle) * speed,
                        vy = kotlin.math.sin(angle) * speed - 1.0f,
                        radius = 5f + Random.nextFloat() * 4f,
                        color = Color(0xFFFFE082),
                        alpha = 1.0f,
                        isStar = true,
                        rotation = Random.nextFloat() * 360f,
                        vRot = (Random.nextFloat() - 0.5f) * 16f,
                        particleType = ParticleType.SPARKLE_STAR
                    )
                )
            }

            // 4. Special Type Particle Enhancements
            when (type) {
                BalloonType.BOMB -> {
                    for (i in 0 until 10) {
                        val angle = Random.nextFloat() * 6.283f
                        val speed = 3.5f + Random.nextFloat() * 7.0f
                        val fireColor = if (i % 2 == 0) Color(0xFFFF3D00) else Color(0xFFFFD600)
                        particles.add(
                            Particle(
                                x = x,
                                y = y,
                                vx = kotlin.math.cos(angle) * speed,
                                vy = kotlin.math.sin(angle) * speed - 3f,
                                radius = 4f + Random.nextFloat() * 5f,
                                color = fireColor,
                                alpha = 1.0f,
                                particleType = ParticleType.GLOW_SPARK
                            )
                        )
                    }
                }
                BalloonType.FREEZE -> {
                    for (i in 0 until 8) {
                        val angle = Random.nextFloat() * 6.283f
                        val speed = 2.0f + Random.nextFloat() * 4.5f
                        particles.add(
                            Particle(
                                x = x,
                                y = y,
                                vx = kotlin.math.cos(angle) * speed,
                                vy = kotlin.math.sin(angle) * speed,
                                radius = 5f + Random.nextFloat() * 5f,
                                color = Color(0xFFE0F7FA),
                                alpha = 1.0f,
                                rotation = Random.nextFloat() * 360f,
                                vRot = (Random.nextFloat() - 0.5f) * 10f,
                                particleType = ParticleType.ICE_CRYSTAL
                            )
                        )
                    }
                }
                BalloonType.ELECTRIC_STORM -> {
                    for (i in 0 until 8) {
                        val angle = Random.nextFloat() * 6.283f
                        val speed = 5.0f + Random.nextFloat() * 6.0f
                        particles.add(
                            Particle(
                                x = x,
                                y = y,
                                vx = kotlin.math.cos(angle) * speed,
                                vy = kotlin.math.sin(angle) * speed,
                                radius = 3f + Random.nextFloat() * 3f,
                                color = Color(0xFF4A90C4),
                                alpha = 1.0f,
                                particleType = ParticleType.LIGHTNING_EMBER
                            )
                        )
                    }
                }
                BalloonType.RAINBOW -> {
                    val rainbowColors = listOf(Color(0xFFFF1744), Color(0xFFFF9100), Color(0xFFFFEA00), Color(0xFF00E676), Color(0xFF2979FF), Color(0xFFD500F9))
                    for (i in 0 until 10) {
                        val angle = Random.nextFloat() * 6.283f
                        val speed = 2.0f + Random.nextFloat() * 5.0f
                        particles.add(
                            Particle(
                                x = x,
                                y = y,
                                vx = kotlin.math.cos(angle) * speed,
                                vy = kotlin.math.sin(angle) * speed - 1.5f,
                                radius = 4f + Random.nextFloat() * 4f,
                                color = rainbowColors[i % rainbowColors.size],
                                alpha = 1.0f,
                                rotation = Random.nextFloat() * 360f,
                                vRot = (Random.nextFloat() - 0.5f) * 20f,
                                particleType = ParticleType.CONFETTI_RIBBON,
                                length = 14f + Random.nextFloat() * 12f
                            )
                        )
                    }
                }
                BalloonType.GOLDEN, BalloonType.GOLDEN_PIGGY -> {
                    for (i in 0 until 8) {
                        val angle = Random.nextFloat() * 6.283f
                        val speed = 2.5f + Random.nextFloat() * 5.5f
                        particles.add(
                            Particle(
                                x = x,
                                y = y,
                                vx = kotlin.math.cos(angle) * speed,
                                vy = kotlin.math.sin(angle) * speed - 2.0f,
                                radius = 5f + Random.nextFloat() * 5f,
                                color = Color(0xFFFFD700),
                                alpha = 1.0f,
                                isStar = true,
                                rotation = Random.nextFloat() * 360f,
                                vRot = (Random.nextFloat() - 0.5f) * 14f,
                                particleType = ParticleType.SPARKLE_STAR
                            )
                        )
                    }
                }
                else -> {}
            }
        }
    }

    private fun createParticleBurst(x: Float, y: Float, color: Color, count: Int = 10) {
        createExplosionBurst(x, y, color, BalloonType.STANDARD, 44f, count)
    }

    private fun createSparks(x: Float, y: Float, sparkColor: Color, count: Int = 8) {
        createExplosionBurst(x, y, sparkColor, BalloonType.STANDARD, 36f, count)
    }

    // --- Skills System ---
    fun activateSkill() {
        if (_uiState.value.gameState != GameState.PLAYING) return
        val skillId = _uiState.value.equippedSkillId
        val skill = GameConstants.AVAILABLE_SKILLS.find { it.id == skillId } ?: return

        // Skills are rare: require full 99%+ energy gauge and no cooldown!
        if (internalSkillEnergy < 99f || _uiState.value.skillCooldownRemaining > 0f) {
            sound.playClick()
            return
        }

        // Pass 60: SHOCKWAVE only pops non-boss balloons (bombs defuse),
        // so on a boss-only / empty screen it burned the full energy
        // gauge + cooldown for a "SUPERNOVA +0 PTS" no-op. Refuse before
        // consuming anything, like the booster target gates.
        if (skill.type == SkillType.SHOCKWAVE) {
            val hasTargets = synchronized(balloons) {
                balloons.any { !it.popped && it.type != BalloonType.MEGA_BOSS }
            }
            if (!hasTargets) {
                sound.playPurchaseFail()
                _uiState.update { it.copy(bannerMessage = "No balloons on screen for SUPERNOVA!") }
                return
            }
        }

        // In one level: first skill use is default. Subsequent uses double the cooldown and rarity!
        val skillLvl = repository.getSkillLevel(skill.id).coerceIn(1, skill.maxLevel)
        val levelCdScale = (1f - (skillLvl - 1) * 0.15f).coerceAtLeast(0.65f)
        val cooldownMultiplier = 1 shl stageSkillUsesCount.coerceAtMost(3)
        val effectiveCooldown = (skill.cooldownSeconds * levelCdScale * cooldownMultiplier).coerceAtLeast(8f)

        internalSkillEnergy = 0f
        internalSkillCooldown = effectiveCooldown
        stageSkillUsesCount++

        triggerVibration(80L)

        when (skill.type) {
            SkillType.HAMMER_SLIDE, SkillType.CONTINUOUS_SLICE -> {
                val slideDuration = 5.0f + (skillLvl - 1) * 1.0f
                val slideSecs = slideDuration.toInt()
                hammerSlideTimeRemaining = slideDuration
                sound.playHammerSmash(5)
                sound.playThunder()
                currentScreenShake = 20f

                addFloatingText(canvasWidth / 2f, canvasHeight * 0.42f, "🔨⚡ ${slideSecs}s HAMMER SLIDE!", Color(0xFFFFD700))
                _uiState.update {
                    it.copy(
                        isHammerSlideActive = true,
                        hammerSlideTimeRemaining = slideDuration,
                        skillEnergy = 0f,
                        skillCooldownRemaining = effectiveCooldown,
                        stageSkillUsesCount = stageSkillUsesCount,
                        screenShake = 20f,
                        screenFlashAlpha = 0.6f,
                        candyPraise = "SLIDE HAMMER! 🔨⚡",
                        bannerMessage = "⚡ HAMMER SLIDE ACTIVATED (${slideSecs}s)! SLIDE TO SMASH!"
                    )
                }
            }
            SkillType.TIME_FREEZE -> {
                val freezeDuration = 6.0f + (skillLvl - 1) * 1.5f
                freezeTimeRemaining = maxOf(freezeTimeRemaining, freezeDuration) // Pass 60: never shorten
                sound.playFreeze()
                currentScreenShake = 12f
                addFloatingText(canvasWidth / 2f, canvasHeight * 0.42f, "⏱️ CHRONO STASIS!", Color(0xFF38BDF8))
                _uiState.update {
                    it.copy(
                        isFreezeActive = true,
                        skillEnergy = 0f,
                        skillCooldownRemaining = effectiveCooldown,
                        stageSkillUsesCount = stageSkillUsesCount,
                        screenShake = 12f,
                        candyPraise = "FROZEN! ❄️",
                        bannerMessage = "⏱️ TIME SLOWED FOR ${freezeDuration.toInt()} SECONDS!"
                    )
                }
            }
            SkillType.MAGNET_PULL -> {
                // Pass 28 (audit B3): duration counted down in stepFrame().
                val magnetDuration = 6.0f + (skillLvl - 1) * 1.5f
                magnetTimeRemaining = magnetDuration
                sound.playPop()
                currentScreenShake = 14f
                addFloatingText(canvasWidth / 2f, canvasHeight * 0.42f, "🧲 VORTEX MAGNET!", Color(0xFFFF5C8A))
                _uiState.update {
                    it.copy(
                        isSkillActive = true,
                        skillEnergy = 0f,
                        skillCooldownRemaining = effectiveCooldown,
                        stageSkillUsesCount = stageSkillUsesCount,
                        screenShake = 14f,
                        candyPraise = "MAGNETIC! 🧲",
                        bannerMessage = "🧲 VORTEX MAGNET ACTIVATED (${magnetDuration.toInt()}s)!"
                    )
                }
            }
            SkillType.SHOCKWAVE -> {
                sound.playStageClear()
                currentScreenShake = 24f

                // Defuse all bombs safely into coins
                var defusedBombsCount = 0
                synchronized(balloons) {
                    for (b in balloons) {
                        if (!b.popped && b.type == BalloonType.BOMB) {
                            b.popped = true
                            defusedBombsCount++
                            createParticleBurst(b.x, b.y, Color(0xFFFFD700), count = 10)
                        }
                    }
                }
                if (defusedBombsCount > 0) {
                    val newCoins = _uiState.value.coins + defusedBombsCount * 30
                    repository.setCoins(newCoins)
                    _uiState.update { it.copy(coins = newCoins) }
                }

                val blastMult = 2 + (skillLvl - 1)
                val scoreBeforeBlast = _uiState.value.score
                synchronized(balloons) {
                    for (b in balloons) {
                        // Pass 63: stop at stage end (see HAMMER_SMASH).
                        if (_uiState.value.gameState != GameState.PLAYING) break
                        if (!b.popped && b.type != BalloonType.MEGA_BOSS) {
                            b.popped = true
                            applyScoreAndPop(b, blastMult)
                            createParticleBurst(b.x, b.y, b.color, count = 8)
                        }
                    }
                }

                val scoreEarned = _uiState.value.score - scoreBeforeBlast

                // Pass 64: when the blast ended the stage, the banner
                // + praise + popup landed on top of the clear dialog
                // (see THUNDER_STRIKE). Energy/cooldown/uses still
                // publish either way; only the celebration is held,
                // keeping any praise already showing (e.g. high score).
                val blastEndedStage = _uiState.value.gameState != GameState.PLAYING
                if (!blastEndedStage) {
                    addFloatingText(canvasWidth / 2f, canvasHeight * 0.42f, "💥 SUPERNOVA BLAST! +$scoreEarned PTS!", Color(0xFFFFB703))
                }
                _uiState.update {
                    it.copy(
                        skillEnergy = 0f,
                        skillCooldownRemaining = effectiveCooldown,
                        stageSkillUsesCount = stageSkillUsesCount,
                        screenShake = 24f,
                        screenFlashAlpha = 0.7f,
                        candyPraise = if (blastEndedStage) it.candyPraise else "SUPERNOVA! 💥",
                        bannerMessage = if (blastEndedStage) it.bannerMessage else "💥 SUPERNOVA CLEARED SCREEN! (+$scoreEarned PTS)"
                    )
                }
            }
        }
    }

    fun unlockSkill(skill: PlayerSkill) {
        // Pass 70: already-unlocked guard. The card only renders UNLOCK
        // while locked, but a rapid double-tap can dispatch twice before
        // recomposition swaps the button — the second call charged the
        // full unlock price again for a skill the player already owned.
        if (skill.id in _uiState.value.unlockedSkills) return
        sound.playClick()
        val currentCoins = _uiState.value.coins
        val currentGems = _uiState.value.gems

        if (currentCoins < skill.unlockCostCoins || currentGems < skill.unlockCostGems) {
            _uiState.update { it.copy(bannerMessage = "Not enough coins or diamonds!") }
            return
        }

        val newCoins = currentCoins - skill.unlockCostCoins
        val newGems = currentGems - skill.unlockCostGems
        // Pass 57: charge + unlock + equip in one editor.
        repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
            putStringSet("bp_skills", repository.getUnlockedSkills() + skill.id)
            putString("bp_eq_skill", skill.id)
        }

        sound.playStageClear()
        _uiState.update {
            it.copy(
                coins = newCoins,
                gems = newGems,
                unlockedSkills = repository.getUnlockedSkills(),
                equippedSkillId = skill.id,
                bannerMessage = "Unlocked ${skill.name}! ⚡"
            )
        }
    }

    fun upgradeSkill(skill: PlayerSkill) {
        // Pass 70: a locked skill has no level to upgrade — refuse
        // instead of charging for levels on a skill not yet owned.
        if (skill.id !in _uiState.value.unlockedSkills) return
        sound.playClick()
        val currentLvl = repository.getSkillLevel(skill.id)
        if (currentLvl >= skill.maxLevel) return

        val costCoins = (currentLvl + 1) * 300
        val costGems = (currentLvl + 1) * 5

        if (_uiState.value.coins < costCoins || _uiState.value.gems < costGems) {
            _uiState.update { it.copy(bannerMessage = "Need $costCoins🪙 and $costGems💎 to upgrade!") }
            return
        }

        val newCoins = _uiState.value.coins - costCoins
        val newGems = _uiState.value.gems - costGems
        val newLvl = currentLvl + 1

        // Pass 57: charge + new level in one editor.
        repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
            putInt("bp_skill_lvl_${skill.id}", newLvl.coerceIn(1, 10))
        }

        val updatedLevels = GameConstants.AVAILABLE_SKILLS.associate { it.id to repository.getSkillLevel(it.id) }

        sound.playStageClear()
        _uiState.update {
            it.copy(
                coins = newCoins,
                gems = newGems,
                skillLevels = updatedLevels,
                bannerMessage = "${skill.name} Upgraded to Level $newLvl! 🚀"
            )
        }
    }

    fun equipSkill(skillId: String) {
        // Pass 70: only an unlocked skill can be equipped (the card
        // already gates this; the ViewModel now enforces it too, so a
        // locked skill can never become the equipped one), and the
        // banner names the skill instead of a generic confirmation.
        if (skillId !in _uiState.value.unlockedSkills) return
        sound.playClick()
        repository.setEquippedSkill(skillId)
        val skillName = GameConstants.AVAILABLE_SKILLS.find { it.id == skillId }?.name
        _uiState.update {
            it.copy(
                equippedSkillId = skillId,
                bannerMessage = if (skillName != null) "Equipped $skillName!" else "Equipped Skill!"
            )
        }
    }

    // --- Fortune Wheel & Daily Timeline ---
    fun getDailySpinRemainingMillis(): Long {
        val last = _uiState.value.lastDailySpinTimestamp
        if (last == 0L) return 0L
        val cooldown = 24 * 60 * 60 * 1000L // 24 hours
        val elapsed = System.currentTimeMillis() - last
        return (cooldown - elapsed).coerceAtLeast(0L)
    }

    // Pass 73: clear the won segment once its dialog is collected.
    // wheelWonSegment was only reset at the next spin (or data reset),
    // while the dialog's dismissal was screen-local remember{} state,
    // so every re-entry to Daily Rewards re-showed the same prize as
    // if it had just been won and added again.
    fun clearWheelWonSegment() {
        if (_uiState.value.wheelWonSegment != null) {
            _uiState.update { it.copy(wheelWonSegment = null) }
        }
    }

    fun isDailySpinReady(): Boolean {
        if (!repository.isTimeIntegrityValid()) {
            return false
        }
        return getDailySpinRemainingMillis() == 0L
    }

    // Pass 18: bypassCooldown is for the rewarded-ad extra spin — the ad is
    // the payment, so the 24h free-spin cooldown must not block it (it did:
    // the ad path called spinFortuneWheel(isFreeSpin = true) and always
    // bounced off the cooldown check below, so ad spins never landed).
    fun spinFortuneWheel(isFreeSpin: Boolean = true, bypassCooldown: Boolean = false) {
        if (_uiState.value.isWheelSpinning) return

        val isReady = isDailySpinReady()
        if (isFreeSpin && !bypassCooldown && !isReady) {
            // Pass 46: isDailySpinReady() is false for two different
            // reasons — the 24h cooldown, or the clock-integrity guard.
            // When the cooldown has already elapsed (0ms left) the
            // refusal is the integrity guard, so say that instead of
            // "on cooldown", which sent players to Instant Spin for a
            // spin the clock check would never allow.
            val message = if (getDailySpinRemainingMillis() == 0L) {
                "Daily spin unavailable — device clock changed. Try again later."
            } else {
                "Daily spin is on cooldown! Use Instant Spin."
            }
            _uiState.update { it.copy(bannerMessage = message) }
            return
        }

        if (!isFreeSpin) {
            // Pass 34: Instant Spin price UNCHANGED from live — 50 coins or
            // 3 gems (the exact pre-Pass-28 payment block below). Pass 28
            // (audit B2) proposed 15 gems + a 5/day cap; that price change
            // was NOT approved by the owner (27 Nov 2026), so only the B2
            // daily-counter bookkeeping is kept: every paid Instant Spin is
            // counted via the repository (bp_instant_spin_*). Pass 50 note:
            // the 5/day cap IS enforced after all — by the Daily Wheel UI
            // (added in Hamza's Pass 44; the button disables at 5/5) — the
            // ViewModel itself still enforces no cap. Free daily spins and
            // rewarded-ad spins (isFreeSpin = true) never touch the counter.
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val spinsUsedToday = if (repository.getInstantSpinDate() == todayStr) repository.getInstantSpinCountToday() else 0
            // Instant spin cost: 50 coins or 3 gems
            if (_uiState.value.coins >= 50) {
                val newCoins = _uiState.value.coins - 50
                // Pass 57: charge + daily counter in one editor.
                repository.grantClaimReward(newCoins = newCoins) {
                    putInt("bp_instant_spin_count", (spinsUsedToday + 1).coerceAtLeast(0))
                    putString("bp_instant_spin_date", todayStr)
                }
                _uiState.update { it.copy(coins = newCoins) }
            } else if (_uiState.value.gems >= 3) {
                val newGems = _uiState.value.gems - 3
                repository.grantClaimReward(newGems = newGems) {
                    putInt("bp_instant_spin_count", (spinsUsedToday + 1).coerceAtLeast(0))
                    putString("bp_instant_spin_date", todayStr)
                }
                _uiState.update { it.copy(gems = newGems) }
            } else {
                _uiState.update { it.copy(bannerMessage = "Not enough coins or diamonds for Instant Spin!") }
                return
            }
        }

        _uiState.update {
            it.copy(
                isWheelSpinning = true,
                wheelWonSegment = null
            )
        }

        wheelSpinJob?.cancel()
        wheelSpinJob = viewModelScope.launch {
            val totalSegments = GameConstants.WHEEL_SEGMENTS.size
            val winningIndex = Random.nextInt(totalSegments)
            val segmentAngle = 360f / totalSegments

            // Pass 18: land the winning segment CENTRED under the top
            // pointer. The disc draws segment i centred at angle
            // i*segmentAngle - 90 (pointer at -90) and the disc rotates
            // clockwise by wheelRotation, so the final rotation must be
            // ≡ -winningIndex*segmentAngle (mod 360). The old math targeted
            // winningIndex*segmentAngle + segmentAngle/2, which parked the
            // pointer on a segment BOUNDARY — the disc never showed the
            // prize that was actually granted.
            val startRotation = _uiState.value.wheelRotation
            val targetMod = (360f - winningIndex * segmentAngle) % 360f
            val startMod = ((startRotation % 360f) + 360f) % 360f
            var delta = targetMod - startMod
            if (delta <= 0f) delta += 360f
            val totalDelta = 360f * 5 + delta
            val steps = 80
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val ease = 1f - kotlin.math.cos((t * Math.PI) / 2).toFloat()
                val rot = startRotation + totalDelta * ease
                _uiState.update { it.copy(wheelRotation = rot) }
                if (i % 4 == 0) sound.playWheelTick()
                delay(20L)
            }

            val won = GameConstants.WHEEL_SEGMENTS[winningIndex]
            val now = System.currentTimeMillis()

            var streakDay = repository.getDailyStreakDay()
            // Pass 30 (audit m5): only a genuine free daily spin
            // (isFreeSpin && !bypassCooldown) advances the streak and
            // resets the 24h timestamp. The rewarded-ad extra spin also
            // arrives as isFreeSpin = true (with bypassCooldown = true —
            // the ad is its payment), and it used to do both, so watching
            // an ad farmed streak days and pushed the next free spin out
            // by 24h. Ad spins now bypass the cooldown ONLY. The state
            // copy below reads both values back from the repository, so
            // leaving them untouched flows through unchanged.
            val isFreeDailySpin = isFreeSpin && !bypassCooldown
            if (isFreeDailySpin) {
                streakDay = if (streakDay >= 7) 1 else streakDay + 1
            }

            val newCoins = _uiState.value.coins + won.coins
            val newGems = _uiState.value.gems + won.gems
            // Pass 57: prize + spin count (+ free-spin timestamp/streak)
            // in one editor — separate flushes could pay half the prize,
            // or pay it and leave the free spin still available to farm.
            val nextWheelSpins = repository.getWheelSpins() + 1
            repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
                putInt("stat_wheel_spins", nextWheelSpins)
                if (isFreeDailySpin) {
                    putLong("last_daily_spin_ts", now)
                    putInt("daily_streak_day", streakDay.coerceIn(1, 7))
                }
            }
            if (isFreeDailySpin) {
                // Pass 49 anchor advance (was inside
                // setLastDailySpinTimestamp): only a sane clock moves it.
                repository.isTimeIntegrityValid()
            }
            recordDailyMissionProgress("wheel1", setAtLeast = 1)

            sound.playStageClear()
            val cleanPrize = if (won.gems > 0) "+${won.gems} Gems" else "+${won.coins} Coins"
            _uiState.update {
                it.copy(
                    isWheelSpinning = false,
                    wheelWonSegment = won,
                    coins = newCoins,
                    gems = newGems,
                    wheelSpins = repository.getWheelSpins(),
                    lastDailySpinTimestamp = repository.getLastDailySpinTimestamp(),
                    dailyStreakDay = streakDay,
                    bannerMessage = "Won $cleanPrize from Daily Wheel!"
                )
            }
        }
    }

    // --- Campaign Milestone Chests ---
    fun claimMilestoneChest(milestoneLevel: Int) {
        // Pass 5 (audit L8): verify the zone is actually complete (all 10
        // stages of the zone behind the milestone cleared) — previously any
        // chest paid out on tap regardless of progress.
        val zoneComplete = (1..10).all { stage ->
            _uiState.value.completedLevels.containsKey(milestoneLevel - 10 + stage)
        }
        if (!zoneComplete) {
            showBannerMessage("🗺️ Finish all 10 stages of this zone to open its chest!")
            return
        }
        val claimed = repository.getClaimedMilestoneChests()
        if (claimed.contains(milestoneLevel)) return

        val bonusCoins = 350 + milestoneLevel * 50
        val bonusGems = 5 + (milestoneLevel / 5) * 2

        val newCoins = _uiState.value.coins + bonusCoins
        val newGems = _uiState.value.gems + bonusGems
        // Pass 56: claimed set + coins + gems in one editor.
        repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
            putStringSet(
                "claimed_milestone_chests",
                (claimed + milestoneLevel).map { it.toString() }.toSet()
            )
        }

        sound.playClaimReward()
        _uiState.update {
            it.copy(
                claimedMilestoneChests = repository.getClaimedMilestoneChests(),
                coins = newCoins,
                gems = newGems,
                bannerMessage = "Opened Milestone $milestoneLevel Chest! +$bonusCoins🪙 +$bonusGems💎"
            )
        }
    }

    // --- Quests ---
    /** Pass 5: quest progress for the claim check. Mirrors the progress
     *  mapping the QuestsScreen itself displays (same quest ids, same
     *  sources) so a claim is accepted exactly when the UI shows the
     *  quest as complete — never stricter, never looser. */
    fun questProgress(quest: QuestItem): Int {
        val state = _uiState.value
        return when (quest.id) {
            // Pass 29 (audit M6): quest_special_pop_10 reads the real
            // special-pops counter (was: total lifetimePops, so ordinary
            // pops completed a "pop special balloons" quest).
            "quest_pop_50", "quest_pop_200" -> state.lifetimePops
            "quest_special_pop_10" -> state.lifetimeSpecialPops
            "quest_combo_5", "quest_combo_10" -> state.lifetimeMaxCombo
            "quest_spin_wheel" -> state.wheelSpins
            "quest_stage_5", "quest_stage_10" -> state.completedLevels.size
            "quest_stage_clear_3star" -> state.completedLevels.values.count { it >= 3 }
            // Pass 29 (audit M6): real earned stars — was
            // completedLevels.size * 3, which assumed every clear was a
            // 3-star clear and completed the 15-star quest after 5 clears.
            "quest_stars_15" -> state.completedLevels.values.sum()
            else -> state.lifetimePops
        }
    }

    fun claimQuest(quest: QuestItem) {
        // Pass 5 (audit L9): verify progress before paying — previously a
        // quest could be claimed without meeting its target.
        if (questProgress(quest) < quest.target) {
            showBannerMessage("🎯 Keep going — ${quest.title} isn't complete yet!")
            return
        }
        val claimed = repository.getClaimedQuests()
        if (claimed.contains(quest.id)) return

        val newCoins = _uiState.value.coins + quest.rewardCoins
        val newGems = _uiState.value.gems + quest.rewardGems
        // Pass 56: claimed set + coins + gems in one editor.
        repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
            putStringSet("claimed_quests", claimed + quest.id)
        }

        sound.playClaimReward()
        _uiState.update {
            it.copy(
                claimedQuests = repository.getClaimedQuests(),
                coins = newCoins,
                gems = newGems,
                bannerMessage = "Claimed ${quest.title} Reward! 🎁"
            )
        }
    }

    // --- Achievements (Pass 5: data existed with no claim path at all) ---
    /** Progress toward an achievement. AchievementItem carries no type
     *  field, so progress is derived from the achievement id, matching
     *  each entry's description in GameConstants.ACHIEVEMENTS. */
    fun achievementProgress(achievement: AchievementItem): Int {
        val state = _uiState.value
        return when {
            achievement.id.startsWith("ach_combo") -> state.lifetimeMaxCombo
            achievement.id.startsWith("ach_stars") -> state.completedLevels.values.sum()
            achievement.id.startsWith("ach_stage") -> state.completedLevels.size
            achievement.id.startsWith("ach_wheel") -> state.wheelSpins
            else -> state.lifetimePops
        }
    }

    fun claimAchievement(achievement: AchievementItem) {
        if (achievementProgress(achievement) < achievement.target) {
            showBannerMessage("🏆 Keep going — ${achievement.title} isn't unlocked yet!")
            return
        }
        val claimed = repository.getClaimedAchievements()
        if (claimed.contains(achievement.id)) return

        val newCoins = _uiState.value.coins + achievement.rewardCoins
        val newGems = _uiState.value.gems + achievement.rewardGems
        // Pass 56: claimed set + coins + gems in one editor.
        repository.grantClaimReward(newCoins = newCoins, newGems = newGems) {
            putStringSet("claimed_achievements", claimed + achievement.id)
        }

        sound.playClaimReward()
        _uiState.update {
            it.copy(
                claimedAchievements = repository.getClaimedAchievements(),
                coins = newCoins,
                gems = newGems,
                bannerMessage = "Claimed ${achievement.title}! +${achievement.rewardCoins}🪙 +${achievement.rewardGems}💎 🏆"
            )
        }
    }

    // --- Balloon Skins (Pass 5: mirrors the HammerSkin plumbing) ---
    fun equippedBalloonSkin(): BalloonSkin {
        val id = _uiState.value.equippedBalloonSkinId
        return GameConstants.SHOP_BALLOON_SKINS.find { it.id == id } ?: GameConstants.SHOP_BALLOON_SKINS.first()
    }

    fun setEquippedBalloonSkin(skinId: String) {
        sound.playEquipSound()
        repository.setEquippedBalloonSkin(skinId)
        _uiState.update { it.copy(equippedBalloonSkinId = skinId) }
    }

    fun buyBalloonSkin(skin: BalloonSkin) {
        val state = _uiState.value
        if (state.unlockedBalloonSkins.contains(skin.id)) {
            setEquippedBalloonSkin(skin.id)
            return
        }
        if (skin.currency == CurrencyType.COINS && state.coins >= skin.cost) {
            val newCoins = state.coins - skin.cost
            // Pass 57: charge + unlock + equip in ONE editor (see
            // grantClaimReward) — separate flushes meant a kill after
            // the charge took the payment and never gave the item.
            repository.grantClaimReward(newCoins = newCoins) {
                putStringSet("bp_balloon_skins", repository.getUnlockedBalloonSkins() + skin.id)
                putString("bp_eq_balloon_skin", skin.id)
            }
            sound.playCoin()
            _uiState.update {
                it.copy(
                    coins = newCoins,
                    unlockedBalloonSkins = repository.getUnlockedBalloonSkins(),
                    equippedBalloonSkinId = skin.id
                )
            }
        } else if (skin.currency == CurrencyType.GEMS && state.gems >= skin.cost) {
            val newGems = state.gems - skin.cost
            repository.grantClaimReward(newGems = newGems) {
                putStringSet("bp_balloon_skins", repository.getUnlockedBalloonSkins() + skin.id)
                putString("bp_eq_balloon_skin", skin.id)
            }
            sound.playCoin()
            _uiState.update {
                it.copy(
                    gems = newGems,
                    unlockedBalloonSkins = repository.getUnlockedBalloonSkins(),
                    equippedBalloonSkinId = skin.id
                )
            }
        } else {
            sound.playPurchaseFail()
            _uiState.update { it.copy(bannerMessage = "Not enough currency for ${skin.name}!") }
        }
    }

    // --- Lifecycle & Audio Focus Management ---
    fun onAppForegrounded() {
        sound.resumeAll()
        musicPlayer.onActivityResume()
        // Pass 46: same midnight staleness as openDailySurface — a warm
        // process returning after midnight must re-evaluate the 7-day
        // track, or the Home daily card and GIFTS tab keep offering
        // yesterday's (already claimed) state.
        checkDailyTrackStatus()
        // Pass 47: same staleness, Daily Missions — refreshDailyMissions()
        // used to run only at init / stage start / stage end / progress
        // events, so a warm process returning after midnight kept
        // yesterday's 3 missions (IDs, progress, claimed flags) on the
        // Home card and the Quests tab until the next stage. The refresh
        // is idempotent — same-day values are identical — so foregrounding
        // never changes anything else.
        refreshDailyMissions()
    }

    fun onAppBackgrounded() {
        sound.pauseAll()
        musicPlayer.onActivityStop()
        // Pass 30 (audit P4): backgrounding flushes buffered pops even
        // when the game is not PLAYING (pauseGame covers the PLAYING
        // case; this covers menus/dialogs).
        repository.flushLifetimePops()
        if (_uiState.value.gameState == GameState.PLAYING) {
            pauseGame()
        }
    }

    fun onAppDestroyed() {
        sound.release()
        musicPlayer.release()
    }

    override fun onCleared() {
        super.onCleared()
        // Pass 30 (audit P4): last-chance flush of buffered pops.
        repository.flushLifetimePops()
        onAppDestroyed()
    }
}
