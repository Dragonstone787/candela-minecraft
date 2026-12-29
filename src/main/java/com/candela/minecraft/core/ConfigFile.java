package com.candela.minecraft.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;

/**
 * The mod's settings file. Only {@code key = true} and {@code key = false} lines
 * at the top of the file count; anything else means the default. The file is
 * looked at once a second at most, and read again when it changed.
 */
public final class ConfigFile {
    /** Largest file read; the mod's is well under a kilobyte. */
    private static final int MAX_SIZE = 64 * 1024;
    private static final long CHECK_NANOS = 1000000000L;

    private final Path path;
    private boolean looked;
    private long lookedAt;
    private Object stamp;
    private String text = "";

    public ConfigFile(Path path) {
        this.path = path;
    }

    /** The value of {@code key}, or {@code fallback} when the file or the line isn't there. */
    public synchronized boolean flag(String key, boolean fallback) {
        long now = System.nanoTime();
        if (!looked || now - lookedAt >= CHECK_NANOS) {
            looked = true;
            lookedAt = now;
            look();
        }
        Boolean value = bool(text, key);
        return value == null ? fallback : value;
    }

    private void look() {
        try {
            BasicFileAttributes a = Files.readAttributes(path, BasicFileAttributes.class);
            Object now = a.lastModifiedTime().toMillis() + ":" + a.size();
            if (!now.equals(stamp)) {
                text = a.size() > MAX_SIZE ? "" : new String(Text.bytes(path, MAX_SIZE), StandardCharsets.UTF_8);
                stamp = now;
            }
        } catch (IOException e) {
            // Not there, or being written: the defaults, and another look in a second.
            text = "";
            stamp = null;
        }
    }

    /** Writes {@code content} into the file if there is none yet. */
    public synchronized void create(String content) {
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.write(path, content.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            // It's there, or can't be: then the defaults count.
            return;
        }
        looked = false;
    }

    /** The value of {@code key} in the TOML text, or {@code null} without one. */
    public static Boolean bool(String toml, String key) {
        for (String raw : toml.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.startsWith("[")) {
                // A table: the mod's settings are all above the first one.
                return null;
            }
            int hash = line.indexOf('#');
            if (hash >= 0) {
                line = line.substring(0, hash).trim();
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String name = line.substring(0, eq).trim();
            if (name.length() >= 2 && name.startsWith("\"") && name.endsWith("\"")) {
                name = name.substring(1, name.length() - 1);
            }
            if (!name.equals(key)) {
                continue;
            }
            String value = line.substring(eq + 1).trim();
            return "true".equals(value) ? Boolean.TRUE : "false".equals(value) ? Boolean.FALSE : null;
        }
        return null;
    }
}
