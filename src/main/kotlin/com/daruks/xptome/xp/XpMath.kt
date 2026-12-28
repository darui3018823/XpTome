package com.daruks.xptome.xp

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Minecraft XP point <-> level conversion utilities (100% lossless point accounting).
 */
object XpMath {
    const val MAX_LEVEL: Int = 30
    const val MAX_XP: Int = 1395 // Cumulative XP from level 0 to level 30; capacity of the 1x tome

    /** Capacity multipliers of the upgraded tomes, in upgrade order. */
    val UPGRADE_MULTIPLIERS: List<Int> = listOf(2, 4, 6, 8, 10)

    /** Capacity of the largest tome. */
    val MAX_CAPACITY: Int = capacityOf(UPGRADE_MULTIPLIERS.last())

    fun capacityOf(multiplier: Int): Int {
        require(multiplier >= 1) { "multiplier must be positive, got $multiplier" }
        return MAX_XP * multiplier
    }

    /**
     * Exact match for Minecraft's Player.getXpNeededForNextLevel().
     */
    fun xpNeededForNextLevel(level: Int): Int {
        require(level >= 0) { "level must be non-negative, got $level" }
        return when {
            level >= 30 -> 112 + (level - 30) * 9
            level >= 15 -> 37 + (level - 15) * 5
            else -> 7 + level * 2
        }
    }

    /**
     * Total XP points required to reach [level] starting from level 0.
     */
    fun xpForLevel(level: Int): Int {
        if (level <= 0) return 0
        val l = level.toLong()
        return when {
            level <= 16 -> (l * l + 6L * l).toInt()
            level <= 31 -> ((5L * l * l - 81L * l) / 2L + 360L).toInt()
            else -> ((9L * l * l - 325L * l) / 2L + 2220L).toInt()
        }
    }

    /**
     * Computes a player's true total XP from experienceLevel and experienceProgress,
     * avoiding drift in Player.totalExperience after enchanting or /xp commands.
     */
    fun totalXpOf(level: Int, progress: Float): Int {
        if (level < 0) return 0
        val base = xpForLevel(level)
        val needed = xpNeededForNextLevel(level)
        val partial = (progress.coerceIn(0f, 1f) * needed).roundToInt().coerceIn(0, needed - 1)
        return base + partial
    }

    /**
     * Converts a total XP amount into (level, remainingXpWithinLevel).
     */
    fun levelAndRemainingXpOf(totalXp: Int): Pair<Int, Int> {
        val clamped = totalXp.coerceAtLeast(0)
        var level = 0
        var remaining = clamped
        while (true) {
            val needed = xpNeededForNextLevel(level)
            if (remaining < needed) {
                return level to remaining
            }
            remaining -= needed
            level++
        }
    }

    /**
     * Equivalent level (with fractional progress) if [xp] points were granted starting from level 0.
     */
    fun equivalentLevelFromZero(xp: Int): Double {
        val (level, remaining) = levelAndRemainingXpOf(xp)
        val needed = xpNeededForNextLevel(level)
        return level.toDouble() + remaining.toDouble() / needed.toDouble()
    }

    /**
     * How many XP points can be transferred from player into the tome.
     */
    fun depositAmount(playerTotalXp: Int, storedXp: Int, maxXp: Int = MAX_XP): Int {
        val safePlayerXp = playerTotalXp.coerceAtLeast(0)
        val freeSpace = (maxXp - storedXp.coerceIn(0, maxXp)).coerceAtLeast(0)
        return min(safePlayerXp, freeSpace)
    }

    /**
     * How many XP points can be withdrawn from the tome back to the player (100% lossless).
     */
    fun withdrawAmount(storedXp: Int, maxXp: Int = MAX_XP): Int = storedXp.coerceIn(0, maxXp)
}
