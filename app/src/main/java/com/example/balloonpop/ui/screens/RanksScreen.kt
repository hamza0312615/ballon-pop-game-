package com.example.balloonpop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balloonpop.ui.components.ToyGlyph
import com.example.balloonpop.ui.components.ToyIcon

data class LeaderboardPlayer(
    val rank: Int,
    val name: String,
    val avatarGlyph: ToyGlyph,
    val avatarBgColor: Color,
    val score: Int,
    val level: Int,
    val isCurrentUser: Boolean = false
)

@Composable
fun RanksScreen(
    currentScore: Int,
    currentLevel: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val players = listOf(
        LeaderboardPlayer(1, "Sophia", ToyGlyph.CROWN, Color(0xFFFFD700), 54200, 98),
        LeaderboardPlayer(2, "Lucas", ToyGlyph.BOLT, Color(0xFFC0C0C0), 48900, 92),
        LeaderboardPlayer(3, "Oliver", ToyGlyph.TARGET, Color(0xFFCD7F32), 43400, 85),
        LeaderboardPlayer(4, "Emma", ToyGlyph.FLOWER, Color(0xFFEC4899), 39100, 78),
        LeaderboardPlayer(5, "Noah", ToyGlyph.ROCKET, Color(0xFFA6F750), 34800, 71),
        LeaderboardPlayer(6, "Maya", ToyGlyph.CANDY, Color(0xFFB26BFF), 31200, 68),
        LeaderboardPlayer(7, "Ethan", ToyGlyph.FLAME, Color(0xFFFF5252), 27500, 62),
        LeaderboardPlayer(8, "Ava", ToyGlyph.STAR, Color(0xFFFFC531), 24100, 56),
        LeaderboardPlayer(9, "Leo", ToyGlyph.BALLOON, Color(0xFF10B981), 21300, 50),
        LeaderboardPlayer(10, "Zoe", ToyGlyph.SPARKLE, Color(0xFF6366F1), 18900, 46)
    )
    // Pass 72: the player's card shows their REAL lifetime high score.
    // It previously floored the score at a made-up 12,450 and pinned the
    // rank at #42 no matter what the player had actually scored, so a
    // brand-new player was shown points they never earned and a player
    // who beat the whole board still sat at #42. Rank is now computed
    // from the board actually shown (same principle as Pass 18): one
    // plus however many board scores are strictly above the player's.
    val userRank = 1 + players.count { it.score > currentScore }
    val userPlayer = LeaderboardPlayer(
        userRank, "You", ToyGlyph.SUN, Color(0xFFC93A5E),
        currentScore, currentLevel, isCurrentUser = true
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
            .shadow(24.dp, RoundedCornerShape(26.dp), spotColor = Color(0x66FFD700))
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF33103D))
            .border(1.5.dp, Color(0xFF7A3EAE), RoundedCornerShape(26.dp))
            .padding(16.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyIcon(glyph = ToyGlyph.TROPHY, size = 28.dp, tint = Color(0xFFFFC531))
                Column {
                    Text(
                        text = "POP CHAMPIONSHIPS",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "SKY DIAMOND LEAGUE • Season 12",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFC531)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onClose() }
                    .testTag("ranks_close_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF55277D))
                        .border(1.dp, Color(0xFF7A3EAE), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Countdown ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF2E1065))
                .border(1.dp, Color(0xFF7C3AED), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pass 72: this ribbon previously hardcoded a season
            // countdown ("2d 14h") and a prize ("Top 10 win 500 gems")
            // that do not exist anywhere in the game. It now shows the
            // player's real best score and the real gap to #1.
            Text(
                text = "🏆 Your best: %,d".format(currentScore),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = if (userRank == 1) {
                    "You lead the board!"
                } else {
                    "%,d pts to reach #1".format(
                        (players.maxOf { it.score } - currentScore).coerceAtLeast(0)
                    )
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFDE047)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Player's Own Card (userPlayer computed above, Pass 72)
        // Pass 18: the badge line is computed from the board actually
        // shown — it previously hardcoded a percentile ("Top 5%") that
        // contradicted the displayed #42 rank. No percentile is claimed
        // at all now: either you're in the shown Top 10, or you see
        // exactly how many points separate you from #10.
        val tenthPlace = players.firstOrNull { it.rank == 10 }
        val userBadgeText = when {
            userPlayer.rank <= 10 -> "Top 10 on this board"
            tenthPlace != null -> "%,d pts behind #10".format(
                (tenthPlace.score - userPlayer.score).coerceAtLeast(0)
            )
            else -> "Ranked #${userPlayer.rank} on this board"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(16.dp), spotColor = Color(0xFFFFD700))
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF3B2306), Color(0xFF201302))
                    )
                )
                .border(1.5.dp, Color(0xFFFFD700), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "#${userPlayer.rank}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFE29A)
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    ToyIcon(glyph = userPlayer.avatarGlyph, size = 21.dp, tint = userPlayer.avatarBgColor)
                }
                Column {
                    Text(
                        text = "You (Level ${userPlayer.level})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = userBadgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFE29A)
                    )
                }
            }

            Text(
                text = String.format("%,d", userPlayer.score),
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFFD700)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Leaderboard List — Pass 20: bottom content padding so the
        // last row (#10) scrolls fully clear of the screen's bottom edge.
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            itemsIndexed(players.filter { !it.isCurrentUser }) { _, player ->
                LeaderboardRow(player)
            }
        }
    }
}

@Composable
private fun LeaderboardRow(player: LeaderboardPlayer) {
    val rankBadgeColor = when (player.rank) {
        1 -> Color(0xFFFFD700)
        2 -> Color(0xFFC0C0C0)
        3 -> Color(0xFFCD7F32)
        else -> Color(0xFF475569)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF3D165C))
            .border(1.dp, Color(0xFF7A3EAE), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(rankBadgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${player.rank}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = if (player.rank <= 3) Color(0xFF1A1A24) else Color.White
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(player.avatarBgColor.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                ToyIcon(glyph = player.avatarGlyph, size = 17.dp, tint = player.avatarBgColor)
            }

            Column {
                Text(
                    text = player.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Level ${player.level}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.example.balloonpop.ui.theme.CreamTextMuted
                )
            }
        }

        Text(
            text = String.format("%,d", player.score),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFFFFC531)
        )
    }
}
