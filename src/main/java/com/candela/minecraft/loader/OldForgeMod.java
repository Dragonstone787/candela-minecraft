package com.candela.minecraft.loader;

import com.candela.minecraft.Candela;
import com.candela.minecraft.Settings;
import cpw.mods.fml.common.Mod;

/** Forge for Minecraft 1.5.2 to 1.7.10 starts the mod here. */
@Mod(modid = Candela.ID, name = Candela.NAME, version = Candela.VERSION, acceptableRemoteVersions = "*")
public final class OldForgeMod {
    public OldForgeMod() {
        if (!Candela.wanted()) {
            return;
        }
        Settings.writeDefaults();
        if (Loaded.has("cpw.mods.fml.common.gameevent.TickEvent")) {
            Ticks17.start();
        } else {
            Ticks15.start();
        }
    }
}
