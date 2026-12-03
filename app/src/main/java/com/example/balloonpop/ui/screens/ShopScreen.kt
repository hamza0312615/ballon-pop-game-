package com.example.balloonpop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.model.*
import com.example.balloonpop.ui.components.CurrencyArt
import com.example.balloonpop.ui.components.JewelButton
import com.example.balloonpop.ui.components.JewelButtonContainer
import com.example.balloonpop.ui.components.JewelButtonStyle
import com.example.balloonpop.ui.components.ShopItemArt
import com.example.balloonpop.ui.components.StageWorldBackdrop
import com.example.balloonpop.ui.components.TopBar
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyIconButton
import com.example.balloonpop.ui.components.ToyPanelCard
import com.example.balloonpop.ui.components.ToyPanelDialog
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.CreamTextMuted
import com.example.balloonpop.ui.theme.DesignTokens
import com.example.balloonpop.ui.theme.DiamondBlue
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyCyanBottom
import com.example.balloonpop.ui.theme.ToyCyanTop
import com.example.balloonpop.ui.theme.ToyGoldHighlight
import com.example.balloonpop.ui.theme.ToyGoldTop
import com.example.balloonpop.ui.theme.ToyLimeLight
import com.example.balloonpop.ui.theme.ToyLimeMid
import com.example.balloonpop.ui.theme.ToyLimeShadow
import com.example.balloonpop.ui.theme.ToyOrangeBottom
import com.example.balloonpop.ui.theme.ToyOrangeTop
import com.example.balloonpop.ui.theme.ToyPinkTop
import com.example.balloonpop.ui.theme.ToyVioletPanel
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import kotlinx.coroutines.delay

enum class ShopTab(val label: String, val icon: ToyGlyph) {
    BOOSTERS("Boosters", ToyGlyph.BOLT),
    SKINS("Balloon Skins", ToyGlyph.BALLOON),
    HAMMERS("Hammers", ToyGlyph.HAMMER),
    SKILLS("Skills", ToyGlyph.STAR),
    THEMES("Themes", ToyGlyph.PALETTE),
    FRAMES("Frames", ToyGlyph.FRAME),
    BLADES("Blades", ToyGlyph.SWORD),
    FLAMES("Flames", ToyGlyph.FLAME),
    DIAMONDS("Packs", ToyGlyph.GEM)
}

private val ShopCardHeight = 300.dp
private val ShopCardArtHeight = 76.dp
private val ShopCardTitleHeight = 36.dp
private val ShopCardSubtitleHeight = 50.dp
private val ShopCardPricePillHeight = 24.dp
private val ShopBuyButtonHeight = 48.dp

/**
 * Pass 32 Step 8: Toybox Shop Screen.
 * - StageWorldBackdrop + standard TopBar + back ToyIconButton
 * - Default tab: Boosters; tab order: Boosters, Balloon Skins, Hammers, Skills,
 *   Themes, Frames, Blades, Flames, Packs
 * - GOLD jewel Watch Ad banner with CurrencyArt + daily cap readout when 5/5
 * - Toy Panel uniform cards; Balloon Skins render actual Canvas balloons;
 *   BUY = GOLD, EQUIP = PLUM, EQUIPPED = lime check pill (disabled);
 *   booster owned badge "x{n}"; Gem Packs section has gold rim.
 */
