package com.example.balloonpop.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock

class GameRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("balloon_pop_prefs", Context.MODE_PRIVATE)

    init {
        verifyAndRepairIntegrity()
        // Pass 49: anchor ONLY when none exists (first run). recordTimeAnchor()
        // used to run on every construction, and GameViewModel builds a fresh
        // GameRepository on every app launch — so a clock jump made while the
        // app was closed was overwritten with the spoofed "now" before
        // isDailySpinReady() could ever compare against it, and the
        // anti-clock-manipulation guard could never fire. The anchor is now
        // a last-known-good marker: written on first run, advanced only by
        // a check that passes (isTimeIntegrityValid) or a sane spin claim.
        recordTimeAnchorIfAbsent()
    }

    // Pass 55: value + signature must land in ONE editor. Every signed
    // setter used to write the value with one apply() and the matching
    // signature with a second apply(); apply() flushes to disk
    // asynchronously in queued snapshots, so a process kill (or a crash /
    // battery pull) between the two flushes left an honest save whose
    // signature no longer matched its values — and the next launch's
    // verifyAndRepairIntegrity() treated it as tampering, clamping the
    // player's coins to 1,500 and gems to 50. Signed setters now compute
    // the signature with their pending value as an override and write
    // value + signature in a single editor, so every on-disk snapshot is
    // self-consistent.
    private fun currentSignature(
        coinsOverride: Int? = null,
        gemsOverride: Int? = null,
        highScoreOverride: Int? = null,
        popsOverride: Int? = null,
        starsSumOverride: Int? = null,
        boostersSumOverride: Int? = null
    ): String {
        val coins = coinsOverride ?: prefs.getInt("bp_coins", 150)
        val gems = gemsOverride ?: prefs.getInt("bp_gems", 10)
        val highScore = highScoreOverride ?: prefs.getInt("stat_high_score", 0)
        val pops = popsOverride ?: prefs.getInt("stat_pops", 0)
        val starsSum = starsSumOverride ?: getCompletedLevels().values.sum()
        val boostersSum = boostersSumOverride ?: getAllBoosterCounts().values.sum()
        return SecurityGuard.computeSignature(coins, gems, highScore, pops, starsSum, boostersSum)
    }

    private fun saveIntegritySignature() {
        prefs.edit().putString("bp_sec_sig", currentSignature()).apply()
    }

    private fun verifyAndRepairIntegrity() {
        val coins = prefs.getInt("bp_coins", 150)
        val gems = prefs.getInt("bp_gems", 10)
        val highScore = prefs.getInt("stat_high_score", 0)
        val pops = prefs.getInt("stat_pops", 0)
        val starsSum = getCompletedLevels().values.sum()
        val boostersSum = getAllBoosterCounts().values.sum()
        val sig = prefs.getString("bp_sec_sig", null)

        if (sig != null && !SecurityGuard.verifySignature(coins, gems, highScore, pops, starsSum, boostersSum, sig)) {
            // Tampering detected (e.g. root XML modification or memory inject).
            // Sanitize and self-heal back to valid secure parameters
            val safeCoins = SecurityGuard.sanitizeCoins(coins).coerceAtMost(1500)
            val safeGems = SecurityGuard.sanitizeGems(gems).coerceAtMost(50)
            prefs.edit()
                .putInt("bp_coins", safeCoins)
                .putInt("bp_gems", safeGems)
                .putString("bp_sec_sig", currentSignature(coinsOverride = safeCoins, gemsOverride = safeGems))
                .apply()
        } else if (sig == null) {
            saveIntegritySignature()
        }
    }

    private fun recordTimeAnchor() {
        prefs.edit()
            .putLong("sec_wall_time", System.currentTimeMillis())
            .putLong("sec_elapsed_time", SystemClock.elapsedRealtime())
            .apply()
    }

    private fun recordTimeAnchorIfAbsent() {
        val lastWall = prefs.getLong("sec_wall_time", 0L)
        val lastElapsed = prefs.getLong("sec_elapsed_time", 0L)
        if (lastWall <= 0L || lastElapsed <= 0L) {
            recordTimeAnchor()
        }
    }

    fun isTimeIntegrityValid(): Boolean {
        val lastWall = prefs.getLong("sec_wall_time", 0L)
        val lastElapsed = prefs.getLong("sec_elapsed_time", 0L)
        val valid = SecurityGuard.validateTimeIntegrity(System.currentTimeMillis(), lastWall, lastElapsed)
        // Pass 49: advance the anchor ONLY when the check passes. It used to
        // re-anchor unconditionally, so one failed check wrote the spoofed
        // time as the new anchor and the very next check passed — the guard
        // was one-shot even inside a single process (open Daily Rewards
        // twice and the second open granted the spin). With the anchor held
        // at the last known-good time, the guard keeps failing until the
        // clock returns to a sane value; forward time flow recovers on its
        // own, and the forward-jump case clears after 12h of real elapsed
        // time, per validateTimeIntegrity's own rule. Only the free daily
        // spin is gated by this check — paid Instant Spins and rewarded-ad
        // spins never consult it — so a lockout costs a bonus, never a
        // purchase.
        if (valid) {
            recordTimeAnchor()
        }
        return valid
    }

    fun getCoins(): Int {
        val raw = prefs.getInt("bp_coins", 150)
        return SecurityGuard.sanitizeCoins(raw)
    }

    fun setCoins(amount: Int) {
        val sanitized = SecurityGuard.sanitizeCoins(amount)
        prefs.edit()
            .putInt("bp_coins", sanitized)
            .putString("bp_sec_sig", currentSignature(coinsOverride = sanitized))
            .apply()
    }

    /**
     * Pass 56: one-editor claim grant. Every claim flow used to write its
     * claimed-flag in one apply(), then coins, then gems, then boosters in
     * separate apply() calls — a process kill between flushes left the
     * reward marked claimed but never paid (permanently lost: the guard
     * blocks any re-claim), and the Daily Gift flow had the reverse order
     * (reward first, claim date after), so a kill there paid twice.
     * [markClaimed] writes the claim marker into the SAME editor as the
     * sanitized coin/gem balances, booster grants and the integrity
     * signature, so every on-disk snapshot is either fully unclaimed or
     * fully claimed-and-paid. Null balances are left untouched.
     */
    fun grantClaimReward(
        newCoins: Int? = null,
        newGems: Int? = null,
        boosterGrants: Map<String, Int> = emptyMap(),
        markClaimed: SharedPreferences.Editor.() -> Unit
    ) {
        val safeCoins = newCoins?.let { SecurityGuard.sanitizeCoins(it) }
        val safeGems = newGems?.let { SecurityGuard.sanitizeGems(it) }
        val counts = getAllBoosterCounts()
        var newBoostersSum = counts.values.sum()
        val newBoosterCounts = boosterGrants.mapValues { (boosterId, amount) ->
            val newCount = (getBoosterCount(boosterId) + amount).coerceAtLeast(0)
            if (counts.containsKey(boosterId)) {
                newBoostersSum += newCount - (counts[boosterId] ?: 0)
            }
            newCount
        }
        val editor = prefs.edit()
        editor.markClaimed()
        if (safeCoins != null) editor.putInt("bp_coins", safeCoins)
        if (safeGems != null) editor.putInt("bp_gems", safeGems)
        newBoosterCounts.forEach { (boosterId, newCount) ->
            editor.putInt("bp_booster_$boosterId", newCount)
        }
        editor.putString(
            "bp_sec_sig",
            currentSignature(
                coinsOverride = safeCoins,
                gemsOverride = safeGems,
                boostersSumOverride = newBoostersSum
            )
        )
        editor.apply()
    }

    fun getGems(): Int {
        val raw = prefs.getInt("bp_gems", 10)
        return SecurityGuard.sanitizeGems(raw)
    }

    fun setGems(amount: Int) {
        val sanitized = SecurityGuard.sanitizeGems(amount)
        prefs.edit()
            .putInt("bp_gems", sanitized)
            .putString("bp_sec_sig", currentSignature(gemsOverride = sanitized))
            .apply()
    }

    // Hammers
    fun getUnlockedHammers(): Set<String> {
        return prefs.getStringSet("bp_hammers", setOf("hammer_wood")) ?: setOf("hammer_wood")
    }
    fun unlockHammer(hammerId: String) {
        val current = getUnlockedHammers().toMutableSet()
        current.add(hammerId)
        prefs.edit().putStringSet("bp_hammers", current).apply()
    }
    fun getEquippedHammer(): String = prefs.getString("bp_eq_hammer", "hammer_wood") ?: "hammer_wood"
    fun setEquippedHammer(hammerId: String) = prefs.edit().putString("bp_eq_hammer", hammerId).apply()

    // Frames
    fun getUnlockedFrames(): Set<String> {
        return prefs.getStringSet("bp_frames", setOf("frame_minimal")) ?: setOf("frame_minimal")
    }
    fun unlockFrame(frameId: String) {
        val current = getUnlockedFrames().toMutableSet()
        current.add(frameId)
        prefs.edit().putStringSet("bp_frames", current).apply()
    }
    fun getEquippedFrame(): String = prefs.getString("bp_eq_frame", "frame_minimal") ?: "frame_minimal"
    fun setEquippedFrame(frameId: String) = prefs.edit().putString("bp_eq_frame", frameId).apply()

    // Blades
    fun getUnlockedBlades(): Set<String> {
        return prefs.getStringSet("bp_blades", setOf("blade_classic")) ?: setOf("blade_classic")
    }
    fun unlockBlade(bladeId: String) {
        val current = getUnlockedBlades().toMutableSet()
        current.add(bladeId)
        prefs.edit().putStringSet("bp_blades", current).apply()
    }
    fun getEquippedBlade(): String = prefs.getString("bp_eq_blade", "blade_classic") ?: "blade_classic"
    fun setEquippedBlade(bladeId: String) = prefs.edit().putString("bp_eq_blade", bladeId).apply()

    // Flames & Auras
    fun getUnlockedFlames(): Set<String> {
        return prefs.getStringSet("bp_flames", setOf("flame_ember")) ?: setOf("flame_ember")
    }
    fun unlockFlame(flameId: String) {
        val current = getUnlockedFlames().toMutableSet()
        current.add(flameId)
        prefs.edit().putStringSet("bp_flames", current).apply()
    }
    fun getEquippedFlame(): String = prefs.getString("bp_eq_flame", "flame_ember") ?: "flame_ember"
    fun setEquippedFlame(flameId: String) = prefs.edit().putString("bp_eq_flame", flameId).apply()

    // Balloon Skins (Pass 5: mirrors the HammerSkin plumbing)
    fun getUnlockedBalloonSkins(): Set<String> {
        return prefs.getStringSet("bp_balloon_skins", setOf("balloon_classic")) ?: setOf("balloon_classic")
    }
    fun unlockBalloonSkin(skinId: String) {
        val current = getUnlockedBalloonSkins().toMutableSet()
        current.add(skinId)
        prefs.edit().putStringSet("bp_balloon_skins", current).apply()
    }
    fun getEquippedBalloonSkin(): String = prefs.getString("bp_eq_balloon_skin", "balloon_classic") ?: "balloon_classic"
    fun setEquippedBalloonSkin(skinId: String) = prefs.edit().putString("bp_eq_balloon_skin", skinId).apply()

    // Themes
    fun getUnlockedThemes(): Set<String> {
        val set = prefs.getStringSet("bp_themes", setOf("theme_sunset_twilight", "theme_obsidian")) ?: setOf("theme_sunset_twilight", "theme_obsidian")
        return set + "theme_sunset_twilight"
    }
    fun unlockTheme(themeId: String) {
        val current = getUnlockedThemes().toMutableSet()
        current.add(themeId)
        prefs.edit().putStringSet("bp_themes", current).apply()
    }
    fun getEquippedTheme(): String {
        val stored = prefs.getString("bp_eq_theme", "theme_sunset_twilight") ?: "theme_sunset_twilight"
        return if (stored == "theme_crimson_black") "theme_sunset_twilight" else stored
    }
    fun setEquippedTheme(themeId: String) = prefs.edit().putString("bp_eq_theme", themeId).apply()

    // Campaign Levels (Up to 200 Stages)
    // Pass 23: plain per-launch counter (outside the signed payload) —
    // lets the App Open ad start from the second ever launch instead of
    // waiting for a first stage completion, so ads are actually seen.
    fun recordLaunchAndGetCount(): Int {
        val next = prefs.getInt("bp_launch_count", 0) + 1
        prefs.edit().putInt("bp_launch_count", next).apply()
        return next
    }

    fun getCompletedLevels(): Map<Int, Int> {
        val result = mutableMapOf<Int, Int>()
        for (i in 1..SecurityGuard.MAX_CAMPAIGN_LEVEL) {
            val stars = prefs.getInt("bp_lvl_$i", 0)
            if (stars > 0) {
                result[i] = SecurityGuard.sanitizeStars(stars)
            }
        }
        return result
    }
    fun setLevelStars(level: Int, stars: Int) {
        val safeLvl = SecurityGuard.sanitizeLevel(level)
        val safeStars = SecurityGuard.sanitizeStars(stars)
        val prev = prefs.getInt("bp_lvl_$safeLvl", 0)
        if (safeStars > prev) {
            val prevInSum = if (prev > 0) SecurityGuard.sanitizeStars(prev) else 0
            val newStarsSum = getCompletedLevels().values.sum() - prevInSum + safeStars
            prefs.edit()
                .putInt("bp_lvl_$safeLvl", safeStars)
                .putString("bp_sec_sig", currentSignature(starsSumOverride = newStarsSum))
                .apply()
        }
    }

    /**
     * Pass 58: one-editor stage-clear commit. stageClear() used to write
     * fail-count reset, assist clear, max combo, win streak, high score,
     * level stars, coins and gems in eight separate apply() flushes. A
     * process kill after the stars landed but before the coins did left
     * the stage marked cleared (so any re-clear paid only the 25% replay
     * taper) with the full first-clear reward never paid — permanently
     * lost, the same claimed-but-unpaid class as Pass 56. A kill after
     * the streak but before the stars double-counted the streak on the
     * re-clear. Everything stage-end now lands in ONE editor with the
     * integrity signature computed from the pending values, so every
     * on-disk snapshot is either not-cleared or cleared-and-paid.
     * Returns the new win streak.
     */
    fun commitStageClear(
        level: Int,
        stars: Int,
        score: Int,
        maxCombo: Int,
        newCoins: Int,
        newGems: Int
    ): Int {
        val safeLvl = SecurityGuard.sanitizeLevel(level)
        val safeStars = SecurityGuard.sanitizeStars(stars)
        val prevStars = prefs.getInt("bp_lvl_$safeLvl", 0)
        val prevInSum = if (prevStars > 0) SecurityGuard.sanitizeStars(prevStars) else 0
        val keptStars = maxOf(prevStars, safeStars)
        val newStarsSum = getCompletedLevels().values.sum() - prevInSum +
            (if (keptStars > 0) SecurityGuard.sanitizeStars(keptStars) else 0)
        val safeCoins = SecurityGuard.sanitizeCoins(newCoins)
        val safeGems = SecurityGuard.sanitizeGems(newGems)
        val newHighScore = maxOf(getLifetimeHighScore(), SecurityGuard.sanitizeHighScore(score))
        val newPops = (prefs.getInt("stat_pops", 0) + pendingLifetimePops).coerceAtLeast(0)
        pendingLifetimePops = 0
        val newWinStreak = getWinStreak() + 1
        val editor = prefs.edit()
            .putInt("bp_fail_count_$safeLvl", 0)
            .putBoolean("bp_assist_pending_$safeLvl", false)
            .putInt("bp_win_streak", newWinStreak)
            .putInt("stat_high_score", newHighScore)
            .putInt("stat_pops", newPops)
            .putInt("bp_coins", safeCoins)
            .putInt("bp_gems", safeGems)
        if (newWinStreak > getBestWinStreak()) {
            editor.putInt("bp_best_win_streak", newWinStreak)
        }
        if (maxCombo > getLifetimeMaxCombo()) {
            editor.putInt("stat_max_combo", maxCombo)
        }
        if (keptStars > 0) {
            editor.putInt("bp_lvl_$safeLvl", keptStars)
        }
        if (safeLvl == 1 && !hasCompletedTutorial()) {
            editor.putBoolean("has_completed_tutorial", true)
            editor.putInt("bp_ftue_step", 3)
        }
        editor.putString(
            "bp_sec_sig",
            currentSignature(
                coinsOverride = safeCoins,
                gemsOverride = safeGems,
                highScoreOverride = newHighScore,
                popsOverride = newPops,
                starsSumOverride = newStarsSum
            )
        )
        editor.apply()
        return newWinStreak
    }

    /**
     * Pass 58: one-editor campaign stage-fail commit — the mirror of
     * [commitStageClear]. gameOver() wrote win-streak reset, fail count,
     * assist-pending and consolation coins in separate flushes: a kill
     * after the fail count landed but before the assist/coins did counted
     * the fail while silently eating the kindness assist and the 10-coin
     * consolation. [countFail] is false for a post-revive game over (same
     * attempt, no double-count); [newCoins] is null when the consolation
     * was already paid. Returns whether an assist is now pending.
     */
    fun commitStageFail(
        level: Int,
        countFail: Boolean,
        score: Int,
        maxCombo: Int,
        newCoins: Int?
    ): Boolean {
        val safeLvl = SecurityGuard.sanitizeLevel(level)
        val fails = if (countFail) getStageFailCount(safeLvl) + 1 else getStageFailCount(safeLvl)
        val assistPending = isAssistPending(safeLvl) || (countFail && fails >= 2)
        val safeCoins = newCoins?.let { SecurityGuard.sanitizeCoins(it) }
        val newHighScore = maxOf(getLifetimeHighScore(), SecurityGuard.sanitizeHighScore(score))
        val newPops = (prefs.getInt("stat_pops", 0) + pendingLifetimePops).coerceAtLeast(0)
        pendingLifetimePops = 0
        val editor = prefs.edit()
            .putInt("bp_win_streak", 0)
            .putInt("stat_high_score", newHighScore)
            .putInt("stat_pops", newPops)
        if (countFail) {
            editor.putInt("bp_fail_count_$safeLvl", fails)
            if (assistPending) {
                editor.putBoolean("bp_assist_pending_$safeLvl", true)
            }
        }
        if (maxCombo > getLifetimeMaxCombo()) {
            editor.putInt("stat_max_combo", maxCombo)
        }
        if (safeCoins != null) {
            editor.putInt("bp_coins", safeCoins)
        }
        editor.putString(
            "bp_sec_sig",
            currentSignature(
                coinsOverride = safeCoins,
                highScoreOverride = newHighScore,
                popsOverride = newPops
            )
        )
        editor.apply()
        return assistPending
    }

    /**
     * Pass 59: one-editor run-end commit for endless/custom runs — the
     * non-campaign mirror of [commitStageClear]/[commitStageFail].
     * customChallengeClear(), the non-campaign gameOver() branch and
     * finishEndlessRun() each wrote buffered lifetime pops, lifetime
     * high score, endless best and max combo in separate apply()
     * flushes (each with its own signature): a process kill mid-sequence
     * kept whichever stats had landed and silently dropped the rest, so
     * a record endless run could keep its pops but lose its best.
     * [endlessMode] is null for custom runs (no endless best);
     * [updateLifetimeHigh] is false only for a finishEndlessRun that
     * must not save the best. Everything lands in ONE editor with the
     * signature computed from the pending values.
     */
    fun commitRunEnd(
        endlessMode: String?,
        score: Int,
        maxCombo: Int,
        updateLifetimeHigh: Boolean = true
    ) {
        val sanitized = SecurityGuard.sanitizeHighScore(score)
        val newHighScore = if (updateLifetimeHigh) {
            maxOf(getLifetimeHighScore(), sanitized)
        } else {
            getLifetimeHighScore()
        }
        val newPops = (prefs.getInt("stat_pops", 0) + pendingLifetimePops).coerceAtLeast(0)
        pendingLifetimePops = 0
        val editor = prefs.edit()
            .putInt("stat_pops", newPops)
        if (updateLifetimeHigh) {
            editor.putInt("stat_high_score", newHighScore)
        }
        if (endlessMode != null && sanitized > getEndlessHighScore(endlessMode)) {
            editor.putInt("endless_high_score_$endlessMode", sanitized)
        }
        if (maxCombo > getLifetimeMaxCombo()) {
            editor.putInt("stat_max_combo", maxCombo)
        }
        editor.putString(
            "bp_sec_sig",
            currentSignature(highScoreOverride = newHighScore, popsOverride = newPops)
        )
        editor.apply()
    }

    // Star Milestones Track (Star Road)
    fun getClaimedStarMilestones(): Set<Int> {
        val strings = prefs.getStringSet("bp_claimed_star_milestones", emptySet()) ?: emptySet()
        return strings.mapNotNull { it.toIntOrNull() }.toSet()
    }
    fun claimStarMilestone(starCount: Int) {
        val current = getClaimedStarMilestones().toMutableSet()
        current.add(starCount)
        prefs.edit().putStringSet("bp_claimed_star_milestones", current.map { it.toString() }.toSet()).apply()
    }

    // Skills
    fun getUnlockedSkills(): Set<String> {
        return prefs.getStringSet("bp_skills", setOf("skill_slice")) ?: setOf("skill_slice")
    }
    fun unlockSkill(skillId: String) {
        val current = getUnlockedSkills().toMutableSet()
        current.add(skillId)
        prefs.edit().putStringSet("bp_skills", current).apply()
    }
    fun getEquippedSkill(): String = prefs.getString("bp_eq_skill", "skill_slice") ?: "skill_slice"
    fun setEquippedSkill(skillId: String) = prefs.edit().putString("bp_eq_skill", skillId).apply()

    fun getSkillLevel(skillId: String): Int = prefs.getInt("bp_skill_lvl_$skillId", 1).coerceIn(1, 10)
    fun setSkillLevel(skillId: String, level: Int) = prefs.edit().putInt("bp_skill_lvl_$skillId", level.coerceIn(1, 10)).apply()

    // Daily Wheel & Timeline
    fun getLastDailySpinTimestamp(): Long = prefs.getLong("last_daily_spin_ts", 0L)
    fun setLastDailySpinTimestamp(ts: Long) {
        prefs.edit().putLong("last_daily_spin_ts", ts).apply()
        // Pass 49: advance the anchor only when the clock reads sane.
        // Claiming a paid/ad spin used to re-anchor unconditionally, which
        // laundered a spoofed clock into the anchor — the next free-spin
        // check then compared spoofed-now against spoofed-anchor and
        // passed. isTimeIntegrityValid() advances the anchor itself on a
        // pass and leaves it alone on a fail, so this call is the whole
        // fix; a legit claim (sane clock) anchors exactly as before.
        isTimeIntegrityValid()
    }

    fun getDailyStreakDay(): Int = prefs.getInt("daily_streak_day", 1).coerceIn(1, 7)
    fun setDailyStreakDay(day: Int) = prefs.edit().putInt("daily_streak_day", day.coerceIn(1, 7)).apply()

    // Pass 28 (audit B2) / Pass 34: Instant Spin daily counter — a counter +
    // calendar-date key pair, following the Daily Gifts track pattern below.
    // Pass 34 keeps the counter as bookkeeping only: the B2 price change
    // (15 gems + 5/day cap) was NOT owner-approved, so nothing enforces a
    // cap and the live price (50 coins / 3 gems) is unchanged. Keys live
    // OUTSIDE the signed payload (same reasoning as the Pass 8/9 counters),
    // so these writes can never trip the integrity repair.
    fun getInstantSpinDate(): String =
        prefs.getString("bp_instant_spin_date", "") ?: ""

    fun getInstantSpinCountToday(): Int =
        prefs.getInt("bp_instant_spin_count", 0).coerceAtLeast(0)

    // Pass 30 (audit A5): same daily-counter pattern for rewarded-ad
    // coin/gem grants — the rewarded ad paid 250 coins + 10 gems with no
    // daily limit at all. Keys live OUTSIDE the signed payload, like the
    // instant-spin counter above (economy pacing only).
    fun getRewardedCoinsDate(): String =
        prefs.getString("bp_rewarded_coins_date", "") ?: ""

    fun getRewardedCoinsCountToday(): Int =
        prefs.getInt("bp_rewarded_coins_count", 0).coerceAtLeast(0)

    fun setRewardedCoinsUsage(count: Int, dateStr: String) =
        prefs.edit()
            .putInt("bp_rewarded_coins_count", count.coerceAtLeast(0))
            .putString("bp_rewarded_coins_date", dateStr)
            .apply()

    fun setInstantSpinUsage(count: Int, dateStr: String) =
        prefs.edit()
            .putInt("bp_instant_spin_count", count.coerceAtLeast(0))
            .putString("bp_instant_spin_date", dateStr)
            .apply()

    // Milestone Chests
    fun getClaimedMilestoneChests(): Set<Int> {
        val strSet = prefs.getStringSet("claimed_milestone_chests", emptySet()) ?: emptySet()
        return strSet.mapNotNull { it.toIntOrNull() }.toSet()
    }
    fun claimMilestoneChest(level: Int) {
        val current = getClaimedMilestoneChests().map { it.toString() }.toMutableSet()
        current.add(level.toString())
        prefs.edit()
            .putStringSet("claimed_milestone_chests", current)
            .putString("bp_sec_sig", currentSignature())
            .apply()
    }

    // Stats
    // Pass 30 (audit P4): lifetime pops used to hit SharedPreferences AND
    // recompute the SHA-256 integrity signature on EVERY pop — the hottest
    // call in the game. Pops now accumulate in memory and are flushed to
    // prefs (through the exact same signed write as before) on stage end,
    // pause and app background via flushLifetimePops(). getLifetimePops()
    // returns persisted + pending, so quest progress and profile stats
    // stay live mid-stage. stat_pops stays INSIDE the signed payload, so
    // the flush must go through this path (which re-signs) — unchanged.
    private var pendingLifetimePops = 0

    fun getLifetimePops(): Int = prefs.getInt("stat_pops", 0) + pendingLifetimePops

    fun addLifetimePops(count: Int) {
        pendingLifetimePops = (pendingLifetimePops + count).coerceAtLeast(0)
    }

    fun flushLifetimePops() {
        if (pendingLifetimePops == 0) return
        val updated = (prefs.getInt("stat_pops", 0) + pendingLifetimePops).coerceAtLeast(0)
        pendingLifetimePops = 0
        prefs.edit()
            .putInt("stat_pops", updated)
            .putString("bp_sec_sig", currentSignature(popsOverride = updated))
            .apply()
    }

    fun getLifetimeHighScore(): Int = SecurityGuard.sanitizeHighScore(prefs.getInt("stat_high_score", 0))
    fun updateLifetimeHighScore(score: Int) {
        val sanitized = SecurityGuard.sanitizeHighScore(score)
        if (sanitized > getLifetimeHighScore()) {
            prefs.edit()
                .putInt("stat_high_score", sanitized)
                .putString("bp_sec_sig", currentSignature(highScoreOverride = sanitized))
                .apply()
        }
    }

    fun getEndlessHighScore(mode: String): Int = SecurityGuard.sanitizeHighScore(prefs.getInt("endless_high_score_$mode", 0))
    fun updateEndlessHighScore(mode: String, score: Int) {
        val sanitized = SecurityGuard.sanitizeHighScore(score)
        if (sanitized > getEndlessHighScore(mode)) {
            // One editor for the endless best, the lifetime best (when it
            // also moves) and the signature — see Pass 55 note above.
            val editor = prefs.edit().putInt("endless_high_score_$mode", sanitized)
            if (sanitized > getLifetimeHighScore()) {
                editor.putInt("stat_high_score", sanitized)
                editor.putString("bp_sec_sig", currentSignature(highScoreOverride = sanitized))
            } else {
                editor.putString("bp_sec_sig", currentSignature())
            }
            editor.apply()
        }
    }

    fun getLifetimeMaxCombo(): Int = prefs.getInt("stat_max_combo", 1)
    fun updateLifetimeMaxCombo(combo: Int) {
        if (combo > getLifetimeMaxCombo()) {
            prefs.edit().putInt("stat_max_combo", combo).apply()
        }
    }

    fun getWheelSpins(): Int = prefs.getInt("stat_wheel_spins", 0)
    fun incrementWheelSpins() = prefs.edit().putInt("stat_wheel_spins", getWheelSpins() + 1).apply()

    fun getClaimedQuests(): Set<String> = prefs.getStringSet("claimed_quests", emptySet()) ?: emptySet()
    fun claimQuest(questId: String) {
        val current = getClaimedQuests().toMutableSet()
        current.add(questId)
        prefs.edit().putStringSet("claimed_quests", current).apply()
    }

    // Achievements & Milestone Badges
    fun getClaimedAchievements(): Set<String> = prefs.getStringSet("claimed_achievements", emptySet()) ?: emptySet()
    fun claimAchievement(achievementId: String) {
        val current = getClaimedAchievements().toMutableSet()
        current.add(achievementId)
        prefs.edit().putStringSet("claimed_achievements", current).apply()
    }

    // First-time Onboarding Tutorial
    fun hasCompletedTutorial(): Boolean = prefs.getBoolean("has_completed_tutorial", false)
    fun setCompletedTutorial(completed: Boolean) = prefs.edit().putBoolean("has_completed_tutorial", completed).apply()

    // In-game Boosters (Candy Crush style).
    // Pre-game Time (+15s) booster defaults to 0 so existing saves' booster-sum
    // signature stays 100% unchanged while never granting a free booster.
    fun getBoosterCount(boosterId: String): Int {
        val defaultCount = if (boosterId == "booster_time") 0 else 3
        return prefs.getInt("bp_booster_$boosterId", defaultCount).coerceAtLeast(0)
    }

    /**
     * Pass 5 (L1): the integrity signature COVERS the booster total, so every
     * booster write must re-save the signature here — the single choke point.
     * Previously buy/use left the signature stale and the next launch's
     * verifyAndRepairIntegrity() treated the honest save as tampered,
     * clamping the player's coins to 1,500 and gems to 50.
     */
    fun setBoosterCount(boosterId: String, count: Int) {
        val safeCount = count.coerceAtLeast(0)
        val counts = getAllBoosterCounts()
        val newBoostersSum = if (counts.containsKey(boosterId)) {
            counts.values.sum() - (counts[boosterId] ?: 0) + safeCount
        } else {
            counts.values.sum()
        }
        prefs.edit()
            .putInt("bp_booster_$boosterId", safeCount)
            .putString("bp_sec_sig", currentSignature(boostersSumOverride = newBoostersSum))
            .apply()
    }
    fun consumeBooster(boosterId: String): Boolean {
        val count = getBoosterCount(boosterId)
        if (count > 0) {
            setBoosterCount(boosterId, count - 1)
            return true
        }
        return false
    }
    fun addBooster(boosterId: String, amount: Int = 1) {
        setBoosterCount(boosterId, getBoosterCount(boosterId) + amount)
    }
    /**
     * Pass 4: single-path booster purchase. Checks the coin balance, deducts
     * exactly [coinPrice] and adds exactly 1 charge as one operation.
     * Returns false (changing nothing) when coins are insufficient.
     */
    fun purchaseBoosterWithCoins(boosterId: String, coinPrice: Int): Boolean {
        val coins = getCoins()
        if (coins < coinPrice) return false
        // Pass 55: charge + grant + signature in one editor — the old
        // setCoins()-then-addBooster() pair could lose the booster (but
        // keep the charge) if the process died between the two flushes.
        val newCoins = SecurityGuard.sanitizeCoins(coins - coinPrice)
        val newCount = getBoosterCount(boosterId) + 1
        val counts = getAllBoosterCounts()
        val newBoostersSum = if (counts.containsKey(boosterId)) {
            counts.values.sum() - (counts[boosterId] ?: 0) + newCount
        } else {
            counts.values.sum()
        }
        prefs.edit()
            .putInt("bp_coins", newCoins)
            .putInt("bp_booster_$boosterId", newCount)
            .putString(
                "bp_sec_sig",
                currentSignature(coinsOverride = newCoins, boostersSumOverride = newBoostersSum)
            )
            .apply()
        return true
    }

    /** Gem twin of [purchaseBoosterWithCoins]. */
    fun purchaseBoosterWithGems(boosterId: String, gemPrice: Int): Boolean {
        val gems = getGems()
        if (gems < gemPrice) return false
        // Pass 55: same one-editor charge + grant + signature as the
        // coin twin above.
        val newGems = SecurityGuard.sanitizeGems(gems - gemPrice)
        val newCount = getBoosterCount(boosterId) + 1
        val counts = getAllBoosterCounts()
        val newBoostersSum = if (counts.containsKey(boosterId)) {
            counts.values.sum() - (counts[boosterId] ?: 0) + newCount
        } else {
            counts.values.sum()
        }
        prefs.edit()
            .putInt("bp_gems", newGems)
            .putInt("bp_booster_$boosterId", newCount)
            .putString(
                "bp_sec_sig",
                currentSignature(gemsOverride = newGems, boostersSumOverride = newBoostersSum)
            )
            .apply()
        return true
    }

    // Pass 8: Kindness Assist + Win-Streak Fuel persistence.
    // INTEGRITY: these keys live OUTSIDE the signed payload.
    // SecurityGuard.computeSignature() covers ONLY coins, gems, lifetime
    // high score, lifetime pops, the completed-levels star sum and the
    // booster-count sum — fail counts, the assist flag and the win streak
    // are none of those, so plain prefs writes here can never make
    // verifyAndRepairIntegrity() mistake an honest save for a tampered one
    // (the Pass 5 L1 clamp bug). The one signed value the assist touches —
    // the free Freeze charge — is granted through addBooster()/
    // setBoosterCount(), the sanctioned choke point that re-saves the
    // signature on every write.
    fun getStageFailCount(stage: Int): Int =
        prefs.getInt("bp_fail_count_$stage", 0).coerceAtLeast(0)

    fun setStageFailCount(stage: Int, count: Int) =
        prefs.edit().putInt("bp_fail_count_$stage", count.coerceAtLeast(0)).apply()

    fun isAssistPending(stage: Int): Boolean =
        prefs.getBoolean("bp_assist_pending_$stage", false)

    fun setAssistPending(stage: Int, pending: Boolean) =
        prefs.edit().putBoolean("bp_assist_pending_$stage", pending).apply()

    fun getWinStreak(): Int = prefs.getInt("bp_win_streak", 0).coerceAtLeast(0)

    fun setWinStreak(streak: Int) {
        val safe = streak.coerceAtLeast(0)
        val editor = prefs.edit().putInt("bp_win_streak", safe)
        if (safe > getBestWinStreak()) {
            editor.putInt("bp_best_win_streak", safe)
        }
        editor.apply()
    }

    // Pass 32: All new state uses plain SharedPreferences keys OUTSIDE
    // SecurityGuard.computeSignature(). Currency/booster payouts NEVER write
    // raw prefs — they go exclusively through setCoins/setGems/addBooster.
    fun getBestWinStreak(): Int = prefs.getInt("bp_best_win_streak", getWinStreak()).coerceAtLeast(0)

    fun setBestWinStreak(best: Int) =
        prefs.edit().putInt("bp_best_win_streak", best.coerceAtLeast(0)).apply()

    fun getFtueStep(): Int = prefs.getInt("bp_ftue_step", 0).coerceAtLeast(0)

    fun setFtueStep(step: Int) =
        prefs.edit().putInt("bp_ftue_step", step.coerceAtLeast(0)).apply()

    fun hasSeenCoach(id: String): Boolean =
        prefs.getBoolean("bp_coach_$id", false)

    fun setSeenCoach(id: String, seen: Boolean = true) =
        prefs.edit().putBoolean("bp_coach_$id", seen).apply()

    fun getLifetimeSpecialPops(): Int =
        prefs.getInt("bp_stat_special_pops", 0).coerceAtLeast(0)

    fun addLifetimeSpecialPops(count: Int = 1) {
        if (count <= 0) return
        prefs.edit().putInt("bp_stat_special_pops", getLifetimeSpecialPops() + count).apply()
    }

    fun getFirstLaunchDate(): String =
        prefs.getString("bp_first_launch_date", "") ?: ""

    fun ensureFirstLaunchDate(todayDateStr: String): String {
        val existing = getFirstLaunchDate()
        if (existing.isNotEmpty()) return existing
        prefs.edit().putString("bp_first_launch_date", todayDateStr).apply()
        return todayDateStr
    }

    // Rotating Daily Missions (plain prefs keys, deterministic per local date)
    fun getMissionsDate(): String = prefs.getString("bp_missions_date", "") ?: ""

    fun getMissionsIds(): List<String> {
        val raw = prefs.getString("bp_missions_ids", "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun getMissionProgress(slot: Int): Int =
        prefs.getInt("bp_mission_prog_$slot", 0).coerceAtLeast(0)

    fun setMissionProgress(slot: Int, progress: Int) =
        prefs.edit().putInt("bp_mission_prog_$slot", progress.coerceAtLeast(0)).apply()

    fun isMissionClaimed(slot: Int): Boolean =
        prefs.getBoolean("bp_mission_claimed_$slot", false)

    fun setMissionClaimed(slot: Int, claimed: Boolean) =
        prefs.edit().putBoolean("bp_mission_claimed_$slot", claimed).apply()

    fun getMissionsBasePops(): Int = prefs.getInt("bp_missions_base_pops", 0).coerceAtLeast(0)
    fun getMissionsBaseSpecials(): Int = prefs.getInt("bp_missions_base_specials", 0).coerceAtLeast(0)
    fun getMissionsBaseStars(): Int = prefs.getInt("bp_missions_base_stars", 0).coerceAtLeast(0)
    fun getMissionsBaseStages(): Int = prefs.getInt("bp_missions_base_stages", 0).coerceAtLeast(0)

    fun ensureDailyMissionsForDate(
        todayDateStr: String,
        poolIds: List<String>,
        currentPops: Int,
        currentSpecials: Int,
        currentStars: Int,
        currentStages: Int
    ): List<String> {
        val existingDate = getMissionsDate()
        val existingIds = getMissionsIds()
        if (existingDate == todayDateStr && existingIds.size == 3) {
            return existingIds
        }
        val rng = java.util.Random(todayDateStr.hashCode().toLong())
        val shuffled = poolIds.toMutableList()
        java.util.Collections.shuffle(shuffled, rng)
        val picked = shuffled.take(3)
        prefs.edit()
            .putString("bp_missions_date", todayDateStr)
            .putString("bp_missions_ids", picked.joinToString(","))
            .putInt("bp_mission_prog_0", 0)
            .putInt("bp_mission_prog_1", 0)
            .putInt("bp_mission_prog_2", 0)
            .putBoolean("bp_mission_claimed_0", false)
            .putBoolean("bp_mission_claimed_1", false)
            .putBoolean("bp_mission_claimed_2", false)
            .putInt("bp_missions_base_pops", currentPops.coerceAtLeast(0))
            .putInt("bp_missions_base_specials", currentSpecials.coerceAtLeast(0))
            .putInt("bp_missions_base_stars", currentStars.coerceAtLeast(0))
            .putInt("bp_missions_base_stages", currentStages.coerceAtLeast(0))
            .apply()
        return picked
    }

    // Shop ad-coins daily counter (display-only cap tracking, plain prefs)
    fun getShopAdCoinsUsedToday(todayDateStr: String): Int {
        val savedDate = prefs.getString("bp_shop_ad_coins_date", "") ?: ""
        return if (savedDate == todayDateStr) {
            prefs.getInt("bp_shop_ad_coins_count", 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    fun incrementShopAdCoinsUsedToday(todayDateStr: String): Int {
        val next = getShopAdCoinsUsedToday(todayDateStr) + 1
        prefs.edit()
            .putString("bp_shop_ad_coins_date", todayDateStr)
            .putInt("bp_shop_ad_coins_count", next)
            .apply()
        return next
    }

    // Pass 9: 7-Day Daily Gifts track persistence (keys live OUTSIDE signed payload)
    fun getDailyTrackDay(): Int = prefs.getInt("bp_daily_track_day", 1).coerceIn(1, 7)

    fun setDailyTrackDay(day: Int) =
        prefs.edit().putInt("bp_daily_track_day", day.coerceIn(1, 7)).apply()

    fun getDailyTrackLastClaimDate(): String =
        prefs.getString("bp_daily_track_last_claim_date", "") ?: ""

    fun setDailyTrackLastClaimDate(dateStr: String) =
        prefs.edit().putString("bp_daily_track_last_claim_date", dateStr).apply()

    fun getAllBoosterCounts(): Map<String, Int> {
        return mapOf(
            "booster_thunder" to getBoosterCount("booster_thunder"),
            "booster_color_bomb" to getBoosterCount("booster_color_bomb"),
            "booster_hammer" to getBoosterCount("booster_hammer"),
            "booster_freeze" to getBoosterCount("booster_freeze"),
            "booster_vortex" to getBoosterCount("booster_vortex"),
            "booster_time" to getBoosterCount("booster_time")
        )
    }

    // Settings
    fun isSoundMuted(): Boolean = prefs.getBoolean("setting_muted", false)
    fun setSoundMuted(muted: Boolean) = prefs.edit().putBoolean("setting_muted", muted).apply()

    fun getSoundVolume(): Float = prefs.getFloat("setting_volume", 1.0f)
    fun setSoundVolume(volume: Float) = prefs.edit().putFloat("setting_volume", volume.coerceIn(0f, 1f)).apply()

    fun isMusicMuted(): Boolean = prefs.getBoolean("setting_music_muted", false)
    fun setMusicMuted(muted: Boolean) = prefs.edit().putBoolean("setting_music_muted", muted).apply()

    fun getMusicVolume(): Float = prefs.getFloat("setting_music_volume", 0.50f)
    fun setMusicVolume(volume: Float) = prefs.edit().putFloat("setting_music_volume", volume.coerceIn(0f, 1f)).apply()

    fun isSfxMuted(): Boolean = prefs.getBoolean("setting_sfx_muted", false)
    fun setSfxMuted(muted: Boolean) = prefs.edit().putBoolean("setting_sfx_muted", muted).apply()

    fun getSfxVolume(): Float = prefs.getFloat("setting_sfx_volume", 1.0f)
    fun setSfxVolume(volume: Float) = prefs.edit().putFloat("setting_sfx_volume", volume.coerceIn(0f, 1f)).apply()

    fun isVibrationEnabled(): Boolean = prefs.getBoolean("setting_vibration", true)
    fun setVibrationEnabled(enabled: Boolean) = prefs.edit().putBoolean("setting_vibration", enabled).apply()

    fun isScreenShakeEnabled(): Boolean = prefs.getBoolean("setting_shake", true)
    fun setScreenShakeEnabled(enabled: Boolean) = prefs.edit().putBoolean("setting_shake", enabled).apply()

    fun getGraphicsQuality(): String = prefs.getString("setting_graphics", "BALANCED") ?: "BALANCED"
    fun setGraphicsQuality(quality: String) = prefs.edit().putString("setting_graphics", quality).apply()

    fun isWideAssistEnabled(): Boolean = prefs.getBoolean("setting_wide_assist", false)
    fun setWideAssistEnabled(enabled: Boolean) = prefs.edit().putBoolean("setting_wide_assist", enabled).apply()

    fun resetAllData() {
        pendingLifetimePops = 0
        // Pass 55: clear + fresh signature in one editor. The signature
        // is over the post-clear defaults (150 coins, 10 gems, booster
        // defaults 3+3+3+3+3+0) — prefs still reads pre-clear values
        // until apply(), so the defaults are spelled out here. The old
        // clear()-then-sign pair could leave a cleared save carrying the
        // pre-reset signature if the process died between flushes.
        prefs.edit()
            .clear()
            .putString("bp_sec_sig", SecurityGuard.computeSignature(150, 10, 0, 0, 0, 15))
            .apply()
    }
}
