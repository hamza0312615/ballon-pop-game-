package com.example.balloonpop.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.audio.MusicTheme
import com.example.balloonpop.audio.SoundManager
import com.example.balloonpop.model.BalloonType
import com.example.balloonpop.notification.DailyNotificationHelper
import com.example.balloonpop.ui.components.JewelButton
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyPanelDialog
import com.example.balloonpop.ui.components.ToySwitch
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.CreamTextMuted
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyBerryTop
import com.example.balloonpop.ui.theme.ToyCyanTop
import com.example.balloonpop.ui.theme.ToyGoldHighlight
import com.example.balloonpop.ui.theme.ToyGoldTop
import com.example.balloonpop.ui.theme.ToyLimeLight
import com.example.balloonpop.ui.theme.ToyLimeMid
import com.example.balloonpop.ui.theme.ToyPinkTop
import com.example.balloonpop.ui.theme.ToyVioletPanel
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight

private data class MusicTrackChoice(
    val theme: MusicTheme,
    val glyph: ToyGlyph,
    val label: String,
    val accent: Color
)

/**
 * Pass 32 Step 8: Settings Dialog restyled onto a single Toy Panel dialog:
 * - Quick rows: Music, Sound FX + one Volume slider, Vibration, Daily Reminders
 * - Collapsed "Advanced" accordion: Graphics Quality, Screen Shake,
 *   "Bigger tap area for balloons" (Wide Assist), Synth Track picker (5),
 *   Preview Sounds (Pop, Click, Zap), and About/version (v1.5)
 * - Danger zone: Reset Progress -> confirm ToyPanelDialog ("Cancel" / "WIPE DATA").
 */
