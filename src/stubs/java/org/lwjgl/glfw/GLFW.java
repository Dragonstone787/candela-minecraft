package org.lwjgl.glfw;

import org.lwjgl.PointerBuffer;

/** LWJGL 3. */
public class GLFW {
    public static final int GLFW_TRUE = 1;
    public static final int GLFW_FALSE = 0;
    public static final int GLFW_DONT_CARE = -1;
    public static final int GLFW_DECORATED = 0x20005;

    public static native PointerBuffer glfwGetMonitors();

    public static native GLFWVidMode glfwGetVideoMode(long monitor);

    public static native void glfwGetMonitorPos(long monitor, int[] x, int[] y);

    public static native long glfwGetWindowMonitor(long window);

    public static native void glfwSetWindowMonitor(long window, long monitor, int x, int y, int width, int height,
            int refreshRate);

    /** Since LWJGL 3.2, so not in Minecraft 1.13.2. */
    public static native void glfwSetWindowAttrib(long window, int attrib, int value);
}
