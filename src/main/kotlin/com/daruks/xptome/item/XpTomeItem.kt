package com.daruks.xptome.item

import com.daruks.xptome.registry.ModDataComponents
import com.daruks.xptome.xp.XpMath
import com.mojang.serialization.DataResult
import java.util.Locale
import java.util.function.Consumer
import kotlin.math.roundToInt
import net.minecraft.ChatFormatting
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import org.apache.commons.lang3.math.Fraction

class XpTomeItem(properties: Properties, multiplier: Int = 1) : Item(properties) {

    val capacity: Int = XpMath.capacityOf(multiplier)

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS
        }

        val serverPlayer = player as? ServerPlayer ?: return InteractionResult.PASS
        val serverLevel = level as ServerLevel

        return if (serverPlayer.isShiftKeyDown) {
            depositXp(serverLevel, serverPlayer, stack)
        } else {
            withdrawXp(serverLevel, serverPlayer, stack)
        }
    }

    private fun depositXp(level: ServerLevel, player: ServerPlayer, stack: ItemStack): InteractionResult {
        val stored = getStoredXp(stack)
        if (stored >= capacity) {
            player.sendOverlayMessage(
                Component.translatable("message.xptome.xp_tome.full", stored, capacity)
                    .withStyle(ChatFormatting.YELLOW),
            )
            return InteractionResult.PASS
        }

        val playerTotalXp = XpMath.totalXpOf(player.experienceLevel, player.experienceProgress)
        val toDeposit = XpMath.depositAmount(playerTotalXp, stored, capacity)
        if (toDeposit <= 0) {
            player.sendOverlayMessage(
                Component.translatable("message.xptome.xp_tome.no_player_xp")
                    .withStyle(ChatFormatting.RED),
            )
            return InteractionResult.PASS
        }

        val newStored = stored + toDeposit
        setStoredXp(stack, newStored)
        setPlayerTotalXp(player, playerTotalXp - toDeposit)

        level.playSound(
            null,
            player.x,
            player.y,
            player.z,
            SoundEvents.ENCHANTMENT_TABLE_USE,
            SoundSource.PLAYERS,
            0.7f,
            1.2f,
        )
        level.sendParticles(
            ParticleTypes.ENCHANT,
            player.x,
            player.y + 1.0,
            player.z,
            16,
            0.4,
            0.5,
            0.4,
            0.2,
        )
        player.sendOverlayMessage(
            Component.translatable("message.xptome.xp_tome.deposited", toDeposit, newStored, capacity)
                .withStyle(ChatFormatting.GREEN),
        )
        return InteractionResult.SUCCESS_SERVER
    }

    private fun withdrawXp(level: ServerLevel, player: ServerPlayer, stack: ItemStack): InteractionResult {
        val stored = getStoredXp(stack)
        val toWithdraw = XpMath.withdrawAmount(stored, capacity)
        if (toWithdraw <= 0) {
            player.sendOverlayMessage(
                Component.translatable("message.xptome.xp_tome.empty")
                    .withStyle(ChatFormatting.GRAY),
            )
            return InteractionResult.PASS
        }

        val oldLevel = player.experienceLevel
        val playerTotalXp = XpMath.totalXpOf(oldLevel, player.experienceProgress)
        val newTotalXp = (playerTotalXp.toLong() + toWithdraw.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

        setStoredXp(stack, stored - toWithdraw)
        setPlayerTotalXp(player, newTotalXp)

        val leveledUp = player.experienceLevel > oldLevel
        level.playSound(
            null,
            player.x,
            player.y,
            player.z,
            if (leveledUp) SoundEvents.PLAYER_LEVELUP else SoundEvents.EXPERIENCE_ORB_PICKUP,
            SoundSource.PLAYERS,
            0.7f,
            if (leveledUp) 1.0f else 1.1f,
        )
        level.sendParticles(
            ParticleTypes.HAPPY_VILLAGER,
            player.x,
            player.y + 1.0,
            player.z,
            12,
            0.4,
            0.5,
            0.4,
            0.1,
        )
        player.sendOverlayMessage(
            Component.translatable("message.xptome.xp_tome.withdrawn", toWithdraw)
                .withStyle(ChatFormatting.AQUA),
        )
        return InteractionResult.SUCCESS_SERVER
    }

    private fun setPlayerTotalXp(player: ServerPlayer, totalXp: Int) {
        val clamped = totalXp.coerceAtLeast(0)
        val (newLevel, remainingXp) = XpMath.levelAndRemainingXpOf(clamped)
        player.totalExperience = clamped
        player.setExperienceLevels(newLevel)
        player.setExperiencePoints(remainingXp)
    }

    override fun isFoil(stack: ItemStack): Boolean = getStoredXp(stack) > 0 || super.isFoil(stack)

    override fun isBarVisible(stack: ItemStack): Boolean = getStoredXp(stack) > 0

    override fun getBarWidth(stack: ItemStack): Int {
        val stored = getStoredXp(stack)
        return ((stored.toDouble() / capacity.toDouble()) * 13.0).roundToInt().coerceIn(0, 13)
    }

    override fun getBarColor(stack: ItemStack): Int = BAR_COLOR_RGB

    @Suppress("OVERRIDE_DEPRECATION")
    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        tooltipAdder: Consumer<Component>,
        flag: TooltipFlag,
    ) {
        if (!display.shows(ModDataComponents.STORED_XP)) return

        val stored = getStoredXp(stack)
        val storedColor = if (stored > 0) ChatFormatting.GREEN else ChatFormatting.GRAY
        tooltipAdder.accept(
            Component.translatable("tooltip.xptome.xp_tome.stored", stored, capacity)
                .withStyle(storedColor),
        )
        if (!showTooltipDetails()) {
            tooltipAdder.accept(
                Component.translatable("tooltip.xptome.xp_tome.details_hint")
                    .withStyle(ChatFormatting.DARK_GRAY),
            )
            return
        }

        val equivLevel = formatLevel(XpMath.equivalentLevelFromZero(stored))
        tooltipAdder.accept(
            Component.translatable("tooltip.xptome.xp_tome.equivalent_level", equivLevel)
                .withStyle(storedColor),
        )
        tooltipAdder.accept(
            Component.translatable("tooltip.xptome.xp_tome.deposit_hint")
                .withStyle(ChatFormatting.DARK_GRAY),
        )
        tooltipAdder.accept(
            Component.translatable("tooltip.xptome.xp_tome.withdraw_hint")
                .withStyle(ChatFormatting.DARK_GRAY),
        )
    }

    companion object {
        private const val BAR_COLOR_RGB: Int = 0x80FF20

        /** Whether tooltips show their full text. Replaced on the client, where key state is available. */
        var showTooltipDetails: () -> Boolean = { false }

        @JvmField
        val BUNDLE_WEIGHT: DataResult<Fraction> = DataResult.success(Fraction.getFraction(1, 64))

        fun getStoredXp(stack: ItemStack): Int =
            stack.getOrDefault(ModDataComponents.STORED_XP, 0).coerceIn(0, capacityOf(stack))

        fun setStoredXp(stack: ItemStack, xp: Int) {
            stack.set(ModDataComponents.STORED_XP, xp.coerceIn(0, capacityOf(stack)))
        }

        fun createFull(tome: XpTomeItem): ItemStack =
            ItemStack(tome).also { setStoredXp(it, tome.capacity) }

        private fun capacityOf(stack: ItemStack): Int =
            (stack.item as? XpTomeItem)?.capacity ?: XpMath.MAX_XP

        private fun formatLevel(level: Double): String {
            val rounded = (level * 10.0).roundToInt() / 10.0
            return if (rounded % 1.0 == 0.0) {
                rounded.toInt().toString()
            } else {
                String.format(Locale.ROOT, "%.1f", rounded)
            }
        }
    }
}
