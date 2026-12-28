package com.daruks.xptome.registry

import com.daruks.xptome.XpTomeMod
import com.daruks.xptome.item.XpTomeItem
import com.daruks.xptome.xp.XpMath
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.Rarity

object ModItems {
    val XP_TOME: XpTomeItem = registerTome("xp_tome", 1)

    /** Every tome from the 1x one up to the largest, in upgrade order. */
    val XP_TOMES: List<XpTomeItem> =
        listOf(XP_TOME) + XpMath.UPGRADE_MULTIPLIERS.map { registerTome("xp_tome_${it}x", it) }

    /** Smithing table addition that raises a tome by one tier. */
    val XP_TOME_UPGRADE: Item = register("xp_tome_upgrade") { Item(it) }

    private fun registerTome(name: String, multiplier: Int): XpTomeItem = register(name) {
        XpTomeItem(
            it.stacksTo(1)
                .rarity(Rarity.UNCOMMON)
                .component(ModDataComponents.STORED_XP, 0),
            multiplier,
        )
    }

    private fun <T : Item> register(name: String, factory: (Item.Properties) -> T): T {
        val key: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, XpTomeMod.id(name))
        return Registry.register(BuiltInRegistries.ITEM, key, factory(Item.Properties().setId(key)))
    }

    fun register() {
        // Trigger object initialization during ModInitializer.onInitialize().
    }
}
