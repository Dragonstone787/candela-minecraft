package cpw.mods.fml.common;

import java.util.EnumSet;

/** Forge 1.5.2 to 1.6.4. */
public interface ITickHandler {
    void tickStart(EnumSet<TickType> type, Object... tickData);

    void tickEnd(EnumSet<TickType> type, Object... tickData);

    EnumSet<TickType> ticks();

    String getLabel();
}
