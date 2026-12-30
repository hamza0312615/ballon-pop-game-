package com.example.balloonpop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.AchievementItem
import com.example.balloonpop.model.DailyMissionState
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.QuestItem
import com.example.balloonpop.ui.components.*
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyVioletPanel
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

/**
 * Pass 32 (Step 7c) — MISSIONS & ACHIEVEMENTS screen.
 * - StageWorldBackdrop + Toy Panel cards + drawn ToyIcons (zero emoji)
 * - Header countdown "New missions in HH:MM" to local midnight + Best Streak stat
 * - Section 1: TODAY'S MISSIONS (3 rotating daily missions with lime CLAIM / gold CLAIMED seal)
 * - Unclaimed legacy DEFAULT_QUESTS whose target is already met appear once as claimable rows
 * - Section 2: ACHIEVEMENTS (12 lifetime achievements on Toy Panel cards)
 */
@Composable
fun QuestsScreen(
    lifetimePops: Int,
    lifetimeMaxCombo: Int,
    completedLevelsCount: Int,
    wheelSpins: Int,
    claimedQuests: Set<String>,
    onClaimQuest: (QuestItem) -> Unit,
    onClose: () -> Unit,
    threeStarStagesCount: Int = 0,
    totalStars: Int = completedLevelsCount * 3,
    lifetimeSpecialPops: Int = 0,
    onQuestProgress: ((QuestItem) -> Int)? = null,
    achievements: List<AchievementItem> = emptyList(),
    claimedAchievements: Set<String> = emptySet(),
    onAchievementProgress: (AchievementItem) -> Int = { 0 },
    onClaimAchievement: (AchievementItem) -> Unit = {},
    dailyMissions: List<DailyMissionState> = emptyList(),
    onClaimDailyMission: (Int) -> Unit = {},
    winStreak: Int = 0,
    bestWinStreak: Int = 0,
    modifier: Modifier = Modifier
) {
    // Live HH:MM countdown to local midnight
    var midnightCountdown by remember { mutableStateOf(formatTimeToMidnight()) }
    LaunchedEffect(Unit) {
        while (true) {
            midnightCountdown = formatTimeToMidnight()
            delay(30_000L)
        }
    }

    // Legacy quests whose target is already met and not yet claimed (migration grace rows)
    val claimableLegacyQuests = remember(
        lifetimePops,
        lifetimeMaxCombo,
        completedLevelsCount,
        threeStarStagesCount,
        totalStars,
        lifetimeSpecialPops,
        wheelSpins,
        claimedQuests,
        onQuestProgress
    ) {
        GameConstants.DEFAULT_QUESTS.filter { quest ->
            if (claimedQuests.contains(quest.id)) return@filter false
            val prog = onQuestProgress?.invoke(quest) ?: when (quest.id) {
                "quest_pop_50", "quest_pop_200" -> lifetimePops
                "quest_combo_5", "quest_combo_10" -> lifetimeMaxCombo
                "quest_spin_wheel" -> wheelSpins
                "quest_stage_5", "quest_stage_10" -> completedLevelsCount
                "quest_stage_clear_3star" -> threeStarStagesCount
                "quest_stars_15" -> totalStars
                "quest_special_pop_10" -> lifetimeSpecialPops
                else -> lifetimePops
            }
            prog >= quest.target
        }
    }

    val effectiveBestStreak = maxOf(bestWinStreak, winStreak)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("quests_screen")
    ) {
        StageWorldBackdrop(showFloor = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top Header Row: Back ToyIconButton + Title + Best Streak Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ToyIconButton(
                    glyph = ToyGlyph.BACK,
                    onClick = onClose,
                    style = JewelButtonStyle.PLUM,
                    visualSize = 44.dp,
                    iconSize = 20.dp,
                    contentDescription = "Back",
                    testTag = "quests_back_button"
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MISSIONS",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = CreamText,
                        letterSpacing = 1.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ToyIcon(glyph = ToyGlyph.CLOCK, size = 13.dp, tint = ToyGold)
                        Text(
                            text = "New missions in $midnightCountdown",
                            fontFamily = NunitoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ToyGold
                        )
                    }
                }

                // Best Streak Stat Chip
                Row(
                    modifier = Modifier
                        .clip(DesignTokens.ShapePill)
                        .background(ToyPanelGradient)
                        .border(1.5.dp, Color(0xFFFF8FAB), DesignTokens.ShapePill)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ToyIcon(glyph = ToyGlyph.FLAME, size = 15.dp, tint = Color(0xFFFF8FAB))
                    Text(
                        text = "Best x$effectiveBestStreak",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = CreamText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // SECTION 1: TODAY'S MISSIONS
                item(key = "header_daily_missions") {
                    val doneCount = dailyMissions.count { it.isComplete }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ToyIcon(glyph = ToyGlyph.CHECKLIST, size = 18.dp, tint = ToyGold)
                            Text(
                                text = "TODAY'S MISSIONS",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGold
                            )
                        }
                        Text(
                            text = "$doneCount/${dailyMissions.size.coerceAtLeast(3)} done",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CreamText.copy(alpha = 0.85f)
                        )
                    }
                }

                val sortedDailyMissions = dailyMissions.sortedBy {
                    when {
                        it.canClaim -> 0
                        !it.claimed -> 1
                        else -> 2
                    }
                }
                items(sortedDailyMissions, key = { "daily_${it.slotIndex}_${it.def.id}" }) { mission ->
                    DailyMissionCard(
                        mission = mission,
                        onClaim = { onClaimDailyMission(mission.slotIndex) }
                    )
                }

                // Legacy unclaimed completed quests (one-time claim grace rows)
                if (claimableLegacyQuests.isNotEmpty()) {
                    item(key = "header_legacy_bonus") {
                        Text(
                            text = "BONUS REWARDS READY",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = HeroLimeTop,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(claimableLegacyQuests, key = { "legacy_${it.id}" }) { quest ->
                        LegacyClaimableQuestCard(
                            quest = quest,
                            onClaim = { onClaimQuest(quest) }
                        )
                    }
                }

                // SECTION 2: ACHIEVEMENTS
                if (achievements.isNotEmpty()) {
                    item(key = "header_achievements") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ToyIcon(glyph = ToyGlyph.TROPHY, size = 18.dp, tint = ToyGold)
                                Text(
                                    text = "ACHIEVEMENTS",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = ToyGold
                                )
                            }
                            Text(
                                text = "${claimedAchievements.size}/${achievements.size} claimed",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = CreamText.copy(alpha = 0.85f)
                            )
                        }
                    }

                    val sortedAchievements = achievements.sortedBy { ach ->
                        val prog = onAchievementProgress(ach).coerceAtMost(ach.target)
                        val claimed = claimedAchievements.contains(ach.id)
                        when {
                            prog >= ach.target && !claimed -> 0
                            !claimed -> 1
                            else -> 2
                        }
                    }
                    items(sortedAchievements, key = { "ach_${it.id}" }) { achievement ->
                        val progress = onAchievementProgress(achievement).coerceAtMost(achievement.target)
                        AchievementItemCard(
                            achievement = achievement,
                            currentProgress = progress,
                            isCompleted = progress >= achievement.target,
                            isClaimed = claimedAchievements.contains(achievement.id),
                            onClaim = { onClaimAchievement(achievement) }
                        )
                    }
                }
            }
        }
    }
}

