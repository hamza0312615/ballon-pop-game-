package com.example.balloonpop.ui.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import com.example.balloonpop.model.*
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.sin

private val BOSS_HP_BRUSH = Brush.horizontalGradient(listOf(Color(0xFFB03060), Color(0xFFFFB703)))

private class CanvasBrushCache {
    var width: Float = 0f
    var height: Float = 0f
    var themeId: String = ""
    var level: Int = -1
    var frameKey: Int = 0
    var bgBrush: Brush? = null
    var orb1: Brush? = null
    var orb2: Brush? = null
    var freezeBrush: Brush? = null
    var multBrush: Brush? = null
    var rayBrushes: List<Brush> = emptyList()
    var frameBrush: Brush? = null
}

@Composable
fun GameCanvas(
    gameState: GameState,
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
    screenShake: () -> Float = { 0f },
    isFreezeActive: Boolean,
    isMultiplierActive: Boolean,
    currentLevel: Int = 1,
    onStepFrame: (Float) -> Unit = {},
    onPointerInput: (Float, Float, Boolean) -> Unit,
    onCanvasSizeChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var frameTick by remember { mutableLongStateOf(0L) }
    // Pass 53: background animation clock. It used to be derived from
    // System.nanoTime (frameTick % 100s), so clouds/decorations teleported
    // after every pause (wall clock kept running while the loop was
    // stopped) and again at each 100-second wrap. Accumulating dt only
    // while PLAYING keeps the scenery continuous across pauses.
    var animTimeSec by remember { mutableFloatStateOf(0f) }

    // Dedicated VSYNC 60/120 FPS game loop isolated strictly inside the canvas
    LaunchedEffect(gameState) {
        if (gameState == GameState.PLAYING) {
            var lastNanos = System.nanoTime()
            while (isActive) {
                withFrameNanos { nowNanos ->
                    val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    lastNanos = nowNanos
                    onStepFrame(dt)
                    animTimeSec += dt
                    frameTick = nowNanos
                }
            }
        }
    }

    val textPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 38f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(8f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    val emojiPaint = remember {
        Paint().apply {
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }
    }

    // Pre-allocated reusable paths to avoid garbage collection allocations per frame
    val reusablePath1 = remember { Path() }
    val reusablePath2 = remember { Path() }

    // Cached gradients in plain non-snapshot holder so draw phase never mutates Compose state
    val brushCache = remember { CanvasBrushCache() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                onCanvasSizeChanged(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    // Pass 53: requireUnconsumed (the default) so a tap a
                    // HUD button / dialog scrim already consumed does not
                    // ALSO land a hammer strike on the canvas behind it.
                    val down = awaitFirstDown()
                    onPointerInput(down.position.x, down.position.y, true)

                    do {
                        val event = awaitPointerEvent()
                        // Pass 53: track every finger, not just the first
                        // change. Previously a second thumb's tap while
                        // the first finger was still down was ignored,
                        // and once the first finger lifted the gesture
                        // went dead (firstOrNull was the lifted finger)
                        // until every finger left the screen.
                        for (change in event.changes) {
                            if (change.pressed) {
                                if (!change.previousPressed) {
                                    // A finger that just landed (second thumb,
                                    // or a re-tap while another finger is held)
                                    onPointerInput(change.position.x, change.position.y, true)
                                } else {
                                    onPointerInput(change.position.x, change.position.y, false)
                                }
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        // Read frameTick to drive continuous 60/120 FPS canvas redraw
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        // Update cached background brushes when size, theme, level, or frame changes
        val currentFrameKey = equippedFrame.borderColors.hashCode()
        if (size.width != brushCache.width ||
            size.height != brushCache.height ||
            brushCache.bgBrush == null ||
            brushCache.themeId != equippedTheme.id ||
            brushCache.level != currentLevel ||
            brushCache.frameKey != currentFrameKey
        ) {
            brushCache.width = size.width
            brushCache.height = size.height
            brushCache.themeId = equippedTheme.id
            brushCache.level = currentLevel
            brushCache.frameKey = currentFrameKey
            // Pass 30 (audit U4): floating-text size scales with canvas
            // width instead of the fixed 38f px it was created with —
            // huge on small phones, tiny on tablets. ~0.038 x width
            // (≈41px on a 1080-wide canvas, close to the old look),
            // clamped to a sane range.
            textPaint.textSize = (size.width * 0.038f).coerceIn(24f, 64f)
            val themeColors = if (currentLevel > 0) {
                val currentZone = GameConstants.WORLD_ZONES.find { currentLevel in it.startLevel..it.endLevel }
                    ?: GameConstants.WORLD_ZONES.first()
                currentZone.bgGradient
            } else if (equippedTheme.id == "theme_sunset_twilight" || equippedTheme.gradientColors.size < 2) {
                listOf(
                    Color(0xFF1B0B38), // Deep purple
                    Color(0xFF330D52), // Rich twilight violet
                    Color(0xFF5A1466), // Magenta plum
                    Color(0xFF8C1D5D), // Sunset berry
                    Color(0xFFC43345), // Coral crimson
                    Color(0xFFE65100), // Sunset amber
                    Color(0xFFFFA726)  // Warm golden orange
                )
            } else {
                equippedTheme.gradientColors
            }
            brushCache.bgBrush = Brush.verticalGradient(themeColors)
            brushCache.orb1 = Brush.radialGradient(
                colors = listOf(Color(0x282F6DB3), Color.Transparent),
                center = Offset(size.width * 0.2f, size.height * 0.3f),
                radius = size.width * 0.6f
            )
            brushCache.orb2 = Brush.radialGradient(
                colors = listOf(Color(0x28C93A5E), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.7f),
                radius = size.width * 0.7f
            )
            brushCache.freezeBrush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0x254A90C4), Color(0x6000B4D8)),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension / 1.4f
            )
            brushCache.multBrush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0x20FFD700), Color(0x50FFA000)),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension / 1.5f
            )
            brushCache.frameBrush = if (equippedFrame.borderColors.size >= 2) {
                Brush.linearGradient(
                    colors = equippedFrame.borderColors,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            } else null
            brushCache.rayBrushes = (0..4).map { i ->
                val rayAngle = (22f + i * 14f) * (kotlin.math.PI.toFloat() / 180f)
                val rayLength = size.height * 0.95f
                val startX = size.width * 0.20f + i * 15f
                Brush.linearGradient(
                    colors = listOf(Color(0x28FFD700), Color(0x1238BDF8), Color.Transparent),
                    start = Offset(startX, 0f),
                    end = Offset(startX + kotlin.math.cos(rayAngle) * rayLength, kotlin.math.sin(rayAngle) * rayLength)
                )
            }
        }

        val currentShake = screenShake()
        val shakeOffset = com.example.balloonpop.util.ScreenShakeUtility.calculateVisualDisplacement(currentShake)

        drawContext.canvas.save()
        if (shakeOffset.x != 0f || shakeOffset.y != 0f) {
            drawContext.canvas.translate(shakeOffset.x, shakeOffset.y)
        }

        val w = size.width
        val h = size.height
        val timeSec = animTimeSec

        // 1. Draw Zone Environment Gameplay Background
        drawRect(
            brush = brushCache.bgBrush ?: Brush.verticalGradient(
                listOf(
                    Color(0xFF080B1C),
                    Color(0xFF0F1532),
                    Color(0xFF191C47),
                    Color(0xFF271F54),
                    Color(0xFF3E1F58),
                    Color(0xFF5A2254),
                    Color(0xFF78254C),
                    Color(0xFF9E2E48)
                )
            )
        )

        // Zone signature floating decorations
        if (currentLevel > 0) {
            val zoneIndex = ((currentLevel - 1) / 10).coerceIn(0, GameConstants.WORLD_ZONES.size - 1)
            drawZoneSignatureDecorations(zoneIndex = zoneIndex, w = w, h = h, timeSec = timeSec)
        }

        // Layered Atmospheric God Rays (Sunbeams breaking through upper sky)
        for (i in 0..4) {
            val rayAngle = (22f + i * 14f) * (kotlin.math.PI.toFloat() / 180f)
            val rayLength = h * 0.95f
            val startX = w * 0.20f + i * 15f
            drawLine(
                brush = brushCache.rayBrushes.getOrNull(i) ?: Brush.linearGradient(
                    colors = listOf(Color(0x28FFD700), Color(0x1238BDF8), Color.Transparent),
                    start = Offset(startX, 0f),
                    end = Offset(startX + kotlin.math.cos(rayAngle) * rayLength, kotlin.math.sin(rayAngle) * rayLength)
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + kotlin.math.cos(rayAngle) * rayLength, kotlin.math.sin(rayAngle) * rayLength),
                strokeWidth = 35f + i * 15f
            )
        }

        // Radial ambient glow orbs for depth
        brushCache.orb1?.let { drawRect(brush = it) }
        brushCache.orb2?.let { drawRect(brush = it) }

        // Drifting soft twilight clouds
        for (c in 0..3) {
            val cx = ((w * (c * 0.38f + timeSec * 0.025f)) % (w + 240f)) - 120f
            val cy = h * (0.16f + c * 0.18f)
            val cloudColor = if (c % 2 == 0) Color(0x24F472B6) else Color(0x1EFDBA74)
            drawCircle(color = cloudColor, radius = 55f, center = Offset(cx, cy))
            drawCircle(color = cloudColor, radius = 40f, center = Offset(cx - 40f, cy + 8f))
            drawCircle(color = cloudColor, radius = 44f, center = Offset(cx + 40f, cy + 6f))
        }

        // Sparkling twilight stars in upper sky
        for (s in 0 until 18) {
            val sx = (w * (s * 0.055f + 0.04f)) % w
            val sy = (h * ((s * 0.045f) % 0.45f))
            val twinkle = (sin((timeSec * 3.5 + s * 1.5).toDouble()).toFloat() * 0.45f + 0.55f).coerceIn(0.2f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = twinkle * 0.75f),
                radius = if (s % 3 == 0) 2.5f else 1.5f,
                center = Offset(sx, sy)
            )
        }

        // 2. Distant Floating Balloon Silhouettes in the Parallax Background
        for (bgB in 0..4) {
            val bgY = (h * ((bgB * 0.22f - timeSec * 0.035f) % 1.0f + 1.0f) % 1.0f)
            val bgX = w * (0.15f + bgB * 0.18f + sin(bgY * 0.015f) * 0.04f)
            val bgCol = when (bgB % 4) {
                0 -> Color(0x2238BDF8)
                1 -> Color(0x22F43F5E)
                2 -> Color(0x22FBBF24)
                else -> Color(0x22A855F7)
            }
            drawOval(
                color = bgCol,
                topLeft = Offset(bgX - 16f, bgY - 22f),
                size = Size(32f, 44f)
            )
            drawLine(
                color = bgCol.copy(alpha = 0.15f),
                start = Offset(bgX, bgY + 22f),
                end = Offset(bgX, bgY + 45f),
                strokeWidth = 1.2f
            )
        }

        // Ambient Luminous Neon Orbs for Depth and Polish
        brushCache.orb1?.let {
            drawCircle(
                brush = it,
                radius = size.width * 0.6f,
                center = Offset(size.width * 0.2f, size.height * 0.3f)
            )
        }
        brushCache.orb2?.let {
            drawCircle(
                brush = it,
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.85f, size.height * 0.7f)
            )
        }

        // Ambient floating background elements (Petals, Stars, Bubbles, Snow, Embers)
        synchronized(ambients) {
            for (amb in ambients) {
                when (amb.type) {
                    AmbientType.STAR, AmbientType.GOLD_SPARKLE -> {
                        drawCircle(
                            color = amb.color.copy(alpha = amb.alpha.coerceIn(0f, 1f)),
                            radius = amb.size,
                            center = Offset(amb.x, amb.y)
                        )
                    }
                    AmbientType.CHERRY_PETAL -> {
                        drawOval(
                            color = amb.color.copy(alpha = amb.alpha.coerceIn(0f, 1f)),
                            topLeft = Offset(amb.x - amb.size, amb.y - amb.size * 0.6f),
                            size = Size(amb.size * 2f, amb.size * 1.2f)
                        )
                    }
                    AmbientType.BUBBLE -> {
                        drawCircle(
                            color = amb.color.copy(alpha = amb.alpha.coerceIn(0f, 1f)),
                            radius = amb.size,
                            center = Offset(amb.x, amb.y),
                            style = Stroke(width = 2f)
                        )
                    }
                    AmbientType.SNOWFLAKE -> {
                        drawCircle(
                            color = Color.White.copy(alpha = amb.alpha.coerceIn(0f, 1f)),
                            radius = amb.size,
                            center = Offset(amb.x, amb.y)
                        )
                    }
                    AmbientType.EMBER, AmbientType.CLOUD -> {
                        drawCircle(
                            color = amb.color.copy(alpha = (amb.alpha * 0.7f).coerceIn(0f, 1f)),
                            radius = amb.size,
                            center = Offset(amb.x, amb.y)
                        )
                    }
                }
            }
        }

        // 2. Draw Balloons with Character Faces & Shapes (Zero-Allocation Geometry)
        synchronized(balloons) {
            for (b in balloons) {
                if (b.popped) continue
                drawStylizedBalloon(b, emojiPaint, reusablePath1, reusablePath2)
            }
        }

        // Pop Shockwaves (Dynamic dual-layer visual burst rings)
        synchronized(shockwaves) {
            for (sw in shockwaves) {
                val clampedAlpha = sw.alpha.coerceIn(0f, 1f)
                // Outer soft atmospheric wave
                drawCircle(
                    color = sw.color.copy(alpha = clampedAlpha * 0.35f),
                    radius = sw.radius * 1.08f,
                    center = Offset(sw.x, sw.y),
                    style = Stroke(width = (6f * clampedAlpha).coerceAtLeast(1.5f))
                )
                // Inner bright sharp wavefront line
                drawCircle(
                    color = Color.White.copy(alpha = clampedAlpha * 0.85f),
                    radius = sw.radius,
                    center = Offset(sw.x, sw.y),
                    style = Stroke(width = (2.5f * clampedAlpha).coerceAtLeast(1f))
                )
            }
        }

        // 3. Draw Ultra-Realistic Explosion Particles
        synchronized(particles) {
            for (p in particles) {
                val pAlpha = p.alpha.coerceIn(0f, 1f)
                val baseColor = p.color.copy(alpha = pAlpha)
                when (p.particleType) {
                    ParticleType.RUBBER_SHRED -> {
                        val len = if (p.length > 0f) p.length else p.radius * 2.8f
                        val wShred = p.radius * 1.2f
                        rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                            reusablePath1.reset()
                            reusablePath1.moveTo(p.x - wShred, p.y)
                            reusablePath1.quadraticTo(p.x, p.y - len * 0.55f, p.x + wShred, p.y - len)
                            reusablePath1.quadraticTo(p.x + wShred * 0.5f, p.y - len * 0.4f, p.x - wShred, p.y)
                            reusablePath1.close()
                            drawPath(reusablePath1, color = baseColor)

                            drawLine(
                                color = Color.White.copy(alpha = pAlpha * 0.65f),
                                start = Offset(p.x - wShred * 0.6f, p.y),
                                end = Offset(p.x + wShred * 0.8f, p.y - len * 0.9f),
                                strokeWidth = 1.6f
                            )
                        }
                    }
                    ParticleType.GLOW_SPARK -> {
                        drawCircle(
                            color = baseColor.copy(alpha = pAlpha * 0.4f),
                            radius = p.radius * 2.2f,
                            center = Offset(p.x, p.y)
                        )
                        drawCircle(
                            color = baseColor,
                            radius = p.radius,
                            center = Offset(p.x, p.y)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = pAlpha * 0.9f),
                            radius = p.radius * 0.45f,
                            center = Offset(p.x, p.y)
                        )
                    }
                    ParticleType.SPARKLE_STAR -> {
                        val starR = p.radius * 1.8f
                        rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                            drawLine(
                                color = baseColor,
                                start = Offset(p.x - starR, p.y),
                                end = Offset(p.x + starR, p.y),
                                strokeWidth = 2.4f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = baseColor,
                                start = Offset(p.x, p.y - starR),
                                end = Offset(p.x, p.y + starR),
                                strokeWidth = 2.4f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = pAlpha),
                                radius = p.radius * 0.5f,
                                center = Offset(p.x, p.y)
                            )
                        }
                    }
                    ParticleType.ICE_CRYSTAL -> {
                        val crR = p.radius * 1.5f
                        rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                            for (a in 0 until 3) {
                                val deg = a * 60f
                                rotate(degrees = deg, pivot = Offset(p.x, p.y)) {
                                    drawLine(
                                        color = Color(0xFFE0F7FA).copy(alpha = pAlpha),
                                        start = Offset(p.x - crR, p.y),
                                        end = Offset(p.x + crR, p.y),
                                        strokeWidth = 1.8f
                                    )
                                    drawLine(
                                        color = Color.White.copy(alpha = pAlpha * 0.8f),
                                        start = Offset(p.x + crR * 0.5f, p.y - crR * 0.25f),
                                        end = Offset(p.x + crR * 0.5f, p.y + crR * 0.25f),
                                        strokeWidth = 1.2f
                                    )
                                }
                            }
                        }
                    }
                    ParticleType.LIGHTNING_EMBER -> {
                        rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                            val r = p.radius * 2f
                            drawLine(
                                color = Color(0xFF4A90C4).copy(alpha = pAlpha),
                                start = Offset(p.x - r, p.y - r * 0.5f),
                                end = Offset(p.x, p.y + r * 0.3f),
                                strokeWidth = 2.5f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color.White.copy(alpha = pAlpha * 0.9f),
                                start = Offset(p.x, p.y + r * 0.3f),
                                end = Offset(p.x + r, p.y - r * 0.2f),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    ParticleType.CONFETTI_RIBBON -> {
                        val rLen = if (p.length > 0f) p.length else 18f
                        val twist = kotlin.math.cos(Math.toRadians(p.rotation.toDouble())).toFloat()
                        rotate(degrees = p.rotation * 0.5f, pivot = Offset(p.x, p.y)) {
                            drawRoundRect(
                                color = baseColor,
                                topLeft = Offset(p.x - (p.radius * twist).coerceAtLeast(1.5f), p.y - rLen * 0.5f),
                                size = Size((p.radius * 2f * kotlin.math.abs(twist)).coerceAtLeast(2f), rLen),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                    else -> {
                        drawCircle(
                            color = baseColor,
                            radius = p.radius,
                            center = Offset(p.x, p.y)
                        )
                    }
                }
            }
        }

        // 4. Draw Blade Swipe Trail
        synchronized(swipeTrail) {
            val sizeTrail = swipeTrail.size
            if (sizeTrail > 1) {
                for (i in 1 until sizeTrail) {
                    val p1 = swipeTrail[i - 1]
                    val p2 = swipeTrail[i]
                    val trailAlpha = p2.alpha.coerceIn(0f, 1f)
                    drawLine(
                        color = p2.color.copy(alpha = trailAlpha),
                        start = Offset(p1.x, p1.y),
                        end = Offset(p2.x, p2.y),
                        strokeWidth = 12f * trailAlpha,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = trailAlpha * 0.85f),
                        start = Offset(p1.x, p1.y),
                        end = Offset(p2.x, p2.y),
                        strokeWidth = 4f * trailAlpha,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 5. Draw Hammer Strikes Animations
        synchronized(hammerStrikes) {
            for (strike in hammerStrikes) {
                drawHammerStrike(strike)
            }
        }

        // 5.5 Draw Lightning Bolts (Thunder strikes & Electric arcs)
        synchronized(lightningBolts) {
            for (bolt in lightningBolts) {
                if (bolt.points.size >= 2) {
                    val boltAlpha = bolt.alpha.coerceIn(0f, 1f)
                    val pts = bolt.points
                    // Outer electric cyan glow
                    for (i in 1 until pts.size) {
                        drawLine(
                            color = bolt.color.copy(alpha = boltAlpha * 0.75f),
                            start = Offset(pts[i - 1].first, pts[i - 1].second),
                            end = Offset(pts[i].first, pts[i].second),
                            strokeWidth = 10f * boltAlpha,
                            cap = StrokeCap.Round
                        )
                    }
                    // Inner electric pure white core
                    for (i in 1 until pts.size) {
                        drawLine(
                            color = Color.White.copy(alpha = boltAlpha * 0.95f),
                            start = Offset(pts[i - 1].first, pts[i - 1].second),
                            end = Offset(pts[i].first, pts[i].second),
                            strokeWidth = 3.5f * boltAlpha,
                            cap = StrokeCap.Round
                        )
                    }
                    // Branching electric forks
                    for (branch in bolt.branchPoints) {
                        for (j in 1 until branch.size) {
                            drawLine(
                                color = bolt.color.copy(alpha = boltAlpha * 0.6f),
                                start = Offset(branch[j - 1].first, branch[j - 1].second),
                                end = Offset(branch[j].first, branch[j].second),
                                strokeWidth = 4f * boltAlpha,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    // Electric spark at the strike impact point
                    val endPt = pts.last()
                    drawCircle(
                        color = Color.White.copy(alpha = boltAlpha),
                        radius = 16f * boltAlpha,
                        center = Offset(endPt.first, endPt.second)
                    )
                    drawCircle(
                        color = bolt.color.copy(alpha = boltAlpha * 0.5f),
                        radius = 32f * boltAlpha,
                        center = Offset(endPt.first, endPt.second)
                    )
                }
            }
        }

        // 6. Draw Floating Score/Combo Texts
        // Pass 6: explicit dark-plum outline pass (offset copy under the
        // bright face) — the paint's soft shadow alone left dark texts
        // unreadable on the gradient in the user's recording.
        // Scale bounce pop-in animation:
        synchronized(floatingTexts) {
            for (ft in floatingTexts) {
                val alphaInt = (ft.alpha.coerceIn(0f, 1f) * 255).toInt()
                val ftScale = ft.scale.coerceIn(0.1f, 2f)
                scale(scaleX = ftScale, scaleY = ftScale, pivot = Offset(ft.x, ft.y)) {
                    textPaint.color = android.graphics.Color.rgb(23, 18, 51)
                    textPaint.alpha = (alphaInt * 0.6f).toInt()
                    drawContext.canvas.nativeCanvas.drawText(
                        ft.text,
                        ft.x + 2.5f,
                        ft.y + 2.5f,
                        textPaint
                    )
                    textPaint.color = ft.color.toArgb()
                    textPaint.alpha = alphaInt
                    drawContext.canvas.nativeCanvas.drawText(
                        ft.text,
                        ft.x,
                        ft.y,
                        textPaint
                    )
                }
            }
        }

        // 7. Freeze Icy Vignette (Pass 15: cached brush)
        if (isFreezeActive) {
            drawRect(
                brush = brushCache.freezeBrush ?: Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x254A90C4), Color(0x6000B4D8)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension / 1.4f
                )
            )
        }

        // 8. Multiplier Golden Vignette (Pass 15: cached brush)
        if (isMultiplierActive) {
            drawRect(
                brush = brushCache.multBrush ?: Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x20FFD700), Color(0x50FFA000)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension / 1.5f
                )
            )
        }

        // 8.5 Screen Thunder Flash
        if (screenFlashAlpha > 0f) {
            drawRect(
                color = Color.White.copy(alpha = screenFlashAlpha.coerceIn(0f, 0.7f))
            )
        }

        // 9. Draw Equipped Aesthetic Playfield Frame
        drawAestheticFrame(equippedFrame, brushCache.frameBrush)

        drawContext.canvas.restore()
    }
}

private fun DrawScope.drawStylizedBalloon(
    b: Balloon,
    emojiPaint: Paint,
    path1: Path,
    path2: Path
) {
    // Springy scale-in overshoot: grow 0.6 -> 1.05 -> 1.0
    val p = (b.spawnAge / 0.32f).coerceIn(0f, 1f)
    val overshoot = if (p < 0.7f) (p / 0.7f) * 0.45f else 0.45f - ((p - 0.7f) / 0.3f) * 0.05f
    val spawnScale = if (p < 1f) 0.6f + overshoot else 1f

    // Squash slightly when tapped just before popping
    val squashProgress = (b.squashTimer / 0.15f).coerceIn(0f, 1f)
    val scaleX = spawnScale * (1f + 0.18f * squashProgress)
    val scaleY = spawnScale * (1f - 0.22f * squashProgress)

    // Gentle sway tilt while rising
    rotate(degrees = b.tiltAngle, pivot = Offset(b.x, b.y)) {
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(b.x, b.y)) {
            when (b.shapeStyle) {
                BalloonShapeStyle.STAR_SHAPE -> {
                    drawStarBalloon(b, emojiPaint, path1)
                }
                BalloonShapeStyle.HEART_SHAPE -> {
                    drawHeartBalloon(b, emojiPaint, path1)
                }
                BalloonShapeStyle.CAT_FACE -> {
                    drawCatBalloon(b, emojiPaint, path1, path2)
                }
                else -> {
                    drawRoundBalloonWithFace(b, emojiPaint, path1)
                }
            }
        }
    }
}

private fun DrawScope.drawRoundBalloonWithFace(b: Balloon, emojiPaint: Paint, reusablePath: Path) {
    val r = b.radius
    val x = b.x
    val y = b.y
    val curAlpha = b.alpha.coerceIn(0.1f, 1.0f)

    // Speed exhaust flames for FAST_ROCKET
    if (b.type == BalloonType.FAST_ROCKET) {
        val flameLen = r * 0.6f
        drawCircle(
            color = Color(0xFFFFB703).copy(alpha = 0.8f * curAlpha),
            radius = flameLen,
            center = Offset(x, y + r * 1.25f)
        )
        drawCircle(
            color = Color(0xFFB03060).copy(alpha = 0.6f * curAlpha),
            radius = flameLen * 0.6f,
            center = Offset(x, y + r * 1.35f)
        )
    }

    // Subtle luminous outer glow to maintain high visibility and pop against the background
    val glowColor = when (b.type) {
        BalloonType.BOMB -> Color(0xFFFF3B30) // High-contrast crimson glow for dark bombs
        BalloonType.GOLDEN, BalloonType.GOLDEN_PIGGY -> Color(0xFFFFD700)
        BalloonType.RAINBOW -> Color(0xFF38BDF8)
        BalloonType.FREEZE -> Color(0xFF67E8F9)
        BalloonType.MEGA_BOSS -> Color(0xFFB03060)
        BalloonType.ELECTRIC_STORM -> Color(0xFFFACC15)
        BalloonType.HEART -> Color(0xFFC93A5E)
        else -> b.color
    }

    // Outer Glow: Diffuse luminous aura
    drawOval(
        color = glowColor.copy(alpha = 0.32f * curAlpha),
        topLeft = Offset(x - r * 1.05f, y - r * 1.25f),
        size = Size(r * 2.1f, r * 2.5f)
    )

    // Outer Glow: Crisp luminous rim stroke for clean silhouette definition
    drawOval(
        color = Color.White.copy(alpha = 0.38f * curAlpha),
        topLeft = Offset(x - r * 0.93f, y - r * 1.13f),
        size = Size(r * 1.86f, r * 2.26f),
        style = Stroke(width = 2.2f)
    )

    // Soft Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.35f * curAlpha),
        topLeft = Offset(x - r * 0.9f, y - r * 1.1f + 8f),
        size = Size(r * 1.8f, r * 2.2f)
    )

    // Volumetric 3D Spherical balloon body (Zero GC allocation, runs at solid 120 FPS)
    val shadowTone = Color(
        (b.color.red * 0.40f).coerceIn(0f, 1f),
        (b.color.green * 0.40f).coerceIn(0f, 1f),
        (b.color.blue * 0.40f).coerceIn(0f, 1f),
        curAlpha
    )
    val highlightTone = Color(
        (b.color.red * 0.45f + 0.55f).coerceIn(0f, 1f),
        (b.color.green * 0.45f + 0.55f).coerceIn(0f, 1f),
        (b.color.blue * 0.45f + 0.55f).coerceIn(0f, 1f),
        curAlpha
    )

    // Pass 15: body drawn in balloon-local coords so the gradient brush
    // (centre/ radius depend only on colour, alpha, radius) comes from a
    // cache instead of building a fresh shader for every balloon every frame.
    withTransform({ translate(x, y) }) {
        drawOval(
            brush = balloonBodyBrush(b.color, curAlpha, r, highlightTone, shadowTone),
            topLeft = Offset(-r * 0.9f, -r * 1.1f),
            size = Size(r * 1.8f, r * 2.2f)
        )
    }

    // Pass 5: equipped balloon-skin pattern overlay (standard balloons only
    // carry a pattern; special types keep their plain jewel body).
    when (b.pattern) {
        BalloonPattern.STRIPES -> {
            drawOval(
                color = Color.White.copy(alpha = 0.16f * curAlpha),
                topLeft = Offset(x - r * 0.48f, y - r * 1.02f),
                size = Size(r * 0.30f, r * 2.04f)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.16f * curAlpha),
                topLeft = Offset(x + r * 0.18f, y - r * 1.02f),
                size = Size(r * 0.30f, r * 2.04f)
            )
        }
        BalloonPattern.POLKA -> {
            for ((dx, dy) in POLKA_DOTS) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.25f * curAlpha),
                    radius = r * 0.13f,
                    center = Offset(x + dx * r, y + dy * r)
                )
            }
        }
        BalloonPattern.SWIRL -> {
            drawArc(
                color = Color.White.copy(alpha = 0.22f * curAlpha),
                startAngle = 20f,
                sweepAngle = 200f,
                useCenter = false,
                topLeft = Offset(x - r * 0.55f, y - r * 0.75f),
                size = Size(r * 1.1f, r * 1.1f),
                style = Stroke(width = r * 0.10f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.22f * curAlpha),
                startAngle = 200f,
                sweepAngle = 200f,
                useCenter = false,
                topLeft = Offset(x - r * 0.30f, y - r * 0.45f),
                size = Size(r * 0.6f, r * 0.6f),
                style = Stroke(width = r * 0.08f, cap = StrokeCap.Round)
            )
        }
        BalloonPattern.SPARKLE -> {
            for ((dx, dy) in SPARKLE_SPOTS) {
                val cx = x + dx * r
                val cy = y + dy * r
                val arm = r * 0.15f
                drawLine(
                    color = Color.White.copy(alpha = 0.85f * curAlpha),
                    start = Offset(cx, cy - arm),
                    end = Offset(cx, cy + arm),
                    strokeWidth = r * 0.05f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f * curAlpha),
                    start = Offset(cx - arm, cy),
                    end = Offset(cx + arm, cy),
                    strokeWidth = r * 0.05f,
                    cap = StrokeCap.Round
                )
            }
        }
        BalloonPattern.SOLID -> Unit
    }

    // Bottom bounce rim reflection (Pass 15: cached brush, local coords)
    withTransform({ translate(x, y) }) {
        drawOval(
            brush = balloonRimBrush(curAlpha, r),
            topLeft = Offset(-r * 0.85f, -r * 1.05f),
            size = Size(r * 1.7f, r * 2.1f),
            style = Stroke(width = 1.6f)
        )
    }

    // Curved Glossy Crescent Specular Highlight (Upper Left)
    // Pass 5: specular intensity is scaled by the equipped skin's gloss.
    drawArc(
        color = Color.White.copy(alpha = (0.72f * b.glossStrength).coerceAtMost(1f) * curAlpha),
        startAngle = 195f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(x - r * 0.72f, y - r * 0.92f),
        size = Size(r * 1.44f, r * 1.64f),
        style = Stroke(width = r * 0.14f, cap = StrokeCap.Round)
    )

    // Specular Pin-Dot Flare
    drawCircle(
        color = Color.White.copy(alpha = (0.95f * b.glossStrength).coerceAtMost(1f) * curAlpha),
        radius = r * 0.12f,
        center = Offset(x - r * 0.35f, y - r * 0.65f)
    )

    // Shield barrier aura & cracks
    if (b.type == BalloonType.SHIELDED || b.maxHp > 1) {
        drawOval(
            color = Color(0xFF4A90C4).copy(alpha = 0.6f * curAlpha),
            topLeft = Offset(x - r * 1.05f, y - r * 1.25f),
            size = Size(r * 2.1f, r * 2.5f),
            style = Stroke(width = 4f)
        )
        if (b.hp < b.maxHp) {
            // Draw crack lines on shield
            drawLine(
                color = Color.White.copy(alpha = 0.85f * curAlpha),
                start = Offset(x - r * 0.4f, y - r * 0.5f),
                end = Offset(x + r * 0.3f, y + r * 0.2f),
                strokeWidth = 3f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f * curAlpha),
                start = Offset(x + r * 0.1f, y - r * 0.1f),
                end = Offset(x + r * 0.6f, y - r * 0.4f),
                strokeWidth = 2.5f
            )
        }
    }

    // Balloon Knot & Smooth Wavy String
    val knotY = y + r * 1.08f
    drawCircle(
        color = shadowTone,
        radius = r * 0.18f,
        center = Offset(x, knotY)
    )

    // Elegant Wavy Spline String
    val stringSway = kotlin.math.sin(b.wobblePhase.toDouble()).toFloat() * (r * 0.35f)
    drawLine(
        color = Color.White.copy(alpha = 0.55f * curAlpha),
        start = Offset(x, knotY + r * 0.08f),
        end = Offset(x + stringSway, knotY + r * 0.70f),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round
    )

    // Render Face or Emoji
    val emoji = b.type.iconEmoji
    if (emoji != null) {
        emojiPaint.textSize = r * 0.9f
        emojiPaint.alpha = (curAlpha * 255).toInt()
        drawContext.canvas.nativeCanvas.drawText(
            emoji,
            x,
            y + r * 0.3f,
            emojiPaint
        )
    } else {
        drawFaceExpressionsZeroAlloc(b, reusablePath)
    }

    // Mega Boss Health Bar
    if (b.type == BalloonType.MEGA_BOSS && b.maxHp > 1) {
        val barW = r * 1.8f
        val barH = 10f
        val barX = x - barW / 2f
        val barY = y - r * 1.4f
        // Bar background
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.7f),
            topLeft = Offset(barX, barY),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(5f, 5f)
        )
        // Bar fill
        val hpPercent = (b.hp.toFloat() / b.maxHp.toFloat()).coerceIn(0f, 1f)
        drawRoundRect(
            brush = BOSS_HP_BRUSH,
            topLeft = Offset(barX + 1f, barY + 1f),
            size = Size((barW - 2f) * hpPercent, barH - 2f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

private fun DrawScope.drawFaceExpressionsZeroAlloc(b: Balloon, reusablePath: Path) {
    val x = b.x
    val y = b.y
    val r = b.radius

    when (b.shapeStyle) {
        BalloonShapeStyle.ANGRY -> {
            // Angry slanted eyebrows
            drawLine(
                color = Color.Black,
                start = Offset(x - r * 0.45f, y - r * 0.35f),
                end = Offset(x - r * 0.1f, y - r * 0.15f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.Black,
                start = Offset(x + r * 0.45f, y - r * 0.35f),
                end = Offset(x + r * 0.1f, y - r * 0.15f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            // Fierce eyes
            drawCircle(Color.White, radius = r * 0.16f, center = Offset(x - r * 0.28f, y - r * 0.05f))
            drawCircle(Color.Black, radius = r * 0.09f, center = Offset(x - r * 0.25f, y - r * 0.05f))
            drawCircle(Color.White, radius = r * 0.16f, center = Offset(x + r * 0.28f, y - r * 0.05f))
            drawCircle(Color.Black, radius = r * 0.09f, center = Offset(x + r * 0.25f, y - r * 0.05f))
            // Gritted teeth mouth
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x - r * 0.3f, y + r * 0.25f),
                size = Size(r * 0.6f, r * 0.22f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color.Black,
                topLeft = Offset(x - r * 0.3f, y + r * 0.25f),
                size = Size(r * 0.6f, r * 0.22f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                style = Stroke(width = 2.5f)
            )
            drawLine(
                color = Color.Black,
                start = Offset(x, y + r * 0.25f),
                end = Offset(x, y + r * 0.47f),
                strokeWidth = 2f
            )
        }
        BalloonShapeStyle.SMILEY -> {
            val eyeY = y - r * 0.10f
            val eyeR = r * 0.11f
            // Left sparkle eye
            drawCircle(Color(0xFF1E0A12), radius = eyeR, center = Offset(x - r * 0.28f, eyeY))
            drawCircle(Color.White, radius = eyeR * 0.42f, center = Offset(x - r * 0.25f, eyeY - eyeR * 0.25f))
            drawCircle(Color.White, radius = eyeR * 0.20f, center = Offset(x - r * 0.30f, eyeY + eyeR * 0.20f))

            // Right sparkle eye
            drawCircle(Color(0xFF1E0A12), radius = eyeR, center = Offset(x + r * 0.28f, eyeY))
            drawCircle(Color.White, radius = eyeR * 0.42f, center = Offset(x + r * 0.31f, eyeY - eyeR * 0.25f))
            drawCircle(Color.White, radius = eyeR * 0.20f, center = Offset(x + r * 0.26f, eyeY + eyeR * 0.20f))

            // Rosy Blush
            drawOval(
                color = Color(0x66C93A5E),
                topLeft = Offset(x - r * 0.46f, y + r * 0.02f),
                size = Size(r * 0.22f, r * 0.13f)
            )
            drawOval(
                color = Color(0x66C93A5E),
                topLeft = Offset(x + r * 0.24f, y + r * 0.02f),
                size = Size(r * 0.22f, r * 0.13f)
            )

            // Cute smiling open mouth with pink tongue
            reusablePath.reset()
            reusablePath.moveTo(x - r * 0.15f, y + r * 0.12f)
            reusablePath.quadraticTo(x, y + r * 0.32f, x + r * 0.15f, y + r * 0.12f)
            reusablePath.close()
            drawPath(reusablePath, color = Color(0xFF1E0A12))
            drawCircle(Color(0xFFFF5D8F), radius = r * 0.06f, center = Offset(x, y + r * 0.24f))
        }
        BalloonShapeStyle.FUNNY -> {
            // Mismatched goofy googly eyes
            // Big eye
            drawCircle(Color.White, radius = r * 0.22f, center = Offset(x - r * 0.24f, y - r * 0.15f))
            drawCircle(Color.Black, radius = r * 0.11f, center = Offset(x - r * 0.28f, y - r * 0.12f))
            drawCircle(Color.White, radius = r * 0.04f, center = Offset(x - r * 0.26f, y - r * 0.15f))
            // Small eye
            drawCircle(Color.White, radius = r * 0.14f, center = Offset(x + r * 0.24f, y - r * 0.12f))
            drawCircle(Color.Black, radius = r * 0.07f, center = Offset(x + r * 0.22f, y - r * 0.16f))

            // Wobbly silly mouth & tongue sticking out
            drawArc(
                color = Color.Black,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(x - r * 0.35f, y + r * 0.1f),
                size = Size(r * 0.7f, r * 0.32f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            // Sticking out tongue
            drawOval(
                color = Color(0xFFFF4081),
                topLeft = Offset(x + r * 0.02f, y + r * 0.2f),
                size = Size(r * 0.28f, r * 0.32f)
            )
            drawLine(
                color = Color(0xFFC2185B),
                start = Offset(x + r * 0.16f, y + r * 0.2f),
                end = Offset(x + r * 0.16f, y + r * 0.45f),
                strokeWidth = 2f
            )
        }
        BalloonShapeStyle.COOL -> {
            // Sleek Sunglasses Lenses
            drawRoundRect(
                color = Color(0xFF111115),
                topLeft = Offset(x - r * 0.52f, y - r * 0.22f),
                size = Size(r * 0.44f, r * 0.34f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color(0xFF111115),
                topLeft = Offset(x + r * 0.08f, y - r * 0.22f),
                size = Size(r * 0.44f, r * 0.34f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
            )
            // Bridge
            drawLine(
                color = Color(0xFF111115),
                start = Offset(x - r * 0.08f, y - r * 0.15f),
                end = Offset(x + r * 0.08f, y - r * 0.15f),
                strokeWidth = 4f
            )
            // Sunglasses white glossy reflection bars
            drawLine(
                color = Color.White.copy(alpha = 0.8f),
                start = Offset(x - r * 0.44f, y - r * 0.15f),
                end = Offset(x - r * 0.22f, y + r * 0.04f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.8f),
                start = Offset(x + r * 0.16f, y - r * 0.15f),
                end = Offset(x + r * 0.38f, y + r * 0.04f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            // Smirk
            drawArc(
                color = Color.Black,
                startAngle = 10f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(x - r * 0.05f, y + r * 0.18f),
                size = Size(r * 0.4f, r * 0.22f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }
        BalloonShapeStyle.SHOCKED -> {
            // Big staring eyes
            drawCircle(Color.White, radius = r * 0.22f, center = Offset(x - r * 0.26f, y - r * 0.12f))
            drawCircle(Color.Black, radius = r * 0.08f, center = Offset(x - r * 0.26f, y - r * 0.12f))
            drawCircle(Color.White, radius = r * 0.22f, center = Offset(x + r * 0.26f, y - r * 0.12f))
            drawCircle(Color.Black, radius = r * 0.08f, center = Offset(x + r * 0.26f, y - r * 0.12f))
            // Open gasp "O" mouth
            drawOval(
                color = Color(0xFF21000A),
                topLeft = Offset(x - r * 0.18f, y + r * 0.18f),
                size = Size(r * 0.36f, r * 0.44f)
            )
        }
        else -> {}
    }
}

/**
 * Pass 31 (review P0-7): shield treatment for the NON-round draw
 * paths. The round path has always drawn its shield ring + cracks
 * (see drawRoundBalloonWithFace), but CAT_FACE / STAR_SHAPE /
 * HEART_SHAPE balloons showed NO toughness cue at all — a shielded
 * balloon wearing one of those faces looked like an ordinary cute
 * balloon and silently ate the player's first tap (the heart of the
 * "confused about the hardest balloons" complaint). This draws the
 * same treatment, sized per shape by the caller: a double blue ring
 * (the persistent "armoured" cue, visible BEFORE the first tap),
 * crack lines once the shield is damaged, and the 🛡️ badge at the
 * ring's top-right (these shapes draw their own faces, so the badge
 * is their only shield emoji).
 */
private fun DrawScope.drawShieldBarrier(
    b: Balloon,
    cx: Float,
    cy: Float,
    ringW: Float,
    ringH: Float,
    emojiPaint: Paint
) {
    val r = b.radius
    val curAlpha = b.alpha.coerceIn(0.1f, 1f)
    // Outer ring (same blue/weight as the round path's ring)
    drawOval(
        color = Color(0xFF4A90C4).copy(alpha = 0.6f * curAlpha),
        topLeft = Offset(cx - ringW / 2f, cy - ringH / 2f),
        size = Size(ringW, ringH),
        style = Stroke(width = 4f)
    )
    // Inner ring — the double-ring cue that reads as "armoured"
    drawOval(
        color = Color(0xFF4A90C4).copy(alpha = 0.32f * curAlpha),
        topLeft = Offset(cx - ringW / 2f + 7f, cy - ringH / 2f + 7f),
        size = Size(ringW - 14f, ringH - 14f),
        style = Stroke(width = 2.5f)
    )
    if (b.hp < b.maxHp) {
        // Crack lines (same geometry the round path uses)
        drawLine(
            color = Color.White.copy(alpha = 0.85f * curAlpha),
            start = Offset(cx - r * 0.4f, cy - r * 0.5f),
            end = Offset(cx + r * 0.3f, cy + r * 0.2f),
            strokeWidth = 3f
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f * curAlpha),
            start = Offset(cx + r * 0.1f, cy - r * 0.1f),
            end = Offset(cx + r * 0.6f, cy - r * 0.4f),
            strokeWidth = 2.5f
        )
    }
    val emoji = b.type.iconEmoji
    if (emoji != null) {
        emojiPaint.textSize = r * 0.55f
        emojiPaint.alpha = (curAlpha * 255).toInt()
        drawContext.canvas.nativeCanvas.drawText(
            emoji,
            cx + ringW * 0.36f,
            cy - ringH * 0.30f,
            emojiPaint
        )
    }
}

private fun DrawScope.drawCatBalloon(
    b: Balloon,
    emojiPaint: Paint,
    path1: Path,
    path2: Path
) {
    val r = b.radius
    val x = b.x
    val y = b.y

    val curAlpha = b.alpha.coerceIn(0.1f, 1.0f)

    // Subtle Outer Glow for Cat Balloon
    drawOval(
        color = b.color.copy(alpha = 0.30f * curAlpha),
        topLeft = Offset(x - r * 1.04f, y - r * 1.04f),
        size = Size(r * 2.08f, r * 2.08f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.38f * curAlpha),
        topLeft = Offset(x - r * 0.93f, y - r * 0.93f),
        size = Size(r * 1.86f, r * 1.86f),
        style = Stroke(width = 2.2f)
    )

    // Reusable Cat Ears (Path reset)
    path1.reset()
    path1.moveTo(x - r * 0.75f, y - r * 0.4f)
    path1.lineTo(x - r * 0.65f, y - r * 1.15f)
    path1.lineTo(x - r * 0.2f, y - r * 0.8f)
    path1.close()
    path1.moveTo(x + r * 0.2f, y - r * 0.8f)
    path1.lineTo(x + r * 0.65f, y - r * 1.15f)
    path1.lineTo(x + r * 0.75f, y - r * 0.4f)
    path1.close()
    drawPath(path1, color = b.color.copy(alpha = curAlpha))

    // Inner pink ears
    path2.reset()
    path2.moveTo(x - r * 0.65f, y - r * 0.5f)
    path2.lineTo(x - r * 0.6f, y - r * 1.0f)
    path2.lineTo(x - r * 0.28f, y - r * 0.75f)
    path2.close()
    path2.moveTo(x + r * 0.28f, y - r * 0.75f)
    path2.lineTo(x + r * 0.6f, y - r * 1.0f)
    path2.lineTo(x + r * 0.65f, y - r * 0.5f)
    path2.close()
    drawPath(path2, color = Color(0xFFFF80AB).copy(alpha = curAlpha))

    // Main Body — Pass 30 (audit P3): cached local-coords brush (see
    // catBodyBrush), drawn under a translate like the round balloon body.
    withTransform({ translate(x, y) }) {
        drawOval(
            brush = catBodyBrush(b.color, curAlpha, r),
            topLeft = Offset(-r * 0.9f, -r * 0.9f),
            size = Size(r * 1.8f, r * 1.8f)
        )
    }

    // Cute Cat Closed Eyes ^.^
    drawArc(
        color = Color.Black.copy(alpha = curAlpha),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(x - r * 0.45f, y - r * 0.25f),
        size = Size(r * 0.3f, r * 0.22f),
        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color.Black.copy(alpha = curAlpha),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(x + r * 0.15f, y - r * 0.25f),
        size = Size(r * 0.3f, r * 0.22f),
        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
    )

    // Pink triangle nose
    drawCircle(Color(0xFFFF4081).copy(alpha = curAlpha), radius = r * 0.09f, center = Offset(x, y + r * 0.08f))

    // Whiskers
    drawLine(Color.Black.copy(alpha = curAlpha), Offset(x - r * 0.35f, y + r * 0.08f), Offset(x - r * 0.75f, y + r * 0.02f), strokeWidth = 2.5f)
    drawLine(Color.Black.copy(alpha = curAlpha), Offset(x - r * 0.35f, y + r * 0.18f), Offset(x - r * 0.72f, y + r * 0.25f), strokeWidth = 2.5f)
    drawLine(Color.Black.copy(alpha = curAlpha), Offset(x + r * 0.35f, y + r * 0.08f), Offset(x + r * 0.75f, y + r * 0.02f), strokeWidth = 2.5f)
    drawLine(Color.Black.copy(alpha = curAlpha), Offset(x + r * 0.35f, y + r * 0.18f), Offset(x + r * 0.72f, y + r * 0.25f), strokeWidth = 2.5f)

    // Knot
    drawCircle(b.color.copy(alpha = curAlpha), radius = r * 0.15f, center = Offset(x, y + r * 0.95f))

    // Pass 31 (review P0-7): shield ring + cue for armoured cats —
    // ring sized to cover the ears (top) and the knot (bottom).
    if (b.type == BalloonType.SHIELDED || b.maxHp > 1) {
        drawShieldBarrier(b, cx = x, cy = y, ringW = r * 2.35f, ringH = r * 2.55f, emojiPaint = emojiPaint)
    }
}

private fun DrawScope.drawStarBalloon(b: Balloon, emojiPaint: Paint, starPath: Path) {
    // Pass 30 (audit P3): drawn in balloon-local coordinates under a
    // translate so the body gradient comes from the starBodyBrush cache;
    // the local variant below is the old body with (x, y) = (0, 0), so
    // the rendered result is identical.
    // Pass 31: emojiPaint threaded through for the shield badge.
    withTransform({ translate(b.x, b.y) }) {
        drawStarBalloonLocal(b, emojiPaint, starPath)
    }
}

private fun DrawScope.drawStarBalloonLocal(b: Balloon, emojiPaint: Paint, starPath: Path) {
    val r = b.radius * 1.1f
    val x = 0f
    val y = 0f
    val points = 5
    val outerR = r
    val innerR = r * 0.48f
    val curAlpha = b.alpha.coerceIn(0.1f, 1.0f)

    starPath.reset()
    for (i in 0 until points * 2) {
        val angle = i * Math.PI / points - Math.PI / 2
        val currentR = if (i % 2 == 0) outerR else innerR
        val px = (x + cos(angle) * currentR).toFloat()
        val py = (y + sin(angle) * currentR).toFloat()
        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
    }
    starPath.close()

    // Subtle Outer Glow for Star Balloon
    drawPath(starPath, color = Color(0xFFFFD700).copy(alpha = 0.32f * curAlpha), style = Stroke(width = 8f))
    drawPath(starPath, color = Color.White.copy(alpha = 0.40f * curAlpha), style = Stroke(width = 2.2f))

    // Pass 30 (audit P3): cached local-coords brush (see starBodyBrush).
    drawPath(starPath, brush = starBodyBrush(r, curAlpha))
    drawPath(starPath, color = Color(0xFFFFE082).copy(alpha = curAlpha), style = Stroke(width = 3f))

    // Cute smiling face on star
    drawCircle(Color.Black.copy(alpha = curAlpha), radius = r * 0.09f, center = Offset(x - r * 0.2f, y - r * 0.05f))
    drawCircle(Color.Black.copy(alpha = curAlpha), radius = r * 0.09f, center = Offset(x + r * 0.2f, y - r * 0.05f))
    drawCircle(Color.White.copy(alpha = curAlpha), radius = r * 0.03f, center = Offset(x - r * 0.22f, y - r * 0.08f))
    drawCircle(Color.White.copy(alpha = curAlpha), radius = r * 0.03f, center = Offset(x + r * 0.18f, y - r * 0.08f))

    // Smile
    drawArc(
        color = Color.Black.copy(alpha = curAlpha),
        startAngle = 10f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(x - r * 0.18f, y + r * 0.05f),
        size = Size(r * 0.36f, r * 0.22f),
        style = Stroke(width = 3f, cap = StrokeCap.Round)
    )

    // Pass 31 (review P0-7): shield ring + cue for armoured stars
    // (local coords — centre is 0,0 and r is the star's outer radius).
    if (b.type == BalloonType.SHIELDED || b.maxHp > 1) {
        drawShieldBarrier(b, cx = 0f, cy = 0f, ringW = r * 2.3f, ringH = r * 2.3f, emojiPaint = emojiPaint)
    }
}

private fun DrawScope.drawHeartBalloon(b: Balloon, emojiPaint: Paint, heartPath: Path) {
    // Pass 30 (audit P3): same local-coords treatment as the star — the
    // translate includes the heart's -0.15r vertical offset, and the
    // local variant below is the old body with (x, y) = (0, 0).
    // Pass 31: emojiPaint threaded through for the shield badge.
    val r = b.radius
    withTransform({ translate(b.x, b.y - r * 0.15f) }) {
        drawHeartBalloonLocal(b, emojiPaint, heartPath)
    }
}

private fun DrawScope.drawHeartBalloonLocal(b: Balloon, emojiPaint: Paint, heartPath: Path) {
    val r = b.radius
    val x = 0f
    val y = 0f
    val curAlpha = b.alpha.coerceIn(0.1f, 1.0f)

    heartPath.reset()
    heartPath.moveTo(x, y + r * 0.7f)
    heartPath.cubicTo(x - r * 1.3f, y - r * 0.1f, x - r * 0.9f, y - r * 1.05f, x, y - r * 0.35f)
    heartPath.cubicTo(x + r * 0.9f, y - r * 1.05f, x + r * 1.3f, y - r * 0.1f, x, y + r * 0.7f)
    heartPath.close()

    // Subtle Outer Glow for Heart Balloon
    drawPath(heartPath, color = Color(0xFFC93A5E).copy(alpha = 0.32f * curAlpha), style = Stroke(width = 8f))
    drawPath(heartPath, color = Color.White.copy(alpha = 0.40f * curAlpha), style = Stroke(width = 2.2f))

    // Pass 30 (audit P3): cached local-coords brush (see heartBodyBrush).
    drawPath(heartPath, brush = heartBodyBrush(r, curAlpha))

    // Cute Twinkle eyes
    drawCircle(Color.Black.copy(alpha = curAlpha), radius = r * 0.09f, center = Offset(x - r * 0.25f, y - r * 0.1f))
    drawCircle(Color.Black.copy(alpha = curAlpha), radius = r * 0.09f, center = Offset(x + r * 0.25f, y - r * 0.1f))
    drawCircle(Color.White.copy(alpha = curAlpha), radius = r * 0.04f, center = Offset(x - r * 0.28f, y - r * 0.13f))
    drawCircle(Color.White.copy(alpha = curAlpha), radius = r * 0.04f, center = Offset(x + r * 0.22f, y - r * 0.13f))

    drawArc(
        color = Color.Black.copy(alpha = curAlpha),
        startAngle = 10f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(x - r * 0.15f, y + r * 0.04f),
        size = Size(r * 0.3f, r * 0.2f),
        style = Stroke(width = 3f, cap = StrokeCap.Round)
    )

    // Pass 31 (review P0-7): shield ring + cue for armoured hearts
    // (local coords; the heart body spans roughly ±1.3r wide and
    // −1.05r..0.7r tall around a centre of about −0.15r).
    if (b.type == BalloonType.SHIELDED || b.maxHp > 1) {
        drawShieldBarrier(b, cx = 0f, cy = -r * 0.15f, ringW = r * 2.95f, ringH = r * 2.35f, emojiPaint = emojiPaint)
    }
}

private fun DrawScope.drawHammerStrike(strike: HammerStrikeEffect) {
    val x = strike.x
    val y = strike.y
    val p = strike.progress.coerceIn(0f, 1f)
    val skin = strike.hammerSkin

    // 1. Hammer Swing Animation
    val hammerAlpha = if (p < 0.6f) 1.0f else (1.0f - (p - 0.6f) / 0.4f)
    val swingAngle = if (p < 0.4f) {
        -55f + (p / 0.4f) * 75f
    } else {
        20f - (p - 0.4f) * 15f
    }

    rotate(degrees = swingAngle, pivot = Offset(x, y)) {
        val handleLen = 85f
        val headWidth = 55f
        val headHeight = 35f

        // Hammer Handle
        drawLine(
            color = skin.handleColor.copy(alpha = hammerAlpha),
            start = Offset(x, y),
            end = Offset(x - handleLen * 0.7f, y - handleLen * 0.7f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )

        // Hammer Head
        drawRoundRect(
            color = skin.headColor.copy(alpha = hammerAlpha),
            topLeft = Offset(x - headWidth * 0.5f, y - headHeight * 0.5f),
            size = Size(headWidth, headHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
        )
        // Bevel highlight
        drawRoundRect(
            color = Color.White.copy(alpha = hammerAlpha * 0.6f),
            topLeft = Offset(x - headWidth * 0.45f, y - headHeight * 0.45f),
            size = Size(headWidth * 0.9f, headHeight * 0.35f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
        )
    }

    // 2. Shockwave Expanding Ring on Impact
    if (p > 0.2f) {
        val impactProgress = (p - 0.2f) / 0.8f
        val waveRadius = 15f + impactProgress * (70f + skin.tier * 10f)
        val waveAlpha = (1f - impactProgress).coerceIn(0f, 1f)

        drawCircle(
            color = skin.sparkColor.copy(alpha = waveAlpha * 0.8f),
            radius = waveRadius,
            center = Offset(x, y),
            style = Stroke(width = 6f * (1f - impactProgress))
        )
        drawCircle(
            color = Color.White.copy(alpha = waveAlpha * 0.9f),
            radius = waveRadius * 0.6f,
            center = Offset(x, y),
            style = Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawAestheticFrame(frame: PlayFrame, frameBrush: Brush? = null) {
    val w = size.width
    val h = size.height
    val inset = 12f

    // Frame Outer Glow Border
    val colors = frame.borderColors
    if (colors.size >= 2) {
        drawRoundRect(
            brush = frameBrush ?: Brush.linearGradient(
                colors = colors,
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2, h - inset * 2),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f),
            style = Stroke(width = 4.5f)
        )
    }

    // High-Tech Ornamental Corners
    val cornerLen = 32f
    val cornerColor = frame.glowColor

    // Top-Left Corner Bracket
    drawLine(cornerColor, Offset(inset + 4f, inset + cornerLen), Offset(inset + 4f, inset + 4f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(cornerColor, Offset(inset + 4f, inset + 4f), Offset(inset + cornerLen, inset + 4f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawCircle(cornerColor, radius = 4f, center = Offset(inset + 4f, inset + 4f))

    // Top-Right Corner Bracket
    drawLine(cornerColor, Offset(w - inset - cornerLen, inset + 4f), Offset(w - inset - 4f, inset + 4f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(cornerColor, Offset(w - inset - 4f, inset + 4f), Offset(w - inset - 4f, inset + cornerLen), strokeWidth = 5f, cap = StrokeCap.Round)
    drawCircle(cornerColor, radius = 4f, center = Offset(w - inset - 4f, inset + 4f))

    // Bottom-Left Corner Bracket
    drawLine(cornerColor, Offset(inset + 4f, h - inset - cornerLen), Offset(inset + 4f, h - inset - 4f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(cornerColor, Offset(inset + 4f, h - inset - 4f), Offset(inset + cornerLen, h - inset - 4f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawCircle(cornerColor, radius = 4f, center = Offset(inset + 4f, h - inset - 4f))

    // Bottom-Right Corner Bracket
    drawLine(cornerColor, Offset(w - inset - cornerLen, h - inset - 4f), Offset(w - inset - 4f, h - inset - 4f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(cornerColor, Offset(w - inset - 4f, h - inset - 4f), Offset(w - inset - 4f, h - inset - cornerLen), strokeWidth = 5f, cap = StrokeCap.Round)
    drawCircle(cornerColor, radius = 4f, center = Offset(w - inset - 4f, h - inset - 4f))
}

private fun DrawScope.drawZoneSignatureDecorations(
    zoneIndex: Int,
    w: Float,
    h: Float,
    timeSec: Float
) {
    when (zoneIndex) {
        0 -> {
            // Zone 1: Twilight Grove — Drifting forest leaves / gentle willow pollen
            for (i in 0..7) {
                val seed = i * 47.3f
                val y = ((timeSec * 22f + seed * 13f) % (h + 80f)) - 40f
                val sway = sin((timeSec * 1.5f + i).toDouble()).toFloat() * 28f
                val x = ((w * (0.12f + i * 0.11f) + sway) % w + w) % w
                val leafAlpha = (0.22f + 0.12f * sin((timeSec + i).toDouble()).toFloat()).coerceIn(0.1f, 0.35f)
                drawOval(
                    color = Color(0xFF4ADE80).copy(alpha = leafAlpha),
                    topLeft = Offset(x - 5f, y - 9f),
                    size = Size(10f, 18f)
                )
            }
        }
        1 -> {
            // Zone 2: Prism Peaks — Floating crystal glints / amethyst diamonds
            for (i in 0..6) {
                val seed = i * 31.7f
                val y = ((seed * 19f - timeSec * 15f) % (h + 60f) + (h + 60f)) % (h + 60f) - 30f
                val x = (w * (0.08f + i * 0.14f)) % w
                val sparkle = (sin((timeSec * 3f + i * 2f).toDouble()).toFloat() * 0.4f + 0.6f).coerceIn(0.15f, 0.45f)
                rotate(degrees = 45f + i * 15f, pivot = Offset(x, y)) {
                    drawRect(
                        color = Color(0xFFC084FC).copy(alpha = sparkle),
                        topLeft = Offset(x - 5f, y - 5f),
                        size = Size(10f, 10f)
                    )
                }
            }
        }
        2 -> {
            // Zone 3: Sunset Mesa — Warm amber desert haze / drifting golden dust
            for (i in 0..8) {
                val seed = i * 53.1f
                val y = h * (0.2f + (i * 0.08f)) + sin((timeSec * 1.2f + i).toDouble()).toFloat() * 15f
                val x = ((timeSec * 28f + seed * 23f) % (w + 60f)) - 30f
                val alpha = (0.2f + 0.15f * sin((timeSec * 2f + i).toDouble()).toFloat()).coerceIn(0.1f, 0.35f)
                drawCircle(
                    color = Color(0xFFFBBF24).copy(alpha = alpha),
                    radius = 3f + (i % 3) * 1.5f,
                    center = Offset(x, y)
                )
            }
        }
        3 -> {
            // Zone 4: Aqua Reef — Gentle undersea rising bubbles
            for (i in 0..7) {
                val seed = i * 29.3f
                val y = ((seed * 37f - timeSec * 32f) % (h + 60f) + (h + 60f)) % (h + 60f) - 30f
                val wobble = sin((timeSec * 2.2f + i).toDouble()).toFloat() * 16f
                val x = ((w * (0.1f + i * 0.12f) + wobble) % w + w) % w
                val bubbleAlpha = (0.22f + 0.12f * cos((timeSec * 1.8f + i).toDouble()).toFloat()).coerceIn(0.12f, 0.38f)
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = bubbleAlpha),
                    radius = 5f + (i % 4) * 2.5f,
                    center = Offset(x, y),
                    style = Stroke(width = 1.8f)
                )
            }
        }
        4 -> {
            // Zone 5: Candy Wonderland — Drifting sweet sugar sparkles
            for (i in 0..8) {
                val seed = i * 39.1f
                val y = ((seed * 17f - timeSec * 18f) % (h + 60f) + (h + 60f)) % (h + 60f) - 30f
                val x = ((w * (0.07f + i * 0.11f) + sin((timeSec + i).toDouble()).toFloat() * 12f) % w + w) % w
                val col = if (i % 2 == 0) Color(0xFFF472B6) else Color(0xFFFCD34D)
                val alpha = (0.2f + 0.15f * sin((timeSec * 2.5f + i).toDouble()).toFloat()).coerceIn(0.1f, 0.35f)
                drawCircle(color = col.copy(alpha = alpha), radius = 3.5f, center = Offset(x, y))
            }
        }
        5 -> {
            // Zone 6: Clockwork City — Slow-spinning distant brass cog silhouettes
            for (i in 0..3) {
                val cx = w * (0.18f + i * 0.24f)
                val cy = h * (0.25f + (i % 2) * 0.35f)
                val rot = (timeSec * 12f * if (i % 2 == 0) 1f else -1f) + i * 45f
                val cogRadius = 18f + (i % 2) * 6f
                rotate(degrees = rot, pivot = Offset(cx, cy)) {
                    drawCircle(
                        color = Color(0xFFD97706).copy(alpha = 0.18f),
                        radius = cogRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5f)
                    )
                    for (t in 0 until 6) {
                        val angle = (t * 60f) * (kotlin.math.PI.toFloat() / 180f)
                        val tx = cx + cos(angle) * cogRadius
                        val ty = cy + sin(angle) * cogRadius
                        drawCircle(
                            color = Color(0xFFD97706).copy(alpha = 0.22f),
                            radius = 3.2f,
                            center = Offset(tx, ty)
                        )
                    }
                }
            }
        }
        6 -> {
            // Zone 7: Volcano Caldera — Drifting warm ember particles rising upwards
            for (i in 0..8) {
                val seed = i * 41.3f
                val y = ((seed * 23f - timeSec * 38f) % (h + 60f) + (h + 60f)) % (h + 60f) - 30f
                val sway = sin((timeSec * 2.5f + i * 1.5f).toDouble()).toFloat() * 14f
                val x = ((w * (0.08f + i * 0.11f) + sway) % w + w) % w
                val flicker = (0.22f + 0.18f * sin((timeSec * 6f + i).toDouble()).toFloat()).coerceIn(0.12f, 0.42f)
                drawCircle(
                    color = Color(0xFFF97316).copy(alpha = flicker),
                    radius = 2.5f + (i % 3) * 1.5f,
                    center = Offset(x, y)
                )
            }
        }
        7 -> {
            // Zone 8: Starry Cosmos — Twinkling astral stardust & constellation points
            for (i in 0..9) {
                val sx = (w * (0.06f + i * 0.1f)) % w
                val sy = h * (0.1f + ((i * 0.085f) % 0.65f))
                val twinkle = (sin((timeSec * 4f + i * 1.7f).toDouble()).toFloat() * 0.4f + 0.6f).coerceIn(0.2f, 0.5f)
                drawCircle(
                    color = Color(0xFFE0E7FF).copy(alpha = twinkle),
                    radius = 2.5f,
                    center = Offset(sx, sy)
                )
            }
        }
        9 -> {
            // Zone 10: Frozen Tundra — Drifting frost flakes swaying downwards
            for (i in 0..7) {
                val seed = i * 37.5f
                val y = ((timeSec * 24f + seed * 19f) % (h + 60f)) - 30f
                val sway = sin((timeSec * 1.6f + i).toDouble()).toFloat() * 22f
                val x = ((w * (0.1f + i * 0.12f) + sway) % w + w) % w
                val alpha = (0.25f + 0.15f * cos((timeSec + i).toDouble()).toFloat()).coerceIn(0.15f, 0.4f)
                drawCircle(
                    color = Color(0xFFBAE6FD).copy(alpha = alpha),
                    radius = 3.5f,
                    center = Offset(x, y)
                )
            }
        }
        10 -> {
            // Zone 11: Sakura Sanctuary — Drifting cherry blossom petals
            for (i in 0..7) {
                val seed = i * 43.1f
                val y = ((timeSec * 20f + seed * 15f) % (h + 60f)) - 30f
                val sway = sin((timeSec * 1.4f + i).toDouble()).toFloat() * 26f
                val x = ((w * (0.11f + i * 0.12f) + sway) % w + w) % w
                val alpha = (0.25f + 0.12f * sin((timeSec + i).toDouble()).toFloat()).coerceIn(0.15f, 0.38f)
                rotate(degrees = 25f + sin((timeSec + i).toDouble()).toFloat() * 20f, pivot = Offset(x, y)) {
                    drawOval(
                        color = Color(0xFFFBCFE8).copy(alpha = alpha),
                        topLeft = Offset(x - 5f, y - 8f),
                        size = Size(10f, 16f)
                    )
                }
            }
        }
        else -> {
            // Generic atmospheric motes for later celestial/mythic zones
            for (i in 0..6) {
                val seed = i * 49.3f
                val y = ((seed * 19f - timeSec * 20f) % (h + 60f) + (h + 60f)) % (h + 60f) - 30f
                val x = (w * (0.1f + i * 0.13f)) % w
                val alpha = (0.2f + 0.15f * sin((timeSec * 2f + i).toDouble()).toFloat()).coerceIn(0.1f, 0.35f)
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = alpha),
                    radius = 3f,
                    center = Offset(x, y)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pass 15 performance: shared pattern geometry + balloon brush caches.
// Brushes are keyed by (colour, quantized alpha, quantized radius) and drawn
// in balloon-local coordinates, so a screen full of balloons reuses a small
// pool of shaders instead of allocating new gradients every frame.
// ---------------------------------------------------------------------------
private val POLKA_DOTS = listOf(
    -0.42f to -0.55f, 0.30f to -0.22f, -0.14f to 0.14f,
    0.44f to 0.42f, -0.48f to 0.58f
)
private val SPARKLE_SPOTS = listOf(-0.40f to -0.60f, 0.35f to -0.10f, -0.10f to 0.50f)

private val bodyBrushCache = HashMap<Int, Brush>()
private val rimBrushCache = HashMap<Int, Brush>()

private fun balloonBodyBrush(color: Color, alpha: Float, radius: Float, highlight: Color, shadow: Color): Brush {
    val alphaQ = (alpha * 20f).toInt().coerceIn(0, 20)
    val radiusQ = (radius * 0.5f).toInt()
    val key = (color.hashCode() * 31 + alphaQ) * 131 + radiusQ
    bodyBrushCache[key]?.let { return it }
    if (bodyBrushCache.size > 160) bodyBrushCache.clear()
    val brush = Brush.radialGradient(
        colors = listOf(highlight, color.copy(alpha = alpha), shadow),
        center = Offset(-radius * 0.32f, -radius * 0.38f),
        radius = radius * 1.55f
    )
    bodyBrushCache[key] = brush
    return brush
}

private fun balloonRimBrush(alpha: Float, radius: Float): Brush {
    val alphaQ = (alpha * 20f).toInt().coerceIn(0, 20)
    val radiusQ = (radius * 0.5f).toInt()
    val key = alphaQ * 131 + radiusQ
    rimBrushCache[key]?.let { return it }
    if (rimBrushCache.size > 64) rimBrushCache.clear()
    val brush = Brush.verticalGradient(
        colors = listOf(Color.Transparent, Color(0x55FFFFFF)),
        startY = 0f,
        endY = radius * 1.1f
    )
    rimBrushCache[key] = brush
    return brush
}

// Pass 30 (audit P3): the cat / star / heart body gradients were still
// built fresh for every balloon on every frame. Same Pass 15 approach:
// brushes are built in balloon-local coordinates (centres relative to
// the balloon centre) and the body draws run inside withTransform
// translate, so the rendered gradient is identical to the old
// absolute-coordinate one while frames reuse a small shader pool.
private val catBodyBrushCache = HashMap<Int, Brush>()
private val starBodyBrushCache = HashMap<Int, Brush>()
private val heartBodyBrushCache = HashMap<Int, Brush>()

// Pass 53: cat/star/heart brushes take the balloon alpha too — they
// used to ignore it, so a Ghost Phantom drawn as a cat (skin faceStyles
// include CAT_FACE) stayed fully opaque while only its glow shimmered.
// Alpha is quantized into the cache key like balloonBodyBrush.
private fun catBodyBrush(color: Color, alpha: Float, radius: Float): Brush {
    val alphaQ = (alpha * 20f).toInt().coerceIn(0, 20)
    val radiusQ = (radius * 0.5f).toInt()
    val key = (color.hashCode() * 31 + alphaQ) * 131 + radiusQ
    catBodyBrushCache[key]?.let { return it }
    if (catBodyBrushCache.size > 160) catBodyBrushCache.clear()
    val brush = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.4f * alpha), color.copy(alpha = alpha), color.copy(alpha = 0.85f * alpha)),
        center = Offset(-radius * 0.3f, -radius * 0.4f),
        radius = radius * 1.4f
    )
    catBodyBrushCache[key] = brush
    return brush
}

private fun starBodyBrush(radius: Float, alpha: Float): Brush {
    val alphaQ = (alpha * 20f).toInt().coerceIn(0, 20)
    val radiusQ = (radius * 0.5f).toInt()
    val key = alphaQ * 131 + radiusQ
    starBodyBrushCache[key]?.let { return it }
    if (starBodyBrushCache.size > 64) starBodyBrushCache.clear()
    val brush = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.6f * alpha), Color(0xFFFFD700).copy(alpha = alpha), Color(0xFFFFA000).copy(alpha = alpha)),
        center = Offset.Zero,
        radius = radius
    )
    starBodyBrushCache[key] = brush
    return brush
}

private fun heartBodyBrush(radius: Float, alpha: Float): Brush {
    val alphaQ = (alpha * 20f).toInt().coerceIn(0, 20)
    val radiusQ = (radius * 0.5f).toInt()
    val key = alphaQ * 131 + radiusQ
    heartBodyBrushCache[key]?.let { return it }
    if (heartBodyBrushCache.size > 64) heartBodyBrushCache.clear()
    val brush = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.5f * alpha), Color(0xFFC93A5E).copy(alpha = alpha), Color(0xFFC2185B).copy(alpha = alpha)),
        center = Offset(-radius * 0.3f, -radius * 0.3f),
        radius = radius * 1.3f
    )
    heartBodyBrushCache[key] = brush
    return brush
}
