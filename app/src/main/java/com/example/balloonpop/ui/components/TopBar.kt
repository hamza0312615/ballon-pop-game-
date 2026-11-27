package com.example.balloonpop.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.StoryGold

/**
 * Slim single-row Top Resource Bar (Pass 32 Toybox Studio Polish):
 * - Separate deep violet pills for lives, coins, gems
 * - Optional leading action (e.g. Back ToyIconButton on Map / Shop)
 * - Optional streak flame chip at row end when winStreak >= 2 (pink pill, flame glyph, "x{streak}")
 * - Numbers rendered in Baloo 2 Bold/Black
 */
@Composable
fun TopBar(
    coins: Int,
    gems: Int,
    lives: Int = 3,
    maxLives: Int = 3,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    showLives: Boolean = true,
    winStreak: Int = 0,
    onStreakClick: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Space8, vertical = DesignTokens.Space4),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingContent != null) {
            leadingContent()
        }

        if (showLives) {
            ResourceSegment(
                currencyType = "heart",
                value = "$lives/$maxLives",
                textColor = Color(0xFFFFF1F2),
                showAdd = true,
                onAddClick = onOpenShop,
                onSegmentClick = onOpenShop,
                testTag = "top_lives_badge",
                modifier = Modifier.weight(1f)
            )
        }

        ResourceSegment(
            currencyType = "coin",
            value = String.format("%,d", coins),
            textColor = StoryGold,
            showAdd = true,
            onAddClick = onOpenShop,
            onSegmentClick = onOpenShop,
            testTag = "top_coins_badge",
            modifier = Modifier.weight(1.15f)
        )

        ResourceSegment(
            currencyType = "gem",
            value = String.format("%,d", gems),
            textColor = Color(0xFF9FD8EF),
            showAdd = true,
            onAddClick = onOpenShop,
            onSegmentClick = onOpenShop,
            testTag = "top_gems_badge",
            modifier = Modifier.weight(1f)
        )

        if (winStreak >= 2 && onStreakClick != null) {
            StreakFlameChip(
                streak = winStreak,
                onClick = onStreakClick
            )
        }
    }
}

@Composable
fun StreakFlameChip(
    streak: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "streakChipScale"
    )
    Row(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 40.dp)
            .shadow(4.dp, DesignTokens.ShapePill, spotColor = Color(0x66BE123C))
            .clip(DesignTokens.ShapePill)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFF8FAB), Color(0xFFF43F5E))
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.75f), DesignTokens.ShapePill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("top_streak_chip")
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        ToyIcon(glyph = ToyGlyph.FLAME, size = 15.dp, tint = Color(0xFFFFF59D))
        Text(
            text = "x$streak",
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun ResourceSegment(
    currencyType: String,
    value: String,
    textColor: Color,
    showAdd: Boolean,
    onAddClick: () -> Unit,
    onSegmentClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "segment_press"
    )

    var bounceState by remember { mutableFloatStateOf(1f) }
    var prevValue by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (value != prevValue) {
            prevValue = value
            bounceState = 1.18f
            kotlinx.coroutines.delay(180)
            bounceState = 1f
        }
    }
    val animatedBounce by animateFloatAsState(
        targetValue = bounceState,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "value_bounce"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "add_glow")
    val addPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Row(
        modifier = modifier
            .scale(pressScale)
            .defaultMinSize(minHeight = 48.dp)
            .shadow(4.dp, DesignTokens.ShapePill, spotColor = Color(0x66000000))
            .clip(DesignTokens.ShapePill)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF5A2585), Color(0xFF381454))
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color(0xFF7A3EAE))
                ),
                shape = DesignTokens.ShapePill
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onSegmentClick
            )
            .testTag(testTag)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center
        ) {
            CurrencyArt(
                type = currencyType,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(modifier = Modifier.width(3.dp))

        Text(
            text = value,
            color = textColor,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Black,
            fontSize = DesignTokens.SizeBody,
            maxLines = 1,
            modifier = Modifier.scale(animatedBounce)
        )

        if (showAdd) {
            Spacer(modifier = Modifier.width(3.dp))
            Box(
                modifier = Modifier.size(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .requiredSize(48.dp)
                        .clickable(onClick = onAddClick),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(19.dp)
                            .scale(addPulse)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFFFD166), StoryGold)
                                )
                            )
                            .border(1.2.dp, Color(0xFFFFE9A8), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add",
                            tint = Color(0xFF2A1B4E),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}
