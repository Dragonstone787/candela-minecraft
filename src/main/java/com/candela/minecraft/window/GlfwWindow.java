package com.candela.minecraft.window;

import com.candela.minecraft.game.Read;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

/** The game's window from Minecraft 1.13 on, which GLFW makes. */
final class GlfwWindow {
    private static final Read HANDLE = Read.of("handle", "window", "f_85349_", "field_198119_f", "field_5187");
    private static final Read FULLSCREEN = Read.of("fullscreen", "f_85355_", "field_198125_l", "field_5191");
    /** Switches between windowed and fullscreen, by what {@code fullscreen} says. */
    private static final Read SET_MODE = Read.of("setMode", "m_85453_", "func_198108_y", "method_4479");
    private static final Read RESIZE = Read.of("resizeDisplay", "m_5741_", "func_213226_a", "method_15993");
    /** Where the window is: x, y, width, height. */
    private static final Read[] PLACE = {
            Read.of("x", "f_85357_", "field_198127_n", "field_5183"),
            Read.of("y", "f_85358_", "field_198128_o", "field_5198"),
            Read.of("width", "f_85359_", "field_198129_p", "field_5182"),
            Read.of("height", "f_85360_", "field_198130_q", "field_5197"),
    };
    /** Where it goes back to. */
    private static final Read[] WINDOWED = {
            Read.of("windowedX", "f_85350_", "field_198120_g", "field_5175"),
            Read.of("windowedY", "f_85351_", "field_198121_h", "field_5185"),
            Read.of("windowedWidth", "f_85352_", "field_198122_i", "field_5174"),
            Read.of("windowedHeight", "f_85353_", "field_198123_j", "field_5184"),
    };

    private static GlfwWindow last;

    private final Object window;
    /** Whether the window is a borderless fullscreen window now. */
    private boolean borderless;
    /** Whether Minecraft asks before it switches. */
    private boolean asked;

    private GlfwWindow(Object window) {
        this.window = window;
    }

    static GlfwWindow of(Object window) {
        if (last == null || last.window != window) {
            last = new GlfwWindow(window);
        }
        return last;
    }

    /** Minecraft is about to switch; {@code true} when that's done already. */
    boolean beforeSwitch(boolean wanted) {
        asked = true;
        if (FULLSCREEN.flag(window) && wanted) {
            return cover();
        }
        if (borderless) {
            // Windowed again, or exclusive fullscreen now: a frame again, and the
            // window's own place, which Minecraft restores (or keeps for later).
            frame(true);
            borderless = false;
            for (int i = 0; i < PLACE.length; i++) {
                PLACE[i].set(window, WINDOWED[i].from(window));
            }
        }
        return false;
    }

    void sync(Object minecraft, boolean wanted) {
        boolean fullscreen = FULLSCREEN.flag(window);
        if (asked) {
            if (fullscreen && borderless != wanted) {
                SET_MODE.run(window);
                RESIZE.run(minecraft);
            }
            return;
        }
        if (fullscreen && wanted && !borderless) {
            if (GLFW.glfwGetWindowMonitor(handle()) != 0L && cover()) {
                RESIZE.run(minecraft);
            }
        } else if (borderless && !fullscreen) {
            // Minecraft has put the window back in its place; the frame is up to us.
            frame(true);
            borderless = false;
        } else if (borderless && !wanted) {
            frame(true);
            borderless = false;
            for (int i = 0; i < PLACE.length; i++) {
                PLACE[i].set(window, WINDOWED[i].from(window));
            }
            SET_MODE.run(window);
            RESIZE.run(minecraft);
        }
    }

    private long handle() {
        return ((Number) HANDLE.from(window)).longValue();
    }

    /** Lays the window over the whole monitor it is on. */
    private boolean cover() {
        int[] place = new int[PLACE.length];
        for (int i = 0; i < place.length; i++) {
            place[i] = PLACE[i].whole(window, 0);
        }
        // Where the window goes back to, as Minecraft keeps it: only from a
        // window (exclusive fullscreen and borderless already left it).
        boolean windowed = !borderless && GLFW.glfwGetWindowMonitor(handle()) == 0L;
        if (!windowed) {
            for (int i = 0; i < place.length; i++) {
                place[i] = WINDOWED[i].whole(window, 0);
            }
        }
        int[] screen = screen(place);
        if (screen == null) {
            // Minecraft says so and stays windowed.
            return false;
        }
        if (windowed) {
            for (int i = 0; i < place.length; i++) {
                WINDOWED[i].set(window, place[i]);
            }
        }
        frame(false);
        screen[3] += Borderless.EXTRA_HEIGHT;
        for (int i = 0; i < screen.length; i++) {
            PLACE[i].set(window, screen[i]);
        }
        // Not on the monitor (that would be exclusive fullscreen): a window over it.
        GLFW.glfwSetWindowMonitor(handle(), 0L, screen[0], screen[1], screen[2], screen[3], GLFW.GLFW_DONT_CARE);
        borderless = true;
        return true;
    }

    private void frame(boolean on) {
        try {
            GLFW.glfwSetWindowAttrib(handle(), GLFW.GLFW_DECORATED, on ? GLFW.GLFW_TRUE : GLFW.GLFW_FALSE);
        } catch (NoSuchMethodError e) {
            // The GLFW of 1.13.2 can't. The frame is then around the screen, out of sight.
            return;
        }
    }

    /** The monitor most of {@code place} is on, as x, y, width and height; the main one when it's on none. */
    private static int[] screen(int[] place) {
        int[] best = null;
        long most = -1;
        PointerBuffer monitors = GLFW.glfwGetMonitors();
        for (int i = 0; monitors != null && i < monitors.limit(); i++) {
            long monitor = monitors.get(i);
            GLFWVidMode mode = GLFW.glfwGetVideoMode(monitor);
            if (mode == null) {
                continue;
            }
            int[] x = new int[1];
            int[] y = new int[1];
            GLFW.glfwGetMonitorPos(monitor, x, y);
            long across = Math.min(place[0] + place[2], x[0] + mode.width()) - Math.max(place[0], x[0]);
            long down = Math.min(place[1] + place[3], y[0] + mode.height()) - Math.max(place[1], y[0]);
            long shared = Math.max(0, across) * Math.max(0, down);
            // GLFW lists the main monitor first.
            if (shared > most) {
                most = shared;
                best = new int[] {x[0], y[0], mode.width(), mode.height()};
            }
        }
        return best;
    }
}
