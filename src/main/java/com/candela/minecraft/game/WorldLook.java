package com.candela.minecraft.game;

import com.candela.minecraft.core.Names;
import com.candela.minecraft.core.Snapshot;
import java.lang.reflect.Constructor;

/** What the world around the player is like at the moment. */
final class WorldLook {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";
    private static final String END = "minecraft:the_end";

    // Dimensions: a key since 1.16, an object of the world's before.
    private static final Read DIMENSION = Read.of("dimension", "m_46472_", "func_234923_W_", "method_27983");
    private static final Read KEY_NAME = Read.of("identifier", "location", "m_135782_", "func_240901_a_",
            "method_29177");
    private static final Read DIMENSION_TYPE = Read.of("dimensionType", "m_6042_", "func_230315_m_", "method_8597");
    private static final Read PROVIDER = Read.of("field_73011_w", "field_9247");
    private static final Read PROVIDER_TYPE = Read.of("func_186058_p", "method_12460");
    private static final Read TYPE_NAME = Read.of("func_212678_a", "method_12485");
    private static final Read TYPE_NUMBER = Read.of("func_186068_a");
    private static final Read TYPE_WORD = Read.of("func_186065_b");
    private static final Read PROVIDER_NUMBER = Read.of("field_76574_g");
    private static final Read PROVIDER_WORD = Read.of("func_80007_l");

    // Light from the sky, and a lid of bedrock.
    private static final Read SKY_LIGHT = Read.of("hasSkyLight", "f_223549_", "m_63935_", "func_218272_d",
            "func_191066_m", "comp_642", "method_12491", "method_12451");
    private static final Read CEILING = Read.of("hasCeiling", "f_63856_", "m_63946_", "func_236037_d_",
            "func_177495_o", "comp_643", "method_27998", "method_12467");
    /** Up to 1.10.2: no sky, in the Nether and in the End. */
    private static final Read NO_SKY = Read.of("field_76576_e");
    private static final Read FIXED_TIME = Read.of("hasFixedTime", "m_63967_", "func_241514_p_", "comp_5219",
            "method_29960");
    private static final Read SURFACE = Read.of("func_76569_d", "method_12462");

    private static final Read TIME = Read.of("getOverworldClockTime", "getDayTime", "m_46468_", "func_72820_D",
            "method_8532");
    private static final Read RAINING = Read.of("isRaining", "m_46471_", "func_72896_J", "method_8419");
    private static final Read THUNDERING = Read.of("isThundering", "m_46470_", "func_72911_I", "method_8546");
    private static final Read RAIN = Read.of("getRainLevel", "m_46722_", "func_72867_j", "method_8430");
    private static final Read THUNDER = Read.of("getThunderLevel", "m_46661_", "func_72819_i", "method_8478");
    private static final Read LIGHT = Read.of("getMaxLocalRawBrightness", "m_46803_", "func_201696_r",
            "func_175671_l", "func_72957_l", "method_22339", "method_8602");

    private static final Read ABOVE = Read.of("above", "m_7494_", "func_177984_a", "method_10084");

    private static final Read BLOCK_POSITION = Read.of("blockPosition", "m_20183_", "m_142538_", "func_233580_cy_",
            "method_24515");
    /** Up to 1.15.2: half a block off, so only good for telling what a position is. */
    private static final Read ABOUT_POSITION = Read.of("func_180425_c", "method_5704");
    private static final Read X = Read.of("func_226277_ct_", "field_70165_t", "method_23317", "field_5987");
    private static final Read Z = Read.of("func_226281_cx_", "field_70161_v", "method_23321", "field_6035");
    private static final Read BOX = Read.of("func_174813_aQ", "field_70121_D", "method_5829");
    private static final Read BOX_BOTTOM = Read.of("field_72338_b", "field_1322");

    // Biomes: a holder with a key since 1.18.2, a key from the world from 1.16.2,
    // a translation key from 1.13, a registry from 1.9, only a name before.
    private static final Read BIOME = Read.of("getBiome", "m_204166_", "func_226691_t_", "func_180494_b",
            "func_72807_a", "method_23753", "method_8310");
    private static final Read HOLDER_KEY = Read.of("unwrapKey", "m_203543_", "method_40230");
    private static final Read BIOME_KEY = Read.of("m_45837_", "func_242406_i", "method_31081");
    private static final Read OR_ELSE = Read.of("orElse");
    private static final Read BIOME_TRANSLATION = Read.of("func_210773_k", "method_8689");
    private static final Read BIOMES = Read.of("field_185377_q");
    private static final Read REGISTRY_NAME = Read.of("func_177774_c");
    private static final Read BIOME_WORD = Read.of("field_76791_y");

    private static volatile Constructor<?> position;

    private WorldLook() {
    }

