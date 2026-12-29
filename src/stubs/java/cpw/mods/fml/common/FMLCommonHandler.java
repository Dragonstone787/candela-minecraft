package cpw.mods.fml.common;

import cpw.mods.fml.common.eventhandler.EventBus;

/** Forge 1.7.2 to 1.7.10. */
public class FMLCommonHandler {
    public static native FMLCommonHandler instance();

    public native EventBus bus();
}
