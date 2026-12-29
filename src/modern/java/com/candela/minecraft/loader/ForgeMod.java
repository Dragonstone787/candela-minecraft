package com.candela.minecraft.loader;

import com.candela.minecraft.Candela;
import com.candela.minecraft.Settings;
import net.minecraftforge.fml.common.Mod;

/** Forge since Minecraft 1.8 starts the mod here, and so does NeoForge for 1.20.1. */
@Mod(value = Candela.ID, modid = Candela.ID, name = Candela.NAME, version = Candela.VERSION,
        acceptableRemoteVersions = "*", clientSideOnly = true)
public final class ForgeMod {
    public ForgeMod() {
        if (!Candela.wanted()) {
            return;
        }
        Settings.writeDefaults();
        if (Loaded.has("net.minecraftforge.fml.common.eventhandler.EventBus")) {
            Ticks18.start();
        } else {
            Modern.forge();
        }
    }
}
