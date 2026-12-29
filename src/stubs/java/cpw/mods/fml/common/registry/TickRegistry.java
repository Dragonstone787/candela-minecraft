package cpw.mods.fml.common.registry;

import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.relauncher.Side;

/** Forge 1.5.2 to 1.6.4. */
public class TickRegistry {
    public static native void registerTickHandler(ITickHandler handler, Side side);
}
