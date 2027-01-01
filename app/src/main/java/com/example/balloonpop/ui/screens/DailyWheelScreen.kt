package com.example.balloonpop.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.WheelSegment
import com.example.balloonpop.ui.components.*
import com.example.balloonpop.ui.dialogs.DailyGiftsTrackContent
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyOrangeBottom
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pass 32 (Step 7d) — Combined Daily Rewards Surface (`GIFTS | WHEEL` tabs).
 * - StageWorldBackdrop + Toy Panel cards + CreamText (zero #93C5FD, zero emoji)
 * - Header shows "Day {dailyTrackDay} of 7"
 * - GIFTS tab: 7-day track & Day 7 Royal Chest via DailyGiftsTrackContent
 * - WHEEL tab: keeps wheel & spin paths (onSpinFree / onWatchAdForSpin / onSpinInstant),
 *   removes the duplicate 7-day gem streak ladder UI
 */
@Composable
fun DailyWheelScreen(
    isSpinning: Boolean,
    wheelRotation: Float,
    wonSegment: WheelSegment?,
    dailyStreakDay: Int,
    remainingMillis: Long,
    onSpinFree: () -> Unit,
    onSpinInstant: () -> Unit,
    onWatchAdForSpin: () -> Unit = onSpinFree,
    onClose: () -> Unit,
    // Step 7d combined GIFTS | WHEEL additions (safe defaults for full compatibility)
    initialTab: Int = 1, // 0 = GIFTS, 1 = WHEEL
    dailyTrackDay: Int = dailyStreakDay.coerceIn(1, 7),
    canClaimDailyGift: Boolean = false,
    streakResetNotice: Boolean = false,
    // Pass 50: false while the clock-integrity guard fails, so the free-spin
    // CTA can show the blocked state instead of advertising a spin the
    // ViewModel will refuse. Ad spins and Instant Spins never consult the
    // guard, so they stay available below.
    clockIntegrityOk: Boolean = true,
    onClaimDailyGift: () -> Unit = {},
    // Pass 73: fired when the YOU WON dialog is collected/dismissed so
    // the ViewModel can clear wheelWonSegment. Dismissal used to live
    // only in this screen's remember{}, so leaving and re-entering
    // Daily Rewards re-showed the same already-paid prize dialog
    // ("Added to your balance") on every visit until the next spin.
    onRewardDismissed: () -> Unit = {},
    instantSpinsUsedToday: Int = 0,
    instantSpinDailyCap: Int = 5,
    coins: Int = 0,
    gems: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var liveRemainingMillis by remember(remainingMillis) { mutableLongStateOf(remainingMillis.coerceAtLeast(0L)) }
    var rewardDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(wonSegment) {
        if (wonSegment != null) rewardDismissed = false
    }

    LaunchedEffect(remainingMillis) {
        liveRemainingMillis = remainingMillis.coerceAtLeast(0L)
        while (liveRemainingMillis > 0L) {
            delay(1000L)
            liveRemainingMillis = (liveRemainingMillis - 1000L).coerceAtLeast(0L)
        }
    }

    // Pass 50: the free spin is ready only when the 24h cooldown has
    // elapsed AND the clock-integrity guard passes. The screen used to
    // know only the cooldown, so after a clock change it showed
    // "FREE DAILY SPIN" for a spin spinFortuneWheel() would always
    // refuse (Pass 46's banner was the only, repeated, refusal). The
    // WHEEL tab badge follows this flag too, so it stops advertising a
    // spin that will not land.
    val isFreeReady = liveRemainingMillis <= 0L && clockIntegrityOk
    val timerDisplay = remember(liveRemainingMillis) {
        if (liveRemainingMillis <= 0L) {
            "READY"
        } else {
            val totalSeconds = (liveRemainingMillis + 999L) / 1000L
            val hours = totalSeconds / 3600L
            val mins = (totalSeconds % 3600L) / 60L
            val secs = totalSeconds % 60L
            if (hours > 0L) "${hours}h ${mins}m" else if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("daily_wheel_screen")
    ) {
        StageWorldBackdrop(showFloor = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Back ToyIconButton + Title + Day X of 7 pill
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
                    testTag = "wheel_close_button"
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "DAILY REWARDS",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = CreamText,
                        letterSpacing = 0.8.sp
                    )
                    val headerDayLabel = when {
                        canClaimDailyGift -> "Day $dailyTrackDay of 7"
                        dailyTrackDay == 1 -> "7-Day Track Complete!"
                        else -> "Day ${(dailyTrackDay - 1).coerceAtLeast(1)} of 7 • Claimed"
                    }
                    Text(
                        text = headerDayLabel,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ToyGold
                    )
                }

                Spacer(modifier = Modifier.size(44.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // GIFTS | WHEEL Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DesignTokens.ShapePill)
                    .background(ToyVioletPanelDark)
                    .border(2.dp, ToyVioletPanelLight, DesignTokens.ShapePill)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DailyTabButton(
                    label = "GIFTS",
                    glyph = ToyGlyph.GIFT,
                    selected = selectedTab == 0,
                    badgeDot = canClaimDailyGift,
                    onClick = { selectedTab = 0 },
                    testTag = "daily_tab_gifts",
                    modifier = Modifier.weight(1f)
                )
                DailyTabButton(
                    label = "WHEEL",
                    glyph = ToyGlyph.WHEEL,
                    selected = selectedTab == 1,
                    badgeDot = isFreeReady,
                    onClick = { selectedTab = 1 },
                    testTag = "daily_tab_wheel",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedTab == 0) {
                // GIFTS TAB: 7-Day Track + Day 7 Royal Chest inside ToyPanelCard
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ToyPanelCard(modifier = Modifier.fillMaxWidth()) {
                        DailyGiftsTrackContent(
                            currentDay = dailyTrackDay,
                            canClaimToday = canClaimDailyGift,
                            streakResetNotice = streakResetNotice,
                            onClaimToday = onClaimDailyGift
                        )
                    }
                }
            } else {
                // WHEEL TAB: Fortune Wheel + Free / Ad Spin CTA (no duplicate 7-day gem ladder)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(
                        text = "Spin for coins and gems every day!",
                        fontFamily = NunitoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamText,
                        textAlign = TextAlign.Center
                    )

                    // Giant Fortune Wheel
                    Box(
                        modifier = Modifier
                            .size(296.dp)
                            .testTag("fortune_wheel_canvas"),
                        contentAlignment = Alignment.Center
                    ) {
                        FortuneWheelDisc(
                            rotation = wheelRotation,
                            modifier = Modifier.size(284.dp)
                        )

                        Canvas(modifier = Modifier.size(290.dp)) {
                            val r = size.width / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color.Transparent, ToyGold.copy(alpha = 0.3f), ToyGold),
                                    radius = r
                                ),
                                radius = r,
                                style = Stroke(width = 6f)
                            )
                        }

                        DailyFortuneWheelHubArt(modifier = Modifier.size(56.dp))

                        // Top Pointer Needle pointing down at 12 o'clock
                        Canvas(
                            modifier = Modifier
                                .size(36.dp, 44.dp)
                                .align(Alignment.TopCenter)
                                .offset(y = (-14).dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val needlePath = Path().apply {
                                moveTo(w * 0.15f, 0f)
                                lineTo(w * 0.85f, 0f)
                                lineTo(w * 0.5f, h)
                                close()
                            }
                            drawPath(
                                path = needlePath,
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xFFFFFBEB), ToyGold, ToyOrangeBottom)
                                )
                            )
                            drawPath(
                                path = needlePath,
                                color = Color.White,
                                style = Stroke(width = 2f)
                            )
                        }
                    }

                    // Bottom Spin CTA + Reset Timer
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JewelButton(
                            text = if (isFreeReady) "FREE DAILY SPIN" else "WATCH AD TO SPIN",
                            onClick = {
                                if (isFreeReady) onSpinFree() else onWatchAdForSpin()
                            },
                            enabled = !isSpinning,
                            style = if (isFreeReady) JewelButtonStyle.SUNSET else JewelButtonStyle.GOLD,
                            minHeight = 56.dp,
                            leading = {
                                DailyWheelIconArt(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp)
                                )
                            },
                            testTag = "free_daily_spin_btn",
                            modifier = Modifier.fillMaxWidth(0.92f)
                        )

                        if (!isFreeReady) {
                            val instantCapReached = instantSpinsUsedToday >= instantSpinDailyCap
                            val instantSpinLabel = when {
                                instantCapReached -> "DAILY LIMIT ($instantSpinsUsedToday/$instantSpinDailyCap)"
                                coins >= 50 -> "INSTANT SPIN (50 Coins)"
                                gems >= 3 -> "INSTANT SPIN (3 Gems)"
                                else -> "INSTANT SPIN (50 Coins / 3 Gems)"
                            }
                            JewelButton(
                                text = instantSpinLabel,
                                onClick = onSpinInstant,
                                enabled = !isSpinning && !instantCapReached,
                                style = JewelButtonStyle.PLUM,
                                minHeight = 48.dp,
                                testTag = "instant_spin_btn",
                                modifier = Modifier.fillMaxWidth(0.92f)
                            )
                        }

                        Text(
                            text = when {
                                isFreeReady -> "Free spin available now!"
                                liveRemainingMillis <= 0L && !clockIntegrityOk -> "Daily spin unavailable — device clock changed. Try again later."
                                else -> "Next free spin in $timerDisplay"
                            },
                            fontFamily = NunitoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CreamText.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // Reward Confirmation ToyPanelDialog (zero emoji)
        if (wonSegment != null && !isSpinning && !rewardDismissed) {
            ToyPanelDialog(
                onDismiss = { rewardDismissed = true; onRewardDismissed() },
                ribbonText = "YOU WON!",
                showClose = false,
                usePlatformDialog = false,
                mascotSlot = {
                    PopsterMascot(mood = PopsterMood.CHEER, size = 60.dp)
                },
                heroSlot = {
                    JewelButton(
                        text = "COLLECT",
                        onClick = { rewardDismissed = true; onRewardDismissed() },
                        style = JewelButtonStyle.SUNSET,
                        minHeight = 52.dp,
                        testTag = "wheel_reward_collect_btn",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyArt(
                            type = if (wonSegment.coins > 0) "coin" else "gem",
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            // Pass 50: render the prize from the numbers, like the disc
                            // and the banner do — wonSegment.label carries emoji
                            // ("250 🪙") in an otherwise zero-emoji UI.
                            text = if (wonSegment.gems > 0) "+${wonSegment.gems} Gems" else "+${wonSegment.coins} Coins",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = ToyGold
                        )
                    }
                    Text(
                        text = "Added to your balance",
                        fontFamily = NunitoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamText.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyTabButton(
    label: String,
    glyph: ToyGlyph,
    selected: Boolean,
    badgeDot: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(DesignTokens.ShapePill)
            .background(
                if (selected) Brush.verticalGradient(listOf(HeroLimeTop, HeroLimeBottom))
                else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToyIcon(
            glyph = glyph,
            size = 16.dp,
            tint = if (selected) Color(0xFF1A4301) else CreamText
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = Baloo2FontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            color = if (selected) Color(0xFF1A4301) else CreamText
        )
        if (badgeDot && !selected) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ToyGold)
            )
        }
    }
}

@Composable
private fun FortuneWheelDisc(
    rotation: Float,
    modifier: Modifier = Modifier
) {
    val segments = remember {
        GameConstants.WHEEL_SEGMENTS.map { seg ->
            val lines = if (seg.coins > 0) {
                listOf("%,d".format(seg.coins), "coins")
            } else {
                listOf("${seg.gems}", "gems")
            }
            val luma = 0.2126f * seg.color.red + 0.7152f * seg.color.green + 0.0722f * seg.color.blue
            WheelSegmentItem(
                lines = lines,
                color = seg.color,
                isLightSlice = luma > 0.55f
            )
        }
    }

    val darkSlicePaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 30f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.DKGRAY)
        }
    }
    val lightSlicePaint = remember {
        Paint().apply {
            color = 0xFF2A1B4E.toInt()
            textSize = 30f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 0f, 2f, 0x55FFFFFF)
        }
    }

    Canvas(modifier = modifier.rotate(rotation)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = w / 2f
        val sweepAngle = 360f / segments.size

        segments.forEachIndexed { i, seg ->
            val startAngle = i * sweepAngle - 90f - sweepAngle / 2f
            drawArc(
                color = seg.color,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = Offset(0f, 0f),
                size = Size(w, h)
            )

            val rad = Math.toRadians(startAngle.toDouble())
            drawLine(
                color = Color(0x66FFFFFF),
                start = Offset(cx, cy),
                end = Offset((cx + radius * cos(rad)).toFloat(), (cy + radius * sin(rad)).toFloat()),
                strokeWidth = 2f
            )

            val midAngleDeg = ((startAngle + sweepAngle / 2f) % 360f + 360f) % 360f
            val midAngleRad = Math.toRadians(midAngleDeg.toDouble())
            val textDist = radius * 0.60f
            val tx = (cx + textDist * cos(midAngleRad)).toFloat()
            val ty = (cy + textDist * sin(midAngleRad)).toFloat()

            val paint = if (seg.isLightSlice) lightSlicePaint else darkSlicePaint
            drawContext.canvas.nativeCanvas.apply {
                save()
                translate(tx, ty)
                val textRotation = if (midAngleDeg in 90f..270f) midAngleDeg - 90f else midAngleDeg + 90f
                rotate(textRotation)
                seg.lines.forEachIndexed { lIdx, line ->
                    drawText(line, 0f, (lIdx * 30f) - 9f, paint)
                }
                restore()
            }
        }
    }
}

private data class WheelSegmentItem(
    val lines: List<String>,
    val color: Color,
    val isLightSlice: Boolean
)
