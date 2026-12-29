package com.candela.minecraft;

import com.candela.minecraft.core.ConfigFile;
import java.io.File;
import java.nio.file.Path;

/**
 * The mod's settings, {@code config/candela-client.toml} in the game's folder.
 * A change to the file counts within a second, without starting the game again.
 */
public final class Settings {
    /** In the instance's {@code config} folder, named the way NeoForge names a mod's client settings. */
    static final String FILE = Candela.ID + "-client.toml";

    public static final String BORDERLESS_FULLSCREEN = "borderless_fullscreen";
    public static final String SEND_GAME_STATE = "send_game_state";

    private static final String DEFAULTS = "# Fullscreen as a borderless window over the whole screen, so Candela keeps seeing the\n"
            + "# screen and switching to another window is instant. Windows only, up to Minecraft 1.21.11:\n"
            + "# from 26.1 on, Minecraft does this itself.\n"
            + BORDERLESS_FULLSCREEN + " = true\n"
            + "# Send the game's state (health, hunger, effects, dimension, weather, damage, deaths, ...) to\n"
            + "# Candela on this PC, which turns it into lighting. Off: the mod sends nothing.\n"
            + SEND_GAME_STATE + " = true\n";

    private static ConfigFile file;

    private Settings() {
    }

    /** Whether fullscreen is to be borderless. The game asks before any mod has started, when it makes its window. */
    public static boolean borderlessFullscreen() {
        return file().flag(BORDERLESS_FULLSCREEN, true);
    }

    /** Whether the game's state goes to Candela. */
    public static boolean sendGameState() {
        return file().flag(SEND_GAME_STATE, true);
    }

    /** Writes the file with the settings as they are without it, if it isn't there. */
    public static void writeDefaults() {
        file().create(DEFAULTS);
    }

    private static synchronized ConfigFile file() {
        if (file == null) {
            file = new ConfigFile(new File(folder(), FILE).toPath());
        }
        return file;
    }

    /** The game's {@code config} folder, from whichever loader is there. */
    private static File folder() {
        for (String paths : new String[] {"net.neoforged.fml.loading.FMLPaths", "net.minecraftforge.fml.loading.FMLPaths"}) {
            try {
                Class<?> type = Class.forName(paths);
                return ((Path) type.getMethod("get").invoke(type.getField("CONFIGDIR").get(null))).toFile();
            } catch (ReflectiveOperationException | LinkageError e) {
                continue;
            }
        }
        try {
            Class<?> type = Class.forName("net.fabricmc.loader.api.FabricLoader");
            return ((Path) type.getMethod("getConfigDir").invoke(type.getMethod("getInstance").invoke(null))).toFile();
        } catch (ReflectiveOperationException | LinkageError e) {
            // Not Fabric, or one so old that it only knows the game's folder.
        }
        for (String loader : new String[] {"net.minecraftforge.fml.common.Loader", "cpw.mods.fml.common.Loader"}) {
            try {
                Class<?> type = Class.forName(loader);
                return (File) type.getMethod("getConfigDir").invoke(type.getMethod("instance").invoke(null));
            } catch (ReflectiveOperationException | LinkageError e) {
                continue;
            }
        }
        return new File("config");
    }
}
