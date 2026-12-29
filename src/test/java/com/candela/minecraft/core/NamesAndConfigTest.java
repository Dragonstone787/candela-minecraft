package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NamesAndConfigTest {
    @Test
    void names_for_people() {
        assertEquals("Dark Forest", Names.title("minecraft:dark_forest"));
        assertEquals("Deep Dark", Names.title("mymod:caves/deep_dark"));
        assertEquals("Plains", Names.title("plains"));
        assertEquals("", Names.title(null));
        assertEquals("Overworld, Plains", Names.detail("minecraft:overworld", "minecraft:plains"));
        assertEquals("The Nether, Crimson Forest", Names.detail("minecraft:the_nether", "minecraft:crimson_forest"));
        assertEquals("The Nether", Names.detail("minecraft:the_nether", "minecraft:nether"));
        assertEquals("The End", Names.detail("minecraft:the_end", "minecraft:the_end"));
        assertEquals("The End, End Highlands", Names.detail("minecraft:the_end", "minecraft:end_highlands"));
        assertEquals("Mining Dimension", Names.detail("mymod:mining_dimension", ""));
        assertEquals("", Names.detail("", "minecraft:plains"));
    }

    @Test
    void ids_made_from_old_names() {
        // Minecraft up to 1.8.9 has no ids for biomes, only names.
        assertEquals("minecraft:extreme_hills", Names.id("minecraft", "Extreme Hills"));
        assertEquals("minecraft:mushroom_island_shore", Names.id("minecraft", "MushroomIslandShore"));
        assertEquals("", Names.id("minecraft", ""));
        assertEquals("twilight_forest", Names.id("Twilight Forest"));
    }

    @Test
    void settings_are_read_from_the_top_of_the_file() {
        assertEquals(Boolean.FALSE, ConfigFile.bool(FILE, "borderless_fullscreen"));
        assertEquals(Boolean.TRUE, ConfigFile.bool(FILE, "send_game_state"));
        assertEquals(Boolean.TRUE, ConfigFile.bool(FILE, "quoted"));
        assertNull(ConfigFile.bool(FILE, "odd"));
        assertNull(ConfigFile.bool(FILE, "missing"));
        assertNull(ConfigFile.bool("[client]\nborderless_fullscreen = false\n", "borderless_fullscreen"));
    }

    @Test
    void a_changed_settings_file_counts_within_a_second(@TempDir Path dir) throws Exception {
        Path toml = dir.resolve("config/candela-client.toml");
        ConfigFile file = new ConfigFile(toml);
        assertTrue(file.flag("borderless_fullscreen", true), "no file: the default");
        file.create("borderless_fullscreen = false\n");
        assertFalse(file.flag("borderless_fullscreen", true));
        // An existing file is the player's: it stays as it is.
        file.create("borderless_fullscreen = true\n");
        assertEquals("borderless_fullscreen = false\n", Files.readString(toml));
        Files.writeString(toml, "# changed while the game runs\nborderless_fullscreen = true\n");
        long end = System.nanoTime() + 5_000_000_000L;
        while (!file.flag("borderless_fullscreen", false)) {
            assertTrue(System.nanoTime() < end, "never read again");
            Thread.sleep(50);
        }
        assertTrue(file.flag("odd", true));
    }

    private static final String FILE = """
            # Fullscreen as a borderless window
            borderless_fullscreen = false # off
            	send_game_state=true
            "quoted" = true
            odd = yes
            [later]
            borderless_fullscreen = true
            """;
}
