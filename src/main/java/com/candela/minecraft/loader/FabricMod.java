package com.candela.minecraft.loader;

import com.candela.minecraft.Settings;
import net.fabricmc.api.ClientModInitializer;

/** Fabric starts the mod here, and Quilt too. The ticks come from {@code mixin.FabricTickMixin}. */
public final class FabricMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Settings.writeDefaults();
    }
}
