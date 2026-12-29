package net.minecraftforge.fml.common.gameevent;

import net.minecraftforge.fml.common.eventhandler.Event;

/** Forge 1.8 to 1.12.2. */
public class TickEvent extends Event {
    public Phase phase;

    public enum Phase {
        START, END
    }

    public static class ClientTickEvent extends TickEvent {
    }
}
