package com.candela.minecraft.loader;

import com.candela.minecraft.Settings;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The settings under Mods, Candela, Config, which NeoForge has since Minecraft
 * 1.21. NeoForge writes the settings file then, and {@link Settings} reads it.
 */
final class NeoForgeConfig {
    private NeoForgeConfig() {
    }

    static void start() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Fullscreen as a borderless window over the whole screen, so Candela keeps seeing the",
                        "screen and switching to another window is instant. Windows only, up to Minecraft 1.21.11:",
                        "from 26.1 on, Minecraft does this itself.")
                .translation("candela.configuration.borderless_fullscreen")
                .define(Settings.BORDERLESS_FULLSCREEN, true);
        builder.comment("Send the game's state (health, hunger, effects, dimension, weather, damage, deaths, ...) to",
                        "Candela on this PC, which turns it into lighting. Off: the mod sends nothing.")
                .translation("candela.configuration.send_game_state")
                .define(Settings.SEND_GAME_STATE, true);
        ModContainer container = ModLoadingContext.get().getActiveContainer();
        container.registerConfig(ModConfig.Type.CLIENT, builder.build());
        container.registerExtensionPoint(IConfigScreenFactory.class, new IConfigScreenFactory() {
            @Override
            public Screen createScreen(ModContainer mod, Screen modListScreen) {
                return new ConfigurationScreen(mod, modListScreen);
            }
        });
    }
}