private fun formatTimeToMidnight(): String {
    val now = Calendar.getInstance()
    val midnight = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMins = ((midnight.timeInMillis - now.timeInMillis).coerceAtLeast(0L) / 60_000L).toInt()
    val h = diffMins / 60
    val m = diffMins % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

private fun missionGlyphFor(id: String): ToyGlyph = when (id) {
    "pop100" -> ToyGlyph.BALLOON
    "clear2" -> ToyGlyph.PLAY
    "stars5" -> ToyGlyph.STAR
    "combo8" -> ToyGlyph.FLAME
    "specials15" -> ToyGlyph.SPARKLE
    "wheel1" -> ToyGlyph.WHEEL
    "endless1" -> ToyGlyph.INFINITY
    "boosters3" -> ToyGlyph.BOLT
    else -> ToyGlyph.CHECKLIST
}

private fun achievementGlyphFor(id: String): ToyGlyph = when {
    id.contains("pop", ignoreCase = true) -> ToyGlyph.BALLOON
    id.contains("combo", ignoreCase = true) -> ToyGlyph.FLAME
    id.contains("star", ignoreCase = true) -> ToyGlyph.STAR
    id.contains("stage", ignoreCase = true) || id.contains("level", ignoreCase = true) -> ToyGlyph.MAP
    id.contains("coin", ignoreCase = true) || id.contains("rich", ignoreCase = true) -> ToyGlyph.COIN
    id.contains("wheel", ignoreCase = true) || id.contains("spin", ignoreCase = true) -> ToyGlyph.WHEEL
    id.contains("boss", ignoreCase = true) -> ToyGlyph.CROWN
    id.contains("booster", ignoreCase = true) -> ToyGlyph.BOLT
    else -> ToyGlyph.TROPHY
}

@Composable
private fun DailyMissionCard(
    mission: DailyMissionState,
    onClaim: () -> Unit
) {
    val pct = (mission.progress.toFloat() / mission.def.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    ToyPanelCard(
        borderColor = when {
            mission.canClaim -> HeroLimeTop
            mission.claimed -> ToyGold.copy(alpha = 0.6f)
            else -> ToyVioletPanelLight
        },
        borderWidth = if (mission.canClaim) 2.2.dp else 1.8.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(ToyPanelInsetGradient)
                    .border(1.5.dp, ToyGold.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ToyIcon(
                    glyph = missionGlyphFor(mission.def.id),
                    size = 24.dp,
                    tint = if (mission.canClaim) HeroLimeTop else ToyGold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = mission.def.sentence,
                    fontFamily = Baloo2FontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CreamText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Progress bar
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
                            .fillMaxWidth(pct)
                            .clip(DesignTokens.ShapePill)
                            .background(
                                Brush.horizontalGradient(
                                    if (mission.isComplete) listOf(HeroLimeBottom, HeroLimeTop)
                                    else listOf(ToyOrangeTop, ToyGold)
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${mission.progress}/${mission.def.target}",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = CreamText.copy(alpha = 0.85f)
                    )

                    // Reward chip
                    Row(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyPanelInsetGradient)
                            .border(1.dp, ToyGold.copy(alpha = 0.65f), DesignTokens.ShapePill)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Pass 71: show EVERY reward part. The old
                        // when{} showed only the first non-zero part,
                        // and every mission pays coins — so the gem
                        // part (clear2/stars5/combo8/specials15/
                        // wheel1/endless1) and boosters3's +1 Freeze
                        // were never advertised on the card, even
                        // though claimDailyMission grants them all.
                        if (mission.def.rewardCoins > 0) {
                            CurrencyArt(type = "coin", modifier = Modifier.size(14.dp))
                            Text(
                                text = "+${mission.def.rewardCoins}",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGold
                            )
                        }
                        if (mission.def.rewardGems > 0) {
                            CurrencyArt(type = "gem", modifier = Modifier.size(14.dp))
                            Text(
                                text = "+${mission.def.rewardGems}",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF9FD8EF)
                            )
                        }
                        if (mission.def.rewardBoosterId != null) {
                            ToyIcon(glyph = ToyGlyph.SNOWFLAKE, size = 14.dp, tint = Color(0xFF38BDF8))
                            Text(
                                text = "+1 Freeze",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF9FD8EF)
                            )
                        }
                    }
                }
            }

            // Action slot: lime CLAIM mini-button or gold CLAIMED seal
            when {
                mission.claimed -> {
                    Box(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyVioletPanelDark)
                            .border(1.5.dp, ToyGold, DesignTokens.ShapePill)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            ToyIcon(glyph = ToyGlyph.CHECK, size = 12.dp, tint = ToyGold)
                            Text(
                                text = "CLAIMED",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGold
                            )
                        }
                    }
                }
                mission.canClaim -> {
                    JewelButton(
                        text = "CLAIM",
                        onClick = onClaim,
                        style = JewelButtonStyle.SUNSET,
                        minHeight = 48.dp,
                        testTag = "claim_daily_mission_${mission.slotIndex}",
                        modifier = Modifier.width(88.dp)
                    )
                }
                else -> {
                    Text(
                        text = "IN PROGRESS",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamText.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegacyClaimableQuestCard(
    quest: QuestItem,
    onClaim: () -> Unit
) {
    ToyPanelCard(borderColor = HeroLimeTop, borderWidth = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ToyPanelInsetGradient)
                    .border(1.5.dp, ToyGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                QuestIconArt(questId = quest.id, modifier = Modifier.size(26.dp))
            }
            val questBadge = if (quest.rewardGems > 0 || quest.rewardCoins >= 200) "BIG QUEST" else "QUEST"
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(DesignTokens.ShapePill)
                            .background(ToyVioletPanelDark)
                            .border(1.dp, ToyGold.copy(alpha = 0.8f), DesignTokens.ShapePill)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = questBadge,
                            fontFamily = Baloo2FontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = ToyGold
                        )
                    }
                    Text(
                        text = quest.title,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (quest.rewardCoins > 0) {
                        CurrencyArt(type = "coin", modifier = Modifier.size(13.dp))
                        Text(
                            text = "+${quest.rewardCoins}",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ToyGold
                        )
                    }
                    if (quest.rewardGems > 0) {
                        CurrencyArt(type = "gem", modifier = Modifier.size(13.dp))
                        Text(
                            text = "+${quest.rewardGems}",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9FD8EF)
                        )
                    }
                }
            }
            JewelButton(
                text = "CLAIM",
                onClick = onClaim,
                style = JewelButtonStyle.SUNSET,
                minHeight = 48.dp,
                testTag = "claim_legacy_quest_${quest.id}",
                modifier = Modifier.width(88.dp)
            )
        }
    }
}

