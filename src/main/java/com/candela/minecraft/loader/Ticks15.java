package com.candela.minecraft.loader;

import com.candela.minecraft.Candela;
import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.common.TickType;
import cpw.mods.fml.common.registry.TickRegistry;
import cpw.mods.fml.relauncher.Side;
import java.util.EnumSet;

/** Client ticks in Forge for Minecraft 1.5.2 to 1.6.4. */
public final class Ticks15 implements ITickHandler {
    static void start() {
        TickRegistry.registerTickHandler(new Ticks15(), Side.CLIENT);
    }

    @Override
    public void tickStart(EnumSet<TickType> type, Object... tickData) {
        // The end of a tick is when the game's state is settled.
    }

    @Override
    public void tickEnd(EnumSet<TickType> type, Object... tickData) {
        Candela.tick();
    }

    @Override
    public EnumSet<TickType> ticks() {
        return EnumSet.of(TickType.CLIENT);
    }

    @Override
    public String getLabel() {
        return Candela.NAME;
    }
}
