package com.candela.minecraft.loader;

import com.candela.minecraft.Candela;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Client ticks in Forge for Minecraft 1.7.2 and 1.7.10. */
public final class Ticks17 {
    static void start() {
        FMLCommonHandler.instance().bus().register(new Ticks17());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Candela.tick();
        }
    }
}
