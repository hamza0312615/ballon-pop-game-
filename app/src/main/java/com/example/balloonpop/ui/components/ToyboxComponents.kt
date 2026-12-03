package com.example.balloonpop.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balloonpop.model.StageObjectiveType
import com.example.balloonpop.model.StageRecipe
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.HeroLimeBottom
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.StageCurtainEdge
import com.example.balloonpop.ui.theme.StageSpotlightWarm
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyGoldShelf
import com.example.balloonpop.ui.theme.ToyOrangeBottom
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyRedBottom
import com.example.balloonpop.ui.theme.ToyVioletPanel
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import com.example.balloonpop.ui.theme.ToyWoodFloor
import com.example.balloonpop.ui.theme.ToyWoodFloorDark
import com.example.balloonpop.ui.theme.ToyWoodHighlight

// =====================================================================
// PASS 32 — SHARED TOYBOX STUDIO-POLISH COMPONENTS
// =====================================================================

/** Standard scrim behind all Toy Panel dialogs and coach marks. */
val ToyDialogScrim = Color(0xA6171233)

/** Standard vertical gradient for the ONE unified Violet Toy Panel skin. */
val ToyPanelGradient = Brush.verticalGradient(
    listOf(ToyVioletPanelLight, ToyVioletPanel, ToyVioletPanelDark)
)

/** Darker recessed slot gradient inside Toy Panel dialogs (cards, trays, stat boxes). */
val ToyPanelInsetGradient = Brush.verticalGradient(
    listOf(Color(0xFF471C6B), Color(0xFF31104C))
)

/**
 * Shared Theatrical Stage World backdrop: vertical world gradient + warm
 * overhead spotlight cone + curtain vignette edges (and optional wooden stage floor).
 * Used on Home, Map, Missions, Daily, Shop, Endless, and Skills screens.
 */
@Composable
fun StageWorldBackdrop(
    modifier: Modifier = Modifier,
    worldBrush: Brush = DesignTokens.StageWorldGradient,
    showFloor: Boolean = false
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(brush = worldBrush)

        val w = size.width
        val h = size.height

        // Overhead warm spotlight cone
        val conePath = Path().apply {
            moveTo(w * 0.20f, 0f)
            lineTo(w * 0.80f, 0f)
            lineTo(w * 1.08f, h * 0.82f)
            lineTo(-w * 0.08f, h * 0.82f)
            close()
        }
        drawPath(
            path = conePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    StageSpotlightWarm.copy(alpha = 0.24f),
                    StageSpotlightWarm.copy(alpha = 0.07f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.82f
            )
        )

        // Warm central spotlight pool
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    StageSpotlightWarm.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.34f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.5f, h * 0.34f)
        )

        // Left theatrical curtain vignette
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(StageCurtainEdge.copy(alpha = 0.72f), Color.Transparent),
                startX = 0f,
                endX = w * 0.24f
            ),
            size = Size(w * 0.24f, h)
        )
        // Right theatrical curtain vignette
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, StageCurtainEdge.copy(alpha = 0.72f)),
                startX = w * 0.76f,
                endX = w
            ),
            topLeft = Offset(w * 0.76f, 0f),
            size = Size(w * 0.24f, h)
        )

        // Optional wooden stage floor (Home screen)
        if (showFloor) {
            val floorY = h * 0.86f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(ToyWoodHighlight, ToyWoodFloor, ToyWoodFloorDark),
                    startY = floorY,
                    endY = h
                ),
                topLeft = Offset(0f, floorY),
                size = Size(w, h - floorY)
            )
            drawLine(
                color = ToyWoodHighlight,
                start = Offset(0f, floorY),
                end = Offset(w, floorY),
                strokeWidth = 3.dp.toPx()
            )
            // Subtle plank seams
            val plankCount = 7
            for (i in 1 until plankCount) {
                val topX = w * (i.toFloat() / plankCount)
                val botX = w * 0.5f + (topX - w * 0.5f) * 1.25f
                drawLine(
                    color = ToyWoodFloorDark.copy(alpha = 0.45f),
                    start = Offset(topX, floorY),
                    end = Offset(botX, h),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }
    }
}

@Composable
fun StageWorldBackdrop(
    modifier: Modifier = Modifier,
    worldBrush: Brush = DesignTokens.StageWorldGradient,
    showFloor: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        StageWorldBackdrop(
            modifier = Modifier.fillMaxSize(),
            worldBrush = worldBrush,
            showFloor = showFloor
        )
        content()
    }
}

