package com.candela.minecraft.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;

/**
 * The file Candela writes for this mod, {@code minecraft.json} in the account's
 * local Candela folder ({@code %LOCALAPPDATA%\candela} on Windows,
 * {@code ~/.local/share/candela} on Linux, {@code ~/Library/Application Support/candela}
 * on macOS): the address to push the game's state to and the token pushes carry.
 * Its place is the same whatever launcher started the game, so the player types
 * nothing. Candela writes it while its Minecraft data source runs and removes it
 * when it stops.
 *
 * <pre>{"format": "candela.minecraft/1",
 *  "url": "http://127.0.0.1:7733/api/adapters/minecraft/push",
 *  "token": "..."}</pre>
 */
public final class LinkFile {
    /** The file's name in Candela's folder. */
    public static final String NAME = "minecraft.json";
    /** The only format this mod reads. */
    public static final String FORMAT = "candela.minecraft/1";
    /** Largest file read (Candela's is a few hundred bytes). */
    static final int MAX_SIZE = 64 * 1024;
    /** Longest token taken (Candela's adapters allow 256 characters). */
    static final int MAX_TOKEN = 256;

    private LinkFile() {
    }

    /** Where to push and with what token. */
    public static final class Link {
        private final String url;
        private final String token;

        public Link(String url, String token) {
            this.url = url;
            this.token = token;
        }

        public String url() {
            return url;
        }

        public String token() {
            return token;
        }

        @Override
        public String toString() {
            // Never the token: this goes into logs.
            return url;
        }
    }

    /**
     * The file for this account, found like Candela finds its local data folder:
     * {@code osName} is {@code os.name}, {@code env} the environment and
     * {@code home} {@code user.home}. {@code null} when there is no telling.
     */
    public static Path locate(String osName, Map<String, String> env, String home) {
        String os = osName == null ? "" : osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            String local = env.get("LOCALAPPDATA");
            if (absolute(local, true)) {
                return Paths.get(local, "candela", NAME);
            }
            if (!absolute(home, true)) {
                return null;
            }
            return Paths.get(home, "AppData", "Local", "candela", NAME);
        }
        if (os.startsWith("mac")) {
            return absolute(home, false) ? Paths.get(home, "Library", "Application Support", "candela", NAME) : null;
        }
        String xdg = env.get("XDG_DATA_HOME");
        if (absolute(xdg, false)) {
            return Paths.get(xdg, "candela", NAME);
        }
        return absolute(home, false) ? Paths.get(home, ".local", "share", "candela", NAME) : null;
    }

    /** The file for the account this game runs as. */
    public static Path locate() {
        return locate(System.getProperty("os.name"), System.getenv(), System.getProperty("user.home"));
    }

    /** Whether {@code path} is absolute on Windows ({@code C:\\...}, {@code \\\\server\\...}) or elsewhere ({@code /...}). */
    static boolean absolute(String path, boolean windows) {
        if (path == null || path.trim().isEmpty()) {
            return false;
        }
        if (!windows) {
            return path.startsWith("/");
        }
        boolean drive = path.length() >= 3 && Character.isLetter(path.charAt(0)) && path.charAt(1) == ':'
                && (path.charAt(2) == '\\' || path.charAt(2) == '/');
        return drive || path.startsWith("\\\\");
    }

    /**
     * Reads the file: {@code null} when it isn't there (Candela isn't running, or
     * its Minecraft data source is off). Throws when it is there but can't be used.
     */
    public static Link read(Path path) throws IOException {
        byte[] bytes;
        try {
            bytes = Text.bytes(path, MAX_SIZE + 1);
        } catch (NoSuchFileException e) {
            return null;
        }
        if (bytes.length > MAX_SIZE) {
            throw new IOException(path + " is larger than " + MAX_SIZE + " bytes");
        }
        try {
            return parse(new String(bytes, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            throw new IOException(path + ": " + e.getMessage());
        }
    }

    /** The link in the file's text, or why there is none. */
    public static Link parse(String text) {
        if (!text.isEmpty() && text.charAt(0) == '\ufeff') {
            text = text.substring(1);
        }
        Object parsed = JsonReader.parse(text);
        if (!(parsed instanceof Map)) {
            throw new IllegalArgumentException("not a JSON object");
        }
        Map<?, ?> doc = (Map<?, ?>) parsed;
        if (!FORMAT.equals(doc.get("format"))) {
            throw new IllegalArgumentException(
                    "format " + doc.get("format") + " is not " + FORMAT + ": update the mod or Candela");
        }
        String url = doc.get("url") instanceof String ? (String) doc.get("url") : "";
        if (!url.startsWith("http://") || url.length() <= "http://".length()) {
            throw new IllegalArgumentException("`url` must be an http:// address");
        }
        if (!Text.plain(url)) {
            throw new IllegalArgumentException("`url` must not contain spaces or control characters");
        }
        String token = doc.get("token") instanceof String ? (String) doc.get("token") : "";
        if (token.isEmpty() || token.length() > MAX_TOKEN) {
            throw new IllegalArgumentException("`token` must be a text of 1 to " + MAX_TOKEN + " characters");
        }
        if (!Text.plain(token)) {
            throw new IllegalArgumentException("`token` must not contain spaces or control characters");
        }
        return new Link(url, token);
    }
}
