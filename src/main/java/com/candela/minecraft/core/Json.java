package com.candela.minecraft.core;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Writes the small JSON documents the mod sends: members in the order they are
 * put, numbers without needless digits (at most three decimals), no spaces.
 */
public final class Json {
    private final StringBuilder out = new StringBuilder(1536);
    /** Whether the next member is the first of its object. */
    private boolean first = true;

    /** Opens the document's object. */
    public Json begin() {
        out.append('{');
        first = true;
        return this;
    }

    /** Opens an object under {@code key}. */
    public Json object(String key) {
        key(key);
        out.append('{');
        first = true;
        return this;
    }

    /** Closes the object opened last. */
    public Json end() {
        out.append('}');
        first = false;
        return this;
    }

    public Json put(String key, boolean value) {
        key(key);
        out.append(value);
        return this;
    }

    public Json put(String key, long value) {
        key(key);
        out.append(value);
        return this;
    }

    public Json put(String key, double value) {
        key(key);
        number(out, value);
        return this;
    }

    public Json put(String key, String value) {
        key(key);
        string(out, value);
        return this;
    }

    @Override
    public String toString() {
        return out.toString();
    }

    private void key(String key) {
        if (!first) {
            out.append(',');
        }
        first = false;
        string(out, key);
        out.append(':');
    }

    /** A number rounded to three decimals, without a fraction when it has none; 0 for NaN and infinities. */
    static void number(StringBuilder out, double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            out.append('0');
            return;
        }
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP);
        if (rounded.signum() == 0) {
            out.append('0');
            return;
        }
        out.append(rounded.stripTrailingZeros().toPlainString());
    }

    /** A JSON string: quotes, backslashes and control characters escaped; {@code null} as {@code null}. */
    static void string(StringBuilder out, String s) {
        if (s == null) {
            out.append("null");
            return;
        }
        out.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    out.append("\\\"");
                    break;
                case '\\':
                    out.append("\\\\");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    if (c < 0x20 || c == 0x2028 || c == 0x2029) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        out.append('"');
    }
}
