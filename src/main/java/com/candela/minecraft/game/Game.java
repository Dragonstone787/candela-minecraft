package com.candela.minecraft.game;

/** The running Minecraft, from which everything else is reached. */
public final class Game {
    private static final Read INSTANCE = Read.of("getInstance", "m_91087_", "func_71410_x", "method_1551");
    private static final Read PLAYER = Read.of("player", "f_91074_", "field_71439_g", "field_1724");
    private static final Read LEVEL = Read.of("level", "f_91073_", "field_71441_e", "field_1687");
    private static final Read GAME_MODE = Read.of("gameMode", "f_91072_", "field_71442_b", "field_1761");
    private static final Read SCREEN = Read.of("screen", "f_91080_", "field_71462_r", "field_1755");
    private static final Read GUI = Read.of("gui");
    private static final Read PAUSED = Read.of("isPaused", "m_91104_", "func_147113_T", "method_1493");

    private static final Class<?> MINECRAFT = type();

    private Game() {
    }

    private static Class<?> type() {
        // Fabric has a name of its own for it up to 1.21.11. Everywhere else it has always been called the same.
        for (String name : new String[] {"net.minecraft.client.Minecraft", "net.minecraft.class_310"}) {
            try {
                return Class.forName(name, false, Game.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
                continue;
            }
        }
        return null;
    }

    /** Whether this is a game and not a server. */
    public static boolean isClient() {
        return MINECRAFT != null;
    }

    /** The game itself; {@code null} while it starts. */
    public static Object minecraft() {
        return INSTANCE.in(MINECRAFT);
    }

    static Object player(Object minecraft) {
        return PLAYER.from(minecraft);
    }

    static Object level(Object minecraft) {
        return LEVEL.from(minecraft);
    }

    static Object gameMode(Object minecraft) {
        return GAME_MODE.from(minecraft);
    }

    static boolean paused(Object minecraft) {
        return PAUSED.flag(minecraft);
    }

    /** Whether a menu, the inventory or the chat is open. */
    static boolean screenOpen(Object minecraft) {
        // Since 26.2 the screen belongs to the game's gui.
        return (SCREEN.isIn(minecraft) ? SCREEN.from(minecraft) : SCREEN.from(GUI.from(minecraft))) != null;
    }
}
