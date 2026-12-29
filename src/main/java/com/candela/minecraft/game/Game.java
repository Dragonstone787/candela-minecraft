package com.candela.minecraft.game;

/** The running Minecraft: the one class that has had the same name in every version. */
public final class Game {
    private static final Read INSTANCE = Read.of("getInstance", "m_91087_", "func_71410_x");
    private static final Read PLAYER = Read.of("player", "f_91074_", "field_71439_g");
    private static final Read LEVEL = Read.of("level", "f_91073_", "field_71441_e");
    private static final Read GAME_MODE = Read.of("gameMode", "f_91072_", "field_71442_b");
    private static final Read SCREEN = Read.of("screen", "f_91080_", "field_71462_r");
    private static final Read GUI = Read.of("gui");
    // A method since 1.7.2, a field before.
    private static final Read PAUSED = Read.of("isPaused", "m_91104_", "func_147113_T", "field_71445_n");

    private static final Class<?> MINECRAFT = type();

    private Game() {
    }

    private static Class<?> type() {
        try {
            return Class.forName("net.minecraft.client.Minecraft", false, Game.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
            return null;
        }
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