/**
 * Shared ToyIconButton: chunky 3D beveled icon button with shelf + press-sink
 * matching JewelButton. Always guarantees a minimum 48dp touch target for
 * accessibility, while allowing compact visual faces (e.g. 40dp HUD pause).
 */
@Composable
fun ToyIconButton(
    glyph: ToyGlyph,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    style: JewelButtonStyle = JewelButtonStyle.PLUM,
    visualSize: Dp = 48.dp,
    size: Dp = visualSize,
    iconSize: Dp = 22.dp,
    tint: Color? = null,
    enabled: Boolean = true,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    testTag: String? = null,
    label: String? = null,
    badgeCount: Int = 0
) {
    val effectiveVisualSize = size
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shelfDepth = 4.dp
    val sink by animateDpAsState(
        targetValue = if (pressed && enabled) shelfDepth else 0.dp,
        animationSpec = DesignTokens.ButtonPressSpringDp,
        label = "toyIconSink"
    )
    val faceAlpha = if (enabled) 1f else 0.5f
    val iconColor = tint ?: style.textColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { this.contentDescription = contentDescription }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(width = effectiveVisualSize, height = effectiveVisualSize + shelfDepth),
            contentAlignment = Alignment.TopCenter
        ) {
            // Shelf
            Box(
                modifier = Modifier
                    .size(effectiveVisualSize)
                    .offset(y = shelfDepth)
                    .clip(shape)
                    .background(style.shelf.copy(alpha = faceAlpha))
            )
            // Face
            Box(
                modifier = Modifier
                    .size(effectiveVisualSize)
                    .offset(y = sink)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                style.top.copy(alpha = faceAlpha),
                                style.bottom.copy(alpha = faceAlpha)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.12f))
                        ),
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Top gloss crescent
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(effectiveVisualSize * 0.48f)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                            )
                        )
                )
                ToyIcon(
                    glyph = glyph,
                    size = iconSize,
                    tint = iconColor.copy(alpha = faceAlpha)
                )
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp + sink)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ToyRedBottom)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        color = Color.White
                    )
                }
            }
        }
        if (label != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = CreamText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Reusable Violet Toy Panel Card container (for Missions, Shop, Settings, Endless, Skills).
 */
@Composable
fun ToyPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ToyVioletPanelLight,
    borderWidth: Dp = 2.dp,
    cornerRadius: Dp = 20.dp,
    shape: RoundedCornerShape = RoundedCornerShape(cornerRadius),
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(ToyPanelGradient)
            .border(borderWidth, borderColor, shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * ONE unified Toy Panel dialog container used by ALL dialogs & sheets across
 * the app (PreGame, Pause, Victory, Fail, Zone Overview, Star Road, Booster Buy,
 * Settings, Custom Challenge, More Sheet, How to Play).
 */
@Composable
fun ToyPanelDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    ribbonText: String? = title,
    subtitle: String? = null,
    ribbonBrush: Brush = Brush.horizontalGradient(listOf(ToyOrangeTop, ToyGold, ToyOrangeBottom)),
    ribbonTextColor: Color = Color(0xFF3E1800),
    ribbonBadge: (@Composable () -> Unit)? = null,
    mascotSlot: (@Composable () -> Unit)? = null,
    showClose: Boolean = true,
    closeTestTag: String = "dialog_close_button",
    dialogTestTag: String? = null,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    usePlatformDialog: Boolean = true,
    heroSlot: (@Composable () -> Unit)? = null,
    secondaryRowSlot: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val body: @Composable () -> Unit = {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }
        val popScale by animateFloatAsState(
            targetValue = if (visible) 1f else 0.84f,
            animationSpec = DesignTokens.DialogPopSpring,
            label = "toyDialogPopScale"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ToyDialogScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = dismissOnClickOutside
                ) { onDismiss() }
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .scale(popScale)
                    .then(if (dialogTestTag != null) Modifier.testTag(dialogTestTag) else Modifier)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* swallow inside clicks */ }
            ) {
                // Main Violet Toy Panel body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (ribbonText != null) 20.dp else 0.dp)
                        .clip(DesignTokens.ShapeCardStory)
                        .background(ToyPanelGradient)
                        .border(2.dp, ToyVioletPanelLight, DesignTokens.ShapeCardStory)
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = if (ribbonText != null) 30.dp else 18.dp,
                            bottom = 18.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontFamily = NunitoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ToyGold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    if (mascotSlot != null) {
                        mascotSlot()
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    content()

                    if (heroSlot != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        heroSlot()
                    }

                    if (secondaryRowSlot != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            content = secondaryRowSlot
                        )
                    }
                }

                // Floating Ribbon Headline Pill
                if (ribbonText != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .clip(DesignTokens.ShapePill)
                            .background(ribbonBrush)
                            .border(2.dp, Color.White.copy(alpha = 0.85f), DesignTokens.ShapePill)
                            .padding(horizontal = 20.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = ribbonText,
                                fontFamily = Baloo2FontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                letterSpacing = 0.6.sp,
                                color = ribbonTextColor,
                                style = TextStyle(
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.25f),
                                        offset = Offset(0f, 1.5f),
                                        blurRadius = 2f
                                    )
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ribbonBadge != null) {
                                ribbonBadge()
                            }
                        }
                    }
                }

                // Standard Close X ToyIconButton
                if (showClose) {
                    ToyIconButton(
                        glyph = ToyGlyph.CLOSE,
                        onClick = onDismiss,
                        style = JewelButtonStyle.BERRY,
                        visualSize = 40.dp,
                        iconSize = 18.dp,
                        shape = CircleShape,
                        contentDescription = "Close",
                        testTag = closeTestTag,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = if (ribbonText != null) 6.dp else (-6).dp)
                    )
                }
            }
        }
    }

    if (usePlatformDialog) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                dismissOnBackPress = dismissOnBackPress,
                dismissOnClickOutside = dismissOnClickOutside,
                usePlatformDefaultWidth = false
            )
        ) {
            body()
        }
    } else {
        body()
    }
}

