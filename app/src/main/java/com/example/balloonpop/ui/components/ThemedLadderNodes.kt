package com.example.balloonpop.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ZoneVisualTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * UNIFIED TOYBOX CIRCLE LEVEL-MAP NODE SYSTEM (v1.5 Redesign).
 *
 * Every stage node across all 20 zones shares ONE circular 3D "toy button" language:
 * coloured glossy face + darker 3D shelf offset 5.dp below + subtle top highlight.
 *
 * Exact sizes:
 * - Standard (completed / unlocked / locked): 62.dp
 * - Boss (stage 10 of a zone): 72.dp
 * - Current active stage: 74.dp
 * - Uniform slot: 104.dp x 104.dp, circle centred at slot centre so the winding path
 *   drawn by CampaignScreen passes through the exact geometric centre of every node.
 */
internal val MapNodeSlotWidth: Dp = 104.dp
internal val MapNodeSlotHeight: Dp = 104.dp

private val StandardNodeSize: Dp = 62.dp
private val BossNodeSize: Dp = 72.dp
private val CurrentNodeSize: Dp = 74.dp
private val ShelfOffset: Dp = 5.dp

private val DefaultDarkOutline = Color(0xFF3A2A20)

// Locked palette: desaturated grey-blue face & shelf
private val LockedFaceTop = Color(0xFF7B8FA6)
private val LockedFaceBottom = Color(0xFF56687C)
private val LockedShelfColor = Color(0xFF374554)

// Current palette: warm amber / orange face & shelf
private val CurrentFaceTop = Color(0xFFFFC145)
private val CurrentFaceMid = Color(0xFFF98718)
private val CurrentFaceBottom = Color(0xFFE05E00)
private val CurrentShelfColor = Color(0xFF9C3C00)
private val CurrentPulseColor = Color(0xFFFFB830)

// Boss palette: deep royal red/purple face & shelf
private val BossFaceTop = Color(0xFFC2326B)
private val BossFaceMid = Color(0xFF831B5E)
private val BossFaceBottom = Color(0xFF571048)
private val BossShelfColor = Color(0xFF33082D)

// Completed check badge green
private val CompletedCheckGreen = Color(0xFF22C55E)

/**
 * Crisp Toybox outline text: renders the text in 8 directions around the white foreground
 * (plus a subtle downward drop) with optical vertical centring (`includeFontPadding = false`
 * and `lineHeight == fontSize`).
 */
