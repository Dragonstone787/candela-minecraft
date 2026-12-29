package com.candela.minecraft.core;

/**
 * Follows the player from tick to tick and keeps what the documents count: the
 * world session, damage taken, deaths, respawns and totems, and whether health is
 * low. Counters only go up while the game runs, so Candela sees each increase
 * even when a push is dropped.
 *
 * <p>Minecraft makes a new player object when you respawn and when you go through
 * a portal; a new one starts a new baseline (its health is no damage), and a dead
 * player followed by a living one is a respawn.
 */
public final class Vitals {
    /** Health is low at this share of the maximum or less... */
    public static final double LOW = 0.3;
    /** ...until it is above this share again. */
    public static final double RECOVERED = 0.4;

    /** What {@link #observe} and the others report: the player was hurt. */
    public static final int DAMAGE = 1;
    public static final int DEATH = 1 << 1;
    public static final int RESPAWN = 1 << 2;
    public static final int LEVEL_UP = 1 << 3;
    public static final int JOINED = 1 << 4;
    public static final int LEFT = 1 << 5;
    public static final int TOTEM = 1 << 6;
    public static final int LOW_HEALTH = 1 << 7;

    private int session;
    private double damage;
    private int deaths;
    private int respawns;
    private int totems;
    private boolean lowHealth;

    /** The player object seen last; {@code null} before the first look in a world. */
    private Object player;
    private double health;
    private double absorption;
    private int hurtTime;
    private int xpLevel;
    private boolean dead;

    /** Joined a world (or a server): a new session, a new baseline. */
    public int joined() {
        session++;
        forget();
        return JOINED;
    }

    /** Left the world. */
    public int left() {
        forget();
        return LEFT;
    }

    private void forget() {
        player = null;
        dead = false;
        lowHealth = false;
    }

    /**
     * One tick's look at the player {@code who}: its health and maximum, golden
     * hearts ({@code absorption}), {@code hurtTime} (Minecraft's hurt animation,
     * which starts again at every hit) and experience level. Returns what happened
     * ({@link #DAMAGE}, {@link #DEATH}, ... or'ed together; 0 for nothing).
     */
    public int observe(Object who, double health, double maxHealth, double absorption, int hurtTime, int xpLevel) {
        int happened = 0;
        boolean deadNow = health <= 0;
        if (who != player) {
            if (player != null && dead && !deadNow) {
                respawns++;
                happened |= RESPAWN;
            }
            player = who;
        } else {
            double lost = Math.max(0, this.health - health);
            // Golden hearts also go when their effect ends: only a hit counts.
            if (hurtTime > this.hurtTime) {
                lost += Math.max(0, this.absorption - absorption);
            }
            if (lost > 0) {
                damage += lost;
                happened |= DAMAGE;
            }
            if (xpLevel > this.xpLevel) {
                happened |= LEVEL_UP;
            }
            if (deadNow && !dead) {
                deaths++;
                happened |= DEATH;
            } else if (!deadNow && dead) {
                respawns++;
                happened |= RESPAWN;
            }
        }
        boolean wasLow = lowHealth;
        if (deadNow || maxHealth <= 0) {
            lowHealth = false;
        } else if (health <= LOW * maxHealth) {
            lowHealth = true;
        } else if (health > RECOVERED * maxHealth) {
            lowHealth = false;
        }
        if (lowHealth && !wasLow) {
            happened |= LOW_HEALTH;
        }
        this.health = health;
        this.absorption = absorption;
        this.hurtTime = hurtTime;
        this.xpLevel = xpLevel;
        this.dead = deadNow;
        return happened;
    }

    /**
     * Minecraft replaced the player (respawn or portal); {@code oldDead}: the old
     * one was dead. Counts a death no tick saw (with the immediate respawn game
     * rule the death screen is skipped).
     */
    public int replaced(boolean oldDead) {
        if (oldDead && !dead && player != null) {
            deaths++;
            dead = true;
            lowHealth = false;
            return DEATH;
        }
        return 0;
    }

    /** A totem of undying saved the player. */
    public int totem() {
        totems++;
        return TOTEM;
    }

    public int session() {
        return session;
    }

    /** Health lost (half hearts, golden ones included) since the game started. */
    public double damage() {
        return damage;
    }

    public int deaths() {
        return deaths;
    }

    public int respawns() {
        return respawns;
    }

    public int totems() {
        return totems;
    }

    /** Health at {@link #LOW} of the maximum or less, and not above {@link #RECOVERED} since. */
    public boolean lowHealth() {
        return lowHealth;
    }
}
