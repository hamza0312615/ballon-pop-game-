package com.example.balloonpop.model

import com.example.balloonpop.ui.components.ToyGlyph

/**
 * Pass 32 — Rotating Daily Mission Pool (8 missions, 3 picked per local day
 * deterministically from today's date string).
 */
data class DailyMissionDef(
    val id: String,
    val title: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardGems: Int = 0,
    val rewardBoosterId: String? = null,
    val glyph: ToyGlyph
) {
    val sentence: String get() = title
}

data class DailyMissionState(
    val slotIndex: Int,
    val def: DailyMissionDef,
    val progress: Int,
    val isClaimed: Boolean
) {
    val isComplete: Boolean get() = progress >= def.target
    val isClaimable: Boolean get() = isComplete && !isClaimed
    val claimed: Boolean get() = isClaimed
    val canClaim: Boolean get() = isClaimable
}

object DailyMissionsCatalog {
    val POOL: List<DailyMissionDef> = listOf(
        DailyMissionDef(
            id = "pop100",
            title = "Pop 100 balloons",
            target = 100,
            rewardCoins = 250,
            rewardGems = 0,
            glyph = ToyGlyph.BALLOON
        ),
        DailyMissionDef(
            id = "clear2",
            title = "Clear 2 campaign stages",
            target = 2,
            rewardCoins = 300,
            rewardGems = 3,
            glyph = ToyGlyph.FLAG
        ),
        DailyMissionDef(
            id = "stars5",
            title = "Earn 5 stars today",
            target = 5,
            rewardCoins = 350,
            rewardGems = 4,
            glyph = ToyGlyph.STAR
        ),
        DailyMissionDef(
            id = "combo8",
            title = "Reach an 8x combo",
            target = 1,
            rewardCoins = 250,
            rewardGems = 2,
            glyph = ToyGlyph.FLAME
        ),
        DailyMissionDef(
            id = "specials15",
            title = "Pop 15 special balloons",
            target = 15,
            rewardCoins = 300,
            rewardGems = 3,
            glyph = ToyGlyph.SPARKLE
        ),
        DailyMissionDef(
            id = "wheel1",
            title = "Spin the Daily Wheel once",
            target = 1,
            rewardCoins = 200,
            rewardGems = 2,
            glyph = ToyGlyph.WHEEL
        ),
        DailyMissionDef(
            id = "endless1",
            title = "Finish 1 Endless run",
            target = 1,
            rewardCoins = 250,
            rewardGems = 2,
            glyph = ToyGlyph.INFINITY
        ),
        DailyMissionDef(
            id = "boosters3",
            title = "Use 3 boosters in stages",
            target = 3,
            rewardCoins = 200,
            rewardGems = 0,
            rewardBoosterId = "booster_freeze",
            glyph = ToyGlyph.BOLT
        )
    )

    fun findById(id: String): DailyMissionDef? = POOL.find { it.id == id }
}
