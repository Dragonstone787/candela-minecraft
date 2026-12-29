package com.candela.minecraft.core;

/**
 * The document the mod pushes to Candela's {@code minecraft} data source, format 1.
 * Every push is the whole state: counters (damage, deaths, ...) only go up, so a
 * dropped push loses nothing; Candela's rules turn their increases into events.
 *
 * <pre>{"format":1,"mod":"0.1.0","session":2,"in_world":true,"in_menu":false,"paused":false,
 *  "detail":"Overworld, Plains",
 *  "player":{"health":20,"max_health":20,"absorption":0,"low_health":false,"dead":false,"food":20,
 *            "saturation":5,"armor":0,"air":300,"max_air":300,"xp_level":0,"xp_progress":0,
 *            "on_fire":false,"in_water":false,"underwater":false,"in_lava":false,"freezing":0,
 *            "game_mode":"survival"},
 *  "effects":{"poison":0,...,"slow_falling":0},
 *  "world":{"dimension":"minecraft:overworld","overworld":true,"nether":false,"end":false,
 *           "biome":"minecraft:plains","time":1000,"hour":7,"night":false,"raining":false,
 *           "thundering":false,"rain":0,"thunder":0,"light":15},
 *  "counters":{"damage":0,"deaths":0,"respawns":0,"totems":0}}</pre>
 */
public final class StateJson {
    /** The format number in every document. */
    public static final int FORMAT = 1;

    private StateJson() {
    }

    /** The document for {@code s}, sent by mod version {@code mod}. */
    public static String write(Snapshot s, String mod) {
        Json j = new Json().begin()
                .put("format", FORMAT)
                .put("mod", mod)
                .put("session", s.session)
                .put("in_world", s.inWorld)
                .put("in_menu", s.inMenu)
                .put("paused", s.paused)
                .put("detail", s.detail);
        j.object("player")
                .put("health", s.health)
                .put("max_health", s.maxHealth)
                .put("absorption", s.absorption)
                .put("low_health", s.lowHealth)
                .put("dead", s.dead)
                .put("food", s.food)
                .put("saturation", s.saturation)
                .put("armor", s.armor)
                .put("air", s.air)
                .put("max_air", s.maxAir)
                .put("xp_level", s.xpLevel)
                .put("xp_progress", s.xpProgress)
                .put("on_fire", s.onFire)
                .put("in_water", s.inWater)
                .put("underwater", s.underwater)
                .put("in_lava", s.inLava)
                .put("freezing", s.freezing)
                .put("game_mode", s.gameMode)
                .end();
        j.object("effects");
        for (int i = 0; i < Snapshot.EFFECTS.length; i++) {
            j.put(Snapshot.EFFECTS[i], s.effects[i]);
        }
        j.end();
        j.object("world")
                .put("dimension", s.dimension)
                .put("overworld", s.overworld)
                .put("nether", s.nether)
                .put("end", s.end)
                .put("biome", s.biome)
                .put("time", s.time)
                .put("hour", s.hour)
                .put("night", s.night)
                .put("raining", s.raining)
                .put("thundering", s.thundering)
                .put("rain", s.rain)
                .put("thunder", s.thunder)
                .put("light", s.light)
                .end();
        j.object("counters")
                .put("damage", s.damage)
                .put("deaths", s.deaths)
                .put("respawns", s.respawns)
                .put("totems", s.totems)
                .end();
        return j.end().toString();
    }
}
