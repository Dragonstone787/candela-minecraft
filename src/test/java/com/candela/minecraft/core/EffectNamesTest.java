package com.candela.minecraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class EffectNamesTest {
    @Test
    void every_generation_of_keys_gives_the_same_names() {
        String[][] cases = {
                {"effect.minecraft.speed", "effect.moveSpeed", "potion.moveSpeed", "speed"},
                {"effect.minecraft.slowness", "effect.moveSlowdown", "potion.moveSlowdown", "slowness"},
                {"effect.minecraft.strength", "effect.damageBoost", "potion.damageBoost", "strength"},
                {"effect.minecraft.nausea", "effect.confusion", "potion.confusion", "nausea"},
                {"effect.minecraft.night_vision", "effect.nightVision", "potion.nightVision", "night_vision"},
                {"effect.minecraft.fire_resistance", "effect.fireResistance", "potion.fireResistance", "fire_resistance"},
                {"effect.minecraft.poison", "effect.poison", "potion.poison", "poison"},
        };
        for (String[] c : cases) {
            for (int i = 0; i < 3; i++) {
                assertEquals(c[3], EffectNames.of(c[i]), c[i]);
            }
        }
    }

    @Test
    void other_mods_effects_are_left_out() {
        assertNull(EffectNames.of("effect.mymod.poison"));
        assertNull(EffectNames.of("effect.minecraft.speed.long"));
        assertNull(EffectNames.of("effect.minecraft.unheard_of"));
        assertNull(EffectNames.of("poison"));
        assertNull(EffectNames.of(""));
    }
}
