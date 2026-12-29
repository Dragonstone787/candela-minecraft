package com.candela.minecraft.game;

import com.candela.minecraft.core.EffectNames;
import com.candela.minecraft.core.Snapshot;
import java.util.Collection;

/** What the player is like at the moment. */
final class PlayerLook {
    // Whole hearts, and called something else, up to 1.5.2.
    private static final Read HEALTH = Read.of("getHealth", "m_21223_", "func_110143_aJ", "func_70630_aN");
    private static final Read MAX_HEALTH = Read.of("getMaxHealth", "m_21233_", "func_110138_aP", "func_70667_aM");
    private static final Read ABSORPTION = Read.of("getAbsorptionAmount", "m_6103_", "func_110139_bj");
    private static final Read HURT_TIME = Read.of("hurtTime", "f_20916_", "field_70737_aN");
    private static final Read ARMOR = Read.of("getArmorValue", "m_21230_", "func_70658_aO");
    private static final Read XP_LEVEL = Read.of("experienceLevel", "f_36078_", "field_71068_ca");
    private static final Read XP_PROGRESS = Read.of("experienceProgress", "f_36080_", "field_71106_cc");
    private static final Read FOOD = Read.of("getFoodData", "m_36324_", "func_71024_bL");
    private static final Read FOOD_LEVEL = Read.of("getFoodLevel", "m_38702_", "func_75116_a");
    private static final Read SATURATION = Read.of("getSaturationLevel", "m_38722_", "func_75115_e");
    private static final Read AIR = Read.of("getAirSupply", "m_20146_", "func_70086_ai");
    private static final Read MAX_AIR = Read.of("getMaxAirSupply", "m_6062_", "func_205010_bg");
    private static final Read ON_FIRE = Read.of("isOnFire", "m_6060_", "func_70027_ad");
    private static final Read IN_WATER = Read.of("isInWater", "m_20069_", "func_70090_H");
    private static final Read UNDER_WATER = Read.of("isUnderWater", "m_5842_", "func_204231_K");
    /** Up to 1.12.2: whether the eyes are inside a material. */
    private static final Read INSIDE_OF = Read.of("func_70055_a");
    private static final Read WATER = Read.of("field_151586_h", "field_76244_g");
    private static final Read IN_LAVA = Read.of("isInLava", "m_20077_", "func_180799_ab", "func_70058_J");
    /** Since 1.17. */
    private static final Read FROZEN = Read.of("getPercentFrozen", "m_146889_");
    private static final Read EFFECTS = Read.of("getActiveEffects", "m_21220_", "func_70651_bq");
    private static final Read EFFECT_NAME = Read.of("getDescriptionId", "m_19576_", "func_76453_d");
    private static final Read AMPLIFIER = Read.of("getAmplifier", "m_19564_", "func_76458_c");
    private static final Read PLAYER_MODE = Read.of("getPlayerMode", "m_105295_", "func_178889_l", "field_78779_k");
    private static final Read MODE_NAME = Read.of("getName", "m_46405_", "func_77149_b");

    private PlayerLook() {
    }

    static double health(Object player) {
        return HEALTH.number(player, 0);
    }

    static double maxHealth(Object player) {
        return MAX_HEALTH.number(player, 20);
    }

    static double absorption(Object player) {
        return ABSORPTION.number(player, 0);
    }

    static int hurtTime(Object player) {
        return HURT_TIME.whole(player, 0);
    }

    static int xpLevel(Object player) {
        return XP_LEVEL.whole(player, 0);
    }

    static void look(Object minecraft, Object player, Snapshot s) {
        s.health = health(player);
        s.maxHealth = maxHealth(player);
        s.absorption = absorption(player);
        s.dead = s.health <= 0;
        Object food = FOOD.from(player);
        s.food = FOOD_LEVEL.whole(food, 0);
        s.saturation = SATURATION.number(food, 0);
        s.armor = ARMOR.whole(player, 0);
        s.maxAir = MAX_AIR.whole(player, 300);
        s.air = Math.max(0, AIR.whole(player, s.maxAir));
        s.xpLevel = xpLevel(player);
        s.xpProgress = XP_PROGRESS.number(player, 0);
        s.onFire = ON_FIRE.flag(player);
        s.inWater = IN_WATER.flag(player);
        s.underwater = underWater(player);
        s.inLava = IN_LAVA.flag(player);
        s.freezing = FROZEN.number(player, 0);
        s.gameMode = MODE_NAME.text(PLAYER_MODE.from(Game.gameMode(minecraft)));
        effects(player, s);
    }

    private static boolean underWater(Object player) {
        if (UNDER_WATER.isIn(player)) {
            return UNDER_WATER.flag(player);
        }
        Class<?> material = INSIDE_OF.parameter(player, 1, 0);
        Object water = WATER.in(material);
        return water != null && INSIDE_OF.flag(player, water);
    }

    private static void effects(Object player, Snapshot s) {
        Object active = EFFECTS.from(player);
        if (!(active instanceof Collection)) {
            return;
        }
        for (Object effect : (Collection<?>) active) {
            String name = EffectNames.of(EFFECT_NAME.text(effect));
            if (name != null) {
                s.effect(name, AMPLIFIER.whole(effect, 0) + 1);
            }
        }
    }
}