@Composable
fun SettingsDialog(
    isSoundMuted: Boolean,
    soundVolume: Float,
    isVibrationEnabled: Boolean,
    isScreenShakeEnabled: Boolean,
    graphicsQuality: String,
    isWideAssistEnabled: Boolean,
    onToggleMute: () -> Unit,
    onChangeVolume: (Float) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleScreenShake: (Boolean) -> Unit,
    onChangeGraphicsQuality: (String) -> Unit,
    onToggleWideAssist: (Boolean) -> Unit,
    onResetAllData: () -> Unit,
    onClose: () -> Unit,
    isMusicMuted: Boolean = false,
    musicVolume: Float = 0.50f,
    onToggleMusicMute: (() -> Unit)? = null,
    onChangeMusicVolume: ((Float) -> Unit)? = null,
    isSfxMuted: Boolean = false,
    sfxVolume: Float = 1.0f,
    onToggleSfxMute: (() -> Unit)? = null,
    onChangeSfxVolume: ((Float) -> Unit)? = null,
    currentMusicTheme: MusicTheme = MusicTheme.MEADOW_JOY,
    onSelectMusicTheme: ((MusicTheme) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewSoundManager = remember(context) { SoundManager.getInstance(context) }
    var isNotificationEnabled by remember {
        mutableStateOf(DailyNotificationHelper.isNotificationEnabled(context))
    }
    var advancedExpanded by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val effectiveVolume = if (onChangeSfxVolume != null) sfxVolume else soundVolume

    val musicTracks = remember {
        listOf(
            MusicTrackChoice(MusicTheme.MEADOW_JOY, ToyGlyph.MUSIC, "Sunny Meadow", ToyLimeLight),
            MusicTrackChoice(MusicTheme.TROPICAL_BOP, ToyGlyph.STAR, "Tropical Bop", ToyGoldHighlight),
            MusicTrackChoice(MusicTheme.COSMIC_DREAM, ToyGlyph.SPARKLE, "Starlight Synth", ToyCyanTop),
            MusicTrackChoice(MusicTheme.CYBER_PULSE, ToyGlyph.BOLT, "Clockwork Arcade", ToyPinkTop),
            MusicTrackChoice(MusicTheme.BOSS_ANTHEM, ToyGlyph.CROWN, "Boss Anthem", ToyGoldTop)
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        ToyPanelDialog(
            title = "SETTINGS",
            onDismiss = onClose,
            closeTestTag = "close_settings_button",
            usePlatformDialog = false,
            modifier = Modifier.testTag("settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Row 1: Music
                SettingsToggleRow(
                    glyph = ToyGlyph.MUSIC,
                    glyphTint = ToyGoldHighlight,
                    title = "Music",
                    subtitle = if (isMusicMuted) "Muted" else "Background synth on",
                    checked = !isMusicMuted,
                    switchTestTag = "music_mute_toggle_switch",
                    onCheckedChange = {
                        if (onToggleMusicMute != null) onToggleMusicMute() else onToggleMute()
                    }
                )

                // Quick Row 2: Sound FX + Single Volume Slider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ToyVioletPanelDark.copy(alpha = 0.85f))
                        .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ToyIcon(glyph = ToyGlyph.SPEAKER, size = 20.dp, tint = ToyLimeLight)
                            Column {
                                Text(
                                    text = "Sound FX",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CreamText
                                )
                                Text(
                                    text = if (isSfxMuted || isSoundMuted) "Muted" else "Volume ${(effectiveVolume * 100).toInt()}%",
                                    fontFamily = NunitoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreamTextMuted
                                )
                            }
                        }
                        ToySwitch(
                            checked = !(isSfxMuted || isSoundMuted),
                            onCheckedChange = { shouldEnable ->
                                if (shouldEnable && isSoundMuted) {
                                    onToggleMute()
                                }
                                if (onToggleSfxMute != null) {
                                    if (shouldEnable == isSfxMuted) onToggleSfxMute()
                                } else if (!shouldEnable || !isSoundMuted) {
                                    onToggleMute()
                                }
                            },
                            modifier = Modifier.testTag("sfx_mute_toggle_switch")
                        )
                    }

                    Slider(
                        value = effectiveVolume.coerceIn(0f, 1f),
                        onValueChange = { v ->
                            onChangeVolume(v)
                            onChangeSfxVolume?.invoke(v)
                            onChangeMusicVolume?.invoke(v * 0.65f)
                        },
                        enabled = !(isSfxMuted || isSoundMuted),
                        colors = SliderDefaults.colors(
                            thumbColor = ToyGoldHighlight,
                            activeTrackColor = ToyLimeMid,
                            inactiveTrackColor = ToyVioletPanel
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sfx_volume_slider")
                    )
                }

                // Quick Row 3: Vibration
                SettingsToggleRow(
                    glyph = ToyGlyph.BOLT,
                    glyphTint = ToyCyanTop,
                    title = "Vibration",
                    subtitle = "Haptic pop & countdown buzz",
                    checked = isVibrationEnabled,
                    switchTestTag = "vibration_toggle_switch",
                    onCheckedChange = onToggleVibration
                )

                // Quick Row 4: Daily Reminders
                SettingsToggleRow(
                    glyph = ToyGlyph.BELL,
                    glyphTint = ToyPinkTop,
                    title = "Daily Reminders",
                    subtitle = "Once-a-day gift & mission alert",
                    checked = isNotificationEnabled,
                    switchTestTag = "notification_toggle_switch",
                    onCheckedChange = { enabled ->
                        isNotificationEnabled = enabled
                        DailyNotificationHelper.setNotificationEnabled(context, enabled)
                        if (enabled) {
                            DailyNotificationHelper.scheduleDailyNotification(context)
                        } else {
                            DailyNotificationHelper.cancelDailyNotification(context)
                        }
                    }
                )

                // Collapsed "Advanced" Accordion
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ToyVioletPanelDark.copy(alpha = 0.85f))
                        .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { advancedExpanded = !advancedExpanded }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("settings_advanced_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ToyIcon(glyph = ToyGlyph.GEAR, size = 18.dp, tint = ToyGoldHighlight)
                            Text(
                                text = "Advanced",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CreamText
                            )
                        }
                        ToyIcon(
                            glyph = if (advancedExpanded) ToyGlyph.CHEVRON_UP else ToyGlyph.CHEVRON_DOWN,
                            size = 18.dp,
                            tint = CreamTextMuted
                        )
                    }

                    AnimatedVisibility(
                        visible = advancedExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. Graphics Quality
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "GRAPHICS QUALITY",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ToyGoldHighlight,
                                    letterSpacing = 0.8.sp
                                )
                                val qualities = listOf(
                                    Triple("ULTRA", "Pretty", "quality_btn_ultra"),
                                    Triple("BALANCED", "Balanced", "quality_btn_balanced"),
                                    Triple("BATTERY_SAVER", "Battery", "quality_btn_battery_saver")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    qualities.forEach { (key, label, tag) ->
                                        val selected = graphicsQuality.equals(key, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) ToyLimeMid.copy(alpha = 0.25f) else ToyVioletPanel)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) ToyLimeLight else ToyVioletPanelLight,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onChangeGraphicsQuality(key) }
                                                .testTag(tag),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontFamily = Baloo2FontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (selected) ToyLimeLight else CreamText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Screen Shake
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Screen Shake",
                                        fontFamily = Baloo2FontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CreamText
                                    )
                                    Text(
                                        text = "Camera jolt on bombs and hammer smashes",
                                        fontFamily = NunitoFontFamily,
                                        fontSize = 11.sp,
                                        color = CreamTextMuted
                                    )
                                }
                                ToySwitch(
                                    checked = isScreenShakeEnabled,
                                    onCheckedChange = onToggleScreenShake,
                                    modifier = Modifier.testTag("shake_toggle_switch")
                                )
                            }

                            // 3. Bigger tap area for balloons (Wide Assist)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Bigger tap area for balloons",
                                        fontFamily = Baloo2FontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CreamText
                                    )
                                    Text(
                                        text = "Expands pop radius by 30% for relaxed, easier tapping",
                                        fontFamily = NunitoFontFamily,
                                        fontSize = 11.sp,
                                        color = CreamTextMuted
                                    )
                                }
                                ToySwitch(
                                    checked = isWideAssistEnabled,
                                    onCheckedChange = onToggleWideAssist,
                                    modifier = Modifier.testTag("assist_toggle_switch")
                                )
                            }

                            // 4. Synth Track Picker (5 tracks, zero emoji)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "SYNTH TRACK",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ToyGoldHighlight,
                                    letterSpacing = 0.8.sp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    musicTracks.forEach { option ->
                                        val isCurrent = currentMusicTheme == option.theme
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isCurrent) ToyVioletPanel else Color(0xFF280C40))
                                                .border(
                                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                                    color = if (isCurrent) ToyGoldTop else ToyVioletPanelLight.copy(alpha = 0.45f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSelectMusicTheme?.invoke(option.theme) }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                .testTag("music_theme_${option.theme.name.lowercase()}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                ToyIcon(glyph = option.glyph, size = 16.dp, tint = option.accent)
                                                Text(
                                                    text = option.label,
                                                    fontFamily = Baloo2FontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isCurrent) ToyGoldHighlight else CreamText
                                                )
                                            }
                                            if (isCurrent) {
                                                ToyIcon(glyph = ToyGlyph.CHECK, size = 14.dp, tint = ToyLimeLight)
                                            }
                                        }
                                    }
                                }
                            }

                            // 5. Preview Sounds (Pop, Click, Zap)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "PREVIEW SOUNDS",
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ToyGoldHighlight,
                                    letterSpacing = 0.8.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    JewelButton(
                                        text = "Pop",
                                        style = JewelButtonStyle.PLUM,
                                        minHeight = 48.dp,
                                        onClick = { previewSoundManager.playBalloonPop(BalloonType.STANDARD) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    JewelButton(
                                        text = "Click",
                                        style = JewelButtonStyle.PLUM,
                                        minHeight = 48.dp,
                                        onClick = { previewSoundManager.playMenuClick() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    JewelButton(
                                        text = "Zap",
                                        style = JewelButtonStyle.PLUM,
                                        minHeight = 48.dp,
                                        onClick = { previewSoundManager.playThunder() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // 6. About / Version + Privacy Notice
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF280C40))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Balloon Pop Deluxe",
                                        fontFamily = Baloo2FontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CreamText
                                    )
                                    val appContext = LocalContext.current
                                    val versionName = remember(appContext) {
                                        runCatching {
                                            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
                                        }.getOrNull() ?: "1.5"
                                    }
                                    Text(
                                        text = "v$versionName",
                                        fontFamily = Baloo2FontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ToyGoldHighlight
                                    )
                                }
                                Text(
                                    text = "This game collects no personal data — see the privacy policy.",
                                    fontFamily = NunitoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreamTextMuted,
                                    modifier = Modifier.testTag("settings_privacy_notice")
                                )
                            }
                        }
                    }
                }

                // Danger Zone: Reset Progress
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    JewelButton(
                        text = "Reset Progress",
                        style = JewelButtonStyle.BERRY,
                        minHeight = 48.dp,
                        testTag = "open_reset_dialog_button",
                        leading = {
                            ToyIcon(glyph = ToyGlyph.WARNING, size = 16.dp, tint = Color.White)
                        },
                        onClick = { showResetConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Confirmation Toy Panel Dialog for Reset Progress
        if (showResetConfirmDialog) {
            ToyPanelDialog(
                title = "WIPE ALL PROGRESS?",
                onDismiss = { showResetConfirmDialog = false },
                usePlatformDialog = false,
                modifier = Modifier.testTag("reset_confirm_dialog"),
                heroSlot = {
                    JewelButton(
                        text = "WIPE DATA",
                        style = JewelButtonStyle.BERRY,
                        minHeight = 50.dp,
                        testTag = "confirm_reset_button",
                        onClick = {
                            showResetConfirmDialog = false
                            onResetAllData()
                            onClose()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                secondaryRowSlot = {
                    JewelButton(
                        text = "Cancel",
                        style = JewelButtonStyle.PLUM,
                        minHeight = 48.dp,
                        testTag = "cancel_reset_button",
                        onClick = { showResetConfirmDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToyIcon(glyph = ToyGlyph.WARNING, size = 36.dp, tint = ToyBerryTop)
                    Text(
                        text = "This permanently resets your coins, gems, hammers, frames, stars and records back to a fresh start.",
                        fontFamily = NunitoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamText,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    glyph: ToyGlyph,
    glyphTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    switchTestTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ToyVioletPanelDark.copy(alpha = 0.85f))
            .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            ToyIcon(glyph = glyph, size = 20.dp, tint = glyphTint)
            Column {
                Text(
                    text = title,
                    fontFamily = Baloo2FontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CreamText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = NunitoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CreamTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        ToySwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}
