package net.neoforged.fml;

/** NeoForge since 1.20.2. */
public class ModLoadingContext {
    public static native ModLoadingContext get();

    public native ModContainer getActiveContainer();
}
