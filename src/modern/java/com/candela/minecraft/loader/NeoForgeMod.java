package com.candela.minecraft.loader;

import com.candela.minecraft.Candela;
import com.candela.minecraft.Settings;
import net.neoforged.fml.common.Mod;

/** NeoForge since Minecraft 1.20.2 starts the mod here. */
@Mod(Candela.ID)
public final class NeoForgeMod {
    public NeoForgeMod() {
        if (!Candela.wanted()) {
            return;
        }
        if (Loaded.has("net.neoforged.neoforge.client.gui.ConfigurationScreen")) {
            NeoForgeConfig.start();
        } else {
            Settings.writeDefaults();
        }
        Modern.ticks();
    }
}