    /** The dimension's id, {@code minecraft:the_nether}. */
    static String dimension(Object level) {
        Object key = DIMENSION.from(level);
        if (key != null) {
            return KEY_NAME.text(key);
        }
        Object provider = PROVIDER.from(level);
        Object type = PROVIDER_TYPE.from(provider);
        if (type != null) {
            String name = TYPE_NAME.text(type, type);
            if (!name.isEmpty()) {
                return name;
            }
            return numbered(TYPE_NUMBER.whole(type, 0), TYPE_WORD.text(type));
        }
        return numbered(PROVIDER_NUMBER.whole(provider, 0), PROVIDER_WORD.text(provider));
    }

    /** Dimensions had numbers up to 1.12.2; one of another mod's goes by its name. */
    private static String numbered(int number, String name) {
        return number == 0 ? OVERWORLD : number == -1 ? NETHER : number == 1 ? END : Names.id(name);
    }

    static void look(Object player, Object level, Snapshot s) {
        s.dimension = dimension(level);
        s.overworld = s.dimension.equals(OVERWORLD);
        s.nether = s.dimension.equals(NETHER);
        s.end = s.dimension.equals(END);

        Object type = DIMENSION_TYPE.from(level);
        Object provider = type == null ? PROVIDER.from(level) : null;
        Object kind = type == null ? provider : type;
        boolean sky = SKY_LIGHT.isIn(kind) ? SKY_LIGHT.flag(kind) && !CEILING.flag(kind) : !NO_SKY.flag(kind);
        // Fabric's name for the dimension stayed the same when it became the dimension's type in 1.16, so ask what it has.
        boolean days = SURFACE.isIn(kind) ? SURFACE.flag(kind) : !FIXED_TIME.flag(kind);

        long time = (long) TIME.number(level, 0) % 24000L;
        s.time = time < 0 ? time + 24000L : time;
        s.hour = (s.time / 1000.0 + 6.0) % 24.0;
        // 19:00 to 5:00 in the game, where days pass (not in the Nether or the End).
        s.night = days && s.time >= 13000 && s.time < 23000;
        // Weather only falls under an open sky.
        if (sky) {
            s.raining = RAINING.flag(level);
            s.thundering = THUNDERING.flag(level);
            s.rain = RAIN.number(level, 0, 1.0F);
            s.thunder = THUNDER.number(level, 0, 1.0F);
        }

        Object feet = feet(player);
        if (feet != null) {
            // On soul sand the feet are inside the block, where it's dark: then the one above counts.
            s.light = Math.max(LIGHT.whole(level, 0, feet), LIGHT.whole(level, 0, ABOVE.from(feet)));
            s.biome = biome(level, feet);
        } else {
            // Up to 1.7.10 a place is three numbers.
            int x = floor(X.number(player, 0));
            int y = floor(BOX_BOTTOM.number(BOX.from(player), 0));
            int z = floor(Z.number(player, 0));
            s.light = Math.max(LIGHT.whole(level, 0, x, y, z), LIGHT.whole(level, 0, x, y + 1, z));
            s.biome = Names.id("minecraft", BIOME_WORD.text(BIOME.from(level, x, z)));
        }
        s.detail = Names.detail(s.dimension, s.biome);
    }

    private static String biome(Object level, Object feet) {
        Object key = OR_ELSE.from(BIOME_KEY.from(level, feet), (Object) null);
        if (key != null) {
            return KEY_NAME.text(key);
        }
        Object biome = BIOME.from(level, feet);
        if (biome == null) {
            return "";
        }
        if (HOLDER_KEY.isIn(biome)) {
            return KEY_NAME.text(OR_ELSE.from(HOLDER_KEY.from(biome), (Object) null));
        }
        // biome.minecraft.plains
        String[] words = BIOME_TRANSLATION.text(biome).split("\\.", 3);
        if (words.length == 3) {
            return words[1] + ":" + words[2];
        }
        String name = REGISTRY_NAME.text(BIOMES.in(biome.getClass()), biome);
        return name.isEmpty() ? Names.id("minecraft", BIOME_WORD.text(biome)) : name;
    }

    /** The block the player's feet are in; {@code null} up to 1.7.10, which has no such object. */
    private static Object feet(Object player) {
        Object feet = BLOCK_POSITION.from(player);
        if (feet != null) {
            return feet;
        }
        Constructor<?> make = position;
        if (make == null) {
            Object about = ABOUT_POSITION.from(player);
            if (about == null) {
                return null;
            }
            try {
                make = about.getClass().getConstructor(int.class, int.class, int.class);
            } catch (NoSuchMethodException e) {
                return about;
            }
            position = make;
        }
        try {
            return make.newInstance(floor(X.number(player, 0)), floor(BOX_BOTTOM.number(BOX.from(player), 0)),
                    floor(Z.number(player, 0)));
        } catch (Exception e) {
            return null;
        }
    }

    /** The block a coordinate is in. A hair above it counts, or standing on a block would count as in it. */
    private static int floor(double v) {
        return (int) Math.floor(v + 1.0E-4);
    }
}
