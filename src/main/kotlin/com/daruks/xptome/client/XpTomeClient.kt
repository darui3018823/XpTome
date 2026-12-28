package com.daruks.xptome.client

import com.daruks.xptome.item.XpTomeItem
import net.fabricmc.api.ClientModInitializer
import net.minecraft.client.Minecraft

object XpTomeClient : ClientModInitializer {
    override fun onInitializeClient() {
        XpTomeItem.showTooltipDetails = { Minecraft.getInstance().hasShiftDown() }
    }
}
