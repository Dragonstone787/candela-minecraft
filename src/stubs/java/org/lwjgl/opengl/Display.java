package org.lwjgl.opengl;

import java.awt.Canvas;
import org.lwjgl.LWJGLException;

/** LWJGL 2. */
public final class Display {
    public static native boolean isCreated();

    public static native Canvas getParent();

    public static native boolean isFullscreen();

    public static native int getX();

    public static native int getY();

    public static native int getWidth();

    public static native int getHeight();

    public static native DisplayMode getDisplayMode();

    public static native DisplayMode getDesktopDisplayMode();

    public static native void setFullscreen(boolean fullscreen) throws LWJGLException;

    public static native void setDisplayMode(DisplayMode mode) throws LWJGLException;

    public static native void setLocation(int x, int y);

    public static native void setResizable(boolean resizable);
}
