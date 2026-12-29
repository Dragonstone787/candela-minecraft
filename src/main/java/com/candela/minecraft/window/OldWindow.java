package com.candela.minecraft.window;

import com.candela.minecraft.Candela;
import com.candela.minecraft.game.Read;
import com.candela.minecraft.loader.Loaded;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.HeadlessException;
import java.awt.Rectangle;
import org.lwjgl.LWJGLException;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

/**
 * The game's window from Minecraft 1.6.1 to 1.12.2, which LWJGL 2 makes. Nothing
 * lets a mod in before Minecraft switches there, so the game goes into its own
 * fullscreen first and becomes borderless within a tick.
 *
 * <p>Up to 1.7.10 the game leaves fullscreen by itself as soon as another window is
 * active. That would undo the point of borderless, so there the game is told it is
 * in a window for as long as the borderless one is up ({@link #hidden}).
 *
 * <p>Up to 1.5.2 the game sits inside another window and is left alone.
 */
final class OldWindow {
    /** LWJGL makes a window without a frame while this says {@code true}. */
    private static final String NO_FRAME = "org.lwjgl.opengl.Window.undecorated";

    private static final Read FULLSCREEN = Read.of("field_71431_Q");
    private static final Read OPTIONS = Read.of("field_71474_y");
    private static final Read FULLSCREEN_OPTION = Read.of("field_74353_u");
    private static final Read WIDTH = Read.of("field_71443_c");
    private static final Read HEIGHT = Read.of("field_71440_d");
    private static final Read RESIZE = Read.of("func_71370_a");

    private final boolean leavesWhenInactive = Loaded.has("cpw.mods.fml.common.Loader");
    private boolean borderless;
    /** Fullscreen in Video Settings, as it was when the window became borderless. */
    private boolean option;
    /** The window while it was one; the size is the drawing area's. */
    private Rectangle windowed;

    void sync(Object minecraft, boolean wanted) {
        if (!Display.isCreated() || Display.getParent() != null) {
            return;
        }
        boolean fullscreen = FULLSCREEN.flag(minecraft);
        try {
            if (borderless && leavesWhenInactive) {
                hidden(minecraft, fullscreen, wanted);
                return;
            }
            if (fullscreen && wanted && !borderless && Display.isFullscreen()) {
                cover(minecraft);
            } else if (borderless && !(fullscreen && wanted)) {
                uncover(minecraft, fullscreen);
            }
        } catch (LWJGLException e) {
            throw new IllegalStateException(e);
        }
        if (!fullscreen && !borderless) {
            windowed = new Rectangle(Display.getX(), Display.getY(), Display.getWidth(), Display.getHeight());
        }
    }

    /**
     * Borderless, while the game believes it is in a window. It wants out when it goes
     * into fullscreen "again" (F11), or when Video Settings turned fullscreen off.
     */
    private void hidden(Object minecraft, boolean toggled, boolean wanted) throws LWJGLException {
        Object options = OPTIONS.from(minecraft);
        if (toggled || option && !FULLSCREEN_OPTION.flag(options)) {
            FULLSCREEN.set(minecraft, false);
            FULLSCREEN_OPTION.set(options, false);
            uncover(minecraft, false);
        } else if (!wanted) {
            FULLSCREEN.set(minecraft, true);
            uncover(minecraft, true);
        }
    }

    private void cover(Object minecraft) throws LWJGLException {
        Rectangle screen = screen();
        System.setProperty(NO_FRAME, "true");
        // Up to 1.7.10 a resizable window keeps a thin border on Windows.
        Display.setResizable(false);
        Display.setFullscreen(false);
        Display.setDisplayMode(new DisplayMode(screen.width, screen.height + Borderless.EXTRA_HEIGHT));
        Display.setLocation(screen.x, screen.y);
        borderless = true;
        if (leavesWhenInactive) {
            FULLSCREEN.set(minecraft, false);
            option = FULLSCREEN_OPTION.flag(OPTIONS.from(minecraft));
        }
        resized(minecraft);
    }

    private void uncover(Object minecraft, boolean exclusive) throws LWJGLException {
        System.setProperty(NO_FRAME, "false");
        borderless = false;
        Rectangle back = windowed != null ? windowed : new Rectangle(-1, -1, 854, 480);
        if (exclusive) {
            Display.setDisplayMode(Display.getDesktopDisplayMode());
            Display.setFullscreen(true);
            // Where the game's window goes when it leaves fullscreen.
            Display.setLocation(back.x, back.y);
        } else {
            // Setting the mode makes the window anew, with a frame this time.
            Display.setFullscreen(false);
            Display.setDisplayMode(new DisplayMode(back.width, back.height));
            Display.setLocation(back.x, back.y);
            Display.setResizable(false);
            Display.setResizable(true);
        }
        resized(minecraft);
    }

    private static void resized(Object minecraft) {
        int width = Display.isFullscreen() ? Display.getDisplayMode().getWidth() : Display.getWidth();
        int height = Display.isFullscreen() ? Display.getDisplayMode().getHeight() : Display.getHeight();
        WIDTH.set(minecraft, width);
        HEIGHT.set(minecraft, height);
        RESIZE.run(minecraft, width, height);
    }

    /** The monitor the window is on. LWJGL 2 only knows the main one, so Java's own list has to do. */
    private Rectangle screen() {
        DisplayMode main = Display.getDesktopDisplayMode();
        Rectangle best = new Rectangle(0, 0, main.getWidth(), main.getHeight());
        if (windowed == null) {
            return best;
        }
        try {
            long most = 0;
            for (GraphicsDevice device : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
                Rectangle screen = device.getDefaultConfiguration().getBounds();
                Rectangle shared = screen.intersection(windowed);
                long area = shared.isEmpty() ? 0 : (long) shared.width * shared.height;
                if (area > most) {
                    most = area;
                    best = screen;
                }
            }
        } catch (HeadlessException e) {
            Candela.LOG.info("Only the main monitor is known, so fullscreen goes there");
        }
        return best;
    }
}