/**
 * Step 1b — Single source of truth for stage objective sentences (zero emoji).
 * Used in PreGame, in-game Goal Banner Drop, Pause strip, and Victory preview.
 */
fun objectiveSentence(recipe: StageRecipe): String {
    val base = when (recipe.objectiveType) {
        StageObjectiveType.STANDARD ->
            "Pop ${recipe.targetPops} balloons"
        StageObjectiveType.COLOUR_FOCUS -> {
            val nameA = recipe.focusColorNames.getOrNull(0)?.lowercase() ?: "red"
            val nameB = recipe.focusColorNames.getOrNull(1)?.lowercase() ?: "blue"
            "Pop ${recipe.targetPops} $nameA and $nameB balloons"
        }
        StageObjectiveType.NO_MISS_BONUS ->
            "Pop ${recipe.targetPops} balloons - finish with 2 or fewer misses for +30 bonus coins"
        StageObjectiveType.BOMB_SURVIVAL ->
            "Pop ${recipe.targetPops} balloons - don't touch the bombs"
    }
    return if (recipe.level % 10 == 0) "$base Boss stage!" else base
}

/**
 * Compact goal label for Home PLAY button and Victory NEXT preview pill.
 */
fun shortObjectiveGoal(recipe: StageRecipe): String {
    val core = when (recipe.objectiveType) {
        StageObjectiveType.STANDARD -> "Pop ${recipe.targetPops}"
        StageObjectiveType.COLOUR_FOCUS -> {
            val a = recipe.focusColorNames.getOrNull(0)?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Red"
            val b = recipe.focusColorNames.getOrNull(1)?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Blue"
            "Pop ${recipe.targetPops} $a & $b"
        }
        StageObjectiveType.NO_MISS_BONUS -> "Pop ${recipe.targetPops} - Steady Hands"
        StageObjectiveType.BOMB_SURVIVAL -> "Pop ${recipe.targetPops} - Dodge Bombs"
    }
    return if (recipe.level % 10 == 0) "Boss: $core" else core
}

/**
 * Step 1c — CoachMark overlay: dim scrim with spotlight hole over a target rect,
 * pulsing gold/lime ring, Popster mini Toy Panel speech bubble (<=7 words),
 * optional action/later button, and Skip button.
 */
