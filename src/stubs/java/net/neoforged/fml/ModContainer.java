package net.neoforged.fml;

import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;

/** NeoForge since 1.20.5. */
public abstract class ModContainer {
    public native void registerConfig(ModConfig.Type type, IConfigSpec spec);

    public native <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, T extension);
}
