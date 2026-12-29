package com.candela.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VersionTest {
    @Test
    void the_mod_knows_its_own_version() {
        assertEquals(System.getProperty("candela.version"), Candela.VERSION, "Candela.VERSION and gradle.properties");
    }
}