@Composable
fun ShopScreen(
    coins: Int,
    gems: Int,
    equippedHammerId: String,
    equippedFrameId: String,
    equippedBladeId: String,
    equippedFlameId: String = "flame_ember",
    equippedBalloonSkinId: String = "balloon_classic",
    equippedThemeId: String = "theme_sunset_twilight",
    unlockedHammers: Set<String>,
    unlockedFrames: Set<String>,
    unlockedBlades: Set<String>,
    unlockedFlames: Set<String> = setOf("flame_ember"),
    unlockedBalloonSkins: Set<String> = setOf("balloon_classic"),
    unlockedThemes: Set<String> = setOf("theme_sunset_twilight", "theme_obsidian"),
    boosterCounts: Map<String, Int> = emptyMap(),
    onBuyHammer: (HammerSkin) -> Unit,
    onBuyFrame: (PlayFrame) -> Unit,
    onBuyBlade: (BladeItem) -> Unit,
    onBuyFlame: (FlameItem) -> Unit = {},
    onBuyBalloonSkin: (BalloonSkin) -> Unit = {},
    onBuyTheme: (ThemeConfig) -> Unit = {},
    onBuyBooster: (boosterId: String, withGems: Boolean) -> Unit = { _, _ -> },
    onClaimDiamondPack: (DiamondStorePack) -> Unit,
    onWatchAdForCoins: () -> Unit = {},
    bannerMessage: String?,
    onClearBanner: () -> Unit = {},
    onClose: () -> Unit,
    // Pass 32 Step 8 optional wiring for embedded Skills tab + Watch Ad daily counter + TopBar
    equippedSkillId: String = "skill_slice",
    unlockedSkills: Set<String> = setOf("skill_slice"),
    skillLevels: Map<String, Int> = emptyMap(),
    onEquipSkill: (String) -> Unit = {},
    onUnlockSkill: (PlayerSkill) -> Unit = {},
    onUpgradeSkill: (PlayerSkill) -> Unit = {},
    shopAdCoinsUsedToday: Int = 0,
    lives: Int = 3,
    winStreak: Int = 0,
    onOpenSettings: () -> Unit = {},
    initialTab: ShopTab = ShopTab.BOOSTERS,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedIapPack by remember { mutableStateOf<DiamondStorePack?>(null) }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(3500L)
            onClearBanner()
        }
    }

    StageWorldBackdrop(
        modifier = modifier
            .fillMaxSize()
            .testTag("shop_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = DesignTokens.ScreenPadding, vertical = DesignTokens.Space12),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Standard TopBar + Back ToyIconButton
            TopBar(
                coins = coins,
                gems = gems,
                lives = lives,
                maxLives = 3,
                showLives = false,
                winStreak = winStreak,
                onOpenShop = {},
                onOpenSettings = onOpenSettings,
                leadingContent = {
                    ToyIconButton(
                        glyph = ToyGlyph.BACK,
                        contentDescription = "Back",
                        style = JewelButtonStyle.PLUM,
                        size = 44.dp,
                        iconSize = 20.dp,
                        testTag = "shop_close_button",
                        onClick = onClose
                    )
                }
            )

            // Title Header
            Text(
                text = "SHOP",
                fontFamily = Baloo2FontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = CreamText,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shop_title_header")
            )

            // 2. GOLD Jewel Watch Ad Banner
            val adCapReached = shopAdCoinsUsedToday >= 5
            JewelButtonContainer(
                onClick = onWatchAdForCoins,
                style = JewelButtonStyle.GOLD,
                enabled = !adCapReached,
                minHeight = 48.dp,
                shape = DesignTokens.ShapePill,
                testTag = "shop_watch_ad_banner",
                modifier = Modifier.fillMaxWidth()
            ) {
                ToyIcon(glyph = ToyGlyph.PLAY, size = 16.dp, tint = Color.White)
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Watch ad · +250",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(3.dp))
                CurrencyArt(type = "coin", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "+10",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(3.dp))
                CurrencyArt(type = "gem", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "($shopAdCoinsUsedToday/5)",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (adCapReached) Color(0xFF4A1900) else Color(0xFFFFF7ED),
                    maxLines = 1
                )
            }

            // 3. Horizontal Toy Panel Category Pill Strip (9 tabs in Pass 32 order)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShopTab.entries.forEach { tab ->
                    ShopCategoryPill(
                        tab = tab,
                        isSelected = selectedTab == tab,
                        onClick = { selectedTab = tab }
                    )
                }
            }

            // 4. Notification Banner
            AnimatedVisibility(
                visible = bannerMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ToyVioletPanelDark)
                        .border(1.5.dp, ToyLimeLight, RoundedCornerShape(14.dp))
                        .padding(vertical = 7.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bannerMessage ?: "",
                        fontFamily = NunitoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ToyLimeLight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 5. Active Tab Content
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    ShopTab.BOOSTERS -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(InGameBooster.entries, key = { it.id }) { booster ->
                                val owned = boosterCounts[booster.id] ?: 0
                                BoosterToyCard(
                                    booster = booster,
                                    ownedCount = owned,
                                    onBuyWithCoins = { onBuyBooster(booster.id, false) },
                                    onBuyWithGems = { onBuyBooster(booster.id, true) }
                                )
                            }
                        }
                    }

                    ShopTab.SKINS -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameConstants.SHOP_BALLOON_SKINS, key = { it.id }) { skin ->
                                val isUnlocked = unlockedBalloonSkins.contains(skin.id)
                                val isEquipped = equippedBalloonSkinId == skin.id
                                ToyShopCard(
                                    title = skin.name,
                                    subtitle = skin.description,
                                    priceCoins = if (skin.currency == CurrencyType.COINS) skin.cost else 0,
                                    priceGems = if (skin.currency == CurrencyType.GEMS) skin.cost else 0,
                                    isUnlocked = isUnlocked,
                                    isEquipped = isEquipped,
                                    onAction = { onBuyBalloonSkin(skin) },
                                    artSlot = {
                                        BalloonSkinCanvasPreview(
                                            skin = skin,
                                            modifier = Modifier.size(64.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ShopTab.HAMMERS -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameConstants.SHOP_HAMMERS, key = { it.id }) { hammer ->
                                ToyShopCard(
                                    title = hammer.name,
                                    subtitle = hammer.description,
                                    priceCoins = if (hammer.currency == CurrencyType.COINS) hammer.cost else 0,
                                    priceGems = if (hammer.currency == CurrencyType.GEMS) hammer.cost else 0,
                                    isUnlocked = unlockedHammers.contains(hammer.id),
                                    isEquipped = equippedHammerId == hammer.id,
                                    onAction = { onBuyHammer(hammer) },
                                    artSlot = {
                                        ShopItemArt(
                                            type = "hammer ${hammer.id}",
                                            title = hammer.name,
                                            primaryColor = hammer.headColor,
                                            modifier = Modifier.size(52.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ShopTab.SKILLS -> {
                        SkillsListContent(
                            coins = coins,
                            gems = gems,
                            equippedSkillId = equippedSkillId,
                            unlockedSkills = unlockedSkills,
                            skillLevels = skillLevels,
                            onEquipSkill = onEquipSkill,
                            onUnlockSkill = onUnlockSkill,
                            onUpgradeSkill = onUpgradeSkill,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    ShopTab.THEMES -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameConstants.SHOP_THEMES, key = { it.id }) { theme ->
                                ToyShopCard(
                                    title = theme.name,
                                    subtitle = "Stage backdrop atmosphere theme",
                                    priceCoins = if (theme.currency == CurrencyType.COINS) theme.cost else 0,
                                    priceGems = if (theme.currency == CurrencyType.GEMS) theme.cost else 0,
                                    isUnlocked = unlockedThemes.contains(theme.id),
                                    isEquipped = equippedThemeId == theme.id,
                                    previewBrush = Brush.verticalGradient(theme.gradientColors),
                                    onAction = { onBuyTheme(theme) },
                                    artSlot = {
                                        ShopItemArt(
                                            type = "theme ${theme.id}",
                                            title = theme.name,
                                            primaryColor = theme.gradientColors.first(),
                                            modifier = Modifier.size(50.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ShopTab.FRAMES -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameConstants.SHOP_FRAMES, key = { it.id }) { frame ->
                                ToyShopCard(
                                    title = frame.name,
                                    subtitle = frame.description,
                                    priceCoins = if (frame.currency == CurrencyType.COINS) frame.cost else 0,
                                    priceGems = if (frame.currency == CurrencyType.GEMS) frame.cost else 0,
                                    isUnlocked = unlockedFrames.contains(frame.id),
                                    isEquipped = equippedFrameId == frame.id,
                                    onAction = { onBuyFrame(frame) },
                                    artSlot = {
                                        ShopItemArt(
                                            type = "frame ${frame.id}",
                                            title = frame.name,
                                            primaryColor = frame.glowColor,
                                            modifier = Modifier.size(50.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ShopTab.BLADES -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameConstants.SHOP_BLADES, key = { it.id }) { blade ->
                                ToyShopCard(
                                    title = blade.name,
                                    subtitle = blade.description,
                                    priceCoins = if (blade.currency == CurrencyType.COINS) blade.cost else 0,
                                    priceGems = if (blade.currency == CurrencyType.GEMS) blade.cost else 0,
                                    isUnlocked = unlockedBlades.contains(blade.id),
                                    isEquipped = equippedBladeId == blade.id,
                                    onAction = { onBuyBlade(blade) },
                                    artSlot = {
                                        ShopItemArt(
                                            type = "blade ${blade.id}",
                                            title = blade.name,
                                            primaryColor = blade.trailColor,
                                            modifier = Modifier.size(50.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ShopTab.FLAMES -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(GameConstants.SHOP_FLAMES, key = { it.id }) { flame ->
                                ToyShopCard(
                                    title = flame.name,
                                    subtitle = flame.description,
                                    priceCoins = if (flame.currency == CurrencyType.COINS) flame.cost else 0,
                                    priceGems = if (flame.currency == CurrencyType.GEMS) flame.cost else 0,
                                    isUnlocked = unlockedFlames.contains(flame.id),
                                    isEquipped = equippedFlameId == flame.id,
                                    onAction = { onBuyFlame(flame) },
                                    artSlot = {
                                        ShopItemArt(
                                            type = "flame ${flame.id}",
                                            title = flame.name,
                                            primaryColor = flame.primaryColor,
                                            modifier = Modifier.size(50.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ShopTab.DIAMONDS -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Space16),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(span = { GridItemSpan(2) }, key = "gem_packs_header") {
                                ToyPanelCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    borderColor = ToyGoldTop,
                                    cornerRadius = 16.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CurrencyArt(type = "gem", modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "GEM PACKS",
                                            fontFamily = Baloo2FontFamily,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Black,
                                            color = ToyGoldHighlight,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                }
                            }
                            items(GameConstants.DIAMOND_STORE_PACKS, key = { it.id }) { pack ->
                                DiamondToyStoreCard(
                                    pack = pack,
                                    onClaim = {
                                        if (pack.isAdReward || pack.id == "coin_convert_pack") {
                                            onClaimDiamondPack(pack)
                                        } else {
                                            selectedIapPack = pack
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Toy Panel confirmation dialog for paid Gem Packs
        selectedIapPack?.let { pack ->
            ToyPanelDialog(
                title = pack.title.uppercase(),
                onDismiss = { selectedIapPack = null },
                usePlatformDialog = false,
                heroSlot = {
                    JewelButton(
                        text = "CLAIM ${pack.priceTag}",
                        style = JewelButtonStyle.GOLD,
                        minHeight = 50.dp,
                        onClick = {
                            val chosen = pack
                            selectedIapPack = null
                            onClaimDiamondPack(chosen)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                secondaryRowSlot = {
                    JewelButton(
                        text = "CLOSE",
                        style = JewelButtonStyle.PLUM,
                        minHeight = 48.dp,
                        onClick = { selectedIapPack = null },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyArt(type = "gem", modifier = Modifier.size(44.dp))
                    Text(
                        text = "+${pack.diamondsAmount} Gems",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = ToyCyanTop
                    )
                    if (pack.bonusTag != null) {
                        Text(
                            text = pack.bonusTag,
                            fontFamily = NunitoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ToyGoldHighlight,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopCategoryPill(
    tab: ShopTab,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shop_tab_scale"
    )

    Row(
        modifier = Modifier
            .scale(scale)
            .height(48.dp)
            .clip(DesignTokens.ShapePill)
            .background(
                if (isSelected) {
                    Brush.verticalGradient(listOf(ToyOrangeTop, ToyOrangeBottom))
                } else {
                    Brush.verticalGradient(listOf(ToyVioletPanel, ToyVioletPanelDark))
                }
            )
            .border(
                width = if (isSelected) 2.dp else 1.5.dp,
                color = if (isSelected) ToyGoldHighlight else ToyVioletPanelLight,
                shape = DesignTokens.ShapePill
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
            .testTag("shop_tab_${tab.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ToyIcon(
            glyph = tab.icon,
            size = 16.dp,
            tint = if (isSelected) Color.White else ToyGoldHighlight
        )
        Text(
            text = tab.label,
            fontFamily = Baloo2FontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isSelected) Color.White else CreamText,
            maxLines = 1
        )
    }
}

@Composable
private fun BoosterToyCard(
    booster: InGameBooster,
    ownedCount: Int,
    onBuyWithCoins: () -> Unit,
    onBuyWithGems: () -> Unit
) {
    val accent = when (booster) {
        InGameBooster.THUNDER_STRIKE -> ToyCyanTop
        InGameBooster.COLOR_BOMB -> ToyPinkTop
        InGameBooster.HAMMER_SMASH -> ToyGoldTop
        InGameBooster.FREEZE_BLIZZARD -> ToyCyanTop
        InGameBooster.TORNADO_VORTEX -> ToyLimeMid
    }

    ToyPanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(ShopCardHeight),
        borderColor = ToyVioletPanelLight,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Art well + owned badge "x{n}"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardArtHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ToyVioletPanelDark)
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                ShopItemArt(
                    type = booster.id,
                    title = booster.displayName,
                    primaryColor = accent,
                    modifier = Modifier.size(50.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(DesignTokens.ShapePill)
                        .background(ToyVioletPanel)
                        .border(1.dp, ToyGoldHighlight, DesignTokens.ShapePill)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "x$ownedCount",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = ToyGoldHighlight
                    )
                }
            }

            // Title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardTitleHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = booster.displayName,
                    fontFamily = Baloo2FontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = CreamText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
            }

            // Subtitle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardSubtitleHeight),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = booster.description,
                    fontFamily = NunitoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamTextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp
                )
            }

            // Price Pill summary with CurrencyArt
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShopCurrencyPricePill(
                    amountText = "${BoosterPrices.COIN_PRICE}",
                    currencyType = "coin"
                )
                ShopCurrencyPricePill(
                    amountText = "${BoosterPrices.GEM_PRICE}",
                    currencyType = "gem"
                )
            }

            // Dual BUY row: Coins (GOLD) and Gems (SKY)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                JewelButtonContainer(
                    onClick = onBuyWithCoins,
                    style = JewelButtonStyle.GOLD,
                    minHeight = ShopBuyButtonHeight,
                    shape = DesignTokens.ShapeButtonStory,
                    testTag = "shop_buy_${booster.id}",
                    modifier = Modifier.weight(1.15f)
                ) {
                    CurrencyArt(type = "coin", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${BoosterPrices.COIN_PRICE}",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1
                    )
                }
                JewelButtonContainer(
                    onClick = onBuyWithGems,
                    style = JewelButtonStyle.SKY,
                    minHeight = ShopBuyButtonHeight,
                    shape = DesignTokens.ShapeButtonStory,
                    testTag = "shop_buy_gems_${booster.id}",
                    modifier = Modifier.weight(0.85f)
                ) {
                    CurrencyArt(type = "gem", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${BoosterPrices.GEM_PRICE}",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ToyShopCard(
    title: String,
    subtitle: String,
    priceCoins: Int,
    priceGems: Int,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    onAction: () -> Unit,
    previewBrush: Brush? = null,
    artSlot: @Composable BoxScope.() -> Unit
) {
    val usesGems = priceGems > 0

    ToyPanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(ShopCardHeight),
        borderColor = if (isEquipped) ToyLimeMid else ToyVioletPanelLight,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardArtHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        previewBrush ?: Brush.verticalGradient(
                            listOf(ToyVioletPanelDark, Color(0xFF280C40))
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (isEquipped) ToyLimeLight else ToyVioletPanelLight.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center,
                content = artSlot
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardTitleHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    fontFamily = Baloo2FontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = CreamText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardSubtitleHeight),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = subtitle,
                    fontFamily = NunitoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamTextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp
                )
            }

            if (isUnlocked) {
                Box(
                    modifier = Modifier
                        .height(ShopCardPricePillHeight)
                        .clip(DesignTokens.ShapePill)
                        .background(ToyVioletPanelDark)
                        .border(1.dp, ToyVioletPanelLight, DesignTokens.ShapePill)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "OWNED",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ToyLimeLight
                    )
                }
            } else {
                ShopCurrencyPricePill(
                    amountText = if (usesGems) "$priceGems" else "$priceCoins",
                    currencyType = if (usesGems) "gem" else "coin"
                )
            }

            when {
                isEquipped -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ShopBuyButtonHeight)
                            .clip(DesignTokens.ShapeButtonStory)
                            .background(Brush.verticalGradient(listOf(ToyLimeMid, ToyLimeShadow)))
                            .border(1.5.dp, ToyLimeLight, DesignTokens.ShapeButtonStory),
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
                }
                isUnlocked -> {
                    JewelButton(
                        text = "EQUIP",
                        style = JewelButtonStyle.PLUM,
                        minHeight = ShopBuyButtonHeight,
                        onClick = onAction,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    JewelButton(
                        text = "BUY",
                        style = JewelButtonStyle.GOLD,
                        minHeight = ShopBuyButtonHeight,
                        onClick = onAction,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DiamondToyStoreCard(
    pack: DiamondStorePack,
    onClaim: () -> Unit
) {
    val subtitle = if (pack.bonusTag != null) {
        "+${pack.diamondsAmount} Gems - ${pack.bonusTag}"
    } else {
        "+${pack.diamondsAmount} Gems"
    }

    ToyPanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(ShopCardHeight),
        borderColor = ToyGoldTop,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardArtHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ToyVioletPanelDark)
                    .border(1.dp, ToyGoldTop.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                ShopItemArt(
                    type = "diamond pack",
                    title = pack.title,
                    primaryColor = DiamondBlue,
                    modifier = Modifier.size(50.dp)
                )
                val isComingSoon = !pack.isAdReward && pack.id != "coin_convert_pack"
                val badge = when {
                    isComingSoon -> "COMING SOON"
                    pack.isAdReward -> "FREE"
                    else -> pack.bonusTag
                }
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(DesignTokens.ShapePill)
                            .background(if (isComingSoon) ToyVioletPanel else ToyGoldTop)
                            .border(
                                width = 1.dp,
                                color = if (isComingSoon) ToyVioletPanelLight else ToyGoldHighlight,
                                shape = DesignTokens.ShapePill
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            fontFamily = Baloo2FontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isComingSoon) CreamText else Color(0xFF3E1900),
                            maxLines = 1
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardTitleHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pack.title,
                    fontFamily = Baloo2FontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = CreamText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ShopCardSubtitleHeight),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = subtitle,
                    fontFamily = NunitoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamTextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp
                )
            }

            val isComingSoon = !pack.isAdReward && pack.id != "coin_convert_pack"
            if (pack.isAdReward) {
                ShopCurrencyPricePill(amountText = "+${pack.diamondsAmount} FREE", currencyType = "gem")
            } else {
                Box(
                    modifier = Modifier
                        .height(ShopCardPricePillHeight)
                        .clip(DesignTokens.ShapePill)
                        .background(
                            if (isComingSoon) {
                                Brush.verticalGradient(listOf(ToyVioletPanel, ToyVioletPanelDark))
                            } else {
                                Brush.verticalGradient(listOf(ToyOrangeTop, ToyOrangeBottom))
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isComingSoon) ToyVioletPanelLight else ToyGoldHighlight,
                            shape = DesignTokens.ShapePill
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isComingSoon) "Store Soon" else pack.priceTag,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            val btnText = when {
                pack.isAdReward -> "WATCH AD"
                pack.id == "coin_convert_pack" -> "EXCHANGE"
                else -> "COMING SOON"
            }
            JewelButton(
                text = btnText,
                style = if (isComingSoon) JewelButtonStyle.PLUM else JewelButtonStyle.GOLD,
                enabled = !isComingSoon,
                minHeight = ShopBuyButtonHeight,
                testTag = "shop_pack_${pack.id}",
                onClick = onClaim,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ShopCurrencyPricePill(
    amountText: String,
    currencyType: String
) {
    val isGem = currencyType == "gem"
    val pillBrush = if (isGem) {
        Brush.verticalGradient(listOf(ToyCyanTop, ToyCyanBottom))
    } else {
        Brush.verticalGradient(listOf(ToyOrangeTop, ToyOrangeBottom))
    }
    val borderColor = if (isGem) ToyCyanTop else ToyGoldHighlight
    Row(
        modifier = Modifier
            .height(ShopCardPricePillHeight)
            .clip(DesignTokens.ShapePill)
            .background(pillBrush)
            .border(1.dp, borderColor, DesignTokens.ShapePill)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CurrencyArt(type = currencyType, modifier = Modifier.size(14.dp))
        Text(
            text = amountText,
            fontFamily = Baloo2FontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            maxLines = 1
        )
    }
}

/**
 * Pass 32 Step 8: Draws an actual gameplay-style Canvas balloon preview for
 * each [BalloonSkin] using its real palette, surface pattern, gloss strength,
 * cute face, tie knot, and string.
 */
@Composable
private fun BalloonSkinCanvasPreview(
    skin: BalloonSkin,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.44f
        val rx = w * 0.34f
        val ry = h * 0.39f
        val primary = skin.palette.firstOrNull() ?: ToyPinkTop
        val secondary = skin.palette.getOrNull(1) ?: ToyGoldHighlight
        val tertiary = skin.palette.getOrNull(2) ?: primary

        // String
        val stringPath = Path().apply {
            moveTo(cx, cy + ry + 3f)
            cubicTo(cx - 5f, cy + ry + 9f, cx + 5f, cy + ry + 14f, cx - 2f, h * 0.96f)
        }
        drawPath(stringPath, Color.White.copy(alpha = 0.55f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))

        // Knot
        val knot = Path().apply {
            moveTo(cx - 4f, cy + ry - 1f)
            lineTo(cx + 4f, cy + ry - 1f)
            lineTo(cx + 6f, cy + ry + 5f)
            lineTo(cx - 6f, cy + ry + 5f)
            close()
        }
        drawPath(knot, primary)

        // Balloon body
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.4f * skin.glossStrength.coerceIn(0.4f, 1.4f)),
                    primary,
                    secondary
                ),
                center = Offset(cx - rx * 0.25f, cy - ry * 0.25f),
                radius = ry * 1.45f
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )

        // Surface pattern
        when (skin.pattern) {
            BalloonPattern.STRIPES -> {
                drawLine(
                    color = secondary.copy(alpha = 0.65f),
                    start = Offset(cx - rx * 0.85f, cy - ry * 0.22f),
                    end = Offset(cx + rx * 0.85f, cy - ry * 0.22f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tertiary.copy(alpha = 0.65f),
                    start = Offset(cx - rx * 0.82f, cy + ry * 0.22f),
                    end = Offset(cx + rx * 0.82f, cy + ry * 0.22f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
            BalloonPattern.POLKA -> {
                drawCircle(secondary.copy(alpha = 0.75f), radius = rx * 0.14f, center = Offset(cx - rx * 0.42f, cy - ry * 0.28f))
                drawCircle(tertiary.copy(alpha = 0.75f), radius = rx * 0.13f, center = Offset(cx + rx * 0.42f, cy - ry * 0.22f))
                drawCircle(secondary.copy(alpha = 0.75f), radius = rx * 0.12f, center = Offset(cx, cy + ry * 0.42f))
            }
            BalloonPattern.SWIRL -> {
                drawArc(
                    color = Color.White.copy(alpha = 0.55f),
                    startAngle = 20f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(cx - rx * 0.55f, cy - ry * 0.55f),
                    size = Size(rx * 1.1f, ry * 1.1f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
            }
            BalloonPattern.SPARKLE -> {
                drawCircle(Color.White.copy(alpha = 0.85f), radius = 2.5f, center = Offset(cx + rx * 0.42f, cy - ry * 0.32f))
                drawCircle(ToyGoldHighlight, radius = 2.2f, center = Offset(cx - rx * 0.48f, cy + ry * 0.28f))
                drawCircle(Color.White.copy(alpha = 0.8f), radius = 1.8f, center = Offset(cx + rx * 0.28f, cy + ry * 0.36f))
            }
            BalloonPattern.SOLID -> Unit
        }

        // Specular gloss highlight
        drawOval(
            color = Color.White.copy(alpha = (0.48f * skin.glossStrength).coerceIn(0.2f, 0.85f)),
            topLeft = Offset(cx - rx * 0.68f, cy - ry * 0.68f),
            size = Size(rx * 0.44f, ry * 0.30f)
        )

        // Cute eyes & smile
        val eyeR = rx * 0.12f
        drawCircle(Color(0xFF1F0C2A), radius = eyeR, center = Offset(cx - rx * 0.30f, cy + ry * 0.02f))
        drawCircle(Color(0xFF1F0C2A), radius = eyeR, center = Offset(cx + rx * 0.30f, cy + ry * 0.02f))
        drawCircle(Color.White, radius = eyeR * 0.4f, center = Offset(cx - rx * 0.27f, cy - ry * 0.01f))
        drawCircle(Color.White, radius = eyeR * 0.4f, center = Offset(cx + rx * 0.33f, cy - ry * 0.01f))

        val smile = Path().apply {
            moveTo(cx - rx * 0.18f, cy + ry * 0.22f)
            quadraticTo(cx, cy + ry * 0.38f, cx + rx * 0.18f, cy + ry * 0.22f)
        }
        drawPath(smile, Color(0xFF1F0C2A), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }
}
