package com.daruks.xptome.xp

import kotlin.test.Test
import kotlin.test.assertEquals

class XpMathTest {
    @Test
    fun xpForKnownLevelsMatchesMinecraftWikiFormula() {
        assertEquals(0, XpMath.xpForLevel(0))
        assertEquals(7, XpMath.xpForLevel(1))
        assertEquals(315, XpMath.xpForLevel(15))
        assertEquals(352, XpMath.xpForLevel(16))
        assertEquals(1395, XpMath.xpForLevel(30))
        assertEquals(1507, XpMath.xpForLevel(31))
        assertEquals(XpMath.MAX_XP, XpMath.xpForLevel(XpMath.MAX_LEVEL))
    }

    @Test
    fun xpForLevelMatchesSumOfNeededXpUpToLevel100() {
        var cumulative = 0
        for (level in 0..100) {
            assertEquals(cumulative, XpMath.xpForLevel(level), "Mismatch at level $level")
            cumulative += XpMath.xpNeededForNextLevel(level)
        }
    }

    @Test
    fun levelAndRemainingXpRoundTripsLosslessly() {
        for (totalXp in 0..5000) {
            val (level, remaining) = XpMath.levelAndRemainingXpOf(totalXp)
            val needed = XpMath.xpNeededForNextLevel(level)
            val reconstructed = XpMath.xpForLevel(level) + remaining
            assertEquals(totalXp, reconstructed, "Round-trip failed for totalXp=$totalXp")

            val progress = remaining.toFloat() / needed.toFloat()
            assertEquals(totalXp, XpMath.totalXpOf(level, progress), "Progress round-trip failed for totalXp=$totalXp")
        }
    }

    @Test
    fun depositAndWithdrawRespectCapAndAreLossless() {
        // Partial fill
        assertEquals(500, XpMath.depositAmount(playerTotalXp = 500, storedXp = 0))
        // Capped at MAX_XP (1395)
        assertEquals(1395, XpMath.depositAmount(playerTotalXp = 2000, storedXp = 0))
        // Remaining capacity only
        assertEquals(395, XpMath.depositAmount(playerTotalXp = 1000, storedXp = 1000))
        // Already full
        assertEquals(0, XpMath.depositAmount(playerTotalXp = 1000, storedXp = 1395))
        // Full 100% lossless withdrawal
        assertEquals(1395, XpMath.withdrawAmount(1395))
        assertEquals(0, XpMath.withdrawAmount(0))
    }

    @Test
    fun upgradedCapacitiesScaleAndStayLossless() {
        assertEquals(listOf(2790, 5580, 8370, 11160, 13950), XpMath.UPGRADE_MULTIPLIERS.map(XpMath::capacityOf))
        assertEquals(13950, XpMath.MAX_CAPACITY)
        for (capacity in XpMath.UPGRADE_MULTIPLIERS.map(XpMath::capacityOf)) {
            assertEquals(capacity - 1395, XpMath.depositAmount(20000, 1395, capacity))
            assertEquals(capacity, XpMath.withdrawAmount(capacity, capacity))
            val (level, remaining) = XpMath.levelAndRemainingXpOf(capacity)
            assertEquals(capacity, XpMath.xpForLevel(level) + remaining)
        }
    }
}
