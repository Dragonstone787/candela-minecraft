package com.candela.minecraft.loader;

import com.candela.minecraft.Candela;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Client ticks in Forge for Minecraft 1.8 to 1.12.2. */
public final class Ticks18 {
    static void start() {
        FMLCommonHandler.instance().bus().register(new Ticks18());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Candela.tick();
        }
    }
}
