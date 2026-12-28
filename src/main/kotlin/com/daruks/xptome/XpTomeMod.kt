package com.daruks.xptome

import com.daruks.xptome.registry.ModDataComponents
import com.daruks.xptome.registry.ModItems
import net.fabricmc.api.ModInitializer
import net.minecraft.resources.Identifier

object XpTomeMod : ModInitializer {
    const val MOD_ID: String = "xptome"

    fun id(path: String): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, path)

    override fun onInitialize() {
        ModDataComponents.register()
        ModItems.register()
    }
}
