package net.neoforged.neoforge.common;

import net.neoforged.fml.config.IConfigSpec;

/** NeoForge since 1.20.2. */
public class ModConfigSpec implements IConfigSpec {
    public static class BooleanValue {
    }

    public static class Builder {
        public native Builder comment(String... comment);

        public native Builder translation(String translationKey);

        public native BooleanValue define(String path, boolean defaultValue);

        public native ModConfigSpec build();
    }
}
