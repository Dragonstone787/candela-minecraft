package net.minecraftforge.fml.common;

import net.minecraftforge.fml.common.eventhandler.EventBus;

/** Forge 1.8 to 1.12.2. */
public class FMLCommonHandler {
    public static native FMLCommonHandler instance();

    public native EventBus bus();
}
