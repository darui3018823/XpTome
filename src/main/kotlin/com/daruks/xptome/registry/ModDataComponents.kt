package com.daruks.xptome.registry

import com.daruks.xptome.XpTomeMod
import com.daruks.xptome.xp.XpMath
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.util.ExtraCodecs

object ModDataComponents {
    val STORED_XP: DataComponentType<Int> = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE,
        XpTomeMod.id("stored_xp"),
        DataComponentType.builder<Int>()
            .persistent(ExtraCodecs.intRange(0, XpMath.MAX_CAPACITY))
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .ignoreSwapAnimation()
            .build(),
    )

    fun register() {
        // Trigger object initialization during ModInitializer.onInitialize().
    }
}
