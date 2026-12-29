package com.candela.minecraft.game;

import com.candela.minecraft.core.EffectNames;
import com.candela.minecraft.core.Snapshot;
import java.util.Collection;

/** What the player is like at the moment. */
final class PlayerLook {
    private static final Read HEALTH = Read.of("getHealth", "m_21223_", "func_110143_aJ", "method_6032");
    private static final Read MAX_HEALTH = Read.of("getMaxHealth", "m_21233_", "func_110138_aP", "method_6063");
    private static final Read ABSORPTION = Read.of("getAbsorptionAmount", "m_6103_", "func_110139_bj", "method_6067");
    private static final Read HURT_TIME = Read.of("hurtTime", "f_20916_", "field_70737_aN", "field_6235");
    private static final Read ARMOR = Read.of("getArmorValue", "m_21230_", "func_70658_aO", "method_6096");
    private static final Read XP_LEVEL = Read.of("experienceLevel", "f_36078_", "field_71068_ca", "field_7520");
    private static final Read XP_PROGRESS = Read.of("experienceProgress", "f_36080_", "field_71106_cc", "field_7510");
    private static final Read FOOD = Read.of("getFoodData", "m_36324_", "func_71024_bL", "method_7344");
    private static final Read FOOD_LEVEL = Read.of("getFoodLevel", "m_38702_", "func_75116_a", "method_7586");
    private static final Read SATURATION = Read.of("getSaturationLevel", "m_38722_", "func_75115_e", "method_7589");
    private static final Read AIR = Read.of("getAirSupply", "m_20146_", "func_70086_ai", "method_5669");
    private static final Read MAX_AIR = Read.of("getMaxAirSupply", "m_6062_", "func_205010_bg", "method_5748");
    private static final Read ON_FIRE = Read.of("isOnFire", "m_6060_", "func_70027_ad", "method_5809");
    private static final Read IN_WATER = Read.of("isInWater", "m_20069_", "func_70090_H", "method_5799");
    private static final Read UNDER_WATER = Read.of("isUnderWater", "m_5842_", "func_204231_K", "method_5869");
    /** Up to 1.12.2: whether the eyes are inside a material. */
    private static final Read INSIDE_OF = Read.of("func_70055_a");
    private static final Read WATER = Read.of("field_151586_h");
    private static final Read IN_LAVA = Read.of("isInLava", "m_20077_", "func_180799_ab", "func_70058_J",
            "method_5771");
    /** Since 1.17. */
    private static final Read FROZEN = Read.of("getPercentFrozen", "m_146889_", "method_32313");
    private static final Read EFFECTS = Read.of("getActiveEffects", "m_21220_", "func_70651_bq", "method_6026");
    private static final Read EFFECT_NAME = Read.of("getDescriptionId", "m_19576_", "func_76453_d", "method_5586");
    private static final Read AMPLIFIER = Read.of("getAmplifier", "m_19564_", "func_76458_c", "method_5578");
    private static final Read PLAYER_MODE = Read.of("getPlayerMode", "m_105295_", "func_178889_l", "field_78779_k",
            "method_2920");
    private static final Read MODE_NAME = Read.of("getName", "m_46405_", "func_77149_b", "method_8381");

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
