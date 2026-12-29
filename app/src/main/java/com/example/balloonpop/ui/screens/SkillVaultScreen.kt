package com.example.balloonpop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.GameConstants
import com.example.balloonpop.model.PlayerSkill
import com.example.balloonpop.ui.components.CurrencyArt
import com.example.balloonpop.ui.components.JewelButtonContainer
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.SkillVaultArt
import com.example.balloonpop.ui.components.StageWorldBackdrop
import com.example.balloonpop.ui.components.TopBar
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyIconButton
import com.example.balloonpop.ui.components.ToyPanelCard
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.CreamTextMuted
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyCyanTop
import com.example.balloonpop.ui.theme.ToyGoldHighlight
import com.example.balloonpop.ui.theme.ToyGoldTop
import com.example.balloonpop.ui.theme.ToyLimeLight
import com.example.balloonpop.ui.theme.ToyLimeMid
import com.example.balloonpop.ui.theme.ToyLimeShadow
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight

/**
 * Pass 32 Step 8: Skills Screen (renamed from Skill Vault).
 * Unified Toybox violet stage backdrop, standard TopBar with back ToyIconButton,
 * Hero Skill explainer card, and Toy Panel skill cards with CurrencyArt and
 * JewelButtons (zero emoji, zero legacy dark navy).
 */
