package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A short play session, document by document, as the mod writes it. Candela's own
 * tests push the same lines through its Minecraft rules
 * ({@code crates/candela-games/tests/fixtures/minecraft/session.jsonl} there): after
 * a change to the documents, copy the new file over to Candela and run its tests,
 * so what the mod sends and what Candela expects can't drift apart.
 */
class SessionFixtureTest {
    static final Path FIXTURE = Paths.get("src/test/resources/session.jsonl");

    /** The game as the mod sees it: one player object per life (and per dimension). */
    private final Vitals vitals = new Vitals();
    private final List<String> lines = new ArrayList<>();
    private Object player;
    private int hurtTime;

    /** A look at the player; a {@code hurt} starts Minecraft's hurt animation. */
    private Snapshot look(double health, double absorption, int xpLevel, boolean hurt) {
        hurtTime = hurt ? 10 : Math.max(0, hurtTime - 2);
        vitals.observe(player, health, 20, absorption, hurtTime, xpLevel);
        Snapshot s = new Snapshot();
        s.inWorld = true;
        s.inMenu = false;
        s.health = health;
        s.absorption = absorption;
        s.dead = health <= 0;
        s.xpLevel = xpLevel;
        s.food = 20;
        s.saturation = 5;
        s.air = 300;
        s.gameMode = "survival";
        return s;
    }

    private static void overworld(Snapshot s, String biome, long time, int light) {
        s.dimension = "minecraft:overworld";
        s.overworld = true;
        s.biome = biome;
        s.detail = Names.detail(s.dimension, biome);
        s.time = time;
        s.hour = (time / 1000.0 + 6.0) % 24.0;
        s.night = time >= 13000 && time < 23000;
        s.light = light;
    }

    private static void nether(Snapshot s, long time, int light) {
        s.dimension = "minecraft:the_nether";
        s.nether = true;
        s.biome = "minecraft:nether_wastes";
        s.detail = Names.detail(s.dimension, s.biome);
        s.time = time;
        s.hour = (time / 1000.0 + 6.0) % 24.0;
        s.light = light;
    }

    private static void rain(Snapshot s, double level) {
        s.raining = level > 0.2;
        s.rain = level;
    }

    private void send(Snapshot s) {
        lines.add(StateJson.write(s.counters(vitals), "0.1.0"));
    }

    private List<String> session() {
        // 1: the title screen.
        send(new Snapshot());

        // 2: joined a world, a fine morning on the plains.
        vitals.joined();
        player = new Object();
        Snapshot s = look(20, 0, 0, false);
        overworld(s, "minecraft:plains", 1000, 15);
        send(s);

        // 3: a zombie hits: 3 health (a heart and a half).
        s = look(17, 0, 0, true);
        overworld(s, "minecraft:plains", 1100, 15);
        s.food = 19;
        s.saturation = 3.4;
        send(s);

        // 4: night falls; 5: it starts raining.
        s = look(17, 0, 0, false);
        overworld(s, "minecraft:plains", 13000, 4);
        s.food = 18;
        s.saturation = 0;
        send(s);
        s = look(17, 0, 0, false);
        overworld(s, "minecraft:plains", 13400, 4);
        rain(s, 0.4);
        s.food = 18;
        s.saturation = 0;
        send(s);

        // 6: skeletons: down to 5 health, low.
        s = look(5, 0, 0, true);
        overworld(s, "minecraft:plains", 14600, 4);
        rain(s, 1);
        s.food = 17;
        s.saturation = 0;
        s.armor = 2;
        send(s);

        // 7: dead (the death screen is up).
        s = look(0, 0, 0, true);
        overworld(s, "minecraft:plains", 14700, 4);
        rain(s, 1);
        s.inMenu = true;
        s.food = 17;
        s.saturation = 0;
        send(s);

        // 8: respawned: a new player object, full health.
        player = new Object();
        s = look(20, 0, 0, false);
        overworld(s, "minecraft:plains", 14900, 4);
        rain(s, 1);
        send(s);

        // 9: the first level.
        s = look(20, 0, 1, false);
        overworld(s, "minecraft:plains", 15500, 4);
        rain(s, 1);
        s.xpProgress = 0.15;
        send(s);

        // 10: through a portal into the Nether (another player object again).
        player = new Object();
        s = look(20, 0, 1, false);
        nether(s, 16000, 7);
        s.xpProgress = 0.15;
        send(s);

        // 11: into lava, on fire.
        s = look(16, 0, 1, true);
        nether(s, 16100, 15);
        s.inLava = true;
        s.onFire = true;
        s.xpProgress = 0.15;
        send(s);

        // 12: back through the portal, at night in the rain by the sea.
        player = new Object();
        s = look(16, 0, 1, false);
        overworld(s, "minecraft:deep_ocean", 18000, 4);
        rain(s, 1);
        s.xpProgress = 0.15;
        send(s);

        // 13: diving; 14: out of air, drowning.
        s = look(16, 0, 1, false);
        overworld(s, "minecraft:deep_ocean", 18100, 1);
        rain(s, 1);
        s.inWater = true;
        s.underwater = true;
        s.air = 150;
        s.xpProgress = 0.15;
        send(s);
        s = look(14, 0, 1, true);
        overworld(s, "minecraft:deep_ocean", 18300, 1);
        rain(s, 1);
        s.inWater = true;
        s.underwater = true;
        s.air = 0;
        s.xpProgress = 0.15;
        send(s);

        // 15: back to the title screen, still under water.
        vitals.left();
        player = null;
        send(new Snapshot());

        // 16: the world again, where it was saved: in the Nether.
        vitals.joined();
        player = new Object();
        s = look(14, 0, 1, false);
        nether(s, 18400, 7);
        s.xpProgress = 0.15;
        send(s);

        // 17: a ghast: 6 health left, low.
        s = look(6, 0, 1, true);
        nether(s, 18500, 7);
        s.xpProgress = 0.15;
        send(s);

        // 18: a fireball that would have killed: the totem saves the player
        // (1 health, 4 golden hearts, regeneration II and fire resistance).
        vitals.totem();
        s = look(1, 8, 1, true);
        nether(s, 18520, 7);
        s.effect("regeneration", 2);
        s.effect("fire_resistance", 1);
        s.xpProgress = 0.15;
        send(s);
        return lines;
    }

    @Test
    void the_session_is_candelas_test_data() throws IOException {
        List<String> written = session();
        Path out = Paths.get("build", "test-output", "minecraft-session.jsonl");
        Files.createDirectories(out.getParent());
        Files.write(out, written, StandardCharsets.UTF_8);
        List<String> fixture = Files.readAllLines(FIXTURE, StandardCharsets.UTF_8);
        assertEquals(fixture.size(), written.size(), "documents (this run's are in " + out + ")");
        for (int i = 0; i < written.size(); i++) {
            assertEquals(fixture.get(i), written.get(i), "document " + (i + 1) + " (this run's are in " + out + ")");
        }
    }
}
