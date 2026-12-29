package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.candela.minecraft.core.LinkFile.Link;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LinkFileTest {
    /** The file as Candela writes it (see minecraft_file.rs). */
    static final String WRITTEN = """
            {
              "format": "candela.minecraft/1",
              "url": "http://127.0.0.1:7734/api/adapters/minecraft/push",
              "token": "0123456789abcdef0123456789abcdef"
            }
            """;

    @Test
    void the_file_is_where_candela_keeps_its_local_data() {
        assertEquals(Paths.get("C:\\Users\\Ann\\AppData\\Local", "candela", "minecraft.json"),
                LinkFile.locate("Windows 11", Map.of("LOCALAPPDATA", "C:\\Users\\Ann\\AppData\\Local"), "C:\\Users\\Ann"));
        // Without LOCALAPPDATA (or with nonsense in it): under the home folder.
        assertEquals(Paths.get("C:\\Users\\Ann", "AppData", "Local", "candela", "minecraft.json"),
                LinkFile.locate("Windows 10", Map.of("LOCALAPPDATA", "relative"), "C:\\Users\\Ann"));
        assertEquals(Paths.get("/home/ann/.local/share/candela/minecraft.json"),
                LinkFile.locate("Linux", Map.of(), "/home/ann"));
        assertEquals(Paths.get("/data/xdg/candela/minecraft.json"),
                LinkFile.locate("Linux", Map.of("XDG_DATA_HOME", "/data/xdg"), "/home/ann"));
        // XDG_DATA_HOME must be absolute.
        assertEquals(Paths.get("/home/ann/.local/share/candela/minecraft.json"),
                LinkFile.locate("Linux", Map.of("XDG_DATA_HOME", "xdg"), "/home/ann"));
        assertEquals(Paths.get("/Users/ann/Library/Application Support/candela/minecraft.json"),
                LinkFile.locate("Mac OS X", Map.of(), "/Users/ann"));
        assertNull(LinkFile.locate("Linux", Map.of(), ""));
        assertNull(LinkFile.locate("Windows 11", Map.of(), null));
    }

    @Test
    void candelas_file_is_read() {
        Link link = LinkFile.parse(WRITTEN);
        assertEquals("http://127.0.0.1:7734/api/adapters/minecraft/push", link.url());
        assertEquals("0123456789abcdef0123456789abcdef", link.token());
        // The log only ever shows the address.
        assertFalse(link.toString().contains(link.token()));
        // An IPv6 address, and a byte order mark in front.
        Link v6 = LinkFile.parse("\uFEFF{\"format\":\"candela.minecraft/1\",\"url\":\"http://[::1]:7740/api/adapters/minecraft/push\",\"token\":\"t\",\"later\":[1]}");
        assertEquals("http://[::1]:7740/api/adapters/minecraft/push", v6.url());
    }

    @Test
    void files_that_cant_be_used_say_why() {
        String[][] cases = {
                {"[]", "not a JSON object"},
                {"{\"format\":\"candela.minecraft/2\",\"url\":\"http://a\",\"token\":\"t\"}", "update the mod"},
                {"{\"url\":\"http://a\",\"token\":\"t\"}", "format"},
                {"{\"format\":\"candela.minecraft/1\",\"url\":\"https://a\",\"token\":\"t\"}", "http://"},
                {"{\"format\":\"candela.minecraft/1\",\"url\":\"http://a b\",\"token\":\"t\"}", "spaces"},
                {"{\"format\":\"candela.minecraft/1\",\"url\":\"http://a\"}", "`token`"},
                {"{\"format\":\"candela.minecraft/1\",\"url\":\"http://a\",\"token\":\"\"}", "`token`"},
                {"{\"format\":\"candela.minecraft/1\",\"url\":\"http://a\",\"token\":\"a b\"}", "spaces"},
                {"{\"format\":\"candela.minecraft/1\",\"url\":\"http://a\",\"token\":\"" + "x".repeat(257) + "\"}", "`token`"},
                {"{\"format\":", "not JSON"},
        };
        for (String[] c : cases) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> LinkFile.parse(c[0]), c[0]);
            assertTrue(e.getMessage().contains(c[1]), c[0] + ": " + e.getMessage());
        }
    }

    @Test
    void a_missing_file_is_no_link(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("minecraft.json");
        assertNull(LinkFile.read(file));
        Files.writeString(file, WRITTEN, StandardCharsets.UTF_8);
        assertEquals("0123456789abcdef0123456789abcdef", LinkFile.read(file).token());
        Files.writeString(file, "{}", StandardCharsets.UTF_8);
        IOException e = assertThrows(IOException.class, () -> LinkFile.read(file));
        assertTrue(e.getMessage().startsWith(file.toString()), e.getMessage());
        Files.writeString(file, " ".repeat(LinkFile.MAX_SIZE + 1), StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> LinkFile.read(file));
    }
}
