package com.candela.minecraft.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Small helpers Java only has from version 9 or 11 on. */
final class Text {
    private Text() {
    }

    /** At most {@code max} bytes from the start of the file. */
    static byte[] bytes(Path file, int max) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return bytes(in, max);
        }
    }

    /** At most {@code max} bytes from {@code in}. */
    static byte[] bytes(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] part = new byte[4096];
        int n;
        while (out.size() < max && (n = in.read(part, 0, Math.min(part.length, max - out.size()))) >= 0) {
            out.write(part, 0, n);
        }
        return out.toByteArray();
    }

    /** Whether {@code s} is free of spaces and control characters. */
    static boolean plain(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) <= ' ' || s.charAt(i) == 0x7f) {
                return false;
            }
        }
        return true;
    }
}
