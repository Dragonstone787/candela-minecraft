package cpw.mods.fml.common.gameevent;

import cpw.mods.fml.common.eventhandler.Event;

/** Forge 1.7.2 to 1.7.10. */
public class TickEvent extends Event {
    public Phase phase;

    public enum Phase {
        START, END
    }

    public static class ClientTickEvent extends TickEvent {
    }
}
