package com.candela.minecraft.window;

import com.candela.minecraft.Candela;
import com.candela.minecraft.Settings;
import com.candela.minecraft.game.Read;
import java.util.Locale;

/**
 * Borderless fullscreen (Windows only, up to Minecraft 1.21.11). Exclusive
 * fullscreen takes the screen away from everything else: Candela stops seeing the
 * picture, and switching to another window blanks the screen. Borderless,
 * fullscreen is a window without a frame over the whole monitor the game is on,
 * at the resolution Windows gives that monitor. Leaving fullscreen puts the window
 * back where it was.
 *
 * <p>The window is one pixel taller than the screen (the extra row is off the
 * bottom edge): a window exactly the screen's size can be switched to exclusive
 * fullscreen behind the game's back by the graphics driver.
 *
 * <p>Since 26.1 Minecraft's own fullscreen is borderless unless the player turns
 * on "Exclusive Fullscreen", so the mod leaves the window alone there.
 */
public final class Borderless {
    /** Rows the window reaches below the screen. */
    static final int EXTRA_HEIGHT = 1;

    /** For the tests, which run on Linux: borderless there too. */
    private static final boolean EVERYWHERE = Boolean.getBoolean("candela.borderless.everywhere");
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");

    // The window is an object of its own since 1.13, a method's since 1.15.
    private static final Read WINDOW = Read.of("getWindow", "m_91268_", "func_228018_at_", "field_195558_d",
            "method_22683", "field_1704");
    private static final Read OPTIONS = Read.of("options", "f_91066_", "field_71474_y", "field_1690");
    private static final Read OWN_BORDERLESS = Read.of("exclusiveFullscreen");

    private static Boolean applies;
    private static boolean broken;
    private static OldWindow oldWindow;

    private Borderless() {
    }

    /**
     * Minecraft is about to switch {@code window} between windowed and fullscreen
     * (see {@code mixin.WindowMixin}). {@code true} when the mod has done it instead.
     */
    public static boolean takesOver(Object window) {
        if (!(WINDOWS || EVERYWHERE) || broken || Boolean.FALSE.equals(applies)) {
            return false;
        }
        try {
            return GlfwWindow.of(window).beforeSwitch(Settings.borderlessFullscreen());
        } catch (RuntimeException | LinkageError e) {
            failed(e);
        }
        return false;
    }

    /**
     * Each client tick: switches to the other kind of fullscreen when the setting
     * changed, and does the whole switch on versions the mixin doesn't reach (Forge
     * has none up to 1.15.1).
     */
    public static void sync(Object minecraft) {
        if (broken || !(WINDOWS || EVERYWHERE)) {
            return;
        }
        if (applies == null) {
            Object options = OPTIONS.from(minecraft);
            if (options == null) {
                return;
            }
            applies = !OWN_BORDERLESS.isIn(options);
        }
        if (!applies) {
            return;
        }
        try {
            boolean wanted = Settings.borderlessFullscreen();
            Object window = WINDOW.from(minecraft);
            if (window != null) {
                GlfwWindow.of(window).sync(minecraft, wanted);
            } else {
                if (oldWindow == null) {
                    oldWindow = new OldWindow();
                }
                oldWindow.sync(minecraft, wanted);
            }
        } catch (RuntimeException | LinkageError e) {
            failed(e);
        }
    }

    private static void failed(Throwable e) {
        broken = true;
        Candela.LOG.error("Borderless fullscreen doesn't work here, so fullscreen stays as Minecraft makes it: " + e, e);
    }
}
