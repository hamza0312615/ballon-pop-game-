package com.example.balloonpop.ui.dialogs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.ui.components.CurrencyArt
import com.example.balloonpop.ui.components.JewelButton
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyPanelDialog
import com.example.balloonpop.ui.components.ToyPanelInsetGradient
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.StoryGold
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyOrangeBottom
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyVioletPanel
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight

data class DailyGiftDefinition(
    val day: Int,
    val title: String,
    val rewardSummary: String,
    val iconType: String,
    val amountText: String
)

val DAILY_GIFTS_TRACK = listOf(
    DailyGiftDefinition(1, "Day 1", "50 Coins", "coin", "+50"),
    DailyGiftDefinition(2, "Day 2", "100 Coins", "coin", "+100"),
    DailyGiftDefinition(3, "Day 3", "Freeze", "freeze", "+1"),
    DailyGiftDefinition(4, "Day 4", "150 Coins", "coin", "+150"),
    DailyGiftDefinition(5, "Day 5", "10 Gems", "gem", "+10"),
    DailyGiftDefinition(6, "Day 6", "250 Coins", "coin", "+250"),
    DailyGiftDefinition(7, "Day 7", "Royal Chest", "chest", "500 coins + 25 gems + 5 boosters")
)

/**
 * Reusable 7-Day Daily Gifts Track Content (shared between DailyWheelScreen GIFTS tab
 * and standalone DailyGiftsDialog). Zero emoji, pure Toybox tokens.
 */
