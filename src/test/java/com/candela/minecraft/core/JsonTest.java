package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {
    private static String number(double v) {
        StringBuilder sb = new StringBuilder();
        Json.number(sb, v);
        return sb.toString();
    }

    @Test
    void numbers_have_no_needless_digits() {
        assertEquals("20", number(20.0));
        assertEquals("17.5", number(17.5));
        assertEquals("0.3", number(0.1 + 0.2));
        assertEquals("0.667", number(2.0 / 3.0));
        assertEquals("-1.25", number(-1.25));
        assertEquals("123456.789", number(123456.789));
        assertEquals("0", number(0.0001));
        assertEquals("0", number(-0.0));
        assertEquals("0", number(Double.NaN));
        assertEquals("0", number(Double.POSITIVE_INFINITY));
        assertEquals("0.4", number(0.4F));
    }

    @Test
    void documents_keep_their_order_and_escape_text() {
        String doc = new Json().begin()
                .put("a", 1L)
                .put("text", "say \"hi\"\\\n\u0001")
                .object("inner").put("on", true).put("x", 0.5).end()
                .put("after", false)
                .put("none", (String) null)
                .end().toString();
        assertEquals("{\"a\":1,\"text\":\"say \\\"hi\\\"\\\\\\n\\u0001\",\"inner\":{\"on\":true,\"x\":0.5},"
                + "\"after\":false,\"none\":null}", doc);
        Object read = JsonReader.parse(doc);
        assertEquals(Map.of("a", 1.0, "text", "say \"hi\"\\\n\u0001", "inner", Map.of("on", true, "x", 0.5),
                "after", false), withoutNulls(read));
    }

    @SuppressWarnings("unchecked")
    private static Object withoutNulls(Object o) {
        ((Map<String, Object>) o).values().removeIf(v -> v == null);
        return o;
    }

    @Test
    void the_reader_takes_json_and_nothing_else() {
        assertEquals(List.of(1.0, "x", true, List.of()), JsonReader.parse(" [1, \"x\", true, []] "));
        assertEquals(Map.of("k", "é\t/"), JsonReader.parse("{\"k\": \"\\u00e9\\t\\/\"}"));
        assertEquals(-2.5e3, JsonReader.parse("-2.5e3"));
        for (String bad : new String[] {"", "{", "{\"a\":1,}", "[1 2]", "{\"a\" 1}", "tru", "\"\\x\"", "01x",
                "{\"a\":1} 2", "\"a\nb\"", "[" + "[".repeat(40) + "]".repeat(41)}) {
            assertThrows(IllegalArgumentException.class, () -> JsonReader.parse(bad), bad);
        }
    }
}