@Composable
fun CoachMarkOverlay(
    text: String,
    modifier: Modifier = Modifier,
    targetRect: Rect? = null,
    bubbleAtBottom: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    skipLabel: String = "Skip",
    onSkip: () -> Unit,
    onSpotlightTap: (() -> Unit)? = null
) {
    val pulseTransition = rememberInfiniteTransition(label = "coachPulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coachRingScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (onSpotlightTap != null) onSpotlightTap()
                else if (onAction != null) onAction()
            }
    ) {
        // Dim scrim with clear spotlight hole
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = ToyDialogScrim)

            val hole = targetRect ?: Rect(
                left = size.width * 0.25f,
                top = size.height * 0.36f,
                right = size.width * 0.75f,
                bottom = size.height * 0.56f
            )
            val pad = 10.dp.toPx()
            val rx = (hole.left - pad).coerceAtLeast(0f)
            val ry = (hole.top - pad).coerceAtLeast(0f)
            val rw = (hole.width + pad * 2f).coerceAtMost(size.width - rx)
            val rh = (hole.height + pad * 2f).coerceAtMost(size.height - ry)
            val corner = 20.dp.toPx()

            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(corner, corner),
                blendMode = BlendMode.Clear
            )

            // Pulsing highlight ring around spotlight hole
            val ringExpand = (ringScale - 1f) * 16.dp.toPx()
            drawRoundRect(
                color = HeroLimeTop,
                topLeft = Offset(rx - ringExpand, ry - ringExpand),
                size = Size(rw + ringExpand * 2f, rh + ringExpand * 2f),
                cornerRadius = CornerRadius(corner + ringExpand, corner + ringExpand),
                style = Stroke(width = 3.5.dp.toPx())
            )
        }

        // Popster mini Toy Panel speech bubble
        val bubbleAlignment = if (bubbleAtBottom) Alignment.BottomCenter else Alignment.TopCenter
        Box(
            modifier = Modifier
                .align(bubbleAlignment)
                .padding(
                    horizontal = 20.dp,
                    vertical = if (bubbleAtBottom) 92.dp else 96.dp
                )
                .widthIn(max = 360.dp)
                .clip(DesignTokens.ShapeCardStory)
                .background(ToyPanelGradient)
                .border(2.dp, ToyGold, DesignTokens.ShapeCardStory)
                .padding(14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PopsterMascot(
                        mood = PopsterMood.CHEER,
                        size = 52.dp
                    )
                    Text(
                        text = text,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        color = CreamText,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (actionLabel != null && onAction != null) {
                        JewelButton(
                            text = actionLabel,
                            onClick = onAction,
                            style = JewelButtonStyle.SUNSET,
                            minHeight = 48.dp,
                            testTag = "coach_action_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    JewelButton(
                        text = skipLabel,
                        onClick = onSkip,
                        style = JewelButtonStyle.PLUM,
                        minHeight = 48.dp,
                        testTag = "coach_skip_button",
                        modifier = if (actionLabel != null) Modifier.width(104.dp) else Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Step 9 — Clean How to Play dialog opened from Home More sheet.
 * 5 rows with drawn ToyGlyphs + single lime GOT IT button that only dismisses.
 */
@Composable
fun HowToPlayDialog(
    onDismiss: () -> Unit
) {
    val rows = remember {
        listOf(
            Triple(ToyGlyph.BALLOON, "Pop balloons before time runs out", "Tap or swipe balloons to hit the stage target."),
            Triple(ToyGlyph.BOMB, "Dodge bombs - 3 hits ends the run", "Every bomb costs 1 heart and resets your combo."),
            Triple(ToyGlyph.FLAME, "Chain quick pops for combos", "Fast pops multiply score and charge your Hero Skill."),
            Triple(ToyGlyph.BOLT, "Use boosters & Hero Skills", "Tap bottom orbs or tap SKILL once its ring fills."),
            Triple(ToyGlyph.STAR, "Earn stars to unlock chests", "Hit higher scores for 3 stars and open Star Chests.")
        )
    }

    ToyPanelDialog(
        onDismiss = onDismiss,
        ribbonText = "HOW TO PLAY",
        closeTestTag = "how_to_play_close_button",
        dialogTestTag = "how_to_play_dialog",
        heroSlot = {
            JewelButton(
                text = "GOT IT",
                onClick = onDismiss,
                style = JewelButtonStyle.SUNSET,
                minHeight = 52.dp,
                testTag = "how_to_play_got_it_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            rows.forEach { (glyph, title, desc) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ToyPanelInsetGradient)
                        .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ToyVioletPanelLight.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        ToyIcon(glyph = glyph, size = 20.dp, tint = ToyGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = desc,
                            fontFamily = NunitoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = CreamText.copy(alpha = 0.82f),
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}