@Composable
fun DailyGiftsTrackContent(
    currentDay: Int, // 1..7
    canClaimToday: Boolean,
    streakResetNotice: Boolean = false,
    onClaimToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "dailyPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (streakResetNotice) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF4C112B))
                    .border(1.5.dp, Color(0xFFFF8FAB), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Streak reset — start again with Day 1 today!",
                    fontFamily = NunitoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamText,
                    textAlign = TextAlign.Center
                )
            }
        }

        val completedFullCycleToday = !canClaimToday && currentDay == 1

        // Days 1-6 (2 rows of 3)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (d in 1..3) {
                    val def = DAILY_GIFTS_TRACK[d - 1]
                    val isClaimed = completedFullCycleToday || d < currentDay
                    val isTodayClaimable = (d == currentDay && canClaimToday)
                    val isLocked = !completedFullCycleToday && (if (canClaimToday) d > currentDay else d >= currentDay)
                    DayGiftCard(
                        def = def,
                        isClaimed = isClaimed,
                        isToday = isTodayClaimable,
                        isLocked = isLocked,
                        pulseScale = if (isTodayClaimable) pulseScale else 1f,
                        onClick = { if (isTodayClaimable) onClaimToday() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (d in 4..6) {
                    val def = DAILY_GIFTS_TRACK[d - 1]
                    val isClaimed = completedFullCycleToday || d < currentDay
                    val isTodayClaimable = (d == currentDay && canClaimToday)
                    val isLocked = !completedFullCycleToday && (if (canClaimToday) d > currentDay else d >= currentDay)
                    DayGiftCard(
                        def = def,
                        isClaimed = isClaimed,
                        isToday = isTodayClaimable,
                        isLocked = isLocked,
                        pulseScale = if (isTodayClaimable) pulseScale else 1f,
                        onClick = { if (isTodayClaimable) onClaimToday() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Day 7: Featured Royal Chest Card (Full Width)
        val day7Def = DAILY_GIFTS_TRACK[6]
        val isDay7Claimed = completedFullCycleToday
        val isDay7Today = currentDay == 7 && canClaimToday
        val isDay7Locked = !isDay7Claimed && !isDay7Today
        Day7FeaturedCard(
            def = day7Def,
            isClaimed = isDay7Claimed,
            isToday = isDay7Today,
            isLocked = isDay7Locked,
            pulseScale = if (isDay7Today) pulseScale else 1f,
            onClick = { if (isDay7Today) onClaimToday() }
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (canClaimToday) {
            JewelButton(
                text = "CLAIM DAY $currentDay REWARD",
                style = JewelButtonStyle.SUNSET,
                minHeight = 48.dp,
                onClick = onClaimToday,
                testTag = "daily_gift_claim_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(pulseScale)
            )
        } else {
            JewelButton(
                text = "COME BACK TOMORROW",
                style = JewelButtonStyle.PLUM,
                enabled = false,
                minHeight = 48.dp,
                onClick = {},
                leading = {
                    ToyIcon(
                        glyph = ToyGlyph.CLOCK,
                        size = 16.dp,
                        tint = CreamText,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                },
                testTag = "daily_gift_claimed_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * 7-Day Daily Gifts Dialog restyled onto ToyPanelDialog (zero emoji).
 */
@Composable
fun DailyGiftsDialog(
    currentDay: Int,
    canClaimToday: Boolean,
    streakResetNotice: Boolean = false,
    onClaimToday: () -> Unit,
    onDismiss: () -> Unit
) {
    val dialogSubtitle = when {
        canClaimToday -> "Day $currentDay of 7 • Come back daily for toybox rewards!"
        currentDay == 1 -> "All 7 days claimed! Fresh 7-day track starts tomorrow!"
        else -> "Day ${currentDay - 1} claimed! Come back tomorrow for Day $currentDay!"
    }
    ToyPanelDialog(
        onDismiss = onDismiss,
        ribbonText = "DAILY GIFTS",
        subtitle = dialogSubtitle,
        closeTestTag = "daily_gifts_close_button",
        dialogTestTag = "daily_gifts_dialog"
    ) {
        DailyGiftsTrackContent(
            currentDay = currentDay,
            canClaimToday = canClaimToday,
            streakResetNotice = streakResetNotice,
            onClaimToday = onClaimToday
        )
    }
}

@Composable
private fun DayGiftCard(
    def: DailyGiftDefinition,
    isClaimed: Boolean,
    isToday: Boolean,
    isLocked: Boolean = false,
    pulseScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isToday -> Brush.verticalGradient(listOf(HeroLimeTop, HeroLimeBottom))
        isClaimed || isLocked -> ToyPanelInsetGradient
        else -> Brush.verticalGradient(listOf(ToyVioletPanelLight, ToyVioletPanel))
    }

    val borderColor = when {
        isToday -> ToyGold
        isClaimed -> ToyVioletPanelLight.copy(alpha = 0.55f)
        isLocked -> ToyVioletPanelLight.copy(alpha = 0.35f)
        else -> ToyVioletPanelLight
    }

    val textColor = if (isToday) Color(0xFF1A4301) else CreamText

    Box(
        modifier = modifier
            .scale(pulseScale)
            .height(106.dp)
            .shadow(if (isToday) 8.dp else 2.dp, RoundedCornerShape(16.dp), spotColor = if (isToday) ToyGold else Color(0x33000000))
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(if (isToday) 2.5.dp else 1.5.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, enabled = isToday) { onClick() }
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isLocked) 0.65f else 1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isToday) Color(0x28000000) else ToyVioletPanelDark)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = def.title,
                    fontFamily = Baloo2FontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isToday) Color(0xFF1A4301) else CreamText
                )
                if (isLocked) {
                    ToyIcon(glyph = ToyGlyph.LOCK, size = 10.dp, tint = CreamText.copy(alpha = 0.75f))
                }
            }

            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isClaimed) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(ToyOrangeTop, StoryGold, ToyOrangeBottom)))
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        ToyIcon(glyph = ToyGlyph.CHECK, size = 18.dp, tint = Color.White)
                    }
                } else {
                    when (def.iconType) {
                        "coin" -> CurrencyArt(type = "coin", modifier = Modifier.size(28.dp))
                        "gem" -> CurrencyArt(type = "gem", modifier = Modifier.size(28.dp))
                        "freeze" -> ToyIcon(glyph = ToyGlyph.SNOWFLAKE, size = 26.dp, tint = Color(0xFF38BDF8))
                        else -> ToyIcon(glyph = ToyGlyph.GIFT, size = 26.dp, tint = ToyGold)
                    }
                }
            }

            Text(
                text = if (isClaimed) "CLAIMED" else def.amountText,
                fontFamily = Baloo2FontFamily,
                fontSize = if (isClaimed) 11.sp else 13.sp,
                fontWeight = FontWeight.Black,
                color = if (isClaimed) ToyGold else textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Day7FeaturedCard(
    def: DailyGiftDefinition,
    isClaimed: Boolean,
    isToday: Boolean,
    isLocked: Boolean = false,
    pulseScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isToday -> Brush.horizontalGradient(listOf(ToyVioletPanelLight, Color(0xFF8B47C7), ToyVioletPanelLight))
        isClaimed || isLocked -> ToyPanelInsetGradient
        else -> Brush.horizontalGradient(listOf(ToyVioletPanel, ToyVioletPanelLight, ToyVioletPanel))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(pulseScale)
            .shadow(if (isToday) 10.dp else 4.dp, RoundedCornerShape(18.dp), spotColor = ToyGold)
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
            .border(2.5.dp, if (isLocked) ToyGold.copy(alpha = 0.5f) else ToyGold, RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, enabled = isToday) { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isLocked) 0.72f else 1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isClaimed) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(ToyOrangeTop, StoryGold, ToyOrangeBottom)))
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        ToyIcon(glyph = ToyGlyph.CHECK, size = 20.dp, tint = Color.White)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ToyPanelInsetGradient)
                            .border(1.5.dp, ToyGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        ToyIcon(glyph = ToyGlyph.CHEST, size = 24.dp, tint = ToyGold)
                    }
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DAY 7 • ROYAL CHEST",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = ToyGold
                        )
                        if (isToday) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(HeroLimeTop)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "READY",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF1A4301)
                                )
                            }
                        }
                    }
                    Text(
                        text = def.amountText,
                        fontFamily = NunitoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamText.copy(alpha = 0.9f)
                    )
                }
            }

            when {
                isClaimed -> {
                    Text(
                        text = "CLAIMED",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = ToyGold
                    )
                }
                isLocked -> {
                    ToyIcon(glyph = ToyGlyph.LOCK, size = 20.dp, tint = CreamText.copy(alpha = 0.72f))
                }
                else -> {
                    ToyIcon(glyph = ToyGlyph.CROWN, size = 22.dp, tint = ToyGold)
                }
            }
        }
    }
}