@Composable
fun OutlinedToyText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fillColor: Color = Color.White,
    outlineColor: Color = DefaultDarkOutline,
    outlineWidth: Dp = 1.5.dp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val style = remember(fontSize, fontWeight, textAlign) {
        TextStyle(
            fontFamily = Baloo2FontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            lineHeight = fontSize,
            letterSpacing = 0.sp,
            textAlign = textAlign,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        )
    }

    val d = outlineWidth
    val diag = outlineWidth * 0.75f
    val boxAlignment = if (textAlign == TextAlign.Start) Alignment.CenterStart else Alignment.Center

    Box(modifier = modifier, contentAlignment = boxAlignment) {
        // Subtle extra bottom drop for 3D legibility
        Text(
            text = text,
            style = style,
            color = outlineColor.copy(alpha = 0.65f),
            maxLines = maxLines,
            overflow = overflow,
            modifier = Modifier.offset(x = 0.dp, y = d + 0.7.dp)
        )
        // 8-direction dark outline ring
        val offsets = listOf(
            -d to 0.dp,
            d to 0.dp,
            0.dp to -d,
            0.dp to d,
            -diag to -diag,
            diag to -diag,
            -diag to diag,
            diag to diag
        )
        for ((ox, oy) in offsets) {
            Text(
                text = text,
                style = style,
                color = outlineColor,
                maxLines = maxLines,
                overflow = overflow,
                modifier = Modifier.offset(x = ox, y = oy)
            )
        }
        // Crisp foreground fill
        Text(
            text = text,
            style = style,
            color = fillColor,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}

private fun stageNumberFontSize(stageNumber: Int): TextUnit = when {
    stageNumber < 10 -> 26.sp
    stageNumber < 100 -> 22.sp
    else -> 18.sp
}

private fun darken(color: Color, fraction: Float): Color =
    lerp(color, Color(0xFF140C1C), fraction.coerceIn(0f, 1f))

private fun lighten(color: Color, fraction: Float): Color =
    lerp(color, Color.White, fraction.coerceIn(0f, 1f))

private fun nodeOutlineColor(theme: ZoneVisualTheme, isBoss: Boolean, isCurrent: Boolean): Color = when {
    isBoss -> Color(0xFF2D0A26)
    isCurrent -> DefaultDarkOutline
    else -> lerp(DefaultDarkOutline, darken(theme.primaryAccent, 0.72f), 0.35f)
}

@Composable
fun ThemedLadderTileNode(
    theme: ZoneVisualTheme,
    stageNumber: Int,
    stars: Int,
    isUnlocked: Boolean,
    isCleared: Boolean,
    isMilestone: Boolean,
    isBoss: Boolean,
    onClick: () -> Unit
) {
    ToyMapCircleNode(
        theme = theme,
        stageNumber = stageNumber,
        stars = stars,
        isUnlocked = isUnlocked,
        isCleared = isCleared,
        isCurrent = false,
        isBoss = isBoss,
        onClick = onClick
    )
}

@Composable
fun ThemedLadderActiveHeroNode(
    theme: ZoneVisualTheme,
    stageNumber: Int,
    stars: Int,
    mascotBob: Float,
    beaconPulse: Float,
    haloBreath: Float = 0.5f,
    isMilestone: Boolean,
    isBoss: Boolean,
    onClick: () -> Unit
) {
    ToyMapCircleNode(
        theme = theme,
        stageNumber = stageNumber,
        stars = stars,
        isUnlocked = true,
        isCleared = false,
        isCurrent = true,
        isBoss = isBoss,
        pulseProgress = beaconPulse.coerceIn(0f, 1f),
        pointerBob = mascotBob,
        onClick = onClick,
        modifier = Modifier.testTag("active_hero_level_tile")
    )
}

@Composable
private fun ToyMapCircleNode(
    theme: ZoneVisualTheme,
    stageNumber: Int,
    stars: Int,
    isUnlocked: Boolean,
    isCleared: Boolean,
    isCurrent: Boolean,
    isBoss: Boolean,
    pulseProgress: Float = 0f,
    pointerBob: Float = 0f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nodeSize = when {
        isCurrent -> CurrentNodeSize
        isBoss -> BossNodeSize
        else -> StandardNodeSize
    }
    val halfNode = nodeSize / 2

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressSinkDp by animateFloatAsState(
        targetValue = if (isPressed && isUnlocked) 3f else 0f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "node_press_sink"
    )
    val pressSink = pressSinkDp.dp
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && isUnlocked) 0.96f else 1.0f,
        animationSpec = DesignTokens.ButtonPressSpring,
        label = "node_press_scale"
    )

    // Visual colours by state (single circle toy-button family)
    val faceBrush: Brush
    val shelfColor: Color
    val rimColor: Color
    val highlightAlpha: Float
    val nodeAlpha: Float

    when {
        !isUnlocked -> {
            faceBrush = Brush.verticalGradient(listOf(LockedFaceTop, LockedFaceBottom))
            shelfColor = LockedShelfColor
            rimColor = Color.White.copy(alpha = 0.22f)
            highlightAlpha = 0.22f
            nodeAlpha = 0.84f
        }
        isBoss -> {
            faceBrush = Brush.verticalGradient(listOf(BossFaceTop, BossFaceMid, BossFaceBottom))
            shelfColor = BossShelfColor
            rimColor = ToyGold.copy(alpha = 0.85f)
            highlightAlpha = 0.36f
            nodeAlpha = 1f
        }
        isCurrent -> {
            faceBrush = Brush.verticalGradient(listOf(CurrentFaceTop, CurrentFaceMid, CurrentFaceBottom))
            shelfColor = CurrentShelfColor
            rimColor = Color(0xFFFFF3C4).copy(alpha = 0.85f)
            highlightAlpha = 0.44f
            nodeAlpha = 1f
        }
        else -> {
            // Completed & unlocked standard nodes use the zone's accent colour
            val topCol = lighten(theme.primaryAccent, 0.22f)
            val midCol = theme.primaryAccent
            val botCol = darken(theme.primaryAccent, 0.18f)
            faceBrush = Brush.verticalGradient(listOf(topCol, midCol, botCol))
            shelfColor = darken(theme.primaryAccent, 0.45f)
            rimColor = Color.White.copy(alpha = 0.50f)
            highlightAlpha = 0.42f
            nodeAlpha = 1f
        }
    }

    val outlineColor = nodeOutlineColor(theme = theme, isBoss = isBoss, isCurrent = isCurrent)

    Box(
        modifier = modifier
            .size(width = MapNodeSlotWidth, height = MapNodeSlotHeight)
            .defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = isUnlocked
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // 1. Current node pulsing ring (scale 1.0 -> 1.15, alpha fading, 1.2s loop)
        if (isCurrent) {
            val ringScale = 1.0f + pulseProgress * 0.15f
            val ringAlpha = (1f - pulseProgress).coerceIn(0f, 1f) * 0.85f
            Box(
                modifier = Modifier
                    .size(nodeSize + 4.dp)
                    .scale(ringScale)
                    .alpha(ringAlpha)
                    .border(width = 3.dp, color = CurrentPulseColor, shape = CircleShape)
            )
            // Soft warm ambient glow behind current circle
            Box(
                modifier = Modifier
                    .size(nodeSize + 14.dp)
                    .alpha(0.32f + (1f - pulseProgress) * 0.18f)
                    .background(
                        Brush.radialGradient(
                            listOf(CurrentPulseColor.copy(alpha = 0.7f), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )
        }

        // 2. Circle Toy Button (contact shadow + 5.dp 3D shelf + coloured face + highlight)
        Box(
            modifier = Modifier
                .size(width = nodeSize, height = nodeSize + 16.dp)
                .scale(pressScale)
                .alpha(nodeAlpha),
            contentAlignment = Alignment.Center
        ) {
            // Soft ground shadow beneath shelf
            Box(
                modifier = Modifier
                    .size(nodeSize)
                    .offset(y = ShelfOffset + 2.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f))
            )

            // 3D darker shelf layer offset 5.dp below the face
            Box(
                modifier = Modifier
                    .size(nodeSize)
                    .offset(y = ShelfOffset)
                    .clip(CircleShape)
                    .background(shelfColor)
                    .border(
                        width = 1.5.dp,
                        color = Color.Black.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
            )

            // Main coloured circle face (sinks smoothly into shelf on press)
            Box(
                modifier = Modifier
                    .size(nodeSize)
                    .offset(y = pressSink)
                    .clip(CircleShape)
                    .background(faceBrush)
                    .border(
                        width = if (isBoss || isCurrent) 2.5.dp else 2.dp,
                        brush = Brush.verticalGradient(
                            listOf(rimColor, rimColor.copy(alpha = 0.25f))
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Subtle glossy top highlight arc
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 2.dp)
                        .fillMaxWidth(0.70f)
                        .height(nodeSize * 0.26f)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = highlightAlpha),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Centre content: White outlined number OR centred white lock icon
                if (isUnlocked) {
                    OutlinedToyText(
                        text = "$stageNumber",
                        fontSize = stageNumberFontSize(stageNumber),
                        fillColor = Color.White,
                        outlineColor = outlineColor,
                        outlineWidth = 1.5.dp
                    )
                } else {
                    ToyIcon(
                        glyph = ToyGlyph.LOCK,
                        size = 22.dp,
                        tint = Color.White.copy(alpha = 0.95f)
                    )
                }
            }
        }

        // 3. Boss crown icon (18.dp) centred at top edge of the boss circle
        if (isBoss) {
            BossCrownArt(
                isUnlocked = isUnlocked,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = -(halfNode) + 1.dp + pressSink)
                    .size(18.dp)
            )
        }

        // 4. Current node bouncing downward amber chevron/pointer ABOVE the node
        if (isCurrent) {
            val pointerBaseY = if (isBoss) -(halfNode) - 14.dp else -(halfNode) - 9.dp
            AmberDownPointer(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = pointerBaseY + pointerBob.dp)
                    .size(width = 16.dp, height = 11.dp)
            )
        }

        // 5. Completed node optional small green check badge (16.dp) at top-right edge
        //    Positioned cleanly on the outer rim so it never touches the centred number.
        if (isCleared && !isCurrent && !isBoss) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = halfNode - 5.dp, y = -(halfNode - 5.dp) + pressSink)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CompletedCheckGreen)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ToyIcon(
                    glyph = ToyGlyph.CHECK,
                    size = 9.dp,
                    tint = Color.White
                )
            }
        }

        // 6. Stars row on completed nodes ONLY: 3 stars (14.dp each) overlapping the
        //    circle's bottom edge by 4.dp, centred horizontally.
        if (isCleared) {
            val earnedStars = stars.coerceIn(0, 3)
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = halfNode + 3.dp + pressSink)
            ) {
                repeat(3) { idx ->
                    MapNodeStar(
                        earned = idx < earnedStars,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * 14.dp map star:
 * - Earned = filled gold with crisp dark outline.
 * - Unearned = hollow muted grey outline with transparent fill.
 */
@Composable
private fun MapNodeStar(
    earned: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.48f
        val innerR = outerR * 0.46f

        val starPath = Path().apply {
            for (i in 0 until 10) {
                val angleRad = (-90.0 + i * 36.0) * PI / 180.0
                val r = if (i % 2 == 0) outerR else innerR
                val px = cx + (r * cos(angleRad)).toFloat()
                val py = cy + (r * sin(angleRad)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }

        if (earned) {
            // Dark outer stroke behind gold fill so star pops cleanly on every background
            drawPath(
                path = starPath,
                color = DefaultDarkOutline,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                path = starPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFF199), ToyGold, Color(0xFFE89A12))
                )
            )
        } else {
            // Subtle dark backing for legibility + hollow muted grey outline, transparent fill
            drawPath(
                path = starPath,
                color = Color.Black.copy(alpha = 0.28f),
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                path = starPath,
                color = Color(0xFFB8C4D0).copy(alpha = 0.80f),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

/**
 * 18.dp Boss crown with dark outline + golden fill (dimmed on locked boss nodes).
 */
@Composable
private fun BossCrownArt(
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val crownPath = Path().apply {
            moveTo(w * 0.10f, h * 0.84f)
            lineTo(w * 0.06f, h * 0.30f)
            lineTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.70f, h * 0.52f)
            lineTo(w * 0.94f, h * 0.30f)
            lineTo(w * 0.90f, h * 0.84f)
            close()
        }

        val outlineCol = if (isUnlocked) Color(0xFF3A1800) else Color(0xFF283340)
        drawPath(
            path = crownPath,
            color = outlineCol,
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        if (isUnlocked) {
            drawPath(
                path = crownPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFF199), ToyGold, Color(0xFFE08E0B))
                )
            )
        } else {
            drawPath(
                path = crownPath,
                color = Color(0xFFD1DCE8).copy(alpha = 0.75f)
            )
        }
    }
}

/**
 * Small warm amber downward triangular pointer shown above the current node.
 */
@Composable
private fun AmberDownPointer(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pointerPath = Path().apply {
            moveTo(w * 0.10f, h * 0.16f)
            lineTo(w * 0.90f, h * 0.16f)
            lineTo(w * 0.50f, h * 0.92f)
            close()
        }
        drawPath(
            path = pointerPath,
            color = DefaultDarkOutline,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawPath(
            path = pointerPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFFDE6A), CurrentFaceMid)
            )
        )
        // Tiny top gloss glint
        drawLine(
            color = Color.White.copy(alpha = 0.65f),
            start = Offset(w * 0.24f, h * 0.28f),
            end = Offset(w * 0.76f, h * 0.28f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
