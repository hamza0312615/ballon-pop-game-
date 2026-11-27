package com.example.balloonpop.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon
import com.example.balloonpop.ui.components.ToyPanelDialog
import com.example.balloonpop.ui.components.ToyPanelInsetGradient
import com.example.balloonpop.ui.components.ZoneEmblemArt
import com.example.balloonpop.ui.theme.Baloo2FontFamily
import com.example.balloonpop.ui.theme.CreamText
import com.example.balloonpop.ui.theme.HeroLimeTop
import com.example.balloonpop.ui.theme.NunitoFontFamily
import com.example.balloonpop.ui.theme.ToyGold
import com.example.balloonpop.ui.theme.ToyVioletPanelDark
import com.example.balloonpop.ui.theme.ToyVioletPanelLight
import com.example.balloonpop.ui.theme.ZoneVisualThemeRegistry

/**
 * Pass 32 (Step 3) — Zone Overview as a Toy Panel 2-column grid (20 zones, stars + locks).
 */
@Composable
fun WorldMapZoneOverviewDialog(
    selectedZoneIndex: Int,
    currentUnlockedLevel: Int,
    completedLevels: Map<Int, Int>,
    onSelectZone: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalStars = completedLevels.values.sum()

    ToyPanelDialog(
        onDismiss = onClose,
        ribbonText = "WORLD ZONES",
        subtitle = "$totalStars / 600 Stars • 20 Zones",
        closeTestTag = "close_world_map_dialog",
        dialogTestTag = "world_map_zone_overview_dialog",
        modifier = modifier
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(GameConstants.WORLD_ZONES) { index, zone ->
                val isUnlocked = currentUnlockedLevel >= zone.startLevel
                val isSelected = index == selectedZoneIndex
                val zoneStars = (zone.startLevel..zone.endLevel).sumOf { completedLevels[it] ?: 0 }
                val theme = ZoneVisualThemeRegistry.getThemeForZone(index, zone)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isUnlocked) 1f else 0.65f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isSelected) {
                                Brush.verticalGradient(listOf(Color(0xFF7A3EAE), Color(0xFF4B1D73)))
                            } else {
                                ToyPanelInsetGradient
                            }
                        )
                        .border(
                            width = if (isSelected) 2.2.dp else 1.2.dp,
                            color = when {
                                isSelected -> HeroLimeTop
                                isUnlocked -> ToyGold.copy(alpha = 0.6f)
                                else -> ToyVioletPanelLight.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(enabled = isUnlocked) {
                            onSelectZone(index)
                            onClose()
                        }
                        .testTag("zone_card_$index")
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(theme.bgSkyGradient))
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUnlocked) {
                            ZoneEmblemArt(
                                zoneIndex = index,
                                isUnlocked = true,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            ToyIcon(glyph = ToyGlyph.LOCK, size = 20.dp, tint = CreamText)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = zone.name,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = CreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Stages ${zone.startLevel}-${zone.endLevel}",
                        fontFamily = NunitoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CreamText.copy(alpha = 0.78f),
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isSelected -> HeroLimeTop.copy(alpha = 0.22f)
                                    isUnlocked -> ToyVioletPanelDark
                                    else -> ToyVioletPanelDark.copy(alpha = 0.7f)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    isSelected -> HeroLimeTop
                                    isUnlocked -> ToyGold.copy(alpha = 0.6f)
                                    else -> ToyVioletPanelLight.copy(alpha = 0.4f)
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("enter_zone_btn_$index"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ToyIcon(
                            glyph = when {
                                isSelected -> ToyGlyph.CHECK
                                isUnlocked -> ToyGlyph.STAR
                                else -> ToyGlyph.LOCK
                            },
                            size = 13.dp,
                            tint = when {
                                isSelected -> HeroLimeTop
                                isUnlocked -> ToyGold
                                else -> CreamText.copy(alpha = 0.6f)
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                isSelected -> "ON MAP · $zoneStars/30"
                                isUnlocked -> "ENTER · $zoneStars/30"
                                else -> "Locked"
                            },
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = when {
                                isSelected -> HeroLimeTop
                                isUnlocked -> ToyGold
                                else -> CreamText.copy(alpha = 0.7f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