@Composable
private fun AchievementItemCard(
    achievement: AchievementItem,
    currentProgress: Int,
    isCompleted: Boolean,
    isClaimed: Boolean,
    onClaim: () -> Unit
) {
    val progressFraction = (currentProgress.toFloat() / achievement.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    ToyPanelCard(
        borderColor = when {
            isCompleted && !isClaimed -> HeroLimeTop
            isClaimed -> ToyGold.copy(alpha = 0.55f)
            else -> ToyVioletPanelLight
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ToyPanelInsetGradient)
                        .border(1.5.dp, ToyGold.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ToyIcon(
                        glyph = achievementGlyphFor(achievement.id),
                        size = 22.dp,
                        tint = if (isCompleted) ToyGold else CreamText.copy(alpha = 0.8f)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = achievement.title,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = achievement.description,
                        fontFamily = NunitoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CreamText.copy(alpha = 0.8f)
                    )
                }

                // Reward chips with CurrencyArt (zero emoji)
                Column(horizontalAlignment = Alignment.End) {
                    if (achievement.rewardCoins > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CurrencyArt(type = "coin", modifier = Modifier.size(13.dp))
                            Text(
                                text = "+${achievement.rewardCoins}",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGold
                            )
                        }
                    }
                    if (achievement.rewardGems > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CurrencyArt(type = "gem", modifier = Modifier.size(13.dp))
                            Text(
                                text = "+${achievement.rewardGems}",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF9FD8EF)
                            )
                        }
                    }
                }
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
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .clip(DesignTokens.ShapePill)
                        .background(
                            Brush.horizontalGradient(
                                if (isCompleted) listOf(HeroLimeBottom, HeroLimeTop)
                                else listOf(ToyOrangeTop, ToyGold)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$currentProgress / ${achievement.target}",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamText.copy(alpha = 0.85f)
                )
                when {
                    isClaimed -> {
                        Row(
                            modifier = Modifier
                                .clip(DesignTokens.ShapePill)
                                .background(ToyVioletPanelDark)
                                .border(1.2.dp, ToyGold, DesignTokens.ShapePill)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ToyIcon(glyph = ToyGlyph.CHECK, size = 12.dp, tint = ToyGold)
                            Text(
                                text = "CLAIMED",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGold
                            )
                        }
                    }
                    isCompleted -> {
                        JewelButton(
                            text = "CLAIM",
                            onClick = onClaim,
                            style = JewelButtonStyle.SUNSET,
                            minHeight = 48.dp,
                            testTag = "claim_achievement_${achievement.id}",
                            modifier = Modifier.width(92.dp)
                        )
                    }
                    else -> {
                        Text(
                            text = "IN PROGRESS",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CreamText.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}