@Composable
fun SkillVaultScreen(
    coins: Int,
    gems: Int,
    equippedSkillId: String,
    unlockedSkills: Set<String>,
    skillLevels: Map<String, Int>,
    onEquipSkill: (String) -> Unit,
    onUnlockSkill: (PlayerSkill) -> Unit,
    onUpgradeSkill: (PlayerSkill) -> Unit,
    onBack: () -> Unit,
    lives: Int = 3,
    winStreak: Int = 0,
    onOpenShop: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    StageWorldBackdrop(
        modifier = modifier
            .fillMaxSize()
            .testTag("skill_vault_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = DesignTokens.ScreenPadding, vertical = DesignTokens.Space12),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12)
        ) {
            TopBar(
                coins = coins,
                gems = gems,
                lives = lives,
                maxLives = 3,
                showLives = false,
                winStreak = winStreak,
                onOpenShop = onOpenShop,
                onOpenSettings = onOpenSettings,
                leadingContent = {
                    ToyIconButton(
                        glyph = ToyGlyph.BACK,
                        contentDescription = "Back",
                        style = JewelButtonStyle.PLUM,
                        size = 44.dp,
                        iconSize = 20.dp,
                        testTag = "skill_vault_back_button",
                        onClick = onBack
                    )
                }
            )

            // Title Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "SKILLS",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = CreamText,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Charge and unleash Hero Skills in any stage",
                    fontFamily = NunitoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamTextMuted,
                    textAlign = TextAlign.Center
                )
            }

            SkillsListContent(
                coins = coins,
                gems = gems,
                equippedSkillId = equippedSkillId,
                unlockedSkills = unlockedSkills,
                skillLevels = skillLevels,
                onEquipSkill = onEquipSkill,
                onUnlockSkill = onUnlockSkill,
                onUpgradeSkill = onUpgradeSkill,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Reusable Hero Skills list used on both [SkillVaultScreen] and the
 * `Skills` tab inside [ShopScreen].
 */
@Composable
fun SkillsListContent(
    coins: Int,
    gems: Int,
    equippedSkillId: String,
    unlockedSkills: Set<String>,
    skillLevels: Map<String, Int>,
    onEquipSkill: (String) -> Unit,
    onUnlockSkill: (PlayerSkill) -> Unit,
    onUpgradeSkill: (PlayerSkill) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
        contentPadding = PaddingValues(bottom = DesignTokens.Space16)
    ) {
        // Explainer card
        item(key = "skills_explainer") {
            ToyPanelCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ToyGoldTop,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ToyVioletPanelDark)
                            .border(1.5.dp, ToyGoldTop, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ToyIcon(
                            glyph = ToyGlyph.BOLT,
                            size = 22.dp,
                            tint = ToyGoldHighlight
                        )
                    }
                    Text(
                        text = "Your Hero Skill charges as you pop (up to Level 3). At 100%, tap SKILL in a stage to unleash it. Using it again in the same stage doubles its cooldown.",
                        fontFamily = NunitoFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamText,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        items(GameConstants.AVAILABLE_SKILLS, key = { it.id }) { skill ->
            val isUnlocked = unlockedSkills.contains(skill.id)
            val isEquipped = equippedSkillId == skill.id
            val currentLevel = skillLevels[skill.id] ?: 1

            ToySkillCard(
                skill = skill,
                isUnlocked = isUnlocked,
                isEquipped = isEquipped,
                currentLevel = currentLevel,
                userCoins = coins,
                userGems = gems,
                onEquip = { onEquipSkill(skill.id) },
                onUnlock = { onUnlockSkill(skill) },
                onUpgrade = { onUpgradeSkill(skill) }
            )
        }
    }
}

@Composable
private fun ToySkillCard(
    skill: PlayerSkill,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    currentLevel: Int,
    userCoins: Int,
    userGems: Int,
    onEquip: () -> Unit,
    onUnlock: () -> Unit,
    onUpgrade: () -> Unit
) {
    val upgradeCostCoins = (currentLevel + 1) * 300
    val upgradeCostGems = (currentLevel + 1) * 5

    ToyPanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skill_card_${skill.id}"),
        borderColor = if (isEquipped) ToyLimeMid else ToyVioletPanelLight,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Row: Art + Title/Level + Description + Equipped badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(ToyVioletPanelDark, Color(0xFF280C40))
                            )
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (isEquipped) ToyLimeMid else ToyGoldTop.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    SkillVaultArt(
                        skillId = skill.id,
                        modifier = Modifier
                            .size(40.dp)
                            .alpha(if (isUnlocked) 1f else 0.50f)
                    )
                    if (!isUnlocked) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(20.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ToyVioletPanelDark.copy(alpha = 0.92f))
                                .border(1.dp, ToyGoldTop, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            ToyIcon(glyph = ToyGlyph.LOCK, size = 11.dp, tint = ToyGoldHighlight)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = skill.name,
                            fontFamily = Baloo2FontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(DesignTokens.ShapePill)
                                .background(ToyVioletPanelDark)
                                .border(1.dp, ToyVioletPanelLight, DesignTokens.ShapePill)
                                .padding(horizontal = 8.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "LVL $currentLevel",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ToyGoldHighlight
                            )
                        }
                    }

                    Text(
                        text = skill.description,
                        fontFamily = NunitoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CreamTextMuted,
                        lineHeight = 16.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Stats Strip (real PlayerSkill fields only)
            val isMaxLevel = currentLevel >= skill.maxLevel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ToyVioletPanelDark.copy(alpha = 0.85f))
                    .border(1.dp, ToyVioletPanelLight.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val durationSec = 6f + (currentLevel - 1) * 1.5f
                val durationStr = if (durationSec % 1f == 0f) "${durationSec.toInt()}s" else "${durationSec}s"
                val effectLabel = when (skill.id) {
                    "skill_slice" -> "${5 + (currentLevel - 1)}s Slide"
                    "skill_freeze" -> "$durationStr Slow"
                    "skill_magnet" -> "$durationStr Pull"
                    "skill_shockwave" -> "${currentLevel + 1}x Blast"
                    else -> "${5 + (currentLevel - 1)}s Active"
                }
                // Pass 70: keep the fractional cooldown (e.g. 15.3s at
                // level 2) instead of truncating to 15s — the label now
                // matches the cooldown activateSkill actually applies.
                val scaledCooldown = skill.cooldownSeconds * (1f - (currentLevel - 1) * 0.15f).coerceAtLeast(0.65f)
                val cooldownStr = if (scaledCooldown % 1f == 0f) "${scaledCooldown.toInt()}s" else "${(scaledCooldown * 10).toInt() / 10f}s"
                SkillStatLabel(
                    text = "Level $currentLevel/${skill.maxLevel}",
                    color = ToyLimeLight
                )
                SkillStatLabel(
                    text = effectLabel,
                    color = ToyGoldHighlight
                )
                SkillStatLabel(
                    text = "CD $cooldownStr",
                    color = ToyCyanTop
                )
            }

            // Action Row
            val canAffordUnlock = userCoins >= skill.unlockCostCoins && userGems >= skill.unlockCostGems
            val canUpgrade = !isMaxLevel && userCoins >= upgradeCostCoins && userGems >= upgradeCostGems
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isUnlocked) {
                    JewelButtonContainer(
                        onClick = onUnlock,
                        style = JewelButtonStyle.GOLD,
                        enabled = canAffordUnlock,
                        minHeight = 48.dp,
                        shape = DesignTokens.ShapeButtonStory,
                        testTag = "skill_unlock_${skill.id}",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ToyIcon(glyph = ToyGlyph.LOCK, size = 15.dp, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "UNLOCK",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CurrencyArt(type = "coin", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${skill.unlockCostCoins}",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (skill.unlockCostGems > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            CurrencyArt(type = "gem", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${skill.unlockCostGems}",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    if (isMaxLevel) {
                        Row(
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .clip(DesignTokens.ShapeButtonStory)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ToyGoldTop.copy(alpha = 0.25f), ToyVioletPanelDark)
                                    )
                                )
                                .border(1.5.dp, ToyGoldHighlight, DesignTokens.ShapeButtonStory)
                                .testTag("skill_max_${skill.id}"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ToyIcon(glyph = ToyGlyph.CROWN, size = 15.dp, tint = ToyGoldHighlight)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "MAX LEVEL",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = ToyGoldHighlight
                            )
                        }
                    } else {
                        JewelButtonContainer(
                            onClick = onUpgrade,
                            style = JewelButtonStyle.GOLD,
                            enabled = canUpgrade,
                            minHeight = 48.dp,
                            shape = DesignTokens.ShapeButtonStory,
                            testTag = "skill_upgrade_${skill.id}",
                            modifier = Modifier.weight(1.35f)
                        ) {
                            Text(
                                text = "UPGRADE",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            CurrencyArt(type = "coin", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "$upgradeCostCoins",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            CurrencyArt(type = "gem", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "$upgradeCostGems",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    if (isEquipped) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(DesignTokens.ShapeButtonStory)
                                .background(
                                    Brush.verticalGradient(listOf(ToyLimeMid, ToyLimeShadow))
                                )
                                .border(1.5.dp, ToyLimeLight, DesignTokens.ShapeButtonStory)
                                .testTag("skill_equipped_${skill.id}"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ToyIcon(glyph = ToyGlyph.CHECK, size = 15.dp, tint = Color(0xFF0B2E23))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "EQUIPPED",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0B2E23)
                            )
                        }
                    } else {
                        JewelButtonContainer(
                            onClick = onEquip,
                            style = JewelButtonStyle.PLUM,
                            minHeight = 48.dp,
                            shape = DesignTokens.ShapeButtonStory,
                            testTag = "skill_equip_${skill.id}",
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "EQUIP",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CreamText
                            )
                        }
                    }
                }
            }

            // Shortfall caption when unlock or upgrade is unaffordable
            val shortfallText = remember(isUnlocked, isMaxLevel, userCoins, userGems, upgradeCostCoins, upgradeCostGems) {
                val reqCoins = if (!isUnlocked) skill.unlockCostCoins else if (!isMaxLevel) upgradeCostCoins else 0
                val reqGems = if (!isUnlocked) skill.unlockCostGems else if (!isMaxLevel) upgradeCostGems else 0
                val missingCoins = (reqCoins - userCoins).coerceAtLeast(0)
                val missingGems = (reqGems - userGems).coerceAtLeast(0)
                when {
                    missingCoins > 0 && missingGems > 0 -> "Need $missingCoins more coins and $missingGems more gems"
                    missingCoins > 0 -> "Need $missingCoins more coins"
                    missingGems > 0 -> "Need $missingGems more gems"
                    else -> null
                }
            }
            if (shortfallText != null) {
                Text(
                    text = shortfallText,
                    fontFamily = NunitoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = ToyGoldHighlight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SkillStatLabel(text: String, color: Color) {
    Text(
        text = text,
        fontFamily = Baloo2FontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
