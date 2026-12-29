package org.lwjgl;

/** LWJGL 3. */
public class PointerBuffer {
    public native int limit();

    public native long get(int index);
}
