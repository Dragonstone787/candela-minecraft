package com.candela.minecraft.core;

/**
 * What one look at the game saw, as the document sent to Candela says it (see
 * {@link StateJson}). A new snapshot holds what is sent outside a world: no
 * player, nothing lit, so every tint and held effect in Candela goes off.
 */
public final class Snapshot {
    /** The status effects sent, by their names in the document. */
    public static final String[] EFFECTS = {
            "poison", "wither", "regeneration", "night_vision", "fire_resistance", "water_breathing",
            "invisibility", "blindness", "darkness", "nausea", "hunger", "slowness", "speed", "strength",
            "levitation", "slow_falling",
    };

    public int session;
    public boolean inWorld;
    public boolean inMenu = true;
    public boolean paused;
    /** "Overworld, Plains"; empty outside a world. */
    public String detail = "";

    public double health;
    public double maxHealth = 20;
    public double absorption;
    public boolean lowHealth;
    public boolean dead;
    public int food;
    public double saturation;
    public int armor;
    public int air;
    public int maxAir = 300;
    public int xpLevel;
    public double xpProgress;
    public boolean onFire;
    public boolean inWater;
    public boolean underwater;
    public boolean inLava;
    public double freezing;
    public String gameMode = "";

    /** Each effect's level ({@link #EFFECTS} order): 0 without it, 1 for level I, ... */
    public final int[] effects = new int[EFFECTS.length];

    /** {@code minecraft:overworld}, {@code minecraft:the_nether}, ...; empty outside a world. */
    public String dimension = "";
    public boolean overworld;
    public boolean nether;
    public boolean end;
    public String biome = "";
    /** Ticks into the day, 0 to 23999 (0 is sunrise). */
    public long time;
    public double hour;
    public boolean night;
    public boolean raining;
    public boolean thundering;
    public double rain;
    public double thunder;
    /** Light where the player is, 0 to 15. */
    public int light;

    public double damage;
    public int deaths;
    public int respawns;
    public int totems;

    /** Sets the level of the effect named {@code name} (one of {@link #EFFECTS}). */
    public void effect(String name, int level) {
        for (int i = 0; i < EFFECTS.length; i++) {
            if (EFFECTS[i].equals(name)) {
                effects[i] = Math.max(0, level);
                return;
            }
        }
        throw new IllegalArgumentException("no effect " + name);
    }

    /** Copies the counters and the session of {@code v}. */
    public Snapshot counters(Vitals v) {
        session = v.session();
        damage = v.damage();
        deaths = v.deaths();
        respawns = v.respawns();
        totems = v.totems();
        lowHealth = inWorld && v.lowHealth();
        return this;
    }
}
